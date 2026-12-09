import { useEffect, useRef, useState } from 'react';
import RequestToJoin from '../joinRequests/RequestToJoin';
import { fetchBoard, type BoardQuery } from './api';
import type { BoardItem } from './types';

const REGIONS = ['EU', 'US', 'KR', 'TW', 'CN'];
const BRACKETS = ['2v2', '3v3'];
const WOW_CLASSES = [
  'DEATH_KNIGHT',
  'DEMON_HUNTER',
  'DRUID',
  'EVOKER',
  'HUNTER',
  'MAGE',
  'MONK',
  'PALADIN',
  'PRIEST',
  'ROGUE',
  'SHAMAN',
  'WARLOCK',
  'WARRIOR',
];

export default function BoardView() {
  const [region, setRegion] = useState('EU');
  const [bracket, setBracket] = useState('2v2');
  const [wowClass, setWowClass] = useState('');
  const [minRating, setMinRating] = useState('');
  const [minItemLevel, setMinItemLevel] = useState('');
  const [items, setItems] = useState<BoardItem[]>([]);
  // The cursor travels with the query that produced it: filters edited but
  // not yet searched must not reach the next page.
  const [next, setNext] = useState<{ query: BoardQuery; cursor: string } | null>(
    null,
  );
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  // Every search invalidates the pages still in flight: a load more (or an
  // older search) answered after newer intent must be discarded, never mixed
  // into the current page.
  const generation = useRef(0);

  const query: BoardQuery = {
    region,
    bracket,
    wowClass: wowClass || undefined,
    minRating: minRating === '' ? undefined : Number(minRating),
    minItemLevel: minItemLevel === '' ? undefined : Number(minItemLevel),
  };

  async function search() {
    const gen = ++generation.current;
    setLoading(true);
    setError(null);
    try {
      const page = await fetchBoard(query);
      if (gen !== generation.current) return;
      setItems(page.items);
      setNext(page.nextCursor ? { query, cursor: page.nextCursor } : null);
    } catch (failure) {
      if (gen !== generation.current) return;
      setError((failure as Error).message);
    } finally {
      if (gen === generation.current) setLoading(false);
    }
  }

  async function loadMore() {
    if (!next) return;
    const gen = generation.current;
    setLoading(true);
    setError(null);
    try {
      const page = await fetchBoard(next.query, next.cursor);
      if (gen !== generation.current) return;
      setItems((current) => [...current, ...page.items]);
      setNext(
        page.nextCursor ? { query: next.query, cursor: page.nextCursor } : null,
      );
    } catch (failure) {
      if (gen !== generation.current) return;
      setError((failure as Error).message);
    } finally {
      if (gen === generation.current) setLoading(false);
    }
  }

  useEffect(() => {
    void search();
    // The initial page is the defaults; every later page goes through the
    // form or load more, so this effect runs exactly once.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <section>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          void search();
        }}
      >
        <label>
          Region
          <select value={region} onChange={(e) => setRegion(e.target.value)}>
            {REGIONS.map((value) => (
              <option key={value}>{value}</option>
            ))}
          </select>
        </label>
        <label>
          Bracket
          <select value={bracket} onChange={(e) => setBracket(e.target.value)}>
            {BRACKETS.map((value) => (
              <option key={value}>{value}</option>
            ))}
          </select>
        </label>
        <label>
          Class
          <select
            value={wowClass}
            onChange={(e) => setWowClass(e.target.value)}
          >
            <option value="">Any</option>
            {WOW_CLASSES.map((value) => (
              <option key={value}>{value}</option>
            ))}
          </select>
        </label>
        <label>
          Min rating
          <input
            type="number"
            value={minRating}
            onChange={(e) => setMinRating(e.target.value)}
          />
        </label>
        <label>
          Min item level
          <input
            type="number"
            value={minItemLevel}
            onChange={(e) => setMinItemLevel(e.target.value)}
          />
        </label>
        <button type="submit">Search</button>
      </form>

      {error && <p role="alert">{error}</p>}

      <ul>
        {items.map((listing) => (
          <li key={listing.listingId}>
            <strong>{listing.character.name}</strong>-
            <span>{listing.character.realm}</span> — {listing.character.wowClass}{' '}
            {listing.spec}
            <div>
              item level {listing.character.itemLevel}
              {listing.character.gearStale && <span> gear stale</span>}
            </div>
            <div>
              {listing.character.rating === null
                ? 'unranked'
                : listing.character.rating}
              {listing.character.ratingStale && <span> rating stale</span>}
            </div>
            <div>{listing.languages.join(', ')}</div>
            <div>
              {listing.schedule.zone}:{' '}
              {listing.schedule.windows
                .map((w) => `${w.day} ${w.start}-${w.end}`)
                .join(', ')}
            </div>
            <RequestToJoin listingId={listing.listingId} />
          </li>
        ))}
      </ul>

      {next && (
        <button
          type="button"
          disabled={loading}
          onClick={() => void loadMore()}
        >
          Load more
        </button>
      )}
    </section>
  );
}
