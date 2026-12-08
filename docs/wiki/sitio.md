[← Inicio](README.md)

# Sitio vocesdeizquierda.com

El sitio muestra en la web lo que tiene la app: Novedades, En vivo, Lo más visto y el Directorio. Para leerlo no hace falta cuenta. Los videos de YouTube se reproducen dentro del sitio, con el reproductor oficial de YouTube (ver [Reproductor](#reproductor-los-videos-dentro-del-sitio)); los que el equipo movió a otra plataforma se abren allá. Quien quiera puede entrar con su cuenta de Google (la misma de la app) para seguir a creadores desde el sitio (hito 6, ver [Cuentas en el sitio](#cuentas-en-el-sitio-hito-6)). Lee la API pública del servidor (`/api/publico/**`, ver [Seguridad](seguridad.md#api-pública-del-sitio)). Son archivos estáticos en `web/`, en HTML y JS sin framework, igual que el panel.

Se construye por hitos según el plan del dashboard. Hito 2 (esqueleto): menú, páginas, ajustes de lectura, idiomas y las cifras del Inicio. Hito 3 (contenido): las cuatro secciones con datos y las fichas de creador, medio y canal. Hito 4 (dashboard): las tarjetas del Inicio, los filtros por tipo de cuenta y por tema, y la búsqueda. Hito 5 (compartir y Google): direcciones propias para creadores y medios, vista previa al compartir, mapa del sitio y Search Console. Hito 6 (cuentas): entrar con Google, seguir desde las fichas, «Ya lo viste» y la página «Mi cuenta». Hito 7 (producción): [visitas sin cookies](#visitas-hito-7), [reglas de la API de YouTube](#reglas-de-la-api-de-youtube-hito-7) y [el paso a producción](#producción-hito-7).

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
| `/mi-cuenta/` | `/en/my-account/` | Entrar con Google; con la sesión abierta: lo nuevo de quien sigue, a quién sigue, salir y borrar la cuenta. `noindex`, fuera del mapa del sitio. Ver [Cuentas en el sitio](#cuentas-en-el-sitio-hito-6) |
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
| `cuenta.js` | La cuenta (hito 6): «Mi cuenta», el botón «Seguir» en el lugar que deja `contenido.js` en cada ficha (`data-seguir`), «Ya lo viste» en los videos (`data-video`) y apuntar un video al abrirlo. Con la sesión abierta, «Lo que sigues» en la barra y la tarjeta «Lo nuevo de quien sigues» del Inicio (ver [Lo que sigues](#lo-que-sigues-en-la-barra-y-el-inicio)). Habla con `/api/web` con la cookie de la sesión y el token de App Check. Arriba lleva la configuración: el client_id de Google y la app web de Firebase con su llave de reCAPTCHA |
| `reproductor.js` | Reproduce los videos de YouTube dentro del sitio, en una ventana encima de la página. Va en las páginas del dashboard, después de `cuenta.js`. Ver [Reproductor](#reproductor-los-videos-dentro-del-sitio) |
| `visita.js` | Cuenta la visita a la página (hito 7). Va en todas, también en las que no son del dashboard. Ver [Visitas](#visitas-hito-7) |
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

## Cuentas en el sitio (hito 6)

Quien entra con Google en «Mi cuenta» usa **la misma cuenta que la app** (la de ese correo de Google). Ve a quién sigue, sigue o deja de seguir desde las fichas, y los videos que ya abrió llevan «✓ Ya lo viste». A quien siga desde el sitio, la app le avisa: la app se suscribe a los temas de FCM al leer el perfil, la próxima vez que se abra. Si esa persona usa la app como invitada (sin «Guardar con Google»), al entrar en el sitio se crea una cuenta nueva; cuando en la app toque «Guardar con Google» con ese correo, la app se pasa a esa cuenta y suma lo que tenía, como al cambiar de teléfono. La página se lo explica la primera vez.

### Lo que sigues, en la barra y el Inicio

Con la sesión abierta, el sitio se acomoda a quien entró:

- **Barra de la izquierda** (en la computadora), debajo de las secciones: «Lo que sigues», con la foto y el nombre de cada creador, medio o canal que sigue. Primero quien publicó más reciente; quien no sale entre lo último publicado, después y por nombre. Una insignia dice cuántos videos suyos de los últimos 7 días todavía no abre (sin cortos; los que ya abrió no cuentan). Caben 15; con más, el enlace dice «Ver los N en Mi cuenta». La ficha que se está viendo queda marcada.
- **Inicio:** la tarjeta «Lo nuevo de quien sigues» va arriba de todas, a todo lo ancho, con los últimos 6 videos de quien sigue. Si todavía no sigue a nadie, dice cómo seguir y lleva al Directorio.
- **En el teléfono** la barra es la de abajo y la lista no cabe: la oculta `sitio.css`, y queda la tarjeta del Inicio.

Sale de lo mismo que ya pide el Inicio (`novedades?limite=60` y `directorio`), una sola vez por página (`Voces.compartido` en `sitio.js`), así que el servidor no tiene rutas nuevas. Por eso cuenta solo entre los últimos 60 videos publicados: alguien que publicó hace días puede salir sin insignia aunque tenga algo sin ver. La lógica está en `Formatos.loQueSigo`, con pruebas en `formatos.test.js`. Al salir de la cuenta, la lista y la tarjeta se quitan; al seguir o dejar de seguir en una ficha, la lista se pone al día.

**Qué carga y qué guarda.** Quien solo lee el sitio no carga nada de Google ni de reCAPTCHA: `cuenta.js` solo los pide en «Mi cuenta» o si el navegador ya entró (marca `voces.cuenta` en `localStorage`). La sesión va en una cookie `HttpOnly` que pone el servidor: el JavaScript del sitio no la puede leer. Desde el sitio no se guardan la IP ni el navegador con la cuenta. La política de privacidad lo explica en `#cuenta-en-el-sitio`.

**Cómo funciona por dentro** (detalle en [Seguridad](seguridad.md#cuenta-en-el-sitio)):

- El botón es el de Google Identity Services, con el mismo `GOOGLE_CLIENT_ID` del panel y de la app. Su token va a `POST /api/web/entrar`, que busca la cuenta por el `sub` de Google o la crea, y contesta con la cookie `voces_web` (30 días, `Path=/api/web`, `SameSite=Strict`).
- Cada petición a `/api/web` lleva el token de **App Check** de la app web de Firebase, con reCAPTCHA Enterprise (invisible: no pide resolver nada). El panel decide en *Apps → Llave de la app → App Check del sitio* si se apaga, solo se avisa o se exige.
- Al abrir un video, `cuenta.js` lo apunta con `PUT /api/web/vistos/{id}`. Como la página se va a YouTube, también lo guarda en el navegador (`voces.vistos`) hasta que el servidor contesta; lo que no llegó se manda con `POST /api/web/vistos` en la siguiente página.
- «Borrar mi cuenta» (`DELETE /api/web/cuenta`) la borra completa, también en la app, igual que desde la app.

### Ponerlo en marcha (una vez)

Hasta completar esto, el sitio no manda App Check: deja **App Check del sitio** en «Apagado» o «Solo avisar».

1. **Orígenes de Google.** [Google Cloud](https://console.cloud.google.com/apis/credentials) → proyecto `445243795956` → *Credenciales* → el cliente OAuth **web** (`445243795956-jso91c84…`) → *Orígenes autorizados de JavaScript*: agrega `https://vocesdeizquierda.com`, `https://www.vocesdeizquierda.com`, `https://testweb.vocesdeizquierda.com`, y para probar en local `http://localhost` y `http://localhost:5173`. Sin esto, el botón de Google dice que el origen no está permitido.
2. **App web en Firebase.** [Firebase](https://console.firebase.google.com) → proyecto `vocesdeizquierda-app` (`1025901070678`) → ⚙ *Configuración del proyecto* → *Tus apps* → *Agregar app* → Web (nómbrala «Sitio», sin Hosting). Copia `apiKey` y `appId` (`1:1025901070678:web:…`). El código que muestra Firebase no se pega en ningún lado, y **no** se usa `getAnalytics`: el sitio cuenta sus visitas con el servidor (ver [Visitas](#visitas-hito-7)).
3. **Llave de reCAPTCHA Enterprise.** Google Cloud del proyecto de Firebase (`vocesdeizquierda-app`, no el `445243795956`) → busca «reCAPTCHA» arriba y abre **Fraud Defense** (*Página del producto · Seguridad*; no las fichas de Marketplace), activa la API si lo pide → *Crear clave* → nombre `Sitio`, tipo **Web**, dominios `vocesdeizquierda.com`, `www.vocesdeizquierda.com` y `testweb.vocesdeizquierda.com`, **sin** desafío de casilla. No pongas `localhost`: en local se usa un token de depuración (abajo). Copia la clave del sitio.
4. **Registrar en App Check.** Firebase → *App Check* → *Apps* → la app web «Sitio» → **reCAPTCHA Enterprise** → pega la clave del sitio. Deja el umbral en 0.5. Como con Android, **no** pulses «Aplicar» en las tarjetas de productos de Firebase: lo comprueba nuestro servidor.
5. **`web/cuenta.js`** ya trae `FIREBASE.apiKey`, `FIREBASE.appId` (`1:1025901070678:web:3bffd0e36e68d8fe4b6ef7`) y `RECAPTCHA_ENTERPRISE` (la llave «Sitio», `6Lf6RkEu…`). Son públicos por diseño. Es la misma configuración para testing y producción; si un día se cambia la llave o la app, se cambian ahí.
6. **Servidor:** en el `.env` de testing y de producción, `APP_CHECK_WEB_APP=1:1025901070678:web:3bffd0e36e68d8fe4b6ef7`. No lo pongas en `APP_CHECK_APPS`: el servidor no arranca si está en los dos, para que un token del sitio nunca sirva en las rutas de la app. Revisa que `CORS_ORIGENES_PUBLICO` tenga los orígenes del sitio: ahora también deciden quién puede usar `/api/web`.
7. **Panel → Apps → Llave de la app → App Check del sitio:** «Solo avisar» unos días. Cuando casi todas salgan «Bien», «Exigir».

reCAPTCHA Enterprise da 10 000 evaluaciones al mes sin costo. App Check pide una al entrar y otra más o menos cada hora mientras la página sigue abierta con la sesión, y solo para quien entró con su cuenta.

**Probar en local.** Con `./local.sh` (su `.env.local` trae `WEB_COOKIE_SEGURA=false`, porque en local el servidor habla `http`) y `python3 scripts/sitio-local.py`, abre `http://localhost:5173/mi-cuenta/`. El sitio en `localhost:5173` y el servidor en `localhost:8080` son el mismo sitio para el navegador, así que la cookie viaja. Si llenaste el paso 5, la consola del navegador escribe un token de depuración de App Check: dalo de alta en Firebase → *App Check* → la app «Sitio» → ⋮ → *Administrar tokens de depuración*.

**Al desplegar el hito 6.** Primero el servidor (trae `/api/web` y los cambios del panel), después el sitio; el pipeline ya los lleva en ese orden. Antes, agrega `APP_CHECK_WEB_APP` al `.env` de cada ambiente si ya tienes el paso 2; sin ella, la cuenta del sitio funciona y el App Check del sitio sale «Sin configurar en el servidor».

## Reproductor: los videos dentro del sitio

Al tocar un video de YouTube (la miniatura, «Ver el video» o una fila), `reproductor.js` lo reproduce en una ventana encima de la página, con el reproductor oficial de YouTube. La persona no sale del sitio ni pierde dónde iba.

- **Cerrar:** con «✕ Cerrar», con Esc, tocando fuera o con «Atrás» del navegador o del teléfono (la ventana deja una entrada en el historial para eso). Al cerrarla el video se detiene.
- **Cortos:** van en vertical (la tarjeta lleva `data-corto`). En el teléfono la ventana ocupa toda la pantalla.
- **«Abrir en YouTube ↗»:** cada tarjeta lleva este enlace debajo de «Ver el video». Abre el video en YouTube en otra pestaña (`target="_blank"`, `rel="noopener"`) y Voces se queda abierto donde estaba. También apunta «Ya lo viste». Para quien prefiere ver en YouTube (por la cuenta, los comentarios o la calidad).
- **Todo lo que sale del sitio abre en otra pestaña:** «Ver en YouTube» y «Suscribirme en YouTube» de las fichas, los botones de otras redes y los videos que el equipo movió a otra plataforma. Su etiqueta para lectores de pantalla termina en «(se abre en otra pestaña)». `reproductor.js` no toca los enlaces con `target="_blank"`.
- **Qué no se reproduce aquí:** un video que el equipo movió a otra plataforma se abre allá. Ctrl/⌘ + clic, Mayús + clic o el botón del medio abren YouTube en otra pestaña. En navegadores sin `<dialog>`, «Ver el video» abre YouTube como antes.
- **Si un canal no deja ver sus videos fuera de YouTube**, el reproductor lo dice; debajo está «Abrir en YouTube».
- **«Ya lo viste»** se apunta al tocar el video (`cuenta.js`, igual que antes) y la insignia de «Lo que sigues» baja en ese momento.
- **Privacidad:** hasta que se toca un video no se carga nada de YouTube, aparte de las miniaturas. El reproductor va por `youtube-nocookie.com` (el modo de privacidad mejorada de YouTube); al reproducir, Google recibe la IP y puede guardar cookies. La política de privacidad lo explica en `#reproductor` (`#player` en inglés) y las condiciones dicen que al reproducir aplican también las de YouTube.
- Las vistas desde el sitio cuentan en YouTube como vistas del video, igual que las de cualquier reproductor incrustado.

## Visitas (hito 7)

El sitio cuenta sus visitas con el propio servidor, sin cookies ni herramientas de otras empresas (nada de Google Analytics). Se ven en el panel, sección **Sitio**.

**Cómo llega una visita.** Cada página carga `visita.js`, que pide `GET /api/publico/visita?p=<página>&r=<de dónde venía>&u=<utm_source>` al servidor del mismo ambiente. No manda nada si el navegador pide no ser rastreado («No rastrear» o GPC) ni si la página se está cargando por adelantado. Si falla (sin red, mantenimiento), no se cuenta y ya.

**Qué se guarda** (`visitas/ReglasDeVisitas`, `visitas/CuentaDeVisitas`): solo totales por día en la tabla `visitas_del_sitio` (V31), en hora de Hermosillo:

| Tipo | Qué cuenta |
| --- | --- |
| `vistas` | Páginas abiertas |
| `visitantes` | Personas distintas en el día |
| `pagina` | Por página: las secciones y cada ficha con dirección propia (`/creador/juan-perez`). Lo que no es del sitio cuenta como «otra»; más de 2000 páginas distintas en un día también |
| `origen` | De dónde llegó, solo al entrar desde fuera: un nombre de una lista cerrada (google, facebook, whatsapp, x, youtube…), «otro sitio», «directo» o «campaña: …» si el enlace trae `?utm_source=`. Nunca la dirección de la página anterior |
| `dispositivo` | android, iphone (también iPad), computadora u otro; una vez por persona en el día |
| `idioma` | es o en, por página |

**Lo que no se guarda.** Ni la IP ni el navegador. Para contar personas distintas, el servidor los mezcla con una sal de 32 bytes al azar (SHA-256) y apunta el resultado solo en memoria; al cambiar de día se tiran la sal y los números, así que no se puede volver a la IP ni seguir a nadie de un día a otro. No cuenta bots ni las vistas previas de WhatsApp, Facebook o Telegram (`ReglasDeVisitas.esBot`, que usa `acceso/DetectorDeBots`).

**Cosas a saber al leer las cifras.**

- WhatsApp casi nunca dice de dónde viene: esas visitas salen como «directo». Para medir un enlace (una campaña, un grupo), agrégale `?utm_source=nombre`. Las fichas lo ignoran y la dirección canónica no lo lleva.
- «Personas» en un periodo es la suma de cada día: quien vuelve otro día cuenta otra vez.
- Al reiniciar el servidor se pierden el último minuto y las huellas del día: quien vuelva ese día cuenta como persona nueva.
- Las visitas de testweb se cuentan en el servidor de testing, aparte.
- Lo que se guarda cada minuto se suma a la base; si la base falla, se reintenta en el siguiente. Los totales de hace más de 400 días se borran solos.

La política de privacidad lo explica en `#visitas` (`#visits` en inglés).

## Reglas de la API de YouTube (hito 7)

El sitio y la app muestran datos de la Data API de YouTube sin la autorización de nadie (títulos, miniaturas, vistas). Las [Developer Policies](https://developers.google.com/youtube/terms/developer-policies) piden, entre otras cosas:

| Regla | Cómo se cumple |
| --- | --- |
| III.A.1: enlazar los Términos de YouTube y decir que usar el servicio implica aceptarlos | El pie de cada página del dashboard enlaza los Términos de YouTube. Condiciones (es y en) dice que usar la app **o el sitio** obliga a aceptarlos |
| III.A.2: política de privacidad que diga que se usan los Servicios de API de YouTube, enlace la de Google y explique cookies y datos | Privacidad (es y en), «YouTube y Google» y «Este sitio web» |
| III.E.4: no guardar más de 30 días, sin volver a pedirlos, lo que se obtuvo sin autorización (las estadísticas incluidas) | `CifrasDeVideos` vuelve a pedir **cada video** a los 25 días: vistas, «me gusta», título, descripción y miniatura. El que YouTube ya no tiene pierde sus cifras y se marca retirado. Si eso no pudo correr, la app y el sitio no enseñan vistas de más de 30 días (`Publicacion.vistasVigentes`). Los nombres de canal se vuelven a pedir cada 7 días (`TitulosDeCanales`) |
| III.E.4.e y f: datos al día | Los videos de la última semana, cada 20 minutos; «En vivo», cada 2 |
| III.F.2: dejar claro que el contenido viene de YouTube | El pie: «Los videos, sus miniaturas y sus vistas vienen de YouTube», con enlace. Los videos se ven en el reproductor de YouTube, con su marca, y debajo va «Abrir en YouTube». Cada canal abre YouTube con «Ver en YouTube» |
| Reproductor incrustado ([funciones mínimas](https://developers.google.com/youtube/terms/required-minimum-functionality)) | El reproductor oficial sin tapar ni cambiar (nada encima del video), mucho más grande que el mínimo de 200 × 200, y solo empieza al tocar un video. La página manda su dirección a YouTube (`referrerpolicy` y la `Referrer-Policy` de Apache, `strict-origin-when-cross-origin`): sin ella, YouTube contesta con el «Error 153». `revisar-produccion.sh` lo comprueba |
| III.E.4.h: no inventar métricas a partir de las de YouTube | Lo más visto ordena por las vistas de YouTube tal cual. Los totales del Inicio cuentan el directorio propio, no cifras de YouTube |

**Al desplegarlo por primera vez,** los videos viejos tienen cifras de hace meses: la pasada de cada 20 minutos los pide primero (500 por pasada, 10 unidades). Con 5000 videos, en unas tres horas quedan al día, por unas 100 unidades de cuota. Mientras tanto la app y el sitio no enseñan las vistas viejas.

**Lo que queda por decidir.** De los videos retirados se conservan el título y la miniatura de cuando estaban en YouTube, sin mostrarse en ningún lado. Si en una auditoría de YouTube lo piden, hay que borrarlos o vaciarlos.

## Producción (hito 7)

Pasar el sitio a vocesdeizquierda.com es fusionar `testing` en `master`: el pipeline despliega el servidor y después el sitio, con una sola aprobación (ver «El sitio en el pipeline», arriba). El hito 7 sube el servidor a **1.0.24**, así que al llegar a `master` es un lanzamiento: el pipeline crea el tag `v1.0.24` cuando producción queda sana (ver [Pipeline](pipeline.md)).

**Antes del PR a `master`:**

1. En testing: `DOMINIO=testweb.vocesdeizquierda.com API=testapp.vocesdeizquierda.com bash scripts/revisar-produccion.sh` debe decir «Todo bien», y el panel de testing → **Sitio** debe enseñar tus propias visitas.
2. En el VPS, `/opt/vocesleft/relay-server/.env.prod`:
   - `CORS_ORIGENES_PUBLICO` con `https://vocesdeizquierda.com` y `https://www.vocesdeizquierda.com`. Sin ellos, el sitio sale sin datos.
   - `APP_CHECK_WEB_APP=1:1025901070678:web:3bffd0e36e68d8fe4b6ef7`, para «Mi cuenta» (hito 6). Sin ella la cuenta funciona y App Check sale «Sin configurar».
3. En Google Cloud, el cliente OAuth web ya debe tener los orígenes `https://vocesdeizquierda.com` y `https://www.vocesdeizquierda.com` (hito 6, paso 1), y la llave de reCAPTCHA los dos dominios (paso 3).
4. Panel de producción → *Apps → Llave de la app → App Check del sitio*: «Solo avisar» los primeros días.

**Después del despliegue:**

1. `bash scripts/revisar-produccion.sh` desde tu computadora: HTTPS, `www`, las páginas que no pueden faltar (`/la-app/`, `/privacidad/`, `app-ads.txt`…), la atribución a YouTube, las fichas, el mapa del sitio, CORS desde los dos orígenes y el contador de visitas. Sale con 1 si algo falla y dice qué arreglar.
2. Si dice que falta HSTS, corre en el VPS `bash /opt/vocesleft/scripts/vps/instalar-web.sh`: desde el hito 7 pone `Strict-Transport-Security` en el sitio.
3. Alta en Search Console (ver «Compartir y Google», abajo) y el mapa del sitio.
4. Revisa el panel → **Sitio** al día siguiente.

**Volver atrás.** Si algo falla en producción, revierte en `master` el merge del PR (`git revert -m 1 <merge>`) y súbelo: el pipeline deja el servidor y el sitio como estaban. La tabla de V31 se queda (es aditiva y la versión anterior no la toca). Google Play enlaza `/privacidad/` y AdMob lee `/app-ads.txt`: las dos siguen en su lugar en cualquier versión.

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

1. trae lo último de la rama con `git merge --ff-only`. **Se detiene sin tocar nada** si tiene archivos del repositorio cambiados a mano (los `.env` y `runtime/` no cuentan) o commits que no están en GitHub. El error dice qué pasó; se arregla a mano y se vuelve a lanzar. Si el clon quedó en otra rama o en un commit suelto (alguien hizo un `checkout` a mano) pero no tiene nada de eso, se pasa solo a su rama y lo deja como aviso amarillo en el pipeline: así pasó en diciembre de 2026, cuando el clon de producción estaba en `development`.
2. corre `instalar-web.sh` de ese mismo clon, que deja al día las reglas de Apache y lo recarga.
3. comprueba que `/` y `/sitemap.xml` respondan 200 por HTTPS en el propio VPS. Si no, el trabajo falla con la ruta a revisar.

En producción el clon también sirve `/admin`: un push a `master` que cambie el panel lo actualiza sin `git pull` a mano.

**Cuidado al pasar a `master`.** En cuanto el cambio llega al clon de producción, `/` deja de ser la presentación de la app y pasa a ser el dashboard. La lista completa está en [Producción](#producción-hito-7).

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
