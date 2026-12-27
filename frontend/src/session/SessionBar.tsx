import { useEffect, useState } from 'react';
import { ApiError } from '../api/http';
import { fetchCurrentPlayer, logout, type CurrentPlayer } from './api';

type State =
  | { kind: 'loading' }
  | { kind: 'anonymous' }
  | { kind: 'failed'; message: string }
  | { kind: 'authenticated'; player: CurrentPlayer };

interface SessionBarProps {
  onSignedInChange?: (signedIn: boolean) => void;
}

export default function SessionBar({ onSignedInChange }: SessionBarProps) {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState<string | null>(null);

  useEffect(() => {
    let discarded = false;
    fetchCurrentPlayer().then(
      (player) => {
        if (discarded) return;
        setState({ kind: 'authenticated', player });
        onSignedInChange?.(true);
      },
      (error: Error) => {
        if (discarded) return;
        setState(
          error instanceof ApiError && error.status === 401
            ? { kind: 'anonymous' }
            : { kind: 'failed', message: error.message },
        );
        onSignedInChange?.(false);
      },
    );
    return () => {
      discarded = true;
    };
  }, [onSignedInChange]);

  async function handleLogout() {
    setLoggingOut(true);
    setLogoutError(null);
    try {
      await logout();
      setState({ kind: 'anonymous' });
      onSignedInChange?.(false);
    } catch (error) {
      setLogoutError((error as Error).message);
    } finally {
      setLoggingOut(false);
    }
  }

  return (
    <header className="site-header">
      <h1>pvp-wow — LFG board</h1>
      <div className="session-controls">
        {state.kind === 'loading' && <span>Checking session…</span>}
        {state.kind === 'anonymous' && (
          <a className="action-link" href="/oauth2/authorization/battle-net">
            Log in with Battle.net
          </a>
        )}
        {state.kind === 'authenticated' && (
          <>
            <strong className="battle-tag">{state.player.battleTag}</strong>
            <button type="button" disabled={loggingOut} onClick={() => void handleLogout()}>
              {loggingOut ? 'Logging out…' : 'Log out'}
            </button>
          </>
        )}
        {state.kind === 'failed' && <p role="alert">{state.message}</p>}
        {logoutError && <p role="alert">{logoutError}</p>}
      </div>
    </header>
  );
}
