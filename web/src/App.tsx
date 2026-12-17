import { useEffect, useRef, useState } from "react";
import { href, useRoute, type Tab } from "./router";
import { Icon, type IconName } from "./components/Icons";
import { BrowseScreen, DetailScreen, HomeScreen, LiveScreen, SearchScreen, SettingsScreen } from "./screens/screens";
import { PlayerScreen } from "./screens/Player";

const TABS: { tab: Tab; label: string; icon: IconName }[] = [
  { tab: "home", label: "Inicio", icon: "home" },
  { tab: "movies", label: "Películas", icon: "movie" },
  { tab: "series", label: "Series", icon: "series" },
  { tab: "live", label: "En vivo", icon: "live" },
  { tab: "search", label: "Buscar", icon: "search" },
  { tab: "settings", label: "Ajustes", icon: "settings" },
];

export function App() {
  const route = useRoute();
  const lastTab = useRef<Tab>("home");
  if (route.name === "tab") lastTab.current = route.tab;
  const activeTab = lastTab.current;
  const scrolled = useScrolled();

  useEffect(() => {
    if (route.name === "tab") window.scrollTo(0, 0);
  }, [route.name === "tab" ? route.tab : null]); // eslint-disable-line react-hooks/exhaustive-deps

  if (route.name === "play") return <PlayerScreen key={`${route.id}:${route.episodeId ?? ""}`} id={route.id} episodeId={route.episodeId} />;

  return (
    <>
      <nav className={`topbar ${scrolled ? "scrolled" : ""}`} aria-label="Secciones">
        <div className="topbar-pill">
          {TABS.map(({ tab, label, icon }) => {
            const iconOnly = tab === "search" || tab === "settings";
            return (
              <a
                key={tab}
                href={href({ name: "tab", tab })}
                className={`topbar-item ${tab === activeTab ? "active" : ""} ${iconOnly ? "icon-only" : ""}`}
                aria-label={label}
              >
                {iconOnly ? <Icon name={icon} size={18} /> : label}
              </a>
            );
          })}
        </div>
      </nav>

      <main>
        {route.name === "title" ? (
          <DetailScreen id={route.id} />
        ) : route.tab === "movies" ? (
          <BrowseScreen title="Películas" kind="MOVIE" />
        ) : route.tab === "series" ? (
          <BrowseScreen title="Series" kind="SERIES" />
        ) : route.tab === "live" ? (
          <LiveScreen />
        ) : route.tab === "search" ? (
          <SearchScreen />
        ) : route.tab === "settings" ? (
          <SettingsScreen />
        ) : (
          <HomeScreen />
        )}
      </main>

      <nav className="tabbar" aria-label="Secciones">
        {TABS.map(({ tab, label, icon }) => (
          <a key={tab} href={href({ name: "tab", tab })} className={`tabbar-item ${tab === activeTab ? "active" : ""}`}>
            <Icon name={icon} size={24} />
            <span>{label}</span>
          </a>
        ))}
      </nav>
    </>
  );
}

function useScrolled(threshold = 120) {
  const [scrolled, setScrolled] = useState(false);
  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > threshold);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, [threshold]);
  return scrolled;
}
