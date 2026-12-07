import { useRef, useState, type FormEvent } from 'react';
import type { TimeWindow } from '../board/types';
import type { MyCharacter } from '../characters/api';
import { publishListing } from './api';

const BRACKETS = ['2v2', '3v3'];
const LANGUAGES = ['ES', 'EN', 'PT', 'FR', 'DE', 'IT'];
const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

type Row = TimeWindow & { key: number };

/** Sends what the player declares; every rule is the server's to judge. */
export default function PublishForm({ characters }: { characters: MyCharacter[] }) {
  const [characterId, setCharacterId] = useState(characters[0].id);
  const [bracket, setBracket] = useState(BRACKETS[0]);
  const [chosenSpec, setSpec] = useState('');
  const [languages, setLanguages] = useState<string[]>([]);
  const [zone, setZone] = useState(() => Intl.DateTimeFormat().resolvedOptions().timeZone);
  const [rows, setRows] = useState<Row[]>([{ key: 0, day: DAYS[0], start: '', end: '' }]);
  const nextKey = useRef(1);
  const [sending, setSending] = useState(false);
  const [outcome, setOutcome] = useState<{ failed: boolean; message: string }>();

  const character = characters.find((candidate) => candidate.id === characterId)!;
  // A spec left over from another character is not a choice for this one.
  const spec = character.specs.includes(chosenSpec) ? chosenSpec : (character.specs[0] ?? '');

  function addRow() {
    const key = nextKey.current++;
    setRows([...rows, { key, day: DAYS[0], start: '', end: '' }]);
  }

  function changeRow(key: number, change: Partial<TimeWindow>) {
    setRows(rows.map((row) => (row.key === key ? { ...row, ...change } : row)));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setSending(true);
    setOutcome(undefined);
    try {
      await publishListing({
        characterId,
        bracket,
        spec,
        languages,
        schedule: { zone, windows: rows.map(({ day, start, end }) => ({ day, start, end })) },
      });
      setOutcome({ failed: false, message: 'Listing published.' });
    } catch (error) {
      setOutcome({ failed: true, message: (error as Error).message });
    } finally {
      setSending(false);
    }
  }

  return (
    <form onSubmit={submit} aria-label="Publish a listing">
      <h3>Publish a listing</h3>
      <label>
        Character
        <select value={characterId} onChange={(e) => setCharacterId(e.target.value)}>
          {characters.map((candidate) => (
            <option key={candidate.id} value={candidate.id}>
              {candidate.name} ({candidate.realm})
            </option>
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
        Spec
        <select value={spec} onChange={(e) => setSpec(e.target.value)}>
          {character.specs.map((value) => (
            <option key={value}>{value}</option>
          ))}
        </select>
      </label>
      <fieldset>
        <legend>Languages</legend>
        {LANGUAGES.map((value) => (
          <label key={value}>
            <input
              type="checkbox"
              checked={languages.includes(value)}
              onChange={(e) =>
                setLanguages(
                  e.target.checked
                    ? [...languages, value]
                    : languages.filter((language) => language !== value),
                )
              }
            />
            {value}
          </label>
        ))}
      </fieldset>
      <label>
        Time zone
        <input value={zone} onChange={(e) => setZone(e.target.value)} />
      </label>
      {rows.map((row, index) => (
        <fieldset key={row.key}>
          <legend>Window {index + 1}</legend>
          <label>
            Day
            <select value={row.day} onChange={(e) => changeRow(row.key, { day: e.target.value })}>
              {DAYS.map((value) => (
                <option key={value}>{value}</option>
              ))}
            </select>
          </label>
          <label>
            Start
            <input
              type="time"
              value={row.start}
              onChange={(e) => changeRow(row.key, { start: e.target.value })}
            />
          </label>
          <label>
            End
            <input
              type="time"
              value={row.end}
              onChange={(e) => changeRow(row.key, { end: e.target.value })}
            />
          </label>
          {rows.length > 1 && (
            <button type="button" onClick={() => setRows(rows.filter((r) => r.key !== row.key))}>
              Remove window {index + 1}
            </button>
          )}
        </fieldset>
      ))}
      <button type="button" onClick={addRow}>
        Add window
      </button>
      <button type="submit" disabled={sending}>
        Publish
      </button>
      {outcome && <p role={outcome.failed ? 'alert' : 'status'}>{outcome.message}</p>}
    </form>
  );
}
