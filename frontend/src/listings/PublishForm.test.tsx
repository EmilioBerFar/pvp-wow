import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { MyCharacter } from '../characters/api';
import PublishForm from './PublishForm';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

function character(id: string, name: string, specs: string[]): MyCharacter {
  return {
    id,
    name,
    realm: 'sanguino',
    region: 'EU',
    wowClass: 'MAGE',
    specs,
    itemLevel: 675,
    gearObservedAt: '2026-01-01T09:00:00Z',
    gearStale: false,
    standings: {},
  };
}

const characters = [
  character('id-1', 'Frostbolt', ['MAGE_FROST']),
  character('id-2', 'Mender', ['PRIEST_HOLY']),
];

function change(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

function publish() {
  fireEvent.click(screen.getByRole('button', { name: 'Publish' }));
}

describe('PublishForm', () => {
  it('sends the declared facts with the CSRF header', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock.mockResolvedValue({ ok: true });
    render(<PublishForm characters={characters} />);

    change('Character', 'id-2');
    change('Bracket', '3v3');
    fireEvent.click(screen.getByLabelText('ES'));
    change('Time zone', 'Europe/Madrid');
    change('Day', 'SATURDAY');
    change('Start', '20:00');
    change('End', '23:00');
    publish();

    expect(await screen.findByRole('status')).toHaveTextContent('Listing published.');
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/listings');
    expect(init.method).toBe('POST');
    expect((init.headers as Headers).get('X-XSRF-TOKEN')).toBe('token-123');
    expect(JSON.parse(init.body)).toEqual({
      characterId: 'id-2',
      bracket: '3v3',
      spec: 'PRIEST_HOLY',
      languages: ['ES'],
      schedule: {
        zone: 'Europe/Madrid',
        windows: [{ day: 'SATURDAY', start: '20:00', end: '23:00' }],
      },
    });
  });

  it('shows the 422 as the server wrote it', async () => {
    fetchMock.mockResolvedValue({
      ok: false,
      status: 422,
      json: () => Promise.resolve({ detail: 'languages must not be empty' }),
    });
    render(<PublishForm characters={characters} />);

    publish();

    expect(await screen.findByRole('alert')).toHaveTextContent('languages must not be empty');
  });

  it('sends every window that is left after adding and removing', async () => {
    fetchMock.mockResolvedValue({ ok: true });
    render(<PublishForm characters={characters} />);

    fireEvent.click(screen.getByRole('button', { name: 'Add window' }));
    fireEvent.change(screen.getAllByLabelText('Day')[1], { target: { value: 'SUNDAY' } });
    fireEvent.click(screen.getByRole('button', { name: 'Remove window 1' }));
    publish();

    await screen.findByRole('status');
    expect(JSON.parse(fetchMock.mock.calls[0][1].body).schedule.windows).toEqual([
      { day: 'SUNDAY', start: '', end: '' },
    ]);
  });
});
