import { useEffect, useMemo, useState } from "react";
import {
  addPlaylist,
  allContent,
  continueWatching,
  findContent,
  loadEpisodes,
  refreshPlaylist,
  removePlaylist,
  resumeTarget,
  toggleFavorite,
  useAppState,
} from "../data/store";
import {
  formatDuration,
  formatRemaining,
  kindLabel,
  metaLine,
  playlistDisplayUrl,
  playlistId,
  type Content,
  type ContentKind,
  type PlaylistType,
} from "../data/types";
import { navigate } from "../router";
import { Icon } from "../components/Icons";
import {
  Artwork,
  Badge,
  Button,
  ContentCard,
  EmptyState,
  LandscapeCard,
  PageTitle,
  ProgressBar,
  Shelf,
} from "../components/ui";

const play = (id: string, episodeId?: string) => navigate({ name: "play", id, episodeId });

// ---------- Inicio ----------

export function HomeScreen() {
  const s = useAppState();
  const all = allContent(s);
  const featured = useMemo(() => all.filter((c) => c.featured), [all]);
  const movies = all.filter((c) => c.kind === "MOVIE").slice(0, 30);
  const series = all.filter((c) => c.kind === "SERIES").slice(0, 30);
  const live = all.filter((c) => c.kind === "LIVE");
  const myList = s.favorites.map((id) => findContent(id, s)).filter((c): c is Content => !!c);
  const watching = continueWatching(s);
  const groups = useMemo(() => {
    const map = new Map<string, Content[]>();
    live.filter((c) => c.id.startsWith("m3u:")).forEach((c) => map.set(c.category, [...(map.get(c.category) ?? []), c]));
    return [...map.entries()].slice(0, 8);
  }, [live]);

  return (
    <div className="page home">
      {featured.length > 0 && <Hero items={featured} />}
      <div className="shelves">
        {watching.length > 0 && (
          <Shelf title="Continuar viendo">
            {watching.map(({ content, progress }) => {
              const episode = content.episodes.find((e) => e.id === progress.episodeId);
              return (
                <LandscapeCard
                  key={progress.key}
                  title={content.title}
                  subtitle={[episode && `E${episode.number} · ${episode.title}`, formatRemaining(progress)].filter(Boolean).join(" · ")}
                  imageUrl={episode?.thumbUrl ?? content.backdropUrl ?? content.posterUrl ?? content.logoUrl}
                  accent={content.accent}
                  progress={progress.positionSec / progress.durationSec}
                  to={{ name: "play", id: content.id, episodeId: progress.episodeId }}
                />
              );
            })}
          </Shelf>
        )}
        {myList.length > 0 && (
          <Shelf title="Mi lista">
            {myList.map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        {movies.length > 0 && (
          <Shelf title="Películas">
            {movies.map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        {series.length > 0 && (
          <Shelf title="Series">
            {series.map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        {live.length > 0 && (
          <Shelf title="En vivo ahora" trailing={`${live.length} canales`}>
            {live.slice(0, 20).map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        {groups.map(([group, items]) => (
          <Shelf key={group} title={group}>
            {items.slice(0, 30).map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        ))}
      </div>
    </div>
  );
}

function Hero({ items }: { items: Content[] }) {
  const s = useAppState();
  const [index, setIndex] = useState(0);
  useEffect(() => {
    const t = setInterval(() => setIndex((i) => (i + 1) % items.length), 9000);
    return () => clearInterval(t);
  }, [items.length]);
  const item = items[index % items.length];
  const { progress } = resumeTarget(item, s);
  const fav = s.favorites.includes(item.id);

  return (
    <section className="hero">
      {items.map((c, i) => (
        <div key={c.id} className={`hero-bg ${i === index % items.length ? "active" : ""}`}>
          <Artwork url={c.backdropUrl ?? c.posterUrl} title={c.title} accent={c.accent} showTitle={false} />
        </div>
      ))}
      <div className="hero-scrim" />
      <div className="hero-content">
        <div className="eyebrow">{kindLabel[item.kind].toUpperCase()}</div>
        <h1 className="hero-title">{item.title}</h1>
        <div className="meta">
          <span>{metaLine(item)}</span>
          {item.rating && <Badge>{item.rating}</Badge>}
          <Badge>HD</Badge>
        </div>
        <p className="hero-desc">{item.description}</p>
        <div className="actions">
          <Button primary icon="play" onClick={() => play(item.id, resumeTarget(item, s).episode?.id)}>
            {progress ? "Continuar" : "Reproducir"}
          </Button>
          <Button icon={fav ? "check" : "add"} onClick={() => toggleFavorite(item.id)}>
            Mi lista
          </Button>
          <Button icon="info" label="Detalles" onClick={() => navigate({ name: "title", id: item.id })} />
        </div>
        <div className="dots">
          {items.map((c, i) => (
            <button
              key={c.id}
              type="button"
              aria-label={c.title}
              className={i === index % items.length ? "active" : ""}
              onClick={() => setIndex(i)}
            />
          ))}
        </div>
      </div>
    </section>
  );
}

// ---------- Películas / Series ----------

export function BrowseScreen({ title, kind }: { title: string; kind: ContentKind }) {
  const s = useAppState();
  const items = allContent(s).filter((c) => c.kind === kind);
  const groups = useMemo(() => {
    const map = new Map<string, Content[]>();
    items.forEach((c) => map.set(c.category, [...(map.get(c.category) ?? []), c]));
    return [...map.entries()];
  }, [items]);

  return (
    <div className="page padded-top">
      <PageTitle>{title}</PageTitle>
      {items.length === 0 && <EmptyState title="Aún no hay nada aquí" message="Agrega una lista M3U desde Ajustes." />}
      <div className="shelves">
        {groups.length > 1 && items.length > 6 && (
          <Shelf title="Todo" trailing={`${items.length} títulos`}>
            {items.slice(0, 40).map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        {groups.map(([group, list]) => (
          <Shelf key={group} title={group}>
            {list.map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        ))}
      </div>
    </div>
  );
}

// ---------- En vivo ----------

export function LiveScreen() {
  const s = useAppState();
  const channels = allContent(s).filter((c) => c.kind === "LIVE");
  const groups = useMemo(() => {
    const map = new Map<string, Content[]>();
    channels.forEach((c) => map.set(c.category, [...(map.get(c.category) ?? []), c]));
    return [...map.entries()];
  }, [channels]);

  return (
    <div className="page padded-top gutter">
      <PageTitle>En vivo</PageTitle>
      {channels.length === 0 && <EmptyState title="Sin canales" message="Agrega una lista M3U desde Ajustes." />}
      {groups.map(([group, list]) => (
        <section key={group} className="grid-section">
          <h2 className="section-title">
            {group} <span className="muted">· {list.length}</span>
          </h2>
          <div className="grid grid-landscape">
            {list.map((c) => <ContentCard key={c.id} content={c} />)}
          </div>
        </section>
      ))}
    </div>
  );
}

// ---------- Buscar ----------

const normalize = (t: string) => t.normalize("NFD").replace(/\p{M}+/gu, "").toLowerCase();

export function SearchScreen() {
  const s = useAppState();
  const [query, setQuery] = useState("");
  const all = allContent(s);
  const q = normalize(query.trim());
  const results = q
    ? all
        .filter((c) => normalize(c.title).includes(q) || c.genres.some((g) => normalize(g).includes(q)) || normalize(c.category).includes(q))
        .slice(0, 300)
    : [];
  const suggestions = [...new Set(all.filter((c) => c.kind !== "LIVE").flatMap((c) => c.genres))].slice(0, 10).concat("Noticias");
  const titles = results.filter((c) => c.kind !== "LIVE");
  const channels = results.filter((c) => c.kind === "LIVE");

  return (
    <div className="page padded-top gutter">
      <PageTitle>Buscar</PageTitle>
      <label className="search-field">
        <Icon name="search" size={20} />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Películas, series, canales y más"
          enterKeyHint="search"
          autoCapitalize="off"
          autoCorrect="off"
        />
      </label>
      {!q && (
        <>
          <h2 className="section-title">Explorar por categoría</h2>
          <div className="chips">
            {suggestions.map((g) => (
              <button key={g} type="button" className="chip" onClick={() => setQuery(g)}>
                {g}
              </button>
            ))}
          </div>
        </>
      )}
      {q && results.length === 0 && <EmptyState title="Sin resultados" message="Prueba con otro título o categoría." />}
      {titles.length > 0 && (
        <section className="grid-section">
          <h2 className="section-title">Películas y series</h2>
          <div className="grid grid-poster">
            {titles.map((c) => <ContentCard key={c.id} content={c} />)}
          </div>
        </section>
      )}
      {channels.length > 0 && (
        <section className="grid-section">
          <h2 className="section-title">Canales</h2>
          <div className="grid grid-landscape">
            {channels.map((c) => <ContentCard key={c.id} content={c} />)}
          </div>
        </section>
      )}
    </div>
  );
}

// ---------- Ajustes ----------

export function SettingsScreen() {
  const s = useAppState();
  const [type, setType] = useState<PlaylistType>("XTREAM");
  const [name, setName] = useState("");
  const [url, setUrl] = useState("");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [installed] = useState(() => matchMedia("(display-mode: standalone)").matches || "standalone" in navigator && (navigator as { standalone?: boolean }).standalone === true);

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    const err = addPlaylist(name, url, type, username, password);
    setError(err);
    if (!err) {
      setName("");
      setUrl("");
      setUsername("");
      setPassword("");
    }
  };

  return (
    <div className="page padded-top gutter settings">
      <PageTitle>Ajustes</PageTitle>

      {!installed && (
        <section className="group">
          <h3 className="group-title">Instalar en el iPhone o iPad</h3>
          <div className="group-body">
            <p className="group-text">
              En Safari toca <strong>Compartir</strong> y luego <strong>Agregar a pantalla de inicio</strong>. YonTV se abrirá a
              pantalla completa, como una app.
            </p>
          </div>
        </section>
      )}

      <section className="group">
        <h3 className="group-title">Listas de reproducción</h3>
        <div className="group-body">
          {s.playlists.length === 0 && <p className="group-text muted">Todavía no has agregado ninguna lista.</p>}
          {s.playlists.map((p) => {
            const id = playlistId(p);
            const st = s.playlistStatus[id];
            return (
              <div key={id} className="row">
                <div className="row-main">
                  <div className="row-title">{p.name}</div>
                  <div className="row-sub">{playlistDisplayUrl(p)}</div>
                  <div className={`row-status ${st?.error ? "error" : st?.loading ? "" : "ok"}`}>
                    {st?.loading ? "Cargando…" : st?.error ?? [`${st?.count ?? 0} elementos`, st?.info].filter(Boolean).join(" · ")}
                  </div>
                </div>
                <Button icon="refresh" label="Actualizar" onClick={() => void refreshPlaylist(p)} />
                <Button icon="delete" label="Eliminar" onClick={() => removePlaylist(p)} />
              </div>
            );
          })}
        </div>
        <p className="group-footer">
          {s.storage === "memory" ? (
            <>
              <strong>Este navegador no puede cifrar tus datos</strong> (necesita https:// o localhost), así que YonTV no guarda nada
              en el dispositivo y tus listas se borran al cerrar. Abre YonTV por https:// para conservarlas cifradas.{" "}
            </>
          ) : (
            <>Todo, incluidas las contraseñas, se guarda cifrado solo en este dispositivo. </>
          )}
          El navegador se conecta directo al proveedor, que debe permitir conexiones desde navegadores; si no, usa la app de Android.
        </p>
      </section>

      <section className="group">
        <h3 className="group-title">Agregar lista</h3>
        <form className="group-body form" onSubmit={submit} autoComplete="off">
          <div className="segmented" role="tablist">
            {([["XTREAM", "Servidor con usuario"], ["M3U", "Lista M3U"]] as const).map(([t, label]) => (
              <button
                key={t}
                type="button"
                role="tab"
                aria-selected={type === t}
                className={`chip ${type === t ? "selected" : ""}`}
                onClick={() => {
                  setType(t);
                  setError(null);
                }}
              >
                {label}
              </button>
            ))}
          </div>
          <input className="field" value={name} onChange={(e) => setName(e.target.value)} placeholder="Nombre (opcional)" />
          <input
            className="field"
            value={url}
            onChange={(e) => {
              setUrl(e.target.value);
              setError(null);
            }}
            placeholder={type === "XTREAM" ? "Servidor (ej. https://servidor.com)" : "https://servidor.com/lista.m3u"}
            inputMode="url"
            autoCapitalize="off"
            autoCorrect="off"
          />
          <input
            className="field"
            value={username}
            onChange={(e) => {
              setUsername(e.target.value);
              setError(null);
            }}
            placeholder={type === "XTREAM" ? "Usuario" : "Usuario (opcional)"}
            autoCapitalize="off"
            autoCorrect="off"
            autoComplete="off"
          />
          <input
            className="field"
            type="password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              setError(null);
            }}
            placeholder={type === "XTREAM" ? "Contraseña" : "Contraseña (opcional)"}
            autoComplete="new-password"
          />
          {error && <div className="form-error">{error}</div>}
          <div>
            <button type="submit" className="btn btn-primary">
              <Icon name="add" size={20} />
              <span>Agregar lista</span>
            </button>
          </div>
        </form>
      </section>

      <section className="group">
        <h3 className="group-title">Acerca de</h3>
        <div className="group-body">
          <Info label="Aplicación" value="YonTV" />
          <Info label="Versión" value="1.1.1 (web)" />
          <Info label="Reproductor" value="HLS nativo de Safari · hls.js" />
          <Info label="Catálogo incluido" value="Películas abiertas de Blender y señales públicas" />
        </div>
      </section>
    </div>
  );
}

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="row info-row">
      <span>{label}</span>
      <span className="muted right">{value}</span>
    </div>
  );
}

// ---------- Detalle ----------

export function DetailScreen({ id }: { id: string }) {
  const s = useAppState();
  const content = findContent(id, s);
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [id]);
  useEffect(() => {
    if (content) void loadEpisodes(content);
  }, [content?.id]); // eslint-disable-line react-hooks/exhaustive-deps
  if (!content) {
    return (
      <div className="page padded-top gutter">
        <EmptyState title="No encontrado" message="Este título ya no está disponible." />
      </div>
    );
  }
  const { episode, progress } = resumeTarget(content, s);
  const fav = s.favorites.includes(content.id);
  const related = allContent(s)
    .filter((c) => c.id !== content.id && c.kind !== "LIVE" && (c.kind === content.kind || c.genres.some((g) => content.genres.includes(g))))
    .slice(0, 20);
  const waitingEpisodes = !!content.seriesRef && content.episodes.length === 0;
  const playLabel = waitingEpisodes
    ? "Cargando…"
    : progress && episode ? `Continuar E${episode.number}` : progress ? "Continuar" : episode ? `Reproducir E${episode.number}` : "Reproducir";
  const seasons = [...content.episodes.reduce((m, e) => m.set(e.season ?? 1, [...(m.get(e.season ?? 1) ?? []), e]), new Map<number, typeof content.episodes>())]
    .sort(([a], [b]) => a - b);

  const info: [string, string][] = [
    ["Tipo", kindLabel[content.kind]],
    ...(content.genres.length ? [["Géneros", content.genres.join(", ")] as [string, string]] : []),
    ...(content.year ? [["Año", String(content.year)] as [string, string]] : []),
    ...(content.durationMin ? [["Duración", formatDuration(content.durationMin)] as [string, string]] : []),
    ...(content.rating ? [["Clasificación", content.rating] as [string, string]] : []),
    ["Fuente", content.source],
  ];

  return (
    <div className="page detail">
      <section className="hero detail-hero">
        <div className="hero-bg active">
          <Artwork url={content.backdropUrl ?? content.posterUrl ?? content.logoUrl} title={content.title} accent={content.accent} showTitle={false} />
        </div>
        <div className="hero-scrim" />
        <button type="button" className="back-button" onClick={() => history.back()} aria-label="Volver">
          <Icon name="back" />
        </button>
        <div className="hero-content">
          <h1 className="hero-title">{content.title}</h1>
          <div className="meta">
            <span>{metaLine(content)}</span>
            {content.rating && <Badge>{content.rating}</Badge>}
            <Badge>HD</Badge>
            <Badge>CC</Badge>
          </div>
          <p className="hero-desc long">{content.description}</p>
          <div className="actions">
            <Button primary icon="play" onClick={() => !waitingEpisodes && play(content.id, episode?.id)}>
              {playLabel}
            </Button>
            <Button icon={fav ? "check" : "add"} onClick={() => toggleFavorite(content.id)}>
              {fav ? "En Mi lista" : "Mi lista"}
            </Button>
          </div>
          {progress && (
            <div className="resume">
              <div className="resume-bar">
                <ProgressBar fraction={progress.positionSec / progress.durationSec} />
              </div>
              <span>{formatRemaining(progress)}</span>
            </div>
          )}
        </div>
      </section>

      <div className="shelves">
        {waitingEpisodes && (
          <p className={`gutter ${s.episodesError[content.id] ? "error-text" : "muted"}`}>
            {s.episodesError[content.id] ?? "Cargando episodios…"}
          </p>
        )}
        {seasons.map(([season, episodes]) => (
          <Shelf key={season} title={seasons.length > 1 ? `Temporada ${season}` : "Episodios"} trailing={`${episodes.length} episodios`}>
            {episodes.map((e) => {
              const p = s.progress[e.id];
              return (
                <LandscapeCard
                  key={e.id}
                  title={`${e.number}. ${e.title}`}
                  subtitle={e.durationMin ? formatDuration(e.durationMin) : undefined}
                  imageUrl={e.thumbUrl ?? content.backdropUrl ?? content.posterUrl}
                  accent={content.accent}
                  progress={p ? p.positionSec / p.durationSec : undefined}
                  to={{ name: "play", id: content.id, episodeId: e.id }}
                />
              );
            })}
          </Shelf>
        ))}
        {related.length > 0 && (
          <Shelf title="También te puede gustar">
            {related.map((c) => <ContentCard key={c.id} content={c} />)}
          </Shelf>
        )}
        <section className="gutter">
          <h2 className="section-title">Información</h2>
          <div className="group-body">
            {info.map(([label, value]) => (
              <div key={label} className="row info-row">
                <span className="muted label">{label}</span>
                <span>{value}</span>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
