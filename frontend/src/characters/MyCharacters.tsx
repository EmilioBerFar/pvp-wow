import { useEffect, useState } from 'react';
import { ApiError } from '../api/http';
import PublishForm from '../listings/PublishForm';
import ImportCharacters from './ImportCharacters';
import { fetchMyCharacters, type MyCharacter } from './api';
import { classKey } from './classKey';

type State =
  | { kind: 'loading' }
  | { kind: 'anonymous' }
  | { kind: 'failed'; message: string }
  | { kind: 'loaded'; characters: MyCharacter[] };

export default function MyCharacters() {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let discarded = false;
    fetchMyCharacters().then(
      (characters) => {
        if (!discarded) setState({ kind: 'loaded', characters });
      },
      (error: Error) => {
        if (discarded) return;
        setState(
          error instanceof ApiError && error.status === 401
            ? { kind: 'anonymous' }
            : { kind: 'failed', message: error.message },
        );
      },
    );
    return () => {
      discarded = true;
    };
  }, [reload]);

  return (
    <section aria-labelledby="my-characters">
      <h2 id="my-characters">My characters</h2>
      {state.kind === 'loading' && <p>Loading…</p>}
      {state.kind === 'anonymous' && (
        <a href="/oauth2/authorization/battle-net">Log in with Battle.net</a>
      )}
      {state.kind === 'failed' && <p role="alert">{state.message}</p>}
      {state.kind === 'loaded' && state.characters.length === 0 && <p>No characters yet.</p>}
      {state.kind === 'loaded' && <ImportCharacters onImported={() => setReload((n) => n + 1)} />}
      {state.kind === 'loaded' && state.characters.length > 0 && (
        <ul className="cards">
          {state.characters.map((character) => (
            <li key={character.id} data-class={classKey(character.wowClass)}>
              <strong>{character.name}</strong> {character.realm} ({character.region}){' '}
              {character.wowClass} · {character.specs.join(', ')} · ilvl {character.itemLevel}
              {character.gearStale && <span> gear stale</span>}
              {' · '}
              {Object.entries(character.standings)
                .map(([bracket, standing]) => `${bracket} ${standing.rating}`)
                .join(', ') || 'unranked'}
            </li>
          ))}
        </ul>
      )}
      {state.kind === 'loaded' && state.characters.length > 0 && (
        <PublishForm characters={state.characters} />
      )}
    </section>
  );
}
