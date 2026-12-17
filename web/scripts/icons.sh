#!/bin/sh
# Genera los PNG de la PWA a partir de public/icon.svg y public/icon-full.svg (requiere rsvg-convert: brew install librsvg).
# Esos SVG los produce tools/gen_logo.py desde la raíz del repo.
set -eu
cd "$(dirname "$0")/.."
out=public/icons
mkdir -p "$out"
# iOS aplica su propia máscara de esquinas, así que el apple-touch-icon va a sangre (sin esquinas transparentes).
rsvg-convert -w 180 -h 180 public/icon-full.svg -o "$out/apple-touch-icon.png"
rsvg-convert -w 192 -h 192 public/icon.svg -o "$out/icon-192.png"
rsvg-convert -w 512 -h 512 public/icon.svg -o "$out/icon-512.png"
# Maskable: el sistema recorta el borde, así que se usa el icono a pantalla completa sin esquinas.
rsvg-convert -w 512 -h 512 public/icon-full.svg -o "$out/icon-maskable-512.png"
echo "Iconos generados en $out"
