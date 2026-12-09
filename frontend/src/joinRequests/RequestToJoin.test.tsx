import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import RequestToJoin from './RequestToJoin';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

const characters = [
  { id: 'id-1', name: 'Frostbolt', realm: 'sanguino' },
  { id: 'id-2', name: 'Mender', realm: 'sanguino' },
];

function json(body: unknown, ok = true, status = 200) {
  return { ok, status, json: () => Promise.resolve(body) };
}

async function openAndChoose(id: string) {
  fireEvent.click(screen.getByRole('button', { name: 'Request to join' }));
  const select = await screen.findByLabelText('Join with');
  fireEvent.change(select, { target: { value: id } });
}

describe('RequestToJoin', () => {
  it('posts the chosen character to that listing with the CSRF header', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock
      .mockResolvedValueOnce(json(characters))
      .mockResolvedValueOnce(json({ id: 'r-1' }, true, 201));
    render(<RequestToJoin listingId="listing-9" />);

    await openAndChoose('id-2');
    fireEvent.click(screen.getByRole('button', { name: 'Send request' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Request sent.');
    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toBe('/api/listings/listing-9/join-requests');
    expect(init.method).toBe('POST');
    expect(init.headers.get('X-XSRF-TOKEN')).toBe('token-123');
    expect(JSON.parse(init.body)).toEqual({ characterId: 'id-2' });
  });

  it("renders the server's 422 message verbatim", async () => {
    fetchMock
      .mockResolvedValueOnce(json(characters))
      .mockResolvedValueOnce(json({ detail: 'Already requested.' }, false, 422));
    render(<RequestToJoin listingId="listing-9" />);

    await openAndChoose('id-1');
    fireEvent.click(screen.getByRole('button', { name: 'Send request' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Already requested.');
  });

  it('offers the login link to an anonymous visitor', async () => {
    fetchMock.mockResolvedValueOnce(json({}, false, 401));
    render(<RequestToJoin listingId="listing-9" />);

    fireEvent.click(screen.getByRole('button', { name: 'Request to join' }));

    expect(await screen.findByRole('link', { name: /Log in/ })).toBeTruthy();
  });
});
