import type { Content, Playlist } from "./types";

const ATTR = /([\w-]+)="([^"]*)"/g;
const VOD_EXT = [".mp4", ".mkv", ".avi", ".mov", ".m4v", ".webm"];
const VOD_GROUP_HINTS = ["movie", "pelicul", "película", "vod", "cine", "film"];
const PALETTE = ["#0A84FF", "#30D158", "#FF9F0A", "#FF453A", "#BF5AF2", "#64D2FF", "#5E5CE6", "#FF375F"];

function hash(s: string): number {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (Math.imul(31, h) + s.charCodeAt(i)) | 0;
  return h >>> 0;
}

export function parseM3u(text: string, playlist: Playlist): Content[] {
  const items: Content[] = [];
  let attrs: Record<string, string> = {};
  let name: string | undefined;
  let group: string | undefined;

  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith("#EXTM3U")) continue;
    if (/^#EXTINF/i.test(line)) {
      const comma = line.indexOf(",");
      const header = comma >= 0 ? line.slice(0, comma) : line;
      attrs = {};
      for (const m of header.matchAll(ATTR)) attrs[m[1].toLowerCase()] = m[2];
      name = (comma >= 0 ? line.slice(comma + 1).trim() : "") || attrs["tvg-name"];
      group = attrs["group-title"];
    } else if (/^#EXTGRP:/i.test(line)) {
      group = line.slice(line.indexOf(":") + 1).trim();
    } else if (!line.startsWith("#")) {
      const url = line.split("|")[0];
      const title = name?.trim() || `Canal ${items.length + 1}`;
      const category = group?.trim() || playlist.name;
      const path = url.split("?")[0].toLowerCase();
      const isVod = VOD_EXT.some((e) => path.endsWith(e)) || VOD_GROUP_HINTS.some((h) => category.toLowerCase().includes(h));
      const logo = attrs["tvg-logo"]?.startsWith("http") ? attrs["tvg-logo"] : undefined;
      items.push({
        id: `m3u:${hash(url).toString(16)}:${hash(title).toString(16)}`,
        title,
        kind: isVod ? "MOVIE" : "LIVE",
        description: isVod ? `De la lista «${playlist.name}».` : `Canal de la lista «${playlist.name}».`,
        genres: [category],
        category,
        posterUrl: isVod ? logo : undefined,
        logoUrl: logo,
        streamUrl: url,
        episodes: [],
        accent: PALETTE[hash(title) % PALETTE.length],
        source: playlist.name,
      });
      attrs = {};
      name = undefined;
      group = undefined;
    }
  }
  return items;
}

export async function fetchPlaylist(playlist: Playlist): Promise<Content[]> {
  if (location.protocol === "https:" && playlist.url.startsWith("http://")) {
    throw new Error("Esta lista usa http:// y el navegador no permite abrirla desde YonTV web (https). Usa la app de Android, que sí es compatible.");
  }
  const headers: HeadersInit = playlist.username
    ? { Authorization: `Basic ${btoa(unescape(encodeURIComponent(`${playlist.username}:${playlist.password ?? ""}`)))}` }
    : {};
  let res: Response;
  try {
    res = await fetch(playlist.url, { headers, credentials: "omit", referrerPolicy: "no-referrer" });
  } catch {
    throw new Error("El servidor de la lista no permite conexiones desde navegadores. Usa la app de Android, que sí es compatible.");
  }
  if (res.status === 401 || res.status === 403) throw new Error("Usuario o contraseña incorrectos");
  if (!res.ok) throw new Error(`El servidor respondió ${res.status}`);
  const text = await res.text();
  if (!/#EXTINF/i.test(text)) throw new Error("No parece una lista M3U válida");
  return parseM3u(text, playlist);
}
