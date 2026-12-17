import { useRef, useState, type ReactNode } from "react";
import type { Content } from "../data/types";
import { href, type Route } from "../router";
import { Icon, type IconName } from "./Icons";

export function Artwork({
  url,
  title,
  accent,
  fit = false,
  showTitle = true,
  className = "",
}: {
  url?: string;
  title: string;
  accent: string;
  fit?: boolean;
  showTitle?: boolean;
  className?: string;
}) {
  const [loaded, setLoaded] = useState(false);
  const [failed, setFailed] = useState(false);
  return (
    <div className={`artwork ${className}`} style={{ ["--accent" as string]: accent }}>
      {showTitle && (!loaded || failed) && <span className="artwork-title">{title}</span>}
      {url && !failed && (
        <img
          src={url}
          alt=""
          loading="lazy"
          decoding="async"
          className={`${fit ? "fit" : ""} ${loaded ? "loaded" : ""}`}
          onLoad={() => setLoaded(true)}
          onError={() => setFailed(true)}
        />
      )}
    </div>
  );
}

export function Button({
  children,
  icon,
  primary = false,
  onClick,
  label,
}: {
  children?: ReactNode;
  icon?: IconName;
  primary?: boolean;
  onClick: () => void;
  label?: string;
}) {
  return (
    <button
      type="button"
      className={`btn ${primary ? "btn-primary" : ""} ${children ? "" : "btn-icon"}`}
      onClick={onClick}
      aria-label={label}
    >
      {icon && <Icon name={icon} size={20} />}
      {children && <span>{children}</span>}
    </button>
  );
}

export function Badge({ children }: { children: ReactNode }) {
  return <span className="badge">{children}</span>;
}

export function LiveBadge() {
  return <span className="live-badge">EN VIVO</span>;
}

export function ProgressBar({ fraction }: { fraction: number }) {
  return (
    <div className="progress">
      <div style={{ width: `${Math.max(2, Math.min(100, fraction * 100))}%` }} />
    </div>
  );
}

export function PosterCard({ content, to }: { content: Content; to: Route }) {
  return (
    <a className="card poster-card" href={href(to)}>
      <div className="card-media ratio-poster">
        <Artwork url={content.posterUrl} title={content.title} accent={content.accent} />
      </div>
      <div className="card-title">{content.title}</div>
      <div className="card-subtitle">{[content.year, content.genres[0]].filter(Boolean).join(" · ")}</div>
    </a>
  );
}

export function LandscapeCard({
  title,
  subtitle,
  imageUrl,
  accent,
  to,
  progress,
  live = false,
  fitImage = false,
}: {
  title: string;
  subtitle?: string;
  imageUrl?: string;
  accent: string;
  to: Route;
  progress?: number;
  live?: boolean;
  fitImage?: boolean;
}) {
  return (
    <a className="card landscape-card" href={href(to)}>
      <div className="card-media ratio-landscape">
        <Artwork url={imageUrl} title={title} accent={accent} fit={fitImage} />
        {live && (
          <div className="card-badge">
            <LiveBadge />
          </div>
        )}
        {progress !== undefined && (
          <div className="card-progress">
            <ProgressBar fraction={progress} />
          </div>
        )}
      </div>
      <div className="card-title">{title}</div>
      {subtitle && <div className="card-subtitle">{subtitle}</div>}
    </a>
  );
}

export function ContentCard({ content }: { content: Content }) {
  if (content.kind === "LIVE") {
    return (
      <LandscapeCard
        title={content.title}
        subtitle={content.category}
        imageUrl={content.logoUrl}
        accent={content.accent}
        to={{ name: "play", id: content.id }}
        live
        fitImage
      />
    );
  }
  return <PosterCard content={content} to={{ name: "title", id: content.id }} />;
}

/** Fila horizontal con desplazamiento por "snap", como los shelves de la app TV de Apple. */
export function Shelf({ title, trailing, children }: { title: string; trailing?: string; children: ReactNode }) {
  const row = useRef<HTMLDivElement>(null);
  const scroll = (dir: number) => row.current?.scrollBy({ left: dir * row.current.clientWidth * 0.8, behavior: "smooth" });
  return (
    <section className="shelf">
      <header className="shelf-header">
        <h2>{title}</h2>
        {trailing && <span className="shelf-trailing">{trailing}</span>}
      </header>
      <div className="shelf-wrap">
        <button type="button" className="shelf-arrow left" onClick={() => scroll(-1)} aria-label="Anterior">
          <Icon name="chevronLeft" size={28} />
        </button>
        <div className="shelf-row" ref={row}>
          {children}
        </div>
        <button type="button" className="shelf-arrow right" onClick={() => scroll(1)} aria-label="Siguiente">
          <Icon name="chevronRight" size={28} />
        </button>
      </div>
    </section>
  );
}

export function EmptyState({ title, message }: { title: string; message: string }) {
  return (
    <div className="empty">
      <h3>{title}</h3>
      <p>{message}</p>
    </div>
  );
}

export function PageTitle({ children }: { children: ReactNode }) {
  return <h1 className="page-title">{children}</h1>;
}
