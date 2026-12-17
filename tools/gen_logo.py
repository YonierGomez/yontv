#!/usr/bin/env python3
"""Genera el logo de YonTV (símbolo "Y" y nombre) para Android y para la PWA.

Salidas (idempotente: se pueden regenerar cuando se cambie el diseño):
  web/public/icon.svg                                   ícono de la PWA (esquinas redondeadas)
  web/public/icon-full.svg                              mismo ícono a sangre, para maskable y apple-touch
  app/src/main/res/drawable/ic_launcher_foreground.xml  primer plano del ícono adaptativo de Android
  app/src/main/res/drawable/ic_launcher_monochrome.xml  capa monocroma para íconos con tema (Android 13+)
  app/src/main/res/drawable/tv_banner.xml               banner de Google TV con el nombre

Las letras son trazos geométricos con puntas redondeadas, sin depender de ninguna fuente.
Uso: python3 tools/gen_logo.py   (desde la raíz del repositorio)
"""
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# Colores del sistema de Apple, los mismos que usa la app.
CYAN, BLUE, INDIGO = "#64D2FF", "#0A84FF", "#5E5CE6"
BG_TOP, BG_BOTTOM = "#2C2C2E", "#000000"

# ---------- Símbolo ----------
# Estilo del símbolo: "tv" (Y dentro de una pantalla) o "y" (solo la Y).
MARK_STYLE = os.environ.get("YONTV_MARK", "tv")

# La "Y" base está centrada en (0,0) con trazo de 64; cada estilo la coloca y la escala.
MARK_W = 64
Y_SEGS = [[(-88, -118), (0, 2), (88, -118)], [(0, 2), (0, 118)]]
Y_GRAD = ((-120, -150), (120, 150))  # extremos del degradado, en el mismo espacio que Y_SEGS


def mark_strokes():
    """Lista de trazos del símbolo en un lienzo de 512x512.

    Cada trazo: dict(kind="y"|"white", segs=[[(x,y),...]], closed, width, rrect=(x,y,w,h,r) o None).
    """
    if MARK_STYLE == "y":
        segs = [[(256 + x, 256 + y) for x, y in seg] for seg in Y_SEGS]
        return [dict(kind="y", segs=segs, width=MARK_W, grad=((256 - 120, 256 - 150), (256 + 120, 256 + 150)))]
    k, cx, cy = 0.6, 256, 232  # la Y dentro de la pantalla
    segs = [[(cx + x * k, cy + y * k) for x, y in seg] for seg in Y_SEGS]
    grad = ((cx + Y_GRAD[0][0] * k, cy + Y_GRAD[0][1] * k), (cx + Y_GRAD[1][0] * k, cy + Y_GRAD[1][1] * k))
    return [
        dict(kind="white", rrect=(96, 112, 320, 240, 44), width=22),   # pantalla
        dict(kind="white", segs=[[(200, 392), (312, 392)]], width=22),  # base
        dict(kind="y", segs=segs, width=36, grad=grad),
    ]


def rrect_path(x, y, w, h, r, f=lambda px, py: (px, py), k=1.0):
    """Rectángulo redondeado como path SVG; f transforma puntos y k escala el radio."""
    P = lambda px, py: "%.2f,%.2f" % f(px, py)
    rr = "%.2f" % (r * k)
    return (f"M{P(x + r, y)} L{P(x + w - r, y)} A{rr},{rr} 0 0 1 {P(x + w, y + r)} L{P(x + w, y + h - r)} "
            f"A{rr},{rr} 0 0 1 {P(x + w - r, y + h)} L{P(x + r, y + h)} A{rr},{rr} 0 0 1 {P(x, y + h - r)} "
            f"L{P(x, y + r)} A{rr},{rr} 0 0 1 {P(x + r, y)} Z")


def stroke_d(st, f=lambda px, py: (px, py), k=1.0):
    if st.get("rrect"):
        return rrect_path(*st["rrect"], f=f, k=k)
    return " ".join("M" + " L".join("%.2f,%.2f" % f(*pt) for pt in seg) for seg in st["segs"])


def svg_icon(rounded: bool) -> str:
    rx = ' rx="112"' if rounded else ""
    gx = mark_strokes()[-1]["grad"]
    body = []
    for st in mark_strokes():
        stroke = "url(#y)" if st["kind"] == "y" else "#FFFFFF"
        body.append(f'<path d="{stroke_d(st)}" fill="none" stroke="{stroke}" stroke-width="{st["width"]}" '
                    f'stroke-linecap="round" stroke-linejoin="round"/>')
    body = "\n  ".join(body)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{BG_TOP}"/>
      <stop offset="1" stop-color="{BG_BOTTOM}"/>
    </linearGradient>
    <linearGradient id="y" gradientUnits="userSpaceOnUse" x1="{gx[0][0]:.1f}" y1="{gx[0][1]:.1f}" x2="{gx[1][0]:.1f}" y2="{gx[1][1]:.1f}">
      <stop offset="0" stop-color="{CYAN}"/>
      <stop offset="0.55" stop-color="{BLUE}"/>
      <stop offset="1" stop-color="{INDIGO}"/>
    </linearGradient>
  </defs>
  <rect width="512" height="512"{rx} fill="url(#bg)"/>
  {body}
</svg>
"""


# ---------- Android: primer plano del ícono adaptativo (108dp, zona segura de 66dp) ----------
def android_foreground(mono: bool = False) -> str:
    """mono=True da la capa de los íconos con tema (Android 13+): un solo color, sin degradado."""
    strokes = mark_strokes()
    xs = [pt[0] for st in strokes for seg in (st.get("segs") or []) for pt in seg]
    k = 0.16 if MARK_STYLE == "tv" else 0.18  # que el símbolo quepa en la zona segura circular
    cy0 = 252 if MARK_STYLE == "tv" else 256   # centro vertical del símbolo en el lienzo de 512
    f = lambda px, py: (54 + (px - 256) * k, 54 + (py - cy0) * k)
    paths = []
    for st in strokes:
        d = stroke_d(st, f=f, k=k)
        width = st["width"] * k
        if mono:
            paint = '\n        android:strokeColor="#FF000000"'
            inner = ""
        elif st["kind"] == "white":
            paint = '\n        android:strokeColor="#FFFFFFFF"'
            inner = ""
        else:
            (x0, y0), (x1, y1) = (f(*st["grad"][0]), f(*st["grad"][1]))
            paint = ""
            inner = f"""
        <aapt:attr name="android:strokeColor">
            <gradient
                android:startX="{x0:.2f}"
                android:startY="{y0:.2f}"
                android:endX="{x1:.2f}"
                android:endY="{y1:.2f}"
                android:type="linear">
                <item android:color="#FF{CYAN[1:]}" android:offset="0" />
                <item android:color="#FF{BLUE[1:]}" android:offset="0.55" />
                <item android:color="#FF{INDIGO[1:]}" android:offset="1" />
            </gradient>
        </aapt:attr>
    """
        paths.append(f"""    <path
        android:pathData="{d}"{paint}
        android:strokeWidth="{width:.2f}"
        android:strokeLineCap="round"
        android:strokeLineJoin="round">{inner}</path>""")
    body = "\n".join(paths)
    return f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Generado por tools/gen_logo.py -->
{body}
</vector>
"""


# ---------- Nombre: "YonTV" en trazos, base en y=0 ----------
# Cada letra: (ancho del trazo central, path). Altura de mayúscula 60, de minúscula 40.
LETTERS = {
    "Y": (52, "M0,-60 L26,-28 L52,-60 M26,-28 L26,0"),
    "o": (40, "M20,-40 A20,20 0 1 1 20,0 A20,20 0 1 1 20,-40 Z"),
    "n": (38, "M0,-40 L0,0 M0,-22 C0,-33 8,-40 20,-40 C31,-40 38,-33 38,-20 L38,0"),
    "T": (44, "M0,-60 L44,-60 M22,-60 L22,0"),
    "V": (48, "M0,-60 L24,0 L48,-60"),
}
WORD, WORD_W, GAP = "YonTV", 10, 12  # el trazo sobresale WORD_W/2 a cada lado
# Ajuste óptico por pares (kerning): la "Y" y la "V" son abiertas y dejan más aire visual.
KERN = {("Y", "o"): -10, ("o", "n"): 4, ("n", "T"): -2, ("T", "V"): -8}


def word_layout():
    """Devuelve [(letra, x, path)] y el ancho total visible, con el borde izquierdo visible en x=0."""
    x, out = WORD_W / 2, []
    for i, ch in enumerate(WORD):
        w, p = LETTERS[ch]
        out.append((ch, x, p))
        nxt = WORD[i + 1] if i + 1 < len(WORD) else None
        x += w + WORD_W + GAP + KERN.get((ch, nxt), 0)
    return out, x - GAP - WORD_W / 2


def word_svg_paths(parts) -> str:
    rows = []
    for ch, x, p in parts:
        stroke = "url(#y)" if ch == "Y" else "#FFFFFF"
        rows.append(f'<path transform="translate({x:.1f} 0)" d="{p}" stroke="{stroke}"/>')
    return "\n    ".join(rows)


# ---------- Android: banner de Google TV (320x180) con el nombre ----------
def android_banner() -> str:
    parts, total = word_layout()
    s = 200 / total  # el nombre ocupa 200 de los 320
    tx, ty = (320 - total * s) / 2, 90 + 30 * s  # centrado: la base queda 30 unidades bajo el centro
    rows = []
    for ch, x, p in parts:
        if ch == "Y":
            color = """
        <aapt:attr name="android:strokeColor">
            <gradient
                android:startX="0"
                android:startY="-60"
                android:endX="52"
                android:endY="0"
                android:type="linear">
                <item android:color="#FF""" + CYAN[1:] + """" android:offset="0" />
                <item android:color="#FF""" + BLUE[1:] + """" android:offset="0.6" />
                <item android:color="#FF""" + INDIGO[1:] + """" android:offset="1" />
            </gradient>
        </aapt:attr>
    """
            attr = ""
        else:
            color, attr = "", '\n        android:strokeColor="#FFFFFF"'
        rows.append(f"""    <group android:translateX="{x:.1f}">
        <path
        android:pathData="{p}"{attr}
        android:strokeWidth="{WORD_W}"
        android:strokeLineCap="round"
        android:strokeLineJoin="round">{color}</path>
    </group>""")
    body = "\n".join(rows)
    return f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="320dp"
    android:height="180dp"
    android:viewportWidth="320"
    android:viewportHeight="180">
    <!-- Generado por tools/gen_logo.py -->
    <path android:pathData="M0,0h320v180h-320z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:endX="320"
                android:endY="180"
                android:startX="0"
                android:startY="0"
                android:type="linear">
                <item android:color="#FF{BG_TOP[1:]}" android:offset="0" />
                <item android:color="#FF{BG_BOTTOM[1:]}" android:offset="1" />
            </gradient>
        </aapt:attr>
    </path>
    <group android:translateX="{tx:.2f}" android:translateY="{ty:.2f}" android:scaleX="{s:.4f}" android:scaleY="{s:.4f}">
{body}
    </group>
</vector>
"""


def preview_banner_svg() -> str:
    """Réplica en SVG del banner, solo para revisar el diseño con rsvg-convert."""
    parts, total = word_layout()
    s = 200 / total
    tx, ty = (320 - total * s) / 2, 90 + 30 * s
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 180" width="1280" height="720">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{BG_TOP}"/><stop offset="1" stop-color="{BG_BOTTOM}"/></linearGradient>
    <linearGradient id="y" gradientUnits="userSpaceOnUse" x1="0" y1="-60" x2="52" y2="0"><stop offset="0" stop-color="{CYAN}"/><stop offset="0.6" stop-color="{BLUE}"/><stop offset="1" stop-color="{INDIGO}"/></linearGradient>
  </defs>
  <rect width="320" height="180" fill="url(#bg)"/>
  <g transform="translate({tx:.2f} {ty:.2f}) scale({s:.4f})" fill="none" stroke-width="{WORD_W}" stroke-linecap="round" stroke-linejoin="round">
    {word_svg_paths(parts)}
  </g>
</svg>
"""


def write(path: str, text: str) -> None:
    p = ROOT / path
    if p.exists() and p.read_text() == text:
        return  # sin cambios
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text)
    print("escrito", path)


if __name__ == "__main__":
    write("web/public/icon.svg", svg_icon(rounded=True))
    write("web/public/icon-full.svg", svg_icon(rounded=False))
    write("app/src/main/res/drawable/ic_launcher_foreground.xml", android_foreground())
    write("app/src/main/res/drawable/ic_launcher_monochrome.xml", android_foreground(mono=True))
    write("app/src/main/res/drawable/tv_banner.xml", android_banner())
    if len(__import__("sys").argv) > 1 and __import__("sys").argv[1] == "--preview":
        Path("/tmp/yontv-banner-preview.svg").write_text(preview_banner_svg())
        print("vista previa del banner en /tmp/yontv-banner-preview.svg")
