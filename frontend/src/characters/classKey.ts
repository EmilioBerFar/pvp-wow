/** "Death Knight" and "DEATH_KNIGHT" both become "death-knight", for styling. */
export function classKey(name: string): string {
  return name.toLowerCase().replace(/[\s_]+/g, '-');
}
