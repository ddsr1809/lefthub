#!/usr/bin/env bash
set -Eeuo pipefail

ambiente="${1:-}"
imagen="${2:-}"

if [[ "$ambiente" != "test" && "$ambiente" != "prod" ]]; then
  echo "Ambiente invalido: usa test o prod." >&2
  exit 2
fi

: "${VPS_HOST:?Falta VPS_HOST}"
: "${VPS_USER:?Falta VPS_USER}"
: "${VPS_APP_DIR:?Falta VPS_APP_DIR}"
: "${GHCR_USER:?Falta GHCR_USER}"
: "${GHCR_TOKEN:?Falta GHCR_TOKEN}"
: "${imagen:?Falta la imagen a desplegar}"

puerto="${VPS_PORT:-22}"

[[ "$puerto" =~ ^[0-9]+$ ]] || { echo "VPS_PORT debe ser numerico." >&2; exit 2; }
[[ "$VPS_USER" =~ ^[A-Za-z0-9._-]+$ ]] || { echo "VPS_USER contiene caracteres no permitidos." >&2; exit 2; }
[[ "$VPS_HOST" =~ ^[A-Za-z0-9.:-]+$ ]] || { echo "VPS_HOST contiene caracteres no permitidos." >&2; exit 2; }
[[ "$VPS_APP_DIR" =~ ^/[A-Za-z0-9._/-]+$ ]] || { echo "VPS_APP_DIR debe ser una ruta absoluta sin espacios." >&2; exit 2; }
[[ "$GHCR_USER" =~ ^[A-Za-z0-9-]+$ ]] || { echo "GHCR_USER contiene caracteres no permitidos." >&2; exit 2; }
[[ "$imagen" =~ ^ghcr\.io/[A-Za-z0-9._/-]+:[A-Za-z0-9._-]+$ ]] || { echo "Nombre de imagen GHCR invalido." >&2; exit 2; }

destino="${VPS_USER}@${VPS_HOST}"
directorio_config="${VPS_APP_DIR%/}/relay-server"
directorio_runtime="${VPS_APP_DIR%/}/runtime/${ambiente}"
archivo_env="${directorio_config}/.env.${ambiente}"
proyecto="vocesleft-${ambiente}"
ssh_opciones=(-p "$puerto" -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes)

# Cada ambiente recibe su propio Compose fuera del clon Git. Los .env y los
# datos no se copian: permanecen exclusivamente en el VPS.
ssh "${ssh_opciones[@]}" "$destino" bash -s -- "$directorio_runtime" <<'REMOTO_DIR'
set -Eeuo pipefail
mkdir -p "$1"
REMOTO_DIR
scp -P "$puerto" -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes \
  relay-server/docker-compose.vps.yml \
  "$destino:$directorio_runtime/docker-compose.yml"

# El token de GitHub solo viaja por stdin y se elimina del VPS al terminar.
printf '%s' "$GHCR_TOKEN" | ssh "${ssh_opciones[@]}" "$destino" \
  "docker login ghcr.io --username '$GHCR_USER' --password-stdin >/dev/null"

estado=0
ssh "${ssh_opciones[@]}" "$destino" bash -s -- \
  "$directorio_runtime" "$archivo_env" "$proyecto" "$imagen" <<'REMOTO' || estado=$?
set -Eeuo pipefail

directorio="$1"
archivo_env="$2"
proyecto="$3"
imagen="$4"
archivo_imagen=".env.imagen"

cd "$directorio"
test -f docker-compose.yml
test -f "$archivo_env"

compose=(docker compose --env-file "$archivo_env")
if [[ -f "$archivo_imagen" ]]; then
  compose+=(--env-file "$archivo_imagen")
fi
compose+=(-p "$proyecto" -f docker-compose.yml)

# La llave del chat (CHAT_LLAVES). Si este ambiente todavia no tiene, se crea
# aqui, una sola vez: se genera en el VPS y nunca sale de el. No se imprime.
# Sin ella, el servidor arranca pero el chat no esta disponible.
if ! grep -qE '^CHAT_LLAVES=.+' "$archivo_env"; then
  llave="1:$(openssl rand -base64 32)"
  if grep -q '^CHAT_LLAVES=' "$archivo_env"; then
    sed -i "s|^CHAT_LLAVES=.*|CHAT_LLAVES=${llave}|" "$archivo_env"
  else
    printf '\n# Llave del chat. Creada por deploy-vps.sh. Guarda una copia aparte.\nCHAT_LLAVES=%s\n' "$llave" >> "$archivo_env"
  fi
  unset llave
  echo "Creada la llave del chat (CHAT_LLAVES) en $archivo_env. Guarda una copia aparte: sin ella no se leen los mensajes."
fi

# Las llaves de los datos personales (DATOS_LLAVES y DATOS_INDICE) y la de la
# firma de la app (APP_LLAVES). Igual que la del chat: si faltan se crean
# aqui, una sola vez. Sin las de datos el servidor no arranca. APP_LLAVES hay
# que copiarla a android/firma.properties para compilar la app.
for clave in DATOS_LLAVES DATOS_INDICE APP_LLAVES; do
  if ! grep -qE "^${clave}=.+" "$archivo_env"; then
    if [[ "$clave" != DATOS_INDICE ]]; then llave="1:$(openssl rand -base64 32)"; else llave="$(openssl rand -base64 32)"; fi
    if grep -q "^${clave}=" "$archivo_env"; then
      sed -i "s|^${clave}=.*|${clave}=${llave}|" "$archivo_env"
    else
      printf '\n# Creada por deploy-vps.sh. Guarda una copia aparte: sin ella no se leen los datos.\n%s=%s\n' "$clave" "$llave" >> "$archivo_env"
    fi
    unset llave
    echo "Creada $clave en $archivo_env. Guarda una copia aparte (o usa scripts/vps/respaldo-base.sh, que la incluye cifrada)."
  fi
done
# El sitio de este ambiente, para las fichas con direccion propia y el
# sitemap.xml que arma el servidor (hito 5). Si faltan, se agregan con lo de
# siempre: produccion lee el clon principal y testing el suyo.
raiz_app="$(dirname "$(dirname "$archivo_env")")"
case "$proyecto" in
  *-test) sitio_url=https://testweb.vocesdeizquierda.com; sitio_dir="${raiz_app}-web-test/web" ;;
  *)      sitio_url=https://vocesdeizquierda.com;         sitio_dir="${raiz_app}/web" ;;
esac
for par in "SITIO_URL=$sitio_url" "SITIO_CARPETA_HOST=$sitio_dir"; do
  clave="${par%%=*}"
  if ! grep -qE "^${clave}=.+" "$archivo_env"; then
    if grep -q "^${clave}=" "$archivo_env"; then
      sed -i "s|^${clave}=.*|${par}|" "$archivo_env"
    else
      printf '\n# Agregada por deploy-vps.sh (sitio, hito 5).\n%s\n' "$par" >> "$archivo_env"
    fi
    echo "Agregada $par en $archivo_env."
  fi
done

chmod 600 "$archivo_env"

# La variable exportada tiene prioridad sobre los archivos y permite validar el
# primer despliegue antes de que exista .env.imagen.
export SERVIDOR_IMAGEN="$imagen"
"${compose[@]}" config --quiet

contenedor_anterior="$("${compose[@]}" ps -q servidor 2>/dev/null || true)"
imagen_anterior=""
if [[ -n "$contenedor_anterior" ]]; then
  imagen_anterior="$(docker inspect --format '{{.Config.Image}}' "$contenedor_anterior")"
fi

docker pull "$imagen"
"${compose[@]}" up -d db
"${compose[@]}" up -d --no-deps --force-recreate servidor

esperar_salud() {
  local intento contenedor salud
  for intento in {1..24}; do
    contenedor="$("${compose[@]}" ps -q servidor 2>/dev/null || true)"
    if [[ -n "$contenedor" ]]; then
      salud="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$contenedor")"
      if [[ "$salud" == "healthy" ]]; then
        return 0
      fi
      if [[ "$salud" == "unhealthy" || "$salud" == "exited" || "$salud" == "dead" ]]; then
        return 1
      fi
    fi
    sleep 5
  done
  return 1
}

guardar_imagen() {
  local valor="$1" temporal
  umask 077
  temporal="$(mktemp "${archivo_imagen}.tmp.XXXXXX")"
  printf 'SERVIDOR_IMAGEN=%s\n' "$valor" > "$temporal"
  mv -f -- "$temporal" "$archivo_imagen"
}

if esperar_salud; then
  guardar_imagen "$imagen"
  "${compose[@]}" ps
  echo "Despliegue saludable: $imagen"
  exit 0
fi

echo "El healthcheck fallo para $imagen" >&2
"${compose[@]}" logs --tail=120 servidor >&2 || true

if [[ -n "$imagen_anterior" && "$imagen_anterior" != "$imagen" ]]; then
  echo "Restaurando imagen anterior: $imagen_anterior" >&2
  export SERVIDOR_IMAGEN="$imagen_anterior"
  "${compose[@]}" up -d --no-deps --force-recreate servidor
  if esperar_salud; then
    guardar_imagen "$imagen_anterior"
    echo "Rollback completado correctamente." >&2
  else
    echo "ATENCION: el rollback tampoco paso el healthcheck." >&2
  fi
else
  echo "No existe una imagen anterior para hacer rollback." >&2
fi

exit 1
REMOTO

ssh "${ssh_opciones[@]}" "$destino" "docker logout ghcr.io >/dev/null 2>&1 || true" || true
exit "$estado"
