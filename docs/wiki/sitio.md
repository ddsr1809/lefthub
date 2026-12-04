[← Inicio](README.md)

# Sitio vocesdeizquierda.com

El sitio muestra en la web lo que tiene la app: Novedades, En vivo, Lo más visto y el Directorio. No pide cuenta y no reproduce videos: cada video abre YouTube. Lee la API pública del servidor (`/api/publico/**`, ver [Seguridad](seguridad.md#api-pública-del-sitio)). Son archivos estáticos en `web/`, en HTML y JS sin framework, igual que el panel.

Se construye por hitos según el plan del dashboard. Hito 2 (esqueleto): menú, páginas, ajustes de lectura, idiomas y las cifras del Inicio. Hito 3 (contenido): las cuatro secciones con datos y las fichas de creador, medio y canal. Hito 4 (dashboard): las tarjetas del Inicio, los filtros por tipo de cuenta y por tema, y la búsqueda. Hito 5 (compartir y Google): direcciones propias para creadores y medios, vista previa al compartir, mapa del sitio y Search Console.

## Páginas

| Español | Inglés | Qué es |
| --- | --- | --- |
| `/` | `/en/` | Inicio: buscador, tarjetas de En vivo ahora (se revisa cada minuto), Lo último publicado y Lo más visto de la semana, cifras (`/api/publico/totales`) y accesos a las secciones |
| `/novedades/` | `/en/whats-new/` | Lo último publicado (los 60 más recientes, de 30 en 30 con «Mostrar más»), con duración y vistas. Botones «Videos» y «Videos cortos» (`?ver=cortos`); el de cortos no sale si el equipo los apagó. Con filtros |
| `/en-vivo/` | `/en/live/` | Quién transmite ahora, en el orden del servidor: General, Televisión pública y Política y gobierno. Se revisa solo cada minuto |
| `/lo-mas-visto/` | `/en/most-viewed/` | Los 30 más vistos con su puesto: «Hoy» (24 horas) o «Esta semana» (`?periodo=semana`). Sin cortos. Con filtros; cada video conserva su puesto de la lista completa |
| `/directorio/` | `/en/directory/` | Canales de YouTube, Creadores y Medios (`?lista=creadores`, `?lista=medios`), cada lista por grupo. Cada fila lleva a su ficha. Con filtros. Si llega con `?q=` del Inicio y sin `?lista=`, abre la primera lista donde hay algo |
| `/creador/<nombre>` | `/en/creator/<nombre>` | Ficha de un creador: canal principal, últimos videos, otros canales, redes y medios. La arma el servidor con su vista previa (ver abajo). `/creador/?id=…` sigue sirviendo y cambia la barra a la dirección propia |
| `/medio/<nombre>` | `/en/outlet/<nombre>` | Ficha de un medio: últimos videos, sus creadores y sus canales. Igual que la de creador |
| `/canal/?id=…` | `/en/channel/?id=…` | Ficha de un canal de YouTube: de quién es, últimos videos y quién sale en él |
| `/la-app/` | `/en/the-app/` | La presentación de la app, que antes estaba en `/` |
| `/privacidad/`, `/condiciones/`, `/contacto/` | `/en/privacy/`, `/en/terms/`, `/en/contact/` | Sin cambio: Google Play enlaza la política de privacidad |
| `/app-ads.txt` | | Sin cambio, en la raíz: lo lee AdMob |
| `/robots.txt` | | Todo se puede leer; apunta al mapa del sitio |
| `/sitemap.xml` | | Mapa del sitio: las secciones y cada ficha de creador y medio, en los dos idiomas. Lo arma el servidor |

## Archivos

| Archivo | Para qué |
| --- | --- |
| `sitio.css` | Estilos del dashboard. Colores y contrastes de la app (`ui/Tema.kt`), fondo claro y oscuro |
| `ajustes.js` | «Letra grande» y «Fondo claro». Va en el `<head>` para que no se vea el cambio; se guarda en el navegador de cada persona. Sin elección, el fondo sigue al del sistema |
| `sitio.js` | Elige el servidor según el dominio, pide `/api/publico/…` (`Voces.pedir`) y muestra los problemas con un botón para reintentar. Pinta las cifras del Inicio |
| `contenido.js` | Llena las secciones, las fichas y las tarjetas del Inicio. Cada página dice cuál es con `data-seccion` en su `<main>` y deja un `data-contenido` vacío; el Inicio deja uno por tarjeta (`data-panel`) |
| `formatos.js` | Las frases de la app en español e inglés: vistas («1.2 mil vistas»), duración («Dura 13 min»), «hace 2 horas», grupos por tipo de cuenta, los canales del directorio y los enlaces de YouTube. También las reglas de los filtros y la búsqueda (`filtrar`, `coincide`). Sin pantalla ni red: `make sitio-test` (o `node web/formatos.test.js`) |
| `idioma.js` | Manda las páginas en español a su versión en inglés si el navegador no está en español (`data-en` en cada página) |
| `estilos.css` | Presentación de la app y documentos legales |

**Fichas y botones de YouTube.** Cada canal de YouTube lleva «Ver en YouTube» (su página) y «Suscribirme en YouTube», que abre el canal con `?sub_confirmation=1` para que YouTube pregunte si quiere suscribirse. Las demás redes llevan un solo botón que dice qué hay ahí («Ver fotos y reels»), como en la app.

**Direcciones propias y vista previa (hito 5).** Cada creador y cada medio tiene su dirección: `/creador/juan-perez`, `/medio/canal-once` y en inglés `/en/creator/juan-perez`, `/en/outlet/canal-once`.

- **El nombre en la dirección** sale del nombre que tiene en el panel, sin acentos ni signos (`publico/Direcciones`). No se guarda: si el equipo le cambia el nombre a alguien, cambia su dirección y la vieja da «no lo encontramos». Si dos se llaman igual, el más antiguo se queda con la limpia y el otro lleva `-2`. La API la manda como `slug` en creadores y medios, y como `creadorSlug` y `medioSlug` en cada video; `formatos.js` arma los enlaces con ella (`urlDeFicha`).
- **Quién arma la página.** WhatsApp, Facebook y Google leen el título, la descripción y la foto del HTML, sin correr JavaScript. Por eso Apache le pide estas direcciones al servidor (`publico/PaginasDelSitio`), que toma la misma página de `web/` (`creador/index.html`, `en/outlet/index.html`…), le quita las etiquetas genéricas y le pone las de esa persona: título, descripción (su bio o una frase con su nombre), foto (la de YouTube en 400 px; sin foto, el ícono), `canonical`, los dos idiomas (`hreflang`), `og:*`, `twitter:card` y los datos para Google (schema.org `ProfilePage`). También pone el id en el `<main>` (`data-id`), el nombre en el `<h1>` y un resumen con la bio y los canales, que se ve mientras carga `contenido.js` (o sin JavaScript). Lo demás de la página no cambia, así que se sigue editando en `web/`.
- **Sin plantilla** (la carpeta no está montada): el servidor da una página mínima con la vista previa que manda a la ficha de `?id=`, y lo dice una vez en el registro.
- **Las fichas de `?id=…`** siguen funcionando para los enlaces viejos. Llevan `noindex`; al cargar, la barra cambia a la dirección propia para que eso sea lo que se copie y se comparta. Las fichas de canal se quedan con `?id=` y `noindex`.
- **Una dirección que no lleva a nadie** da 404 con la página de «no lo encontramos» y `noindex`. Si la base no contesta, 503 con la misma página, y `contenido.js` ofrece reintentar.
- **Las secciones** (Inicio, Novedades…) son estáticas y ya traían su vista previa; ahora llevan también `og:site_name` y `twitter:card`.

**Filtros y búsqueda.** Novedades, Lo más visto y el Directorio llevan arriba un buscador y dos filas de botones: «Tipo de cuenta» (General, Televisión pública, Política y gobierno) y «Temas» (las etiquetas que el equipo enciende en el panel, que ya vienen en `/api/publico/directorio`). Solo se ofrecen los tipos y temas que llevan a algo de la lista que se ve; con uno solo, la fila no sale. Lo elegido queda en la dirección: `?q=`, `?tipo=politica`, `?etiqueta=<id>`.

- **Un tema lleva a un video** si lo lleva su canal, quien lo publicó o el medio donde salió.
- **La búsqueda** no distingue acentos ni mayúsculas, y cada palabra tiene que ser el principio de una palabra: «pere juan» encuentra a «Juan Pérez», pero «ana» no encuentra «Canal Once». Busca en nombres y títulos, la bio de los creadores, la descripción de los medios y el @ de los canales.
- **Todo se filtra en el navegador,** con lo que ya llegó. No hay ruta nueva en el servidor ni más consultas, y nunca se busca en YouTube: el directorio sigue siendo cerrado, como en la app.
- Sin resultados, se ofrece «Quitar los filtros» y, en el Directorio, las otras listas donde sí hay algo («Ver 1 en Medios»).

**Google Play en cada página.** En la computadora va en el menú. En el teléfono el menú es la barra de abajo, así que cada sección y cada ficha termina con el bloque de la app (`.solo-telefono`).

**Diseño para el público mayor.** Letra base de 19 px y 22 px con «Letra grande». Contraste de 7:1 o más en el texto. Objetivos de 48 px o más. En el teléfono, el menú pasa a una barra fija abajo, con palabras y sin iconos, igual que la app.

## Ambientes

`sitio.js` decide a qué servidor preguntar según el dominio:

| Dominio del sitio | Servidor | Rama |
| --- | --- | --- |
| `localhost` | `http://localhost:8080` | la tuya |
| `testweb.vocesdeizquierda.com` | `https://testapp.vocesdeizquierda.com` | `testing` |
| `vocesdeizquierda.com` | `https://leftapp.vocesdeizquierda.com` | `master` |

En local y en testing, una franja arriba avisa que las cifras no son las reales. El dominio del sitio tiene que estar en `CORS_ORIGENES_PUBLICO` del servidor que lee, o el navegador no puede leer la API.

**Probar en local:** levanta el servidor (`./local.sh`) y sirve el sitio en el puerto 5173 (el 5000 es del panel) con `python3 scripts/sitio-local.py`. Abre `http://localhost:5173`. Ese puerto ya está en `CORS_ORIGENES_PUBLICO` de `.env.local.example`. El script pasa al servidor las fichas con dirección propia y `/sitemap.xml`, igual que Apache; con `python3 -m http.server 5173 -d web` solo funcionan las fichas de `?id=`. En local el servidor lee las plantillas de `web/` del repositorio (`SITIO_CARPETA_HOST=../web`).

## Despliegue

El sitio son archivos estáticos que Apache sirve desde un clon del repositorio en el VPS. **Lo actualiza el pipeline**: con un push a `testing` o a `master` que toque `web/`, `admin/`, `scripts/vps/instalar-web.sh` o `scripts/actualizar-sitio.sh`, el trabajo «Desplegar al VPS» corre `scripts/actualizar-sitio.sh` después del servidor (ver «El sitio en el pipeline», abajo). Lo único que no es estático son las fichas con dirección propia y `/sitemap.xml`: Apache se las pide al servidor del mismo ambiente en `127.0.0.1` (producción, puerto 8080; testing, 8081). Esas reglas las escribe `instalar-web.sh` en `/etc/apache2/sitio/<dominio>.conf` y las agrega a los vhost que ya existían.

- **Producción:** `/opt/vocesleft/web`, el mismo clon del panel, en `master`. El pipeline lo actualiza con cada push a `master` que toque el sitio o el panel; a mano: `git -C /opt/vocesleft pull`.
- **Testing:** un clon aparte en `/opt/vocesleft-web-test`, en la rama `testing`. Así lo que se prueba ahí no llega a vocesdeizquierda.com. Va con `X-Robots-Tag: noindex` para que Google no lo indexe. Para crearlo la primera vez, apunta el registro A de `testweb.vocesdeizquierda.com` al VPS y corre:

```
DOMINIO_WEB=testweb.vocesdeizquierda.com APP_DIR=/opt/vocesleft-web-test \
RAMA_WEB=testing bash /opt/vocesleft/scripts/vps/instalar-web.sh
```

El pipeline lo actualiza con cada push a `testing` que toque el sitio y, si todavía no existe, lo crea. A mano: `git -C /opt/vocesleft-web-test pull`.

**El sitio en el pipeline.** El trabajo «Ver qué cambió» compara con el push anterior y decide dos cosas: si hay que probar, construir y desplegar el servidor (cambió `relay-server/`, `deploy-vps.sh` o el `Makefile`) y si hay que actualizar el sitio y el panel. Un cambio solo de `web/` no compila nada: va directo a «Desplegar al VPS», que solo actualiza el sitio. Cuando cambian los dos, primero va el servidor y después el sitio, en el mismo trabajo, así que en producción se aprueba una sola vez. Si las pruebas del servidor fallan, el sitio tampoco se actualiza, porque el sitio nuevo puede necesitar el servidor nuevo. Una ejecución manual (`test` o `prod`) actualiza los dos.

`scripts/actualizar-sitio.sh` entra por SSH con las mismas variables que `deploy-vps.sh` y:

1. trae lo último de la rama con `git merge --ff-only`. **Se detiene sin tocar nada** si el clon está en otra rama, si tiene archivos del repositorio cambiados a mano (los `.env` no cuentan) o si tiene commits que no están en GitHub. El error dice qué pasó; se arregla a mano y se vuelve a lanzar.
2. corre `instalar-web.sh` de ese mismo clon, que deja al día las reglas de Apache y lo recarga.
3. comprueba que `/` y `/sitemap.xml` respondan 200 por HTTPS en el propio VPS. Si no, el trabajo falla con la ruta a revisar.

En producción el clon también sirve `/admin`: un push a `master` que cambie el panel lo actualiza sin `git pull` a mano.

**Cuidado al pasar a `master`.** En cuanto el cambio llega al clon de producción, `/` deja de ser la presentación de la app y pasa a ser el dashboard. Con el hito 3 las secciones ya tienen contenido; antes de pasarlo, revisa que `CORS_ORIGENES_PUBLICO` de producción incluya `https://vocesdeizquierda.com` y `https://www.vocesdeizquierda.com`.

**El hito 5, en orden.** El sitio necesita el servidor nuevo para las fichas; el pipeline ya los despliega en ese orden. Después de subirlo a `testing`:

1. Prueba que `https://testweb.vocesdeizquierda.com/sitemap.xml` liste las fichas y que una ficha (`/creador/<nombre>`) traiga su título en el código de la página (`curl -s <dirección> | grep og:title`).
2. Si el pipeline creó el clon de testing por primera vez, reinicia el servidor de testing como dice su aviso, para que vea las páginas del sitio.

## Compartir y Google

**Probar la vista previa.** Pega la dirección de una ficha en el [depurador de Facebook](https://developers.facebook.com/tools/debug/): muestra la foto, el título y la descripción que verá quien reciba el enlace (WhatsApp usa las mismas etiquetas). Si cambias una foto, el mismo depurador tiene «Volver a extraer» para que Facebook y WhatsApp no se queden con la vieja. Para Google, la [prueba de resultados enriquecidos](https://search.google.com/test/rich-results) lee los datos de `ProfilePage`. Testweb lleva `noindex`, así que la prueba de Google hay que hacerla en producción.

**Alta en Search Console** (una vez, al pasar a producción):

1. En [Search Console](https://search.google.com/search-console), «Agregar propiedad» → **Dominio** → `vocesdeizquierda.com`. Así entran `www`, `http` y `https` en una sola.
2. Google da un registro TXT (`google-site-verification=…`). Agrégalo en el DNS del dominio, donde están los registros A, y pulsa «Verificar». Puede tardar unos minutos.
3. En «Sitemaps», agrega `https://vocesdeizquierda.com/sitemap.xml`. Se actualiza solo cuando el equipo agrega o quita a alguien: no hay que volver a mandarlo.
4. Para que una ficha nueva aparezca antes, «Inspección de URLs» → pega la dirección → «Solicitar indexación».

No des de alta testweb: lleva `noindex` a propósito.

**Para los anuncios.** Quien no puede instalar la app (iPhone, computadora) ya tiene a dónde ir: una campaña puede llevar a la ficha de un creador (`/creador/<nombre>`) o al Inicio. Los enlaces se pueden marcar con `?utm_source=…`: las fichas los ignoran y la dirección canónica no los lleva.
