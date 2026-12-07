#!/usr/bin/env bash
# Actualiza el sitio (web/) y el panel (admin/) en el VPS. Lo corre el
# pipeline despues de desplegar el servidor, cuando cambiaron web/, admin/ o
# los scripts del sitio.
#
#   scripts/actualizar-sitio.sh test|prod
#
# Usa las mismas variables que deploy-vps.sh (VPS_HOST, VPS_USER, VPS_PORT y
# VPS_APP_DIR) y la llave SSH que el pipeline ya dejo en ~/.ssh.
#
# En el VPS, por cada ambiente:
#
#   test  ->  clon /opt/vocesleft-web-test, rama testing, testweb.vocesdeizquierda.com
#   prod  ->  clon /opt/vocesleft,          rama master,  vocesdeizquierda.com
#             (el mismo clon del panel /admin: tambien se actualiza)
#
# 1. Trae lo ultimo de su rama solo si se puede avanzar sin fusionar
#    (git merge --ff-only). Si el clon quedo en otra rama (alguien hizo un
#    checkout a mano), se pasa solo a la suya y lo avisa, siempre que no
#    pierda nada: sin archivos cambiados a mano y sin commits que no esten en
#    GitHub. Si tiene algo de eso, o se aparto de GitHub, se detiene y lo
#    dice: no pisa nada.
# 2. Corre scripts/vps/instalar-web.sh de ese mismo clon, que se puede repetir
#    sin riesgo: deja al dia las reglas de Apache de las fichas y del mapa
#    del sitio, y recarga Apache.
# 3. Comprueba que / y /sitemap.xml respondan por HTTPS en el propio VPS.
#
# Si el sitio de testing todavia no existe, instalar-web.sh lo clona. Antes, el
# registro A de testweb.vocesdeizquierda.com debe apuntar al VPS.

set -Eeuo pipefail

ambiente="${1:-}"
if [[ "$ambiente" != "test" && "$ambiente" != "prod" ]]; then
  echo "Ambiente invalido: usa test o prod." >&2
  exit 2
fi

: "${VPS_HOST:?Falta VPS_HOST}"
: "${VPS_USER:?Falta VPS_USER}"
: "${VPS_APP_DIR:?Falta VPS_APP_DIR}"

puerto="${VPS_PORT:-22}"

[[ "$puerto" =~ ^[0-9]+$ ]] || { echo "VPS_PORT debe ser numerico." >&2; exit 2; }
[[ "$VPS_USER" =~ ^[A-Za-z0-9._-]+$ ]] || { echo "VPS_USER contiene caracteres no permitidos." >&2; exit 2; }
[[ "$VPS_HOST" =~ ^[A-Za-z0-9.:-]+$ ]] || { echo "VPS_HOST contiene caracteres no permitidos." >&2; exit 2; }
[[ "$VPS_APP_DIR" =~ ^/[A-Za-z0-9._/-]+$ ]] || { echo "VPS_APP_DIR debe ser una ruta absoluta sin espacios." >&2; exit 2; }

raiz="${VPS_APP_DIR%/}"
if [[ "$ambiente" == "prod" ]]; then
  clon="$raiz"
  rama=master
  dominio=vocesdeizquierda.com
else
  clon="${raiz}-web-test"
  rama=testing
  dominio=testweb.vocesdeizquierda.com
fi

destino="${VPS_USER}@${VPS_HOST}"
ssh_opciones=(-p "$puerto" -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes)

ssh "${ssh_opciones[@]}" "$destino" bash -s -- "$clon" "$rama" "$dominio" "$raiz" <<'REMOTO'
set -Eeuo pipefail

clon="$1"
rama="$2"
dominio="$3"
raiz="$4"
repo_url="https://github.com/ddsr1809/lefthub.git"

paso() { printf '\n==> %s\n' "$*"; }
alto() { printf '::error::%s\n' "$*" >&2; exit 1; }

# -----------------------------------------------------------------------------
# 1. Traer lo ultimo de la rama
# -----------------------------------------------------------------------------
if [[ -d "$clon/.git" ]]; then
  paso "Actualizando $clon (rama $rama)"

  # Los .env y demas archivos que no estan en Git no cuentan; lo que si
  # cuenta es un archivo del repositorio cambiado a mano en el VPS.
  cambios="$(git -C "$clon" status --porcelain --untracked-files=no)"
  if [[ -n "$cambios" ]]; then
    printf '%s\n' "$cambios" >&2
    alto "$clon tiene cambios hechos a mano (arriba). No se actualiza para no pisarlos. Guardalos o descartalos y vuelve a lanzar el pipeline."
  fi

  actual="$(git -C "$clon" rev-parse --abbrev-ref HEAD)"
  if [[ "$actual" != "$rama" ]]; then
    # Alguien dejo el clon en otra rama (o en un commit suelto). Se vuelve a
    # la suya solo si no se pierde nada: ni lo que tiene ahora ni lo que
    # tuviera su rama local deben tener commits que falten en GitHub.
    git -C "$clon" fetch --quiet origin
    git -C "$clon" rev-parse --verify --quiet "refs/remotes/origin/$rama" >/dev/null \
      || alto "En GitHub no existe la rama $rama. Revisalo a mano: git -C $clon status"
    propios="$(git -C "$clon" rev-list --oneline HEAD --not --remotes=origin | head -20)"
    if git -C "$clon" rev-parse --verify --quiet "refs/heads/$rama" >/dev/null; then
      propios="$propios$(git -C "$clon" rev-list --oneline "refs/heads/$rama" --not --remotes=origin | head -20)"
    fi
    if [[ -n "$propios" ]]; then
      printf '%s\n' "$propios" >&2
      alto "$clon esta en $actual y no en $rama, y tiene commits que no estan en GitHub (arriba). No se cambia de rama para no perderlos. Revisalo a mano: git -C $clon status"
    fi
    git -C "$clon" checkout --quiet -B "$rama" "origin/$rama"
    git -C "$clon" branch --quiet --set-upstream-to="origin/$rama" "$rama"
    [[ "$actual" != "HEAD" ]] || actual="un commit suelto"
    echo "::warning::$clon estaba en $actual y no en $rama: se paso a $rama (no tenia cambios ni commits propios)."
  fi

  antes="$(git -C "$clon" rev-parse --short HEAD)"
  git -C "$clon" fetch --quiet origin "$rama"
  git -C "$clon" merge --quiet --ff-only "origin/$rama" \
    || alto "$clon no puede avanzar a origin/$rama sin fusionar: tiene commits que no estan en GitHub. Revisalo a mano."
  despues="$(git -C "$clon" rev-parse --short HEAD)"
  if [[ "$antes" == "$despues" ]]; then
    echo "    Ya estaba al dia en $despues."
  else
    echo "    $antes -> $despues"
    git -C "$clon" log --oneline --no-decorate "$antes..$despues" | sed 's/^/      /' | head -20
  fi
else
  # Primera vez (solo testing): instalar-web.sh lo clona con RAMA_WEB.
  [[ "$clon" != "$raiz" ]] || alto "No existe el clon principal $clon: corre antes scripts/vps/preparar-vps.sh."
  paso "No existe $clon: se clona la rama $rama"
  if [[ -e "$clon" ]]; then
    # Docker crea vacia la carpeta que monta si el servidor arranco primero.
    rmdir "$clon/web" 2>/dev/null || true
    rmdir "$clon" 2>/dev/null || alto "$clon existe y no es un clon de Git. Revisalo a mano."
    echo "::warning::Se cambio la carpeta que monta el servidor de testing. Reinicialo para que vea las paginas del sitio: docker restart \$(docker ps -qf name=vocesleft-test-servidor)"
  fi
  git clone --quiet --branch "$rama" "$repo_url" "$clon"
fi

# -----------------------------------------------------------------------------
# 2. Apache: reglas de las fichas y del mapa del sitio
# -----------------------------------------------------------------------------
paso "Configurando Apache para $dominio"
instalador="$clon/scripts/vps/instalar-web.sh"
[[ -f "$instalador" ]] || alto "No existe $instalador en la rama $rama."
DOMINIO_WEB="$dominio" APP_DIR="$clon" RAMA_WEB="$rama" CONFIG_DIR="$raiz" bash "$instalador"

# -----------------------------------------------------------------------------
# 3. Comprobar que responda
# -----------------------------------------------------------------------------
paso "Comprobando https://$dominio"
# Contra el propio VPS (--resolve), para no depender de la red de fuera.
for ruta in / /sitemap.xml; do
  codigo="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 20 \
    --resolve "$dominio:443:127.0.0.1" "https://$dominio$ruta" || true)"
  if [[ "$codigo" != "200" ]]; then
    alto "https://$dominio$ruta respondio ${codigo:-sin respuesta}. Revisa el resumen de instalar-web.sh (arriba) y los registros de Apache: /var/log/apache2/$dominio-error.log"
  fi
  echo "    $ruta -> 200"
done

echo
echo "Sitio al dia: https://$dominio ($(git -C "$clon" log -1 --format='%h %s'))"
REMOTO
