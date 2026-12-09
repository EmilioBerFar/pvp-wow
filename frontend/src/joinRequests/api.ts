import { apiFetch } from '../api/http';

/** The server decides every answer (404, 422); the client only relays it. */
export async function requestToJoin(listingId: string, characterId: string): Promise<void> {
  await apiFetch(`/api/listings/${encodeURIComponent(listingId)}/join-requests`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ characterId }),
  });
}

export interface RequesterCharacter {
  id: string;
  name: string;
  realm: string;
}

export interface IncomingRequest {
  id: string;
  requester: RequesterCharacter;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED' | 'EXPIRED';
  createdAt: string;
  expiresAt: string;
}

/** The requests on one of the caller's own listings, oldest first. */
export async function fetchIncomingRequests(listingId: string): Promise<IncomingRequest[]> {
  const response = await apiFetch(`/api/listings/${encodeURIComponent(listingId)}/join-requests`);
  return (await response.json()) as IncomingRequest[];
}

export async function answerRequest(
  joinRequestId: string,
  answer: 'accept' | 'reject',
): Promise<void> {
  await apiFetch(`/api/join-requests/${encodeURIComponent(joinRequestId)}/${answer}`, {
    method: 'POST',
  });
}

export interface SentRequest {
  id: string;
  status: IncomingRequest['status'];
  createdAt: string;
  expiresAt: string;
  requester: RequesterCharacter;
  listing: {
    id: string;
    bracket: string;
    spec: string;
    status: string;
    character: { name: string; realm: string };
  };
}

/** The requests the caller sent, in the order the server answers. */
export async function fetchSentRequests(): Promise<SentRequest[]> {
  const response = await apiFetch('/api/join-requests/mine');
  return (await response.json()) as SentRequest[];
}
