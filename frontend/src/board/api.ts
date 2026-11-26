import type { BoardPage } from './types';

export interface BoardQuery {
  region: string;
  bracket: string;
  wowClass?: string;
  minRating?: number;
  minItemLevel?: number;
}

/**
 * One board page. The client sends only what the API declares; a server
 * answer (422 ProblemDetail included) is surfaced as the server wrote it.
 */
export async function fetchBoard(
  query: BoardQuery,
  cursor?: string,
): Promise<BoardPage> {
  const params = new URLSearchParams({
    region: query.region,
    bracket: query.bracket,
  });
  if (query.wowClass) params.set('wowClass', query.wowClass);
  if (query.minRating !== undefined) params.set('minRating', String(query.minRating));
  if (query.minItemLevel !== undefined) {
    params.set('minItemLevel', String(query.minItemLevel));
  }
  if (cursor) params.set('cursor', cursor);

  const response = await fetch(`/api/board?${params}`);
  if (!response.ok) {
    const problem = (await response.json().catch(() => null)) as {
      detail?: string;
    } | null;
    throw new Error(
      problem?.detail ?? `The board could not be loaded (${response.status})`,
    );
  }
  return (await response.json()) as BoardPage;
}
