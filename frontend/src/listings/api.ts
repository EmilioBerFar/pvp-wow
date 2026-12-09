import { apiFetch } from '../api/http';
import type { Schedule } from '../board/types';

export interface PublishRequest {
  characterId: string;
  bracket: string;
  spec: string;
  languages: string[];
  schedule: Schedule;
}

/** Declared facts only: expiration is server policy. */
export async function publishListing(request: PublishRequest): Promise<void> {
  await apiFetch('/api/listings', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(request),
  });
}

export interface MyListing {
  id: string;
  bracket: string;
  spec: string;
  status: string;
  createdAt: string;
  expiresAt: string;
  character: { name: string; realm: string };
}

/** The session's own listings in every status, newest first. */
export async function fetchMyListings(): Promise<MyListing[]> {
  const response = await apiFetch('/api/listings/mine');
  return (await response.json()) as MyListing[];
}
