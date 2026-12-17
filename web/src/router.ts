import { useSyncExternalStore } from "react";

// Rutas con hash (#/...) para que funcionen bajo /yontv/ sin reglas extra en nginx.
export type Tab = "home" | "movies" | "series" | "live" | "search" | "settings";

export type Route =
  | { name: "tab"; tab: Tab }
  | { name: "title"; id: string }
  | { name: "play"; id: string; episodeId?: string };

const TABS: Tab[] = ["home", "movies", "series", "live", "search", "settings"];

function parse(hash: string): Route {
  const [, first = "", second, third] = hash.replace(/^#/, "").split("/").map(decodeURIComponent);
  if (first === "title" && second) return { name: "title", id: second };
  if (first === "play" && second) return { name: "play", id: second, episodeId: third };
  return { name: "tab", tab: (TABS as string[]).includes(first) ? (first as Tab) : "home" };
}

export function href(route: Route): string {
  switch (route.name) {
    case "tab":
      return route.tab === "home" ? "#/" : `#/${route.tab}`;
    case "title":
      return `#/title/${encodeURIComponent(route.id)}`;
    case "play":
      return `#/play/${encodeURIComponent(route.id)}${route.episodeId ? `/${encodeURIComponent(route.episodeId)}` : ""}`;
  }
}

export function navigate(route: Route, replace = false) {
  const target = href(route);
  if (replace) history.replaceState(null, "", target);
  else history.pushState(null, "", target);
  window.dispatchEvent(new HashChangeEvent("hashchange"));
}

export function goBack() {
  if (history.length > 1) history.back();
  else navigate({ name: "tab", tab: "home" }, true);
}

export function useRoute(): Route {
  const hash = useSyncExternalStore(
    (l) => {
      window.addEventListener("hashchange", l);
      return () => window.removeEventListener("hashchange", l);
    },
    () => location.hash,
  );
  return parse(hash);
}
