import { apiFetch } from '../api/http';

export interface Standing {
  rating: number;
  season: number;
  observedAt: string;
}

export interface MyCharacter {
  id: string;
  name: string;
  realm: string;
  region: string;
  wowClass: string;
  specs: string[];
  itemLevel: number;
  gearObservedAt: string;
  gearStale: boolean;
  /** Keyed by bracket; a bracket without a standing is absent. */
  standings: Record<string, Standing>;
}

/** The session's own characters, in the server's order. */
export async function fetchMyCharacters(): Promise<MyCharacter[]> {
  const response = await apiFetch('/api/characters');
  return (await response.json()) as MyCharacter[];
}
