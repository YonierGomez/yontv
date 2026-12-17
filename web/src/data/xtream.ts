import { playlistId, type Content, type Episode, type Playlist } from "./types";

// Cliente de la API "Xtream Codes" (player_api.php). El navegador se conecta directo al proveedor:
// las credenciales nunca pasan por el servidor de YonTV.

const PALETTE = ["#0A84FF", "#30D158", "#FF9F0A", "#FF453A", "#BF5AF2", "#64D2FF", "#5E5CE6", "#FF375F"];

type Json = Record<string, unknown>;

function hash(s: string): number {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (Math.imul(31, h) + s.charCodeAt(i)) | 0;
  return h >>> 0;
}

const str = (v: unknown) => (v === null || v === undefined ? "" : String(v));
const http = (v: unknown) => (str(v).startsWith("http") ? str(v) : undefined);
const yearFrom = (d: unknown) => {
  const y = parseInt(str(d).slice(0, 4), 10);
  return y >= 1900 && y <= 2100 ? y : undefined;
};
const ratingFrom = (r: unknown) => (str(r) && str(r) !== "0" ? `★ ${str(r)}` : undefined);

/** Acepta "servidor:8080", "http://servidor:8080/" o la URL completa de player_api.php. */
export function serverBase(input: string): string {
  let s = input.trim().split("/player_api.php")[0].split("/get.php")[0].replace(/\/+$/, "");
  if (!/^https?:\/\//.test(s)) s = `http://${s}`;
  return s;
}

/** Comprueba antes de conectar si el navegador va a poder hablar con ese servidor. */
export function browserBlockReason(server: string): string | null {
  if (location.protocol === "https:" && server.startsWith("http://")) {
    return "Este proveedor usa http:// y el navegador no permite conectarse a él desde YonTV web (https). Usa la app de Android, que sí es compatible.";
  }
  return null;
}

async function getJson(url: string): Promise<unknown> {
  let res: Response;
  try {
    res = await fetch(url, { credentials: "omit", referrerPolicy: "no-referrer" });
  } catch {
    throw new Error("El proveedor no permite conexiones desde navegadores. Usa la app de Android, que sí es compatible.");
  }
  if (res.status === 401 || res.status === 403) throw new Error("Usuario o contraseña incorrectos");
  if (!res.ok) throw new Error(`El servidor respondió ${res.status}`);
  try {
    return await res.json();
  } catch {
    throw new Error("El servidor no respondió como un servidor Xtream");
  }
}

function apiUrl(server: string, p: Playlist, action?: string, extra: Record<string, string> = {}): string {
  const q = new URLSearchParams({ username: p.username ?? "", password: p.password ?? "", ...(action ? { action } : {}), ...extra });
  return `${server}/player_api.php?${q}`;
}

async function categories(server: string, p: Playlist, action: string): Promise<Map<string, string>> {
  const map = new Map<string, string>();
  try {
    const list = await getJson(apiUrl(server, p, action));
    if (Array.isArray(list)) for (const c of list as Json[]) map.set(str(c.category_id), str(c.category_name).trim());
  } catch {
    /* sin categorías */
  }
  return map;
}

async function list(server: string, p: Playlist, action: string): Promise<Json[]> {
  try {
    const data = await getJson(apiUrl(server, p, action));
    return Array.isArray(data) ? (data as Json[]) : [];
  } catch {
    return [];
  }
}

export async function loadXtream(p: Playlist): Promise<{ items: Content[]; info: string }> {
  const server = serverBase(p.url);
  const blocked = browserBlockReason(server);
  if (blocked) throw new Error(blocked);

  const account = (await getJson(apiUrl(server, p))) as Json;
  const user = account?.user_info as Json | undefined;
  if (!user) throw new Error("El servidor no respondió como un servidor Xtream");
  if (Number(user.auth) !== 1) throw new Error("Usuario o contraseña incorrectos");
  const status = str(user.status) || "Active";
  if (status.toLowerCase() !== "active") throw new Error(`La cuenta está «${status}»`);

  const formats = Array.isArray(user.allowed_output_formats) ? (user.allowed_output_formats as string[]) : [];
  const liveExt = formats.length === 0 || formats.includes("m3u8") ? "m3u8" : "ts";
  const creds = `${encodeURIComponent(p.username ?? "")}/${encodeURIComponent(p.password ?? "")}`;
  const pid = playlistId(p);
  const prefix = `xt:${hash(pid).toString(16)}`;
  const accent = (name: string) => PALETTE[hash(name) % PALETTE.length];
  const base = { episodes: [] as Episode[], source: p.name, playlistId: pid };

  const [liveCats, live, vodCats, vod, seriesCats, series] = await Promise.all([
    categories(server, p, "get_live_categories"),
    list(server, p, "get_live_streams"),
    categories(server, p, "get_vod_categories"),
    list(server, p, "get_vod_streams"),
    categories(server, p, "get_series_categories"),
    list(server, p, "get_series"),
  ]);

  const items: Content[] = [];
  for (const o of live) {
    const id = str(o.stream_id);
    if (!id) continue;
    const name = str(o.name).trim() || `Canal ${id}`;
    const category = liveCats.get(str(o.category_id)) || p.name;
    items.push({
      ...base, id: `${prefix}:live:${id}`, title: name, kind: "LIVE", description: `Canal de «${p.name}».`,
      genres: [category], category, logoUrl: http(o.stream_icon), streamUrl: `${server}/live/${creds}/${id}.${liveExt}`,
      accent: accent(name),
    });
  }
  for (const o of vod) {
    const id = str(o.stream_id);
    if (!id) continue;
    const name = str(o.name).trim() || `Película ${id}`;
    const category = vodCats.get(str(o.category_id)) || "Películas";
    items.push({
      ...base, id: `${prefix}:vod:${id}`, title: name, kind: "MOVIE", description: str(o.plot) || `Película de «${p.name}».`,
      year: yearFrom(o.year) ?? yearFrom(o.releaseDate), genres: [category], category, rating: ratingFrom(o.rating),
      posterUrl: http(o.stream_icon), streamUrl: `${server}/movie/${creds}/${id}.${str(o.container_extension) || "mp4"}`,
      accent: accent(name),
    });
  }
  for (const o of series) {
    const id = str(o.series_id);
    if (!id) continue;
    const name = str(o.name).trim() || `Serie ${id}`;
    const category = seriesCats.get(str(o.category_id)) || "Series";
    const backdrop = Array.isArray(o.backdrop_path) ? http(o.backdrop_path[0]) : undefined;
    items.push({
      ...base, id: `${prefix}:series:${id}`, title: name, kind: "SERIES", description: str(o.plot) || `Serie de «${p.name}».`,
      year: yearFrom(o.releaseDate), genres: [category, ...(str(o.genre) ? [str(o.genre)] : [])], category,
      rating: ratingFrom(o.rating), posterUrl: http(o.cover), backdropUrl: backdrop, accent: accent(name), seriesRef: id,
    });
  }
  if (items.length === 0) throw new Error("La cuenta es válida pero no tiene contenido disponible");

  const parts = ["Cuenta activa"];
  const exp = Number(user.exp_date);
  if (exp > 0) parts.push(`vence ${new Date(exp * 1000).toLocaleDateString("es", { day: "numeric", month: "short", year: "numeric" })}`);
  if (str(user.max_connections) && str(user.max_connections) !== "null") parts.push(`${str(user.max_connections)} conexiones`);
  return { items, info: parts.join(" · ") };
}

export async function loadXtreamEpisodes(p: Playlist, seriesId: string): Promise<Episode[]> {
  const server = serverBase(p.url);
  const root = (await getJson(apiUrl(server, p, "get_series_info", { series_id: seriesId }))) as Json;
  const creds = `${encodeURIComponent(p.username ?? "")}/${encodeURIComponent(p.password ?? "")}`;
  const out: Episode[] = [];
  const add = (arr: unknown, season: number) => {
    if (!Array.isArray(arr)) return;
    arr.forEach((e: Json, i) => {
      const id = str(e.id);
      if (!id) return;
      const info = (e.info ?? {}) as Json;
      const number = parseInt(str(e.episode_num), 10) || i + 1;
      const secs = Number(info.duration_secs) || 0;
      out.push({
        id: `xtep:${id}`,
        number,
        title: str(e.title) || `Episodio ${number}`,
        description: str(info.plot),
        durationMin: secs > 0 ? Math.ceil(secs / 60) : undefined,
        streamUrl: `${server}/series/${creds}/${id}.${str(e.container_extension) || "mp4"}`,
        thumbUrl: http(info.movie_image),
        season: Number(e.season) || season,
      });
    });
  };
  const eps = root?.episodes;
  if (Array.isArray(eps)) eps.forEach((arr, i) => add(arr, i + 1));
  else if (eps && typeof eps === "object") for (const [k, arr] of Object.entries(eps)) add(arr, parseInt(k, 10) || 1);
  return out.sort((a, b) => (a.season ?? 1) - (b.season ?? 1) || a.number - b.number);
}
