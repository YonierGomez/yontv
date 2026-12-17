import { useSyncExternalStore } from "react";
import { demoCatalog } from "./catalog";
import { fetchPlaylist } from "./m3u";
import { playlistId, type Content, type Episode, type Playlist, type PlaylistType, type Progress } from "./types";
import { loadXtream, loadXtreamEpisodes, serverBase } from "./xtream";

export interface PlaylistStatus {
  loading: boolean;
  count: number;
  error?: string;
  info?: string;
}

export interface State {
  playlists: Playlist[];
  playlistContent: Record<string, Content[]>;
  playlistStatus: Record<string, PlaylistStatus>;
  favorites: string[];
  progress: Record<string, Progress>;
  seriesEpisodes: Record<string, Episode[]>;
  episodesLoading: Record<string, boolean>;
  episodesError: Record<string, string>;
}

// Todo se guarda en el navegador de este dispositivo; nada se envía al servidor de YonTV.
const KEY = "yontv:v1";

function load(): State {
  const empty: State = {
    playlists: [], playlistContent: {}, playlistStatus: {}, favorites: [], progress: {},
    seriesEpisodes: {}, episodesLoading: {}, episodesError: {},
  };
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) ?? "{}");
    return { ...empty, playlists: saved.playlists ?? [], favorites: saved.favorites ?? [], progress: saved.progress ?? {} };
  } catch {
    return empty;
  }
}

let state = load();
const listeners = new Set<() => void>();

function set(patch: Partial<State>) {
  state = { ...state, ...patch };
  const { playlists, favorites, progress } = state;
  localStorage.setItem(KEY, JSON.stringify({ playlists, favorites, progress }));
  listeners.forEach((l) => l());
}

export function useAppState(): State {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    () => state,
  );
}

// ---------- Consultas ----------

let cache: { content: State["playlistContent"] | null; episodes: State["seriesEpisodes"] | null; all: Content[]; byId: Map<string, Content> } = {
  content: null,
  episodes: null,
  all: [],
  byId: new Map(),
};

export function allContent(s: State = state): Content[] {
  if (cache.content !== s.playlistContent || cache.episodes !== s.seriesEpisodes) {
    const all = [
      ...demoCatalog,
      ...s.playlists.flatMap((p) =>
        (s.playlistContent[playlistId(p)] ?? []).map((c) => (s.seriesEpisodes[c.id] ? { ...c, episodes: s.seriesEpisodes[c.id] } : c)),
      ),
    ];
    cache = { content: s.playlistContent, episodes: s.seriesEpisodes, all, byId: new Map(all.map((c) => [c.id, c])) };
  }
  return cache.all;
}

export function findContent(id: string, s: State = state): Content | undefined {
  allContent(s);
  return cache.byId.get(id);
}

export function continueWatching(s: State): { content: Content; progress: Progress }[] {
  const seen = new Set<string>();
  return Object.values(s.progress)
    .sort((a, b) => b.updatedAt - a.updatedAt)
    .flatMap((p) => {
      const content = findContent(p.contentId, s);
      if (!content || seen.has(content.id)) return [];
      seen.add(content.id);
      return [{ content, progress: p }];
    });
}

/** Para series devuelve el episodio a reanudar (o el primero). */
export function resumeTarget(c: Content, s: State): { episode?: Episode; progress?: Progress } {
  if (c.kind !== "SERIES") return { progress: s.progress[c.id] };
  const last = Object.values(s.progress)
    .filter((p) => p.contentId === c.id)
    .sort((a, b) => b.updatedAt - a.updatedAt)[0];
  const episode = c.episodes.find((e) => e.id === last?.episodeId) ?? c.episodes[0];
  return { episode, progress: last?.episodeId === episode?.id ? last : undefined };
}

// ---------- Acciones ----------

export function toggleFavorite(id: string) {
  set({ favorites: state.favorites.includes(id) ? state.favorites.filter((f) => f !== id) : [...state.favorites, id] });
}

export function saveProgress(contentId: string, episodeId: string | undefined, positionSec: number, durationSec: number) {
  if (!isFinite(durationSec) || durationSec <= 0) return;
  const key = episodeId ?? contentId;
  const progress = { ...state.progress };
  if (positionSec < 5 || positionSec > durationSec * 0.95) delete progress[key];
  else progress[key] = { key, contentId, episodeId, positionSec, durationSec, updatedAt: Date.now() };
  set({ progress });
}

export async function refreshPlaylist(p: Playlist) {
  const id = playlistId(p);
  set({ playlistStatus: { ...state.playlistStatus, [id]: { loading: true, count: 0 } } });
  try {
    const { items, info } = p.type === "XTREAM" ? await loadXtream(p) : { items: await fetchPlaylist(p), info: undefined };
    set({
      playlistContent: { ...state.playlistContent, [id]: items },
      playlistStatus: { ...state.playlistStatus, [id]: { loading: false, count: items.length, info } },
    });
  } catch (e) {
    set({
      playlistStatus: {
        ...state.playlistStatus,
        [id]: { loading: false, count: 0, error: e instanceof Error ? e.message : "No se pudo cargar la lista" },
      },
    });
  }
}

export function addPlaylist(name: string, url: string, type: PlaylistType = "M3U", username = "", password = ""): string | null {
  const user = username.trim();
  if (type === "XTREAM" && (!url.trim() || !user || !password)) return "Escribe el servidor, el usuario y la contraseña";
  const clean = type === "XTREAM" ? serverBase(url) : url.trim();
  if (!/^https?:\/\//.test(clean)) return "La URL debe empezar por https://";
  const defaultName = type === "XTREAM" ? clean.replace(/^https?:\/\//, "").split(/[:/]/)[0] : `Mi lista ${state.playlists.length + 1}`;
  const playlist: Playlist = { name: name.trim() || defaultName, url: clean, type, ...(user ? { username: user, password } : {}) };
  if (state.playlists.some((p) => playlistId(p) === playlistId(playlist))) return "Esa lista ya está agregada";
  set({ playlists: [...state.playlists, playlist] });
  void refreshPlaylist(playlist);
  return null;
}

export function removePlaylist(p: Playlist) {
  const id = playlistId(p);
  const playlistContent = { ...state.playlistContent };
  const playlistStatus = { ...state.playlistStatus };
  delete playlistContent[id];
  delete playlistStatus[id];
  set({ playlists: state.playlists.filter((x) => playlistId(x) !== id), playlistContent, playlistStatus });
}

/** Pide los episodios de una serie Xtream (solo la primera vez que se abre). */
export async function loadEpisodes(c: Content) {
  if (!c.seriesRef || state.episodesLoading[c.id] || state.seriesEpisodes[c.id]) return;
  const playlist = state.playlists.find((p) => playlistId(p) === c.playlistId);
  if (!playlist) return;
  const errors = { ...state.episodesError };
  delete errors[c.id];
  set({ episodesLoading: { ...state.episodesLoading, [c.id]: true }, episodesError: errors });
  try {
    const eps = await loadXtreamEpisodes(playlist, c.seriesRef);
    if (eps.length === 0) throw new Error("Esta serie no tiene episodios disponibles");
    set({ seriesEpisodes: { ...state.seriesEpisodes, [c.id]: eps } });
  } catch (e) {
    set({ episodesError: { ...state.episodesError, [c.id]: e instanceof Error ? e.message : "No se pudieron cargar los episodios" } });
  } finally {
    set({ episodesLoading: { ...state.episodesLoading, [c.id]: false } });
  }
}

export function loadSavedPlaylists() {
  state.playlists.forEach((p) => void refreshPlaylist(p));
}
