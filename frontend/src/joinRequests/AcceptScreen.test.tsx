import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import AcceptScreen from './AcceptScreen';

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

const listing = (id: string) => ({
  id,
  bracket: '3v3',
  spec: 'FROST',
  status: 'OPEN',
  createdAt: '2026-01-01T00:00:00Z',
  expiresAt: '2026-01-02T00:00:00Z',
  character: { name: 'Frostbolt', realm: 'sanguino' },
});

const request = (id: string, name: string, status: string) => ({
  id,
  requester: { id: `c-${id}`, name, realm: 'sanguino' },
  status,
  createdAt: '2026-01-01T00:00:00Z',
  expiresAt: '2026-01-02T00:00:00Z',
});

describe('AcceptScreen', () => {
  it('renders the incoming requests; only pending ones can be answered', async () => {
    fetchMock
      .mockResolvedValueOnce(json([listing('l-1')]))
      .mockResolvedValueOnce(
        json([request('r-1', 'Mender', 'PENDING'), request('r-2', 'Rogue', 'REJECTED')]),
      );
    render(<AcceptScreen />);

    expect(await screen.findByText(/Mender-sanguino/)).toBeInTheDocument();
    expect(screen.getByText(/Rogue-sanguino — REJECTED/)).toBeInTheDocument();
    expect(fetchMock.mock.calls[1][0]).toBe('/api/listings/l-1/join-requests');
    expect(screen.getAllByRole('button', { name: 'Accept' })).toHaveLength(1);
  });

  it('accepts a request with the CSRF header and refreshes the list', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock
      .mockResolvedValueOnce(json([listing('l-1')]))
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'PENDING')]))
      .mockResolvedValueOnce({ ok: true, status: 204, json: () => Promise.resolve(null) })
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'ACCEPTED')]));
    render(<AcceptScreen />);

    fireEvent.click(await screen.findByRole('button', { name: 'Accept' }));

    expect(await screen.findByText(/Mender-sanguino — ACCEPTED/)).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[2];
    expect(url).toBe('/api/join-requests/r-1/accept');
    expect(init.method).toBe('POST');
    expect(init.headers.get('X-XSRF-TOKEN')).toBe('token-123');
    expect(screen.queryByRole('button', { name: 'Accept' })).toBeNull();
  });

  it('rejects a request through its own endpoint', async () => {
    fetchMock
      .mockResolvedValueOnce(json([listing('l-1')]))
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'PENDING')]))
      .mockResolvedValueOnce({ ok: true, status: 204, json: () => Promise.resolve(null) })
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'REJECTED')]));
    render(<AcceptScreen />);

    fireEvent.click(await screen.findByRole('button', { name: 'Reject' }));

    expect(await screen.findByText(/Mender-sanguino — REJECTED/)).toBeInTheDocument();
    expect(fetchMock.mock.calls[2][0]).toBe('/api/join-requests/r-1/reject');
  });

  it("renders the server's message when an answer fails", async () => {
    fetchMock
      .mockResolvedValueOnce(json([listing('l-1')]))
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'PENDING')]))
      .mockResolvedValueOnce(json({ detail: 'The group is full.' }, false, 422))
      .mockResolvedValueOnce(json([request('r-1', 'Mender', 'PENDING')]));
    render(<AcceptScreen />);

    fireEvent.click(await screen.findByRole('button', { name: 'Accept' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('The group is full.');
  });

  it('shows nothing for an anonymous visitor', async () => {
    fetchMock.mockResolvedValueOnce(json({}, false, 401));
    const { container } = render(<AcceptScreen />);
    await vi.waitFor(() => expect(container.textContent).toBe(''));
  });
});
