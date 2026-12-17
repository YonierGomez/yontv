import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Se publica bajo https://<dominio>/yontv/ detrás del nginx del Orange Pi.
export default defineConfig({
  base: "/yontv/",
  plugins: [react()],
  build: { target: "es2020", sourcemap: false, chunkSizeWarningLimit: 700 },
});
