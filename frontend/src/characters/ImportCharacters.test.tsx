import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import ImportCharacters from './ImportCharacters';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

function json(body: unknown, ok = true, status = 200) {
  return { ok, status, json: () => Promise.resolve(body) };
}

const candidate = (blizzardId: number, name: string) => ({
  blizzardId,
  name,
  realmSlug: 'sanguino',
  className: 'Mage',
  level: 80,
});

describe('ImportCharacters', () => {
  it('lists the candidates of the chosen region and imports only the ticked ones', async () => {
    fetchMock
      .mockResolvedValueOnce(json([candidate(1, 'Frostbolt'), candidate(2, 'Mender')]))
      .mockResolvedValueOnce(json({ imported: 1, refreshed: 0, skipped: 0, rejected: 0, outcomes: [] }));
    const onImported = vi.fn();
    document.cookie = 'XSRF-TOKEN=tok';
    render(<ImportCharacters onImported={onImported} />);

    fireEvent.change(screen.getByLabelText('Import region'), { target: { value: 'US' } });
    fireEvent.click(screen.getByRole('button', { name: 'Find my Battle.net characters' }));
    fireEvent.click(await screen.findByLabelText(/Mender-sanguino/));
    fireEvent.click(screen.getByRole('button', { name: 'Import selected' }));

    expect(await screen.findByText(/Imported 1, refreshed 0/)).toBeInTheDocument();
    expect(fetchMock.mock.calls[0][0]).toBe('/api/characters/importable?region=US');
    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toBe('/api/characters/import?region=US');
    expect(JSON.parse(init.body)).toEqual({ characters: [{ blizzardId: 2 }] });
    expect(new Headers(init.headers).get('X-XSRF-TOKEN')).toBe('tok');
    expect(onImported).toHaveBeenCalledTimes(1);
  });

  it('cannot import until something is ticked', async () => {
    fetchMock.mockResolvedValueOnce(json([candidate(1, 'Frostbolt')]));
    render(<ImportCharacters onImported={vi.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: 'Find my Battle.net characters' }));
    expect(await screen.findByRole('button', { name: 'Import selected' })).toBeDisabled();
  });

  it('says so when the region has no characters', async () => {
    fetchMock.mockResolvedValueOnce(json([]));
    render(<ImportCharacters onImported={vi.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: 'Find my Battle.net characters' }));
    expect(await screen.findByText('No characters found in this region.')).toBeInTheDocument();
  });

  it("renders the server's message when the listing fails", async () => {
    fetchMock.mockResolvedValueOnce(json({ detail: 'Battle.net is unavailable' }, false, 502));
    render(<ImportCharacters onImported={vi.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: 'Find my Battle.net characters' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Battle.net is unavailable');
  });
});
