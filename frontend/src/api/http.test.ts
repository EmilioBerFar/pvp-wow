import { afterEach, describe, expect, it, vi } from 'vitest';
import { apiFetch } from './http';

const fetchMock = vi.fn();
vi.stubGlobal('fetch', fetchMock);

afterEach(() => {
  fetchMock.mockReset();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

function sentHeaders(): Headers {
  return fetchMock.mock.calls[0][1].headers as Headers;
}

describe('apiFetch', () => {
  it('returns the CSRF cookie in the header of a mutating call', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock.mockResolvedValue({ ok: true });

    await apiFetch('/api/listings', { method: 'POST' });

    expect(sentHeaders().get('X-XSRF-TOKEN')).toBe('token-123');
  });

  it('treats a lowercase method as the same mutation', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock.mockResolvedValue({ ok: true });

    await apiFetch('/api/listings', { method: 'post' });

    expect(sentHeaders().get('X-XSRF-TOKEN')).toBe('token-123');
  });

  it('does not send the token on a read', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    fetchMock.mockResolvedValue({ ok: true });

    await apiFetch('/api/characters');

    expect(sentHeaders().has('X-XSRF-TOKEN')).toBe(false);
  });

  it('surfaces the server detail and status', async () => {
    fetchMock.mockResolvedValue({
      ok: false,
      status: 422,
      json: () => Promise.resolve({ detail: 'a spec must belong to the class' }),
    });

    await expect(apiFetch('/api/listings', { method: 'POST' })).rejects.toMatchObject({
      status: 422,
      message: 'a spec must belong to the class',
    });
  });
});
