import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import SentRequests from './SentRequests';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
});

function json(body: unknown, ok = true, status = 200) {
  return { ok, status, json: () => Promise.resolve(body) };
}

const sent = (id: string, status: string) => ({
  id,
  status,
  createdAt: '2026-01-01T00:00:00Z',
  expiresAt: '2026-01-02T00:00:00Z',
  requester: { id: 'c-1', name: 'Mender', realm: 'sanguino' },
  listing: {
    id: `l-${id}`,
    bracket: '3v3',
    spec: 'FROST',
    status: 'OPEN',
    character: { name: 'Frostbolt', realm: 'sanguino' },
  },
});

describe('SentRequests', () => {
  it('renders each sent request with its listing and status', async () => {
    fetchMock.mockResolvedValueOnce(json([sent('r-1', 'PENDING'), sent('r-2', 'ACCEPTED')]));
    render(<SentRequests />);

    expect(await screen.findByText(/— PENDING/)).toBeInTheDocument();
    expect(screen.getByText(/— ACCEPTED/)).toBeInTheDocument();
    expect(screen.getAllByText(/Mender-sanguino → Frostbolt-sanguino · 3v3 · FROST/)).toHaveLength(2);
    expect(fetchMock.mock.calls[0][0]).toBe('/api/join-requests/mine');
  });

  it('says so when nothing was sent', async () => {
    fetchMock.mockResolvedValueOnce(json([]));
    render(<SentRequests />);
    expect(await screen.findByText('No requests sent.')).toBeInTheDocument();
  });

  it('renders nothing for an anonymous visitor', async () => {
    fetchMock.mockResolvedValueOnce(json({}, false, 401));
    const { container } = render(<SentRequests />);
    await vi.waitFor(() => expect(container).toBeEmptyDOMElement());
  });

  it('shows the error when the load fails', async () => {
    fetchMock.mockResolvedValueOnce(json({ message: 'boom' }, false, 500));
    render(<SentRequests />);
    expect(await screen.findByRole('alert')).toBeInTheDocument();
  });
});
