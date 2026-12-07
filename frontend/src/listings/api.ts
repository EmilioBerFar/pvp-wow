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
