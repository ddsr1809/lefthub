#!/usr/bin/env bash
# Revisa el sitio vocesdeizquierda.com desde fuera, como lo ve cualquiera
# (hito 7). No cambia nada: solo pide páginas con curl y dice qué está bien y
# qué no. Se corre desde tu computadora, antes y después de pasar a master:
#
#   bash scripts/revisar-produccion.sh
#
# Para revisar el sitio de pruebas:
#
#   DOMINIO=testweb.vocesdeizquierda.com API=testapp.vocesdeizquierda.com \
#   bash scripts/revisar-produccion.sh
#
# Sale con 0 si todo está bien y con 1 si algo falló. Lo marcado «Ojo» no
# hace fallar: son cosas que conviene revisar a mano.

set -uo pipefail

DOMINIO="${DOMINIO:-vocesdeizquierda.com}"
API="${API:-leftapp.vocesdeizquierda.com}"
SITIO="https://$DOMINIO"
SERVIDOR="https://$API"
ES_PRODUCCION=no
[[ "$DOMINIO" == "vocesdeizquierda.com" ]] && ES_PRODUCCION=si

# Un navegador cualquiera: con el agente de curl el servidor cuenta la petición como bot.
NAVEGADOR="Mozilla/5.0 (revisar-produccion.sh) AppleWebKit/537.36 Chrome/131.0 Safari/537.36"

command -v curl >/dev/null || { echo "Falta curl." >&2; exit 1; }

fallos=0
bien() { printf '  \033[32mBien\033[0m  %s\n' "$*"; }
mal()  { printf '  \033[31mMal\033[0m   %s\n' "$*"; fallos=$((fallos + 1)); }
ojo()  { printf '  \033[33mOjo\033[0m   %s\n' "$*"; }
paso() { printf '\n%s\n' "$*"; }

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# pedir <url> [cabeceras extra...] -> deja el cuerpo en $TMP/cuerpo, las
# cabeceras en $TMP/cabeceras y escribe el código de respuesta.
pedir() {
  local url="$1"; shift
  : > "$TMP/cuerpo"; : > "$TMP/cabeceras"
  # Si no conecta, curl escribe 000 como código y el motivo va a la pantalla.
  curl -sS --max-time 20 -A "$NAVEGADOR" -o "$TMP/cuerpo" -D "$TMP/cabeceras" -w '%{http_code}' "$@" "$url" 2>"$TMP/error"
  [[ -s "$TMP/error" ]] && sed 's/^/        /' "$TMP/error" >&2
  return 0
}
cabecera() { grep -i "^$1:" "$TMP/cabeceras" | tail -n 1 | cut -d: -f2- | tr -d '\r' | sed 's/^ *//'; }

echo "Sitio:    $SITIO"
echo "Servidor: $SERVIDOR"

# -----------------------------------------------------------------------------
paso "1. HTTPS y el dominio"
codigo="$(pedir "http://$DOMINIO/")"
destino="$(cabecera location)"
if [[ "$codigo" =~ ^30[1278]$ && "$destino" == https://* ]]; then bien "http:// manda a https:// ($codigo)"
else mal "http://$DOMINIO/ debería mandar a https:// y contestó $codigo ${destino:+-> $destino}"; fi

codigo="$(pedir "$SITIO/")"
if [[ "$codigo" == 200 ]]; then bien "$SITIO/ contesta 200"; else mal "$SITIO/ contestó $codigo"; fi
if grep -q 'data-totales' "$TMP/cuerpo"; then bien "/ es el dashboard (no la presentación vieja de la app)"
else mal "/ no es el dashboard: ¿llegó el sitio a la rama del servidor? (git -C /opt/vocesleft log -1)"; fi
if [[ -n "$(cabecera strict-transport-security)" ]]; then bien "lleva HSTS"
else ojo "no lleva Strict-Transport-Security: vuelve a correr scripts/vps/instalar-web.sh en el VPS"; fi
robots="$(cabecera x-robots-tag)"
if [[ "$ES_PRODUCCION" == si ]]; then
  if [[ "$robots" == *noindex* ]]; then mal "producción lleva X-Robots-Tag: $robots (Google no la indexaría)"; else bien "sin noindex"; fi
else
  if [[ "$robots" == *noindex* ]]; then bien "pruebas lleva noindex"; else mal "el sitio de pruebas debería llevar X-Robots-Tag: noindex"; fi
fi

if [[ "$ES_PRODUCCION" == si ]]; then
  codigo="$(pedir "https://www.$DOMINIO/")"
  if [[ "$codigo" == 200 || "$codigo" =~ ^30[1278]$ ]]; then bien "https://www.$DOMINIO/ contesta con certificado válido ($codigo)"
  else mal "https://www.$DOMINIO/ contestó $codigo: revisa el registro A de www y el certificado (instalar-web.sh)"; fi
fi

# -----------------------------------------------------------------------------
paso "2. Páginas que no pueden faltar"
for ruta in /la-app/ /privacidad/ /condiciones/ /contacto/ /novedades/ /en-vivo/ /lo-mas-visto/ /directorio/ /en/ /mi-cuenta/ /robots.txt /app-ads.txt /visita.js /reproductor.js; do
  codigo="$(pedir "$SITIO$ruta")"
  if [[ "$codigo" == 200 ]]; then bien "$ruta"; else mal "$ruta contestó $codigo"; fi
done
pedir "$SITIO/app-ads.txt" >/dev/null
if grep -q 'google.com' "$TMP/cuerpo"; then bien "app-ads.txt trae la línea de AdMob"; else mal "app-ads.txt no trae la línea de google.com: AdMob dejaría de servir anuncios"; fi

# -----------------------------------------------------------------------------
paso "3. Reglas de la API de YouTube"
pedir "$SITIO/" >/dev/null
if grep -q 'youtube.com/t/terms' "$TMP/cuerpo"; then bien "el pie enlaza los Términos de YouTube"; else mal "el pie no enlaza https://www.youtube.com/t/terms"; fi
if grep -q 'vienen de' "$TMP/cuerpo"; then bien "el pie dice que los videos y las vistas vienen de YouTube"; else mal "falta la atribución a YouTube en el pie"; fi
# El reproductor de YouTube (reproductor.js) necesita saber desde dónde se
# reproduce: con no-referrer o same-origin sale el «Error 153».
politica="$(cabecera referrer-policy)"
case "$politica" in
  ""|strict-origin-when-cross-origin|strict-origin|origin|origin-when-cross-origin)
    bien "Referrer-Policy deja reproducir los videos (${politica:-la del navegador})" ;;
  *) mal "Referrer-Policy: $politica impide reproducir los videos en el sitio (Error 153 de YouTube); debe ser strict-origin-when-cross-origin" ;;
esac
pedir "$SITIO/privacidad/" >/dev/null
if grep -q 'Servicios de API de YouTube' "$TMP/cuerpo" && grep -q 'policies/privacy' "$TMP/cuerpo"; then
  bien "la política de privacidad nombra la API de YouTube y enlaza la de Google"
else mal "la política de privacidad debe nombrar los Servicios de API de YouTube y enlazar la Política de Privacidad de Google"; fi
if grep -q 'id="visitas"' "$TMP/cuerpo"; then bien "la política explica cómo se cuentan las visitas"; else mal "la política no tiene la sección de visitas (#visitas)"; fi

# -----------------------------------------------------------------------------
paso "4. Fichas y mapa del sitio (los arma el servidor)"
codigo="$(pedir "$SITIO/sitemap.xml")"
if [[ "$codigo" == 200 ]] && grep -q '<urlset' "$TMP/cuerpo"; then bien "/sitemap.xml"; else mal "/sitemap.xml contestó $codigo"; fi
ficha="$(grep -o "<loc>$SITIO/creador/[^<]*</loc>" "$TMP/cuerpo" | head -n 1 | sed 's/<[^>]*>//g')"
if [[ -z "$ficha" ]]; then
  ojo "el mapa del sitio no trae ninguna ficha de creador (¿no hay creadores visibles?)"
else
  codigo="$(pedir "$ficha")"
  if [[ "$codigo" == 200 ]] && grep -q 'property="og:title"' "$TMP/cuerpo" && ! grep -q 'og:title" content="Creador | ' "$TMP/cuerpo"; then
    bien "una ficha trae su vista previa: $ficha"
  else mal "la ficha $ficha contestó $codigo o no trae su og:title propio"; fi
fi

# -----------------------------------------------------------------------------
paso "5. El servidor y CORS"
codigo="$(pedir "$SERVIDOR/api/servidor")"
if [[ "$codigo" == 200 ]]; then
  bien "$SERVIDOR/api/servidor: $(tr -d '\n' < "$TMP/cuerpo" | cut -c1-160)"
  if grep -q '"mantenimiento":true' "$TMP/cuerpo"; then ojo "el servidor está en mantenimiento: el sitio no enseña nada"; fi
else mal "$SERVIDOR/api/servidor contestó $codigo"; fi

origenes=("$SITIO")
[[ "$ES_PRODUCCION" == si ]] && origenes+=("https://www.$DOMINIO")
for origen in "${origenes[@]}"; do
  codigo="$(pedir "$SERVIDOR/api/publico/totales" -H "Origin: $origen")"
  permitido="$(cabecera access-control-allow-origin)"
  if [[ "$codigo" == 200 && "$permitido" == "$origen" ]]; then bien "la API acepta al sitio desde $origen"
  else mal "desde $origen la API contestó $codigo y Access-Control-Allow-Origin='$permitido': agrega $origen a CORS_ORIGENES_PUBLICO en .env.$([[ $ES_PRODUCCION == si ]] && echo prod || echo test)"; fi
done

codigo="$(pedir "$SERVIDOR/api/publico/visita?p=/revisar-produccion/&r=&u=" -H "Origin: $SITIO")"
if [[ "$codigo" == 204 ]]; then bien "el contador de visitas contesta (204)"
elif [[ "$codigo" == 404 ]]; then mal "el servidor no tiene /api/publico/visita: falta desplegar el servidor del hito 7"
else mal "/api/publico/visita contestó $codigo"; fi

codigo="$(pedir "$SERVIDOR/api/publico/directorio" -X POST -H "Origin: $SITIO")"
if [[ "$codigo" == 403 || "$codigo" == 405 || "$codigo" == 401 ]]; then bien "la API pública no acepta escribir ($codigo)"
else mal "un POST a /api/publico/directorio contestó $codigo; debería negarse"; fi

# -----------------------------------------------------------------------------
echo
if (( fallos )); then
  printf '\033[31m%d cosa(s) por arreglar.\033[0m Ver docs/wiki/sitio.md#produccion\n' "$fallos"
  exit 1
fi
printf '\033[32mTodo bien.\033[0m\n'
