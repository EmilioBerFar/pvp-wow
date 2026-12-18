import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import MyCharacters from './MyCharacters';
import type { MyCharacter } from './api';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
});

const frostbolt: MyCharacter = {
  id: '22222222-2222-2222-2222-222222222222',
  name: 'Frostbolt',
  realm: 'sanguino',
  region: 'EU',
  wowClass: 'MAGE',
  specs: ['MAGE_FROST'],
  itemLevel: 675,
  gearObservedAt: '2026-01-01T09:00:00Z',
  gearStale: true,
  standings: { '2v2': { rating: 1900, season: 39, observedAt: '2026-01-01T09:00:00Z' } },
};

function answer(status: number, body: unknown) {
  fetchMock.mockResolvedValue({
    ok: status < 400,
    status,
    json: () => Promise.resolve(body),
  });
}

describe('MyCharacters', () => {
  it('lists the characters with their standings and stale gear', async () => {
    answer(200, [frostbolt]);

    render(<MyCharacters />);

    const row = await screen.findByRole('listitem');
    expect(row).toHaveTextContent('Frostbolt');
    expect(row).toHaveTextContent('gear stale');
    expect(row).toHaveTextContent('2v2 1900');
    expect(fetchMock).toHaveBeenCalledWith('/api/characters', expect.anything());
  });

  it('calls a character without standings unranked', async () => {
    answer(200, [{ ...frostbolt, standings: {} }]);

    render(<MyCharacters />);

    expect(await screen.findByRole('listitem')).toHaveTextContent('unranked');
  });

  it('says so, without a list, when there are no characters', async () => {
    answer(200, []);

    render(<MyCharacters />);

    expect(await screen.findByText('No characters yet.')).toBeInTheDocument();
    expect(screen.queryByRole('list')).not.toBeInTheDocument();
  });

  it('offers the login to an anonymous visitor', async () => {
    answer(401, { detail: 'Authentication is required' });

    render(<MyCharacters />);

    const link = await screen.findByRole('link', { name: 'Log in with Battle.net' });
    expect(link).toHaveAttribute('href', '/oauth2/authorization/battle-net');
  });

  it('shows any other failure as the server wrote it', async () => {
    answer(500, { detail: 'Something went wrong' });

    render(<MyCharacters />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Something went wrong');
  });

  it('reloads the list after an import', async () => {
    const res = (body: unknown) => ({ ok: true, status: 200, json: () => Promise.resolve(body) });
    fetchMock
      .mockResolvedValueOnce(res([]))
      .mockResolvedValueOnce(
        res([{ blizzardId: 1, name: 'Frostbolt', realmSlug: 'sanguino', className: 'Mage', level: 80 }]),
      )
      .mockResolvedValueOnce(res({ imported: 1, refreshed: 0, skipped: 0, rejected: 0, outcomes: [] }))
      .mockResolvedValueOnce(res([frostbolt]));

    render(<MyCharacters />);
    fireEvent.click(await screen.findByRole('button', { name: 'Find my Battle.net characters' }));
    fireEvent.click(await screen.findByLabelText(/Frostbolt-sanguino/));
    fireEvent.click(screen.getByRole('button', { name: 'Import selected' }));

    expect(await screen.findByText('2v2 1900', { exact: false })).toBeInTheDocument();
    expect(fetchMock.mock.calls[3][0]).toBe('/api/characters');
  });
});
