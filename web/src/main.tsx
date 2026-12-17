import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { App } from "./App";
import { initStorage, loadSavedPlaylists } from "./data/store";
import "./styles.css";

// Se espera a leer (y descifrar) lo guardado antes de pintar, para no mostrar la app vacía un instante.
// Si IndexedDB tarda demasiado (modo privado de algunos navegadores) se sigue sin bloquear la app.
const timeout = new Promise<void>((r) => setTimeout(r, 3000));
Promise.race([initStorage(), timeout])
  .catch(() => {})
  .finally(() => {
    loadSavedPlaylists();
    createRoot(document.getElementById("root")!).render(
      <StrictMode>
        <App />
      </StrictMode>,
    );
  });

if (import.meta.env.PROD && "serviceWorker" in navigator) {
  const base = import.meta.env.BASE_URL;
  window.addEventListener("load", () => {
    navigator.serviceWorker.register(`${base}sw.js`, { scope: base }).catch(() => {});
  });
}
