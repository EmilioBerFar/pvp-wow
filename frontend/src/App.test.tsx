import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import App from './App';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
});

function jsonResponse(status: number, body: unknown) {
  return {
    ok: status < 400,
    status,
    json: () => Promise.resolve(body),
  };
}

describe('App', () => {
  it('shows only the header and public board when anonymous', async () => {
    fetchMock.mockImplementation((url: string) => {
      if (url === '/api/players/me') {
        return Promise.resolve(jsonResponse(401, { detail: 'Authentication is required' }));
      }
      if (url.startsWith('/api/board')) {
        return Promise.resolve(jsonResponse(200, { items: [], nextCursor: null }));
      }
      throw new Error(`Unexpected fetch: ${url}`);
    });

    render(<App />);

    expect(await screen.findByRole('link', { name: 'Log in with Battle.net' })).toBeInTheDocument();
    expect(screen.getByLabelText('Region')).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'My characters' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Requests on my listings' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'My sent requests' })).not.toBeInTheDocument();
  });

  it('mounts private sections when authenticated and hides them on logout', async () => {
    fetchMock.mockImplementation((url: string) => {
      if (url === '/api/players/me') {
        return Promise.resolve(
          jsonResponse(200, { id: '11111111-1111-1111-1111-111111111111', battleTag: 'Thrall#2026' }),
        );
      }
      if (url === '/api/auth/logout') return Promise.resolve({ ok: true, status: 204 });
      if (url.startsWith('/api/board')) {
        return Promise.resolve(jsonResponse(200, { items: [], nextCursor: null }));
      }
      if (url === '/api/characters' || url === '/api/listings/mine' || url === '/api/join-requests/mine') {
        return Promise.resolve(jsonResponse(200, []));
      }
      throw new Error(`Unexpected fetch: ${url}`);
    });

    render(<App />);

    expect(await screen.findByRole('heading', { name: 'My characters' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Requests on my listings' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'My sent requests' })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Log out' }));

    await waitFor(() => {
      expect(screen.queryByRole('heading', { name: 'My characters' })).not.toBeInTheDocument();
    });
    expect(screen.queryByRole('heading', { name: 'Requests on my listings' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'My sent requests' })).not.toBeInTheDocument();
    expect(screen.getByLabelText('Region')).toBeInTheDocument();
  });
});
