import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/http';
import { fetchMyCharacters, type MyCharacter } from '../characters/api';
import { requestToJoin } from './api';

type State =
  | { kind: 'idle' }
  | { kind: 'loading' }
  | { kind: 'anonymous' }
  | { kind: 'choosing'; characters: MyCharacter[] }
  | { kind: 'sending'; characters: MyCharacter[] }
  | { kind: 'sent' };

export default function RequestToJoin({ listingId }: { listingId: string }) {
  const [state, setState] = useState<State>({ kind: 'idle' });
  const [characterId, setCharacterId] = useState('');
  const [error, setError] = useState<string | null>(null);

  async function open() {
    setError(null);
    setState({ kind: 'loading' });
    try {
      const characters = await fetchMyCharacters();
      setCharacterId(characters[0]?.id ?? '');
      setState({ kind: 'choosing', characters });
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) {
        setState({ kind: 'anonymous' });
      } else {
        setError((e as Error).message);
        setState({ kind: 'idle' });
      }
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (state.kind !== 'choosing') return;
    const { characters } = state;
    setError(null);
    setState({ kind: 'sending', characters });
    try {
      await requestToJoin(listingId, characterId);
      setState({ kind: 'sent' });
    } catch (e) {
      setError((e as Error).message);
      setState({ kind: 'choosing', characters });
    }
  }

  return (
    <div>
      {state.kind === 'idle' && (
        <button type="button" onClick={() => void open()}>
          Request to join
        </button>
      )}
      {state.kind === 'loading' && <p>Loading…</p>}
      {state.kind === 'anonymous' && (
        <a href="/oauth2/authorization/battle-net">Log in with Battle.net</a>
      )}
      {(state.kind === 'choosing' || state.kind === 'sending') &&
        (state.characters.length === 0 ? (
          <p>No characters yet.</p>
        ) : (
          <form onSubmit={(e) => void submit(e)}>
            <select
              aria-label="Join with"
              value={characterId}
              onChange={(e) => setCharacterId(e.target.value)}
            >
              {state.characters.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}-{c.realm}
                </option>
              ))}
            </select>
            <button type="submit" disabled={state.kind === 'sending'}>
              Send request
            </button>
          </form>
        ))}
      {state.kind === 'sent' && <p role="status">Request sent.</p>}
      {error && <p role="alert">{error}</p>}
    </div>
  );
}
