import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import SessionBar from './SessionBar';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  cleanup();
  fetchMock.mockReset();
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT';
});

function jsonResponse(status: number, body: unknown) {
  return {
    ok: status < 400,
    status,
    json: () => Promise.resolve(body),
  };
}

describe('SessionBar', () => {
  it('shows the BattleTag and notifies signed-in state when authenticated', async () => {
    const onSignedInChange = vi.fn();
    fetchMock.mockResolvedValueOnce(
      jsonResponse(200, { id: '11111111-1111-1111-1111-111111111111', battleTag: 'Thrall#2026' }),
    );

    render(<SessionBar onSignedInChange={onSignedInChange} />);

    expect(await screen.findByText('Thrall#2026')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Log out' })).toBeInTheDocument();
    expect(onSignedInChange).toHaveBeenCalledWith(true);
    expect(fetchMock).toHaveBeenCalledWith('/api/players/me', expect.anything());
  });

  it('offers Battle.net login when the session is anonymous', async () => {
    const onSignedInChange = vi.fn();
    fetchMock.mockResolvedValueOnce(jsonResponse(401, { detail: 'Authentication is required' }));

    render(<SessionBar onSignedInChange={onSignedInChange} />);

    const link = await screen.findByRole('link', { name: 'Log in with Battle.net' });
    expect(link).toHaveAttribute('href', '/oauth2/authorization/battle-net');
    expect(onSignedInChange).toHaveBeenCalledWith(false);
  });

  it('logs out with the CSRF header and switches back to anonymous', async () => {
    const onSignedInChange = vi.fn();
    document.cookie = 'XSRF-TOKEN=csrf-secret';
    fetchMock
      .mockResolvedValueOnce(
        jsonResponse(200, { id: '11111111-1111-1111-1111-111111111111', battleTag: 'Thrall#2026' }),
      )
      .mockResolvedValueOnce({ ok: true, status: 204 });

    render(<SessionBar onSignedInChange={onSignedInChange} />);
    fireEvent.click(await screen.findByRole('button', { name: 'Log out' }));

    expect(await screen.findByRole('link', { name: 'Log in with Battle.net' })).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[1] as [string, RequestInit];
    expect(url).toBe('/api/auth/logout');
    expect(init.method).toBe('POST');
    expect((init.headers as Headers).get('X-XSRF-TOKEN')).toBe('csrf-secret');
    expect(onSignedInChange).toHaveBeenLastCalledWith(false);
  });

  it('shows the server error and keeps the session visible if logout fails', async () => {
    fetchMock
      .mockResolvedValueOnce(
        jsonResponse(200, { id: '11111111-1111-1111-1111-111111111111', battleTag: 'Thrall#2026' }),
      )
      .mockResolvedValueOnce(jsonResponse(500, { detail: 'Logout failed' }));

    render(<SessionBar />);
    fireEvent.click(await screen.findByRole('button', { name: 'Log out' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Logout failed');
    expect(screen.getByText('Thrall#2026')).toBeInTheDocument();
  });

  it('surfaces non-401 errors when checking the current session', async () => {
    fetchMock.mockResolvedValueOnce(jsonResponse(500, { detail: 'Something went wrong' }));

    render(<SessionBar />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Something went wrong');
  });
});
