#!/usr/bin/env bash
# Publica la pagina web (carpeta web/ del repositorio) en vocesdeizquierda.com.
#
# Se ejecuta como root en el VPS, despues de preparar-vps.sh y de que web/ haya
# llegado al clon con `git -C /opt/vocesleft pull`. Se puede repetir sin riesgo:
# no sobrescribe un vhost ni un certificado que ya exista.
#
#   bash /opt/vocesleft/scripts/vps/instalar-web.sh
#
# El sitio de testing sale de un clon aparte en la rama testing, para que lo
# que se prueba ahi no llegue a vocesdeizquierda.com. Antes, el registro A de
# testweb.vocesdeizquierda.com debe apuntar al VPS:
#
#   DOMINIO_WEB=testweb.vocesdeizquierda.com APP_DIR=/opt/vocesleft-web-test \
#   RAMA_WEB=testing bash /opt/vocesleft/scripts/vps/instalar-web.sh
#
# Para actualizarlo despues: git -C /opt/vocesleft-web-test pull
#
# La pagina son archivos estaticos servidos por Apache desde el clon, igual que
# el panel /admin. Para actualizarla basta otro `git pull`; no pasa por Docker
# ni por el pipeline.
#
# Lo unico que no es estatico son las fichas con direccion propia
# (/creador/juan-perez, /medio/..., /en/creator/..., /en/outlet/...) y
# /sitemap.xml: Apache se las pide al servidor del mismo ambiente, que las arma
# con su vista previa (publico/PaginasDelSitio). Esas reglas van en
# /etc/apache2/sitio/<dominio>.conf, que este script vuelve a escribir cada vez
# y agrega a los vhost que ya existian. El puerto del servidor sale de
# PUERTO_HOST en relay-server/.env.prod (o .env.test); se puede forzar con
# PUERTO_API=8081.

set -Eeuo pipefail

APP_DIR="${APP_DIR:-/opt/vocesleft}"
DOMINIO_WEB="${DOMINIO_WEB:-vocesdeizquierda.com}"
IP_ESPERADA="${IP_ESPERADA:-216.238.70.157}"
CORREO_CERTBOT="${CORREO_CERTBOT:-tcs.md.soto@gmail.com}"

# Si se da RAMA_WEB y APP_DIR todavia no existe, se clona esa rama ahi.
RAMA_WEB="${RAMA_WEB:-}"
REPO_URL="${REPO_URL:-https://github.com/ddsr1809/lefthub.git}"
# www solo para el dominio principal; testweb no lo lleva.
if [[ -z "${CON_WWW:-}" ]]; then
  if [[ "$DOMINIO_WEB" == "vocesdeizquierda.com" ]]; then CON_WWW=si; else CON_WWW=no; fi
fi

DIR_WEB="$APP_DIR/web"
VHOST="/etc/apache2/sites-available/$DOMINIO_WEB.conf"
VHOST_SSL="/etc/apache2/sites-available/$DOMINIO_WEB-le-ssl.conf"

# El servidor que arma las fichas y el mapa del sitio. Su configuracion vive
# en el clon principal, aunque el sitio de testing salga de otro.
CONFIG_DIR="${CONFIG_DIR:-/opt/vocesleft}"
if [[ "$DOMINIO_WEB" == "vocesdeizquierda.com" ]]; then AMBIENTE_API=prod; else AMBIENTE_API="test"; fi
if [[ -z "${PUERTO_API:-}" ]]; then
  PUERTO_API="$(grep -E '^PUERTO_HOST=' "$CONFIG_DIR/relay-server/.env.$AMBIENTE_API" 2>/dev/null \
    | tail -n 1 | cut -d= -f2- | tr -d "\"' \r" || true)"
  if [[ -z "$PUERTO_API" ]]; then
    if [[ "$AMBIENTE_API" == prod ]]; then PUERTO_API=8080; else PUERTO_API=8081; fi
  fi
fi
DIR_CONF_SITIO=/etc/apache2/sitio
CONF_SITIO="$DIR_CONF_SITIO/$DOMINIO_WEB.conf"

pendientes=()
paso()  { printf '\n==> %s\n' "$*"; }
falta() { pendientes+=("$*"); }

[[ "$(id -u)" -eq 0 ]] || { echo "Ejecuta este script como root." >&2; exit 1; }
[[ "$PUERTO_API" =~ ^[0-9]+$ ]] || { echo "PUERTO_API debe ser un numero: $PUERTO_API" >&2; exit 1; }
command -v apache2ctl >/dev/null && command -v certbot >/dev/null \
  || { echo "Faltan Apache o Certbot. Ejecuta primero scripts/vps/preparar-vps.sh." >&2; exit 1; }
# Si el servidor de testing arranco antes que el sitio, Docker creo vacia la
# carpeta que monta (APP_DIR/web). rmdir solo borra carpetas vacias.
if [[ -n "$RAMA_WEB" && -d "$APP_DIR" && ! -e "$APP_DIR/.git" ]]; then
  if rmdir "$APP_DIR/web" 2>/dev/null && rmdir "$APP_DIR" 2>/dev/null; then
    falta "Reinicia el servidor de $AMBIENTE_API para que vea las paginas del sitio: docker restart \$(docker ps -qf name=vocesleft-$AMBIENTE_API-servidor)"
  fi
fi
if [[ -n "$RAMA_WEB" && ! -e "$APP_DIR" ]]; then
  paso "Clonando la rama $RAMA_WEB en $APP_DIR"
  git clone --quiet --branch "$RAMA_WEB" "$REPO_URL" "$APP_DIR"
fi
[[ -f "$DIR_WEB/index.html" ]] \
  || { echo "No existe $DIR_WEB/index.html. Trae la pagina con: git -C $APP_DIR pull" >&2; exit 1; }

# -----------------------------------------------------------------------------
# 1. Vhost
# -----------------------------------------------------------------------------
paso "Configurando Apache para $DOMINIO_WEB"
a2enmod -q headers ssl rewrite proxy proxy_http >/dev/null

# Las fichas con direccion propia y el mapa del sitio, al servidor. Se vuelve
# a escribir cada vez: si cambia el puerto, basta repetir el script.
mkdir -p "$DIR_CONF_SITIO"
cat > "$CONF_SITIO" <<CONF
# Generado por scripts/vps/instalar-web.sh: no lo edites, se vuelve a escribir.
# Las fichas con direccion propia y el mapa del sitio los arma el servidor de
# $AMBIENTE_API (publico/PaginasDelSitio) en 127.0.0.1:$PUERTO_API. Lo demas son
# archivos de $DIR_WEB.
RewriteEngine On
RewriteRule "^/(creador|medio)/([a-z0-9]+(-[a-z0-9]+)*)/?\$" "http://127.0.0.1:$PUERTO_API/api/publico/pagina/\$1/\$2" [P,L]
RewriteRule "^/en/creator/([a-z0-9]+(-[a-z0-9]+)*)/?\$" "http://127.0.0.1:$PUERTO_API/api/publico/pagina/creador/\$1?idioma=en" [P,L]
RewriteRule "^/en/outlet/([a-z0-9]+(-[a-z0-9]+)*)/?\$" "http://127.0.0.1:$PUERTO_API/api/publico/pagina/medio/\$1?idioma=en" [P,L]
RewriteRule "^/sitemap\.xml\$" "http://127.0.0.1:$PUERTO_API/api/publico/sitemap.xml" [P,L]
# Si el servidor no contesta, que se note como una pagina caida y no como
# un error de configuracion.
ProxyTimeout 20
# Que el navegador vuelva siempre por HTTPS (hito 7). Un año, sin
# subdominios: los de la app y el panel llevan su propio vhost. En el vhost
# del puerto 80 no hace nada: el navegador solo lo hace caso por HTTPS.
Header always set Strict-Transport-Security "max-age=31536000"
CONF
echo "    $CONF_SITIO -> servidor en 127.0.0.1:$PUERTO_API"

if [[ -f "$VHOST" ]]; then
  echo "    $VHOST ya existe: no se toca."
else
  # Vhost del puerto 80. Certbot crea a partir de el la copia con TLS
  # (<dominio>-le-ssl.conf) y deja aqui la redireccion a HTTPS.
  cat > "$VHOST" <<CONF
<VirtualHost *:80>
    ServerName $DOMINIO_WEB
$( [[ "$CON_WWW" == si ]] && echo "    ServerAlias www.$DOMINIO_WEB" )

    DocumentRoot $DIR_WEB

    <Directory $DIR_WEB>
        Options -Indexes
        AllowOverride None
        Require all granted
        DirectoryIndex index.html
    </Directory>

    # Evita que el navegador se quede con una version vieja de la pagina
    # despues de un git pull.
    Header set Cache-Control "no-cache"
$( [[ "$DOMINIO_WEB" != "vocesdeizquierda.com" ]] && echo '    # Sitio de pruebas: que Google no lo indexe.
    Header set X-Robots-Tag "noindex, nofollow"' )

    # Fichas con direccion propia y mapa del sitio (lo arma el servidor).
    Include $CONF_SITIO

    ErrorLog \${APACHE_LOG_DIR}/$DOMINIO_WEB-error.log
    CustomLog \${APACHE_LOG_DIR}/$DOMINIO_WEB-access.log combined
</VirtualHost>
CONF
  echo "    Creado $VHOST -> $DIR_WEB"
fi
# Los vhost de antes del hito 5 no traen el Include: se agrega antes de
# cerrar cada uno (el del puerto 80 y la copia con TLS que hizo Certbot).
for archivo in "$VHOST" "$VHOST_SSL"; do
  [[ -f "$archivo" ]] || continue
  if grep -qF "Include $CONF_SITIO" "$archivo"; then continue; fi
  cp -p "$archivo" "$archivo.antes-del-sitio"
  sed -i "s|^\(\s*\)</VirtualHost>|\1    Include $CONF_SITIO\n\1</VirtualHost>|" "$archivo"
  echo "    Agregado el Include a $archivo (copia en $archivo.antes-del-sitio)"
done

a2ensite -q "$DOMINIO_WEB.conf" >/dev/null
apache2ctl configtest
systemctl reload apache2

# -----------------------------------------------------------------------------
# 2. HTTPS
# -----------------------------------------------------------------------------
paso "Certificado"
apunta_aqui() {
  local ips
  ips="$(getent ahostsv4 "$1" | awk '{print $1}' | sort -u | tr '\n' ' ')"
  [[ " $ips" == *" $IP_ESPERADA "* ]] && return 0
  falta "DNS: crear el registro A de $1 -> $IP_ESPERADA (ahora resuelve a: ${ips:-nada}) y repetir este script"
  return 1
}

# El certificado solo puede incluir los nombres que ya apuntan a este servidor.
nombres=() dominios=()
candidatos=("$DOMINIO_WEB")
[[ "$CON_WWW" == si ]] && candidatos+=("www.$DOMINIO_WEB")
for nombre in "${candidatos[@]}"; do
  if apunta_aqui "$nombre"; then nombres+=("$nombre"); dominios+=(-d "$nombre"); fi
done

if (( ${#nombres[@]} == 0 )); then
  echo "    Ningun nombre apunta todavia a $IP_ESPERADA: no se pide certificado."
elif [[ -z "$CORREO_CERTBOT" ]]; then
  falta "HTTPS: falta CORREO_CERTBOT; repetir con CORREO_CERTBOT=<correo> bash $0"
elif certbot --apache --cert-name "$DOMINIO_WEB" "${dominios[@]}" --non-interactive --agree-tos \
       -m "$CORREO_CERTBOT" --redirect --keep-until-expiring --expand; then
  echo "    HTTPS listo para: ${nombres[*]}"
else
  falta "Certbot fallo para $DOMINIO_WEB. Revisa /var/log/letsencrypt/letsencrypt.log"
fi

# -----------------------------------------------------------------------------
# Resumen
# -----------------------------------------------------------------------------
paso "Listo"
echo "    Pagina:  https://$DOMINIO_WEB  ->  $DIR_WEB"
echo "    Fichas y sitemap.xml  ->  servidor en 127.0.0.1:$PUERTO_API"

# Que el servidor conteste las fichas: sin el, /creador/<nombre> da 503.
if command -v curl >/dev/null; then
  if ! curl -fsS -o /dev/null --max-time 10 "http://127.0.0.1:$PUERTO_API/api/publico/sitemap.xml"; then
    falta "El servidor en 127.0.0.1:$PUERTO_API no da /api/publico/sitemap.xml: despliega el hito 5 del servidor en $AMBIENTE_API"
  fi
fi

if (( ${#pendientes[@]} )); then
  printf '\n    Pendiente:\n'
  printf '      - %s\n' "${pendientes[@]}"
else
  printf '\n    No queda nada pendiente.\n'
fi
