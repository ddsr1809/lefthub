#!/usr/bin/env python3
"""Sirve el sitio (web/) en local igual que Apache en el VPS.

Los archivos salen de web/. Las fichas con dirección propia
(/creador/<nombre>, /medio/..., /en/creator/..., /en/outlet/...) y
/sitemap.xml se le piden al servidor local, como hace Apache con las reglas
de scripts/vps/instalar-web.sh.

    ./local.sh                      # en otra terminal: base y servidor
    python3 scripts/sitio-local.py  # http://localhost:5173

Opciones: --puerto 5173 (el del sitio) y --servidor http://localhost:8080.
"""

import argparse
import http.server
import os
import re
import urllib.error
import urllib.request

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WEB = os.path.join(RAIZ, "web")
SLUG = r"([a-z0-9]+(?:-[a-z0-9]+)*)/?"

# Las mismas reglas que /etc/apache2/sitio/<dominio>.conf.
REGLAS = [
    (re.compile(r"^/(creador|medio)/" + SLUG + r"$"), lambda m: f"/api/publico/pagina/{m[1]}/{m[2]}"),
    (re.compile(r"^/en/creator/" + SLUG + r"$"), lambda m: f"/api/publico/pagina/creador/{m[1]}?idioma=en"),
    (re.compile(r"^/en/outlet/" + SLUG + r"$"), lambda m: f"/api/publico/pagina/medio/{m[1]}?idioma=en"),
    (re.compile(r"^/sitemap\.xml$"), lambda m: "/api/publico/sitemap.xml"),
]


def manejador(servidor):
    class Sitio(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *args, **kwargs):
            super().__init__(*args, directory=WEB, **kwargs)

        def do_GET(self):
            ruta = self.path.split("?", 1)[0]
            for patron, destino in REGLAS:
                m = patron.match(ruta)
                if m:
                    return self.pasar(servidor + destino(m))
            return super().do_GET()

        def pasar(self, url):
            peticion = urllib.request.Request(url, headers={"X-Forwarded-For": self.client_address[0]})
            try:
                respuesta = urllib.request.urlopen(peticion, timeout=20)
                estado, cuerpo, tipo = respuesta.status, respuesta.read(), respuesta.headers.get("Content-Type")
            except urllib.error.HTTPError as e:
                estado, cuerpo, tipo = e.code, e.read(), e.headers.get("Content-Type")
            except OSError as e:
                estado, tipo = 502, "text/plain; charset=utf-8"
                cuerpo = f"El servidor ({servidor}) no contesta: {e}. ¿Está corriendo ./local.sh?".encode()
            self.send_response(estado)
            self.send_header("Content-Type", tipo or "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(cuerpo)))
            self.send_header("Cache-Control", "no-cache")
            self.end_headers()
            self.wfile.write(cuerpo)

        def end_headers(self):
            # Como Apache en el VPS: sin versiones viejas después de un cambio.
            if not any(h.lower().startswith(b"cache-control") for h in getattr(self, "_headers_buffer", [])):
                self.send_header("Cache-Control", "no-cache")
            super().end_headers()

    return Sitio


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--puerto", type=int, default=5173)
    p.add_argument("--servidor", default="http://localhost:8080")
    a = p.parse_args()
    servidor = a.servidor.rstrip("/")
    print(f"Sitio en http://localhost:{a.puerto}  (fichas y sitemap.xml: {servidor})")
    http.server.ThreadingHTTPServer(("127.0.0.1", a.puerto), manejador(servidor)).serve_forever()


if __name__ == "__main__":
    main()
