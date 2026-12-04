[← Inicio](README.md)

# Sitio vocesdeizquierda.com

El sitio muestra en la web lo que tiene la app: Novedades, En vivo, Lo más visto y el Directorio. No pide cuenta y no reproduce videos: cada video abre YouTube. Lee la API pública del servidor (`/api/publico/**`, ver [Seguridad](seguridad.md#api-pública-del-sitio)). Son archivos estáticos en `web/`, en HTML y JS sin framework, igual que el panel.

Se construye por hitos según el plan del dashboard. Hito 2 (esqueleto): menú, páginas, ajustes de lectura, idiomas y las cifras del Inicio. Hito 3 (contenido): las cuatro secciones con datos y las fichas de creador, medio y canal. Hito 4 (dashboard): las tarjetas del Inicio, los filtros por tipo de cuenta y por tema, y la búsqueda.

## Páginas

| Español | Inglés | Qué es |
| --- | --- | --- |
| `/` | `/en/` | Inicio: buscador, tarjetas de En vivo ahora (se revisa cada minuto), Lo último publicado y Lo más visto de la semana, cifras (`/api/publico/totales`) y accesos a las secciones |
| `/novedades/` | `/en/whats-new/` | Lo último publicado (los 60 más recientes, de 30 en 30 con «Mostrar más»), con duración y vistas. Botones «Videos» y «Videos cortos» (`?ver=cortos`); el de cortos no sale si el equipo los apagó. Con filtros |
| `/en-vivo/` | `/en/live/` | Quién transmite ahora, en el orden del servidor: General, Televisión pública y Política y gobierno. Se revisa solo cada minuto |
| `/lo-mas-visto/` | `/en/most-viewed/` | Los 30 más vistos con su puesto: «Hoy» (24 horas) o «Esta semana» (`?periodo=semana`). Sin cortos. Con filtros; cada video conserva su puesto de la lista completa |
| `/directorio/` | `/en/directory/` | Canales de YouTube, Creadores y Medios (`?lista=creadores`, `?lista=medios`), cada lista por grupo. Cada fila lleva a su ficha. Con filtros. Si llega con `?q=` del Inicio y sin `?lista=`, abre la primera lista donde hay algo |
| `/creador/?id=…` | `/en/creator/?id=…` | Ficha de un creador: canal principal, últimos videos, otros canales, redes y medios |
| `/medio/?id=…` | `/en/outlet/?id=…` | Ficha de un medio: últimos videos, sus creadores y sus canales |
| `/canal/?id=…` | `/en/channel/?id=…` | Ficha de un canal de YouTube: de quién es, últimos videos y quién sale en él |
| `/la-app/` | `/en/the-app/` | La presentación de la app, que antes estaba en `/` |
| `/privacidad/`, `/condiciones/`, `/contacto/` | `/en/privacy/`, `/en/terms/`, `/en/contact/` | Sin cambio: Google Play enlaza la política de privacidad |
| `/app-ads.txt` | | Sin cambio, en la raíz: lo lee AdMob |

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

**Fichas y botones de YouTube.** Cada canal de YouTube lleva «Ver en YouTube» (su página) y «Suscribirme en YouTube», que abre el canal con `?sub_confirmation=1` para que YouTube pregunte si quiere suscribirse. Las demás redes llevan un solo botón que dice qué hay ahí («Ver fotos y reels»), como en la app. Las fichas tienen `noindex` y no tienen `canonical`: hasta el hito 5 su dirección es `?id=…` y no sirve para buscadores. El cambio de idioma conserva el `?id=`.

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

**Cuidado al pasar a `master`.** En cuanto el cambio llega al clon de producción, `/` deja de ser la presentación de la app y pasa a ser el dashboard. Con el hito 3 las secciones ya tienen contenido; antes de pasarlo, revisa que `CORS_ORIGENES_PUBLICO` de producción incluya `https://vocesdeizquierda.com` y `https://www.vocesdeizquierda.com`.
