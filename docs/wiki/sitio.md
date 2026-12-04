[← Inicio](README.md)

# Sitio vocesdeizquierda.com

El sitio muestra en la web lo que tiene la app: Novedades, En vivo, Lo más visto y el Directorio. No pide cuenta y no reproduce videos: cada video abre YouTube. Lee la API pública del servidor (`/api/publico/**`, ver [Seguridad](seguridad.md#api-pública-del-sitio)). Son archivos estáticos en `web/`, en HTML y JS sin framework, igual que el panel.

Se construye por hitos según el plan del dashboard. Hito 2 (esqueleto): menú, páginas, ajustes de lectura, idiomas y las cifras del Inicio. Las secciones dicen «se está preparando» hasta el hito 3.

## Páginas

| Español | Inglés | Qué es |
| --- | --- | --- |
| `/` | `/en/` | Inicio: cifras (`/api/publico/totales`) y accesos a las secciones |
| `/novedades/` | `/en/whats-new/` | Lo último publicado (hito 3) |
| `/en-vivo/` | `/en/live/` | Quién transmite ahora (hito 3) |
| `/lo-mas-visto/` | `/en/most-viewed/` | Lo más visto de hoy y de la semana (hito 3) |
| `/directorio/` | `/en/directory/` | Canales, creadores y medios por grupo (hito 3) |
| `/la-app/` | `/en/the-app/` | La presentación de la app, que antes estaba en `/` |
| `/privacidad/`, `/condiciones/`, `/contacto/` | `/en/privacy/`, `/en/terms/`, `/en/contact/` | Sin cambio: Google Play enlaza la política de privacidad |
| `/app-ads.txt` | | Sin cambio, en la raíz: lo lee AdMob |

## Archivos

| Archivo | Para qué |
| --- | --- |
| `sitio.css` | Estilos del dashboard. Colores y contrastes de la app (`ui/Tema.kt`), fondo claro y oscuro |
| `ajustes.js` | «Letra grande» y «Fondo claro». Va en el `<head>` para que no se vea el cambio; se guarda en el navegador de cada persona. Sin elección, el fondo sigue al del sistema |
| `sitio.js` | Elige el servidor según el dominio, pide `/api/publico/…` (`Voces.pedir`) y muestra los problemas con un botón para reintentar |
| `idioma.js` | Manda las páginas en español a su versión en inglés si el navegador no está en español (`data-en` en cada página) |
| `estilos.css` | Presentación de la app y documentos legales |

**Diseño para el público mayor.** Letra base de 19 px y 22 px con «Letra grande». Contraste de 7:1 o más en el texto. Objetivos de 48 px o más. En el teléfono, el menú pasa a una barra fija abajo, con palabras y sin iconos, igual que la app.

## Ambientes

`sitio.js` decide a qué servidor preguntar según el dominio:

| Dominio del sitio | Servidor | Rama |
| --- | --- | --- |
| `localhost` | `http://localhost:8080` | la tuya |
| `testweb.vocesdeizquierda.com` | `https://testapp.vocesdeizquierda.com` | `testing` |
| `vocesdeizquierda.com` | `https://leftapp.vocesdeizquierda.com` | `master` |

En local y en testing, una franja arriba avisa que las cifras no son las reales. El dominio del sitio tiene que estar en `CORS_ORIGENES_PUBLICO` del servidor que lee, o el navegador no puede leer la API.

**Probar en local:** levanta el servidor (`./local.sh`) y sirve la carpeta en el puerto 5173 (el 5000 es del panel): `python3 -m http.server 5173 -d web`. Abre `http://localhost:5173`. Ese puerto ya está en `CORS_ORIGENES_PUBLICO` de `.env.local.example`.

## Despliegue

El pipeline no despliega el sitio: son archivos estáticos que Apache sirve desde un clon del repositorio.

- **Producción:** `/opt/vocesleft/web`, el mismo clon del panel. Se actualiza con `git -C /opt/vocesleft pull`.
- **Testing:** un clon aparte en `/opt/vocesleft-web-test`, en la rama `testing`. Así lo que se prueba ahí no llega a vocesdeizquierda.com. Va con `X-Robots-Tag: noindex` para que Google no lo indexe. Para crearlo la primera vez, apunta el registro A de `testweb.vocesdeizquierda.com` al VPS y corre:

```
DOMINIO_WEB=testweb.vocesdeizquierda.com APP_DIR=/opt/vocesleft-web-test \
RAMA_WEB=testing bash /opt/vocesleft/scripts/vps/instalar-web.sh
```

Para actualizarlo: `git -C /opt/vocesleft-web-test pull`.

**Cuidado al pasar a `master`.** En cuanto el cambio llega al clon de producción, `/` deja de ser la presentación de la app y pasa a ser el dashboard. No conviene pasarlo antes de que las secciones tengan contenido (hito 3).
