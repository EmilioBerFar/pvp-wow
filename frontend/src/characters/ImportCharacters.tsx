import { useState } from 'react';
import { classKey } from './classKey';
import {
  fetchImportable,
  importCharacters,
  type ImportableCharacter,
  type ImportReport,
} from './api';

const REGIONS = ['EU', 'US', 'KR', 'TW'];

export default function ImportCharacters({ onImported }: { onImported: () => void }) {
  const [region, setRegion] = useState('EU');
  const [candidates, setCandidates] = useState<ImportableCharacter[] | null>(null);
  const [chosen, setChosen] = useState<Set<number>>(new Set());
  const [report, setReport] = useState<ImportReport | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function find() {
    setBusy(true);
    setError(null);
    setReport(null);
    try {
      setCandidates(await fetchImportable(region));
      setChosen(new Set());
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function runImport() {
    setBusy(true);
    setError(null);
    try {
      setReport(await importCharacters(region, [...chosen]));
      setCandidates(null);
      onImported();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  function toggle(id: number) {
    setChosen((current) => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  return (
    <div>
      <label>
        Import region
        <select value={region} onChange={(e) => setRegion(e.target.value)}>
          {REGIONS.map((r) => (
            <option key={r}>{r}</option>
          ))}
        </select>
      </label>
      <button type="button" disabled={busy} onClick={() => void find()}>
        Find my Battle.net characters
      </button>
      {candidates?.length === 0 && <p>No characters found in this region.</p>}
      {candidates && candidates.length > 0 && (
        <>
          <ul className="cards">
            {candidates.map((c) => (
              <li key={c.blizzardId} data-class={classKey(c.className)}>
                <label>
                  <input
                    type="checkbox"
                    checked={chosen.has(c.blizzardId)}
                    onChange={() => toggle(c.blizzardId)}
                  />
                  <span>
                    <strong>
                      {c.name}-{c.realmSlug}
                    </strong>
                    <small>
                      {c.className} · level {c.level}
                    </small>
                  </span>
                </label>
              </li>
            ))}
          </ul>
          <button
            type="button"
            disabled={busy || chosen.size === 0}
            onClick={() => void runImport()}
          >
            Import selected
          </button>
        </>
      )}
      {report && (
        <p>
          Imported {report.imported}, refreshed {report.refreshed}, skipped {report.skipped},
          rejected {report.rejected}.
        </p>
      )}
      {error && <p role="alert">{error}</p>}
    </div>
  );
}
