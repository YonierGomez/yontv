#!/bin/sh
# Genera los PNG de la PWA a partir de public/icon.svg (requiere rsvg-convert: brew install librsvg).
set -eu
cd "$(dirname "$0")/.."
out=public/icons
mkdir -p "$out"
rsvg-convert -w 180 -h 180 public/icon.svg -o "$out/apple-touch-icon.png"
rsvg-convert -w 192 -h 192 public/icon.svg -o "$out/icon-192.png"
rsvg-convert -w 512 -h 512 public/icon.svg -o "$out/icon-512.png"
# Maskable: el sistema recorta el borde, así que se usa el icono a pantalla completa sin esquinas.
sed 's/rx="112"/rx="0"/' public/icon.svg | rsvg-convert -w 512 -h 512 -o "$out/icon-maskable-512.png"
echo "Iconos generados en $out"
