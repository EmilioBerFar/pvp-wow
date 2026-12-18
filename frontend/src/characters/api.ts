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

export interface ImportableCharacter {
  blizzardId: number;
  name: string;
  realmSlug: string;
  className: string;
  level: number;
}

export interface ImportReport {
  imported: number;
  refreshed: number;
  skipped: number;
  rejected: number;
}

/** The characters of the signed-in player's Battle.net account in one region. */
export async function fetchImportable(region: string): Promise<ImportableCharacter[]> {
  const response = await apiFetch(`/api/characters/importable?region=${encodeURIComponent(region)}`);
  return (await response.json()) as ImportableCharacter[];
}

/** Only ids travel: the server resolves name and realm from the account. */
export async function importCharacters(
  region: string,
  blizzardIds: number[],
): Promise<ImportReport> {
  const response = await apiFetch(`/api/characters/import?region=${encodeURIComponent(region)}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ characters: blizzardIds.map((blizzardId) => ({ blizzardId })) }),
  });
  return (await response.json()) as ImportReport;
}
