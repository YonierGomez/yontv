import { useCallback, useEffect, useRef, useState } from "react";
import type Hls from "hls.js";
import { findContent, loadEpisodes, saveProgress, useAppState } from "../data/store";
import { metaLine } from "../data/types";
import { goBack, navigate } from "../router";
import { Icon } from "../components/Icons";
import { Button, LiveBadge } from "../components/ui";

export function PlayerScreen({ id, episodeId }: { id: string; episodeId?: string }) {
  const s = useAppState();
  const content = findContent(id, s);
  const episode = content?.episodes.find((e) => e.id === episodeId);
  const url = episode?.streamUrl ?? content?.streamUrl;
  const isLive = content?.kind === "LIVE";
  const progressKey = episode?.id ?? content?.id ?? "";
  const startAt = isLive ? 0 : s.progress[progressKey]?.positionSec ?? 0;
  // Reanudar un episodio de una serie Xtream cuyos episodios aún no se han pedido.
  const waitingEpisodes = !!content?.seriesRef && !!episodeId && !episode && !s.episodesError[content.id];
  useEffect(() => {
    if (content && waitingEpisodes) void loadEpisodes(content);
  }, [content?.id, waitingEpisodes]); // eslint-disable-line react-hooks/exhaustive-deps

  const video = useRef<HTMLVideoElement>(null);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);

  const report = useCallback(() => {
    const v = video.current;
    if (!v || isLive || !content) return;
    saveProgress(content.id, episode?.id, v.currentTime, v.duration);
  }, [content, episode, isLive]);

  useEffect(() => {
    const v = video.current;
    if (!v || !url) return;
    let hls: Hls | null = null;
    let cancelled = false;
    setError(null);

    // Si el navegador bloquea la reproducción automática, queda el botón de play nativo del video.
    const start = () => {
      v.play().catch(() => {});
    };
    const onMeta = () => {
      if (startAt > 5 && isFinite(v.duration)) v.currentTime = startAt;
      start();
    };
    v.addEventListener("loadedmetadata", onMeta, { once: true });

    const isHls = /m3u8/i.test(url);
    if (isHls && !v.canPlayType("application/vnd.apple.mpegurl")) {
      import("hls.js").then(({ default: HlsCtor }) => {
        if (cancelled) return;
        if (!HlsCtor.isSupported()) {
          setError("Este navegador no puede reproducir streams HLS.");
          return;
        }
        hls = new HlsCtor({ enableWorker: true, lowLatencyMode: false });
        hls.on(HlsCtor.Events.ERROR, (_e, data) => {
          if (!data.fatal) return;
          if (data.type === HlsCtor.ErrorTypes.MEDIA_ERROR) hls?.recoverMediaError();
          else setError(data.type === HlsCtor.ErrorTypes.NETWORK_ERROR ? "No hay conexión con el servidor del video." : "No se pudo reproducir este video.");
        });
        hls.loadSource(url);
        hls.attachMedia(v);
      });
    } else {
      v.src = url;
      v.load();
    }

    return () => {
      cancelled = true;
      v.removeEventListener("loadedmetadata", onMeta);
      hls?.destroy();
      v.removeAttribute("src");
      v.load();
    };
    // startAt se lee solo al cargar: no debe reiniciar el video cuando se guarda el progreso.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url, attempt]);

  useEffect(() => {
    const v = video.current;
    if (!v) return;
    let last = 0;
    const onTime = () => {
      if (Date.now() - last > 5000) {
        last = Date.now();
        report();
      }
    };
    const onEnded = () => {
      report();
      const next = episode && content ? content.episodes[content.episodes.indexOf(episode) + 1] : undefined;
      if (next && content) navigate({ name: "play", id: content.id, episodeId: next.id }, true);
      else goBack();
    };
    const onError = () => {
      if (v.error && v.getAttribute("src")) setError("No se pudo reproducir este video (formato o conexión).");
    };
    v.addEventListener("timeupdate", onTime);
    v.addEventListener("ended", onEnded);
    v.addEventListener("error", onError);
    window.addEventListener("pagehide", report);
    return () => {
      report();
      v.removeEventListener("timeupdate", onTime);
      v.removeEventListener("ended", onEnded);
      v.removeEventListener("error", onError);
      window.removeEventListener("pagehide", report);
    };
  }, [report, episode, content]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const v = video.current;
      if (!v) return;
      if (e.key === "Escape") goBack();
      else if (e.key === " " || e.key === "k") {
        e.preventDefault();
        v.paused ? void v.play() : v.pause();
      } else if (e.key === "ArrowLeft" && !isLive) v.currentTime -= 10;
      else if (e.key === "ArrowRight" && !isLive) v.currentTime += 10;
      else if (e.key === "f") void v.requestFullscreen?.();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [isLive]);

  if (!content || !url) {
    return (
      <div className="player">
        <div className="player-error">
          <h2>{waitingEpisodes ? "Cargando…" : "No disponible"}</h2>
          {content && s.episodesError[content.id] && <p>{s.episodesError[content.id]}</p>}
          <Button icon="back" onClick={goBack}>Volver</Button>
        </div>
      </div>
    );
  }

  const title = episode?.title ?? content.title;
  const subtitle = episode ? `${content.title} · Episodio ${episode.number}` : isLive ? content.category : metaLine(content);

  return (
    <div className="player">
      {/* Va fuera del video: los controles nativos de iOS (maximizar, volumen) ocupan la parte superior del video. */}
      <header className="player-top">
        <button type="button" className="back-button static" onClick={goBack} aria-label="Volver">
          <Icon name="back" />
        </button>
        <div className="player-heading">
          <div className="player-title">
            {isLive && <LiveBadge />} <span>{title}</span>
          </div>
          <div className="player-sub">{subtitle}</div>
        </div>
      </header>
      <div className="player-stage">
        <video
          ref={video}
          className="player-video"
          controls
          playsInline
          autoPlay
          preload="auto"
          x-webkit-airplay="allow"
          title={title}
        />
        {error && (
          <div className="player-error">
            <h2>No se pudo reproducir</h2>
            <p>{error}</p>
            <div className="actions center">
              <Button primary icon="refresh" onClick={() => setAttempt((a) => a + 1)}>Reintentar</Button>
              <Button icon="back" onClick={goBack}>Volver</Button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
