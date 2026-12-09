import { useEffect, useState } from 'react';
import { ApiError } from '../api/http';
import { fetchMyListings, type MyListing } from '../listings/api';
import { answerRequest, fetchIncomingRequests, type IncomingRequest } from './api';

export default function AcceptScreen() {
  const [listings, setListings] = useState<MyListing[] | null>(null);
  const [anonymous, setAnonymous] = useState(false);
  const [listingId, setListingId] = useState('');
  const [requests, setRequests] = useState<IncomingRequest[]>([]);
  const [reload, setReload] = useState(0);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchMyListings()
      .then((mine) => {
        setListings(mine);
        setListingId(mine[0]?.id ?? '');
      })
      .catch((e: unknown) => {
        if (e instanceof ApiError && e.status === 401) setAnonymous(true);
        else setError((e as Error).message);
      });
  }, []);

  useEffect(() => {
    if (!listingId) return;
    let stale = false;
    fetchIncomingRequests(listingId)
      .then((incoming) => {
        if (!stale) setRequests(incoming);
      })
      .catch((e: unknown) => {
        if (!stale) setError((e as Error).message);
      });
    return () => {
      stale = true;
    };
  }, [listingId, reload]);

  async function answer(id: string, kind: 'accept' | 'reject') {
    setError(null);
    try {
      await answerRequest(id, kind);
    } catch (e) {
      setError((e as Error).message);
    }
    setReload((n) => n + 1);
  }

  if (anonymous) return null;

  return (
    <section>
      <h2>Requests on my listings</h2>
      {listings?.length === 0 && <p>No listings yet.</p>}
      {listings && listings.length > 0 && (
        <select
          aria-label="My listing"
          value={listingId}
          onChange={(e) => {
            setRequests([]);
            setListingId(e.target.value);
          }}
        >
          {listings.map((l) => (
            <option key={l.id} value={l.id}>
              {l.character.name}-{l.character.realm} · {l.bracket} · {l.status}
            </option>
          ))}
        </select>
      )}
      {listingId && requests.length === 0 && <p>No requests.</p>}
      <ul>
        {requests.map((r) => (
          <li key={r.id}>
            {r.requester.name}-{r.requester.realm} — {r.status}
            {r.status === 'PENDING' && (
              <>
                <button type="button" onClick={() => void answer(r.id, 'accept')}>
                  Accept
                </button>
                <button type="button" onClick={() => void answer(r.id, 'reject')}>
                  Reject
                </button>
              </>
            )}
          </li>
        ))}
      </ul>
      {error && <p role="alert">{error}</p>}
    </section>
  );
}
