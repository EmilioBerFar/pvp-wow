import { apiFetch } from '../api/http';

/** The server decides every answer (404, 422); the client only relays it. */
export async function requestToJoin(listingId: string, characterId: string): Promise<void> {
  await apiFetch(`/api/listings/${encodeURIComponent(listingId)}/join-requests`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ characterId }),
  });
}
