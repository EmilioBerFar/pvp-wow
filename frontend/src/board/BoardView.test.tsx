import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import BoardView from './BoardView';
import type { BoardItem, BoardPage } from './types';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
});

function item(overrides: Partial<BoardItem> = {}): BoardItem {
  return {
    listingId: '11111111-1111-1111-1111-111111111111',
    bracket: '2v2',
    spec: 'MAGE_FROST',
    languages: ['EN', 'ES'],
    schedule: {
      zone: 'Europe/Madrid',
      windows: [{ day: 'SATURDAY', start: '20:00', end: '23:00' }],
    },
    createdAt: '2026-01-01T10:00:00Z',
    expiresAt: '2026-01-02T10:00:00Z',
    character: {
      id: '22222222-2222-2222-2222-222222222222',
      name: 'Frostbolt',
      realm: 'sanguino',
      region: 'EU',
      wowClass: 'MAGE',
      specs: ['MAGE_FROST'],
      itemLevel: 675,
      gearObservedAt: '2026-01-01T09:00:00Z',
      gearStale: false,
      rating: 1900,
      ratingObservedAt: '2026-01-01T09:00:00Z',
      ratingStale: false,
    },
    ...overrides,
  };
}

function page(items: BoardItem[], nextCursor: string | null = null): BoardPage {
  return { items, nextCursor };
}

function ok(body: unknown): Response {
  return {
    ok: true,
    status: 200,
    json: () => Promise.resolve(body),
  } as Response;
}

describe('BoardView', () => {
  it('renders a board page with the default region and bracket', async () => {
    fetchMock.mockResolvedValueOnce(ok(page([item()])));

    render(<BoardView />);

    expect(await screen.findByText('Frostbolt')).toBeInTheDocument();
    expect(screen.getByText('sanguino')).toBeInTheDocument();
    expect(screen.getByText('1900')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/board?region=EU&bracket=2v2',
    );
  });

  it('follows nextCursor once on load more and stops when it is null', async () => {
    const first = item();
    const second = item({
      listingId: '33333333-3333-3333-3333-333333333333',
      character: {
        ...item().character,
        id: '44444444-4444-4444-4444-444444444444',
        name: 'Deepfreeze',
      },
    });
    fetchMock.mockImplementation((url: string) =>
      url.includes('cursor=')
        ? ok(page([second], null))
        : ok(page([first], 'cursor-1')),
    );

    render(<BoardView />);
    expect(await screen.findByText('Frostbolt')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Load more' }));

    expect(await screen.findByText('Deepfreeze')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenLastCalledWith(
      '/api/board?region=EU&bracket=2v2&cursor=cursor-1',
    );
    expect(screen.queryByRole('button', { name: 'Load more' })).toBeNull();
  });

  it('shows the staleness of gear and rating as visible badges', async () => {
    fetchMock.mockResolvedValueOnce(
      ok(
        page([
          item({
            character: { ...item().character, gearStale: true, ratingStale: true },
          }),
        ]),
      ),
    );

    render(<BoardView />);

    expect(await screen.findByText('gear stale')).toBeInTheDocument();
    expect(screen.getByText('rating stale')).toBeInTheDocument();
  });

  it('renders a character with no rating as unranked', async () => {
    fetchMock.mockResolvedValueOnce(
      ok(
        page([
          item({
            character: { ...item().character, rating: null, ratingObservedAt: null },
          }),
        ]),
      ),
    );

    render(<BoardView />);

    expect(await screen.findByText('unranked')).toBeInTheDocument();
    expect(screen.queryByText('rating stale')).toBeNull();
  });

  it('sends the declared filters on search', async () => {
    fetchMock.mockResolvedValue(ok(page([])));

    render(<BoardView />);
    await screen.findByRole('button', { name: 'Search' });

    fireEvent.change(screen.getByLabelText('Min rating'), {
      target: { value: '2000' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Search' }));

    expect(fetchMock).toHaveBeenLastCalledWith(
      '/api/board?region=EU&bracket=2v2&minRating=2000',
    );
  });

  it('loads more with the searched filters, not the unsubmitted ones', async () => {
    fetchMock.mockResolvedValue(ok(page([item()], 'cursor-1')));

    render(<BoardView />);
    expect(await screen.findByText('Frostbolt')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Min rating'), {
      target: { value: '2000' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Load more' }));
    await act(async () => {});

    expect(fetchMock).toHaveBeenLastCalledWith(
      '/api/board?region=EU&bracket=2v2&cursor=cursor-1',
    );
  });

  it('discards a load-more answered after the filters changed', async () => {
    let resolveLoadMore!: (response: Response) => void;
    const fresh = item({
      listingId: '55555555-5555-5555-5555-555555555555',
      character: { ...item().character, id: '66666666-6666-6666-6666-666666666666', name: 'Fresh' },
    });
    const stale = item({
      listingId: '77777777-7777-7777-7777-777777777777',
      character: { ...item().character, id: '88888888-8888-8888-8888-888888888888', name: 'Stalepage' },
    });
    fetchMock.mockImplementation((url: string) => {
      if (url.includes('cursor=')) {
        return new Promise<Response>((resolve) => {
          resolveLoadMore = resolve;
        });
      }
      if (url.includes('minRating=2000')) return ok(page([fresh], null));
      return ok(page([item()], 'cursor-1'));
    });

    render(<BoardView />);
    expect(await screen.findByText('Frostbolt')).toBeInTheDocument();

    // The load more is in flight when the player changes the filters.
    fireEvent.click(screen.getByRole('button', { name: 'Load more' }));
    fireEvent.change(screen.getByLabelText('Min rating'), {
      target: { value: '2000' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Search' }));
    expect(await screen.findByText('Fresh')).toBeInTheDocument();

    // The old page answers late: it must not be merged into the new one.
    resolveLoadMore(ok(page([stale], 'cursor-2')));
    await act(async () => {});

    expect(screen.queryByText('Stalepage')).toBeNull();
    expect(screen.getByText('Fresh')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Load more' })).toBeNull();
  });
});
