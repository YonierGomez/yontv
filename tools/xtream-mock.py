#!/usr/bin/env python3
"""Servidor Xtream de prueba para YonTV (solo para desarrollo).

Implementa lo mínimo de player_api.php y redirige los videos a contenido legal y público.
Uso: python3 tools/xtream-mock.py [puerto]   ·   usuario: demo   contraseña: yontv2026
"""
import json
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

USER, PASSWORD = "demo", "yontv2026"
WIKI = "https://upload.wikimedia.org/wikipedia/commons"

LIVE_CATS = [{"category_id": "1", "category_name": "Noticias en español"}, {"category_id": "2", "category_name": "Internacional"}]
LIVE = [
    {"stream_id": 101, "name": "DW Español (Xtream)", "category_id": "1", "stream_icon": "",
     "url": "https://dwamdstream104.akamaized.net/hls/live/2015530/dwstream104/index.m3u8"},
    {"stream_id": 102, "name": "Canal 24 Horas (Xtream)", "category_id": "1", "stream_icon": "",
     "url": "https://ztnr.rtve.es/ztnr/1694255.m3u8"},
    {"stream_id": 103, "name": "NHK World (Xtream)", "category_id": "2", "stream_icon": "",
     "url": "https://masterpl.hls.nhkworld.jp/hls/w/live/smarttv.m3u8"},
]
VOD_CATS = [{"category_id": "10", "category_name": "Cine abierto"}]
VOD = [
    {"stream_id": 201, "name": "Big Buck Bunny (Xtream)", "category_id": "10", "container_extension": "m3u8", "rating": "7.5",
     "stream_icon": f"{WIKI}/thumb/c/c5/Big_buck_bunny_poster_big.jpg/500px-Big_buck_bunny_poster_big.jpg",
     "url": "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"},
    {"stream_id": 202, "name": "Sintel (Xtream)", "category_id": "10", "container_extension": "mp4", "rating": "8",
     "stream_icon": f"{WIKI}/thumb/8/8f/Sintel_poster.jpg/500px-Sintel_poster.jpg",
     "url": "https://download.blender.org/durian/trailer/sintel_trailer-720p.mp4"},
]
SERIES_CATS = [{"category_id": "20", "category_name": "Series abiertas"}]
SERIES = [{"series_id": 301, "name": "Blender Shorts (Xtream)", "category_id": "20", "plot": "Cortos abiertos del Blender Institute.",
           "genre": "Animación", "releaseDate": "2008-05-30", "rating": "8",
           "cover": f"{WIKI}/0/0c/Elephants_Dream_Machine.jpg", "backdrop_path": [f"{WIKI}/6/69/Big_Buck_Bunny_-_forest.jpg"]}]
EPISODES = {
    "1": [{"id": "401", "episode_num": 1, "title": "Elephants Dream", "container_extension": "mov", "season": 1,
           "info": {"duration_secs": 654, "plot": "Emo y Proog en la máquina.", "movie_image": f"{WIKI}/thumb/e/e8/Elephants_Dream_s5_both.jpg/1280px-Elephants_Dream_s5_both.jpg"},
           "url": "https://download.blender.org/ED/elephantsdream-720-h264-st-aac.mov"}],
    "2": [{"id": "402", "episode_num": 1, "title": "Tears of Steel", "container_extension": "m3u8", "season": 2,
           "info": {"duration_secs": 734, "plot": "Robots en Ámsterdam."},
           "url": "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"}],
}
TARGETS = {
    "live": {str(s["stream_id"]): s["url"] for s in LIVE},
    "movie": {str(s["stream_id"]): s["url"] for s in VOD},
    "series": {e["id"]: e["url"] for eps in EPISODES.values() for e in eps},
}


def public(items):
    return [{k: v for k, v in i.items() if k != "url"} for i in items]


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, body=b"", ctype="application/json", extra=None):
        self.send_response(code)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Content-Type", ctype)
        for k, v in (extra or {}).items():
            self.send_header(k, v)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        url = urlparse(self.path)
        q = {k: v[0] for k, v in parse_qs(url.query).items()}
        if url.path == "/player_api.php":
            ok = q.get("username") == USER and q.get("password") == PASSWORD
            if not ok:
                return self._send(200, json.dumps({"user_info": {"auth": 0}}).encode())
            action = q.get("action")
            data = {
                None: {"user_info": {"auth": 1, "status": "Active", "username": USER, "exp_date": str(int(time.time()) + 90 * 86400),
                                     "max_connections": "2", "allowed_output_formats": ["m3u8", "ts"]},
                       "server_info": {"url": self.headers.get("Host", ""), "server_protocol": "http"}},
                "get_live_categories": LIVE_CATS, "get_live_streams": public(LIVE),
                "get_vod_categories": VOD_CATS, "get_vod_streams": public(VOD),
                "get_series_categories": SERIES_CATS, "get_series": SERIES,
                "get_series_info": {"info": SERIES[0], "episodes": {k: public(v) for k, v in EPISODES.items()}},
            }.get(action, [])
            return self._send(200, json.dumps(data).encode())

        parts = url.path.strip("/").split("/")
        if len(parts) == 4 and parts[0] in TARGETS:
            kind, user, pwd, file = parts
            if (user, pwd) != (USER, PASSWORD):
                return self._send(401, b"unauthorized", "text/plain")
            target = TARGETS[kind].get(file.rsplit(".", 1)[0])
            if target:
                return self._send(302, b"", "text/plain", {"Location": target})
        self._send(404, b"not found", "text/plain")

    def log_message(self, fmt, *args):
        # No registra la URL completa porque contiene la contraseña.
        sys.stderr.write("%s %s\n" % (self.command, urlparse(self.path).path.split("/")[0:2]))


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8766
    print(f"Xtream de prueba en http://0.0.0.0:{port}  (usuario {USER} / contraseña {PASSWORD})")
    ThreadingHTTPServer(("0.0.0.0", port), Handler).serve_forever()
