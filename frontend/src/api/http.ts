/** A non-2xx answer, carrying the server's own words when it sent any. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

function csrfToken(): string | undefined {
  const cookie = document.cookie
    .split('; ')
    .find((entry) => entry.startsWith('XSRF-TOKEN='));
  return cookie && decodeURIComponent(cookie.slice('XSRF-TOKEN='.length));
}

/**
 * The one door to the session-bound API: relative URLs only, and every
 * mutating call returns Spring's CSRF cookie in the X-XSRF-TOKEN header.
 */
export async function apiFetch(url: string, init: RequestInit = {}): Promise<Response> {
  const method = (init.method ?? 'GET').toUpperCase();
  const headers = new Headers(init.headers);
  const token = csrfToken();
  if (method !== 'GET' && method !== 'HEAD' && token) {
    headers.set('X-XSRF-TOKEN', token);
  }

  const response = await fetch(url, { ...init, headers });
  if (!response.ok) {
    const problem = (await response.json().catch(() => null)) as {
      detail?: string;
    } | null;
    throw new ApiError(
      response.status,
      problem?.detail ?? `The request failed (${response.status})`,
    );
  }
  return response;
}
