import { apiFetch } from '../api/http';

export interface CurrentPlayer {
  readonly id: string;
  readonly battleTag: string;
}

export async function fetchCurrentPlayer(): Promise<CurrentPlayer> {
  const response = await apiFetch('/api/players/me');
  return (await response.json()) as CurrentPlayer;
}

export async function logout(): Promise<void> {
  await apiFetch('/api/auth/logout', { method: 'POST' });
}
