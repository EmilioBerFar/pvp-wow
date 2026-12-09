import { useEffect, useState } from 'react';
import { ApiError } from '../api/http';
import { fetchSentRequests, type SentRequest } from './api';

export default function SentRequests() {
  const [requests, setRequests] = useState<SentRequest[] | null>(null);
  const [anonymous, setAnonymous] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchSentRequests()
      .then(setRequests)
      .catch((e: unknown) => {
        if (e instanceof ApiError && e.status === 401) setAnonymous(true);
        else setError((e as Error).message);
      });
  }, []);

  if (anonymous) return null;

  return (
    <section>
      <h2>My sent requests</h2>
      {requests?.length === 0 && <p>No requests sent.</p>}
      <ul>
        {requests?.map((r) => (
          <li key={r.id}>
            {r.requester.name}-{r.requester.realm} → {r.listing.character.name}-
            {r.listing.character.realm} · {r.listing.bracket} · {r.listing.spec} — {r.status}
          </li>
        ))}
      </ul>
      {error && <p role="alert">{error}</p>}
    </section>
  );
}
