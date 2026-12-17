export type ContentKind = "MOVIE" | "SERIES" | "LIVE";

export const kindLabel: Record<ContentKind, string> = {
  MOVIE: "Película",
  SERIES: "Serie",
  LIVE: "En vivo",
};

export interface Episode {
  id: string;
  number: number;
  title: string;
  description: string;
  durationMin?: number;
  streamUrl: string;
  thumbUrl?: string;
  season?: number;
}

export interface Content {
  id: string;
  title: string;
  kind: ContentKind;
  description: string;
  year?: number;
  genres: string[];
  durationMin?: number;
  rating?: string;
  posterUrl?: string;
  backdropUrl?: string;
  logoUrl?: string;
  streamUrl?: string;
  episodes: Episode[];
  category: string;
  accent: string;
  source: string;
  featured?: boolean;
  /** Series de un servidor Xtream: los episodios se piden al abrir la ficha. */
  seriesRef?: string;
  playlistId?: string;
}

export type PlaylistType = "M3U" | "XTREAM";

/** Se guarda solo en el navegador del dispositivo (localStorage). */
export interface Playlist {
  name: string;
  url: string;
  type?: PlaylistType;
  username?: string;
  password?: string;
}

export const playlistId = (p: Playlist) => (p.type === "XTREAM" ? `${p.url}|${p.username ?? ""}` : p.url);

export const playlistDisplayUrl = (p: Playlist) =>
  p.username ? `${p.username} @ ${p.url.replace(/^https?:\/\//, "")}` : p.url;

export interface Progress {
  key: string;
  contentId: string;
  episodeId?: string;
  positionSec: number;
  durationSec: number;
  updatedAt: number;
}

export function formatDuration(minutes: number): string {
  if (minutes < 60) return `${minutes} min`;
  if (minutes % 60 === 0) return `${minutes / 60} h`;
  return `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
}

export function formatRemaining(p: Progress): string {
  const min = Math.max(1, Math.round((p.durationSec - p.positionSec) / 60));
  return `Quedan ${formatDuration(min)}`;
}

export function metaLine(c: Content): string {
  const parts: string[] = [kindLabel[c.kind]];
  if (c.year) parts.push(String(c.year));
  if (c.genres[0]) parts.push(c.genres[0]);
  if (c.kind === "SERIES" && c.episodes.length) parts.push(`${c.episodes.length} episodios`);
  else if (c.durationMin) parts.push(formatDuration(c.durationMin));
  return parts.join("  ·  ");
}
