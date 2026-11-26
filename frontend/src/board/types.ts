export interface TimeWindow {
  day: string;
  start: string;
  end: string;
}

export interface Schedule {
  zone: string;
  windows: TimeWindow[];
}

export interface CharacterSummary {
  id: string;
  name: string;
  realm: string;
  region: string;
  wowClass: string;
  specs: string[];
  itemLevel: number;
  gearObservedAt: string;
  gearStale: boolean;
  rating: number | null;
  ratingObservedAt: string | null;
  ratingStale: boolean;
}

export interface BoardItem {
  listingId: string;
  bracket: string;
  spec: string;
  languages: string[];
  schedule: Schedule;
  createdAt: string;
  expiresAt: string;
  character: CharacterSummary;
}

export interface BoardPage {
  items: BoardItem[];
  nextCursor: string | null;
}
