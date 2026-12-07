package com.voces.backend.youtube;

import com.fasterxml.jackson.databind.JsonNode;
import com.voces.backend.config.RelayProperties;
import com.voces.backend.modelo.Dtos;
import com.voces.backend.modelo.Publicacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Cliente de la Data API v3.
 *
 * Regla de oro de cuota: nunca usamos search.list, que cuesta 100 unidades por
 * llamada y agotaría el presupuesto diario de 10.000 en cien peticiones.
 * videos.list y channels.list cuestan 1 unidad cada una, y siempre las
 * invocamos con un ID que ya conocemos porque nos lo dio WebSub gratis.
 *
 * Ese desacoplamiento —detección gratis por WebSub, enriquecimiento de 1
 * unidad por ID conocido— es lo que convierte 10.000 unidades diarias en una
 * barrera prácticamente inalcanzable.
 */
@Service
public class YouTubeClient {

    private static final Logger log = LoggerFactory.getLogger(YouTubeClient.class);
    /** Lo que se espera a YouTube al preguntar si un video es un Short. */
    private static final Duration ESPERA_SHORT = Duration.ofSeconds(6);
    private static final List<String> TAMANOS_MINIATURA =
            List.of("maxres", "standard", "high", "medium", "default");

    private final RestClient http;
    private final RelayProperties config;

    private final String BASE;

    // El cliente compartido sigue las redirecciones, y aquí la redirección es
    // justo la respuesta: ver esShort().
    private final HttpClient sinRedirigir = HttpClient.newBuilder()
            .connectTimeout(ESPERA_SHORT)
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public YouTubeClient(RestClient http, RelayProperties config) {
        this.http = http;
        this.config = config;
        this.BASE = sinBarraFinal(config.youtube().apiBase());
    }

    private static String sinBarraFinal(String url) {
        String base = url.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return base;
    }

    // -------------------------------------------------------------------------
    // ¿Es un Short?
    // -------------------------------------------------------------------------

    /**
     * Le pregunta a YouTube si un video es un Short.
     *
     * La Data API no lo dice. Lo que sí lo dice es la dirección
     * youtube.com/shorts/ID: si el video es un Short, YouTube la sirve (200);
     * si es un video normal, redirige a su página de siempre (/watch). No
     * cuesta cuota y no se lee nada de la página: solo el código de respuesta.
     *
     * @return true o false si YouTube contestó con claridad; null si no se
     *         pudo saber (sin red, una respuesta inesperada). Quien llama
     *         decide entonces con la duración, que es lo que se hacía antes.
     */
    public Boolean esShort(String videoId) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(
                            config.youtube().urlShorts() + UriUtils.encodePathSegment(videoId, StandardCharsets.UTF_8)))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(ESPERA_SHORT)
                    .build();

            HttpResponse<Void> respuesta = sinRedirigir.send(peticion, HttpResponse.BodyHandlers.discarding());
            Boolean veredicto = veredicto(respuesta.statusCode(),
                    respuesta.headers().firstValue("location").orElse(null));

            if (veredicto == null) {
                log.warn("YouTube no dejó claro si {} es un Short (HTTP {})", videoId, respuesta.statusCode());
            }
            return veredicto;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.warn("No se pudo preguntar si {} es un Short: {}", videoId, e.getMessage());
            return null;
        }
    }

    /**
     * Lo que significa la respuesta de youtube.com/shorts/ID.
     *
     * Solo valen dos respuestas: la página servida, o una redirección a la
     * página normal del video. Cualquier otra cosa (una redirección a una
     * pantalla de consentimiento, un error) no dice nada del video.
     */
    static Boolean veredicto(int estado, String destino) {
        if (estado == 200) return true;
        if (estado >= 300 && estado < 400 && destino != null && destino.contains("/watch")) return false;
        return null;
    }

    /**
     * Video normal o corto, con todo lo que se sabe.
     *
     * @param porDuracion lo que dice la duración: "short" si dura tres minutos
     *                    o menos. Sirve para descartar: un video más largo no
     *                    puede ser un Short, y ni se pregunta.
     * @param directo     un directo o un estreno nunca es un Short, dure lo que dure
     * @param esShort     lo que contestó YouTube, o null si no se pudo saber
     */
    public static String tipoDe(String porDuracion, String directo, Boolean esShort) {
        if (directo != null && !"no".equals(directo)) return "video";
        if (!"short".equals(porDuracion)) return "video";
        // Dura poco. Si YouTube dijo que es un video normal, lo es; si dijo
        // que es un Short o no contestó, se queda como corto.
        return Boolean.FALSE.equals(esShort) ? "video" : "short";
    }

    public record DetalleDeVideo(
            String videoId,
            String titulo,
            String descripcion,
            String channelId,
            String channelTitle,
            String miniatura,
            String publicado,
            String duracion,
            boolean enVivo,
            String tipo,
            /** no | programado | en_vivo | terminado. Ver Publicacion.DIRECTO_*. */
            String directo,
            /** Las cifras públicas. Null si el canal las oculta (los "me gusta", sobre todo). */
            Long vistas,
            Long meGusta,
            Long comentarios,
            /** Cuántos lo ven en este momento. Solo mientras un directo está al aire. */
            Long espectadores
    ) {

        /**
         * Le pone al video sus cifras de ahora y apunta cuándo se leyeron.
         *
         * Un dato que YouTube no da (el canal oculta los "me gusta") queda
         * vacío; no se conserva el de antes, que ya no sería cierto.
         */
        public void copiarCifras(Publicacion p, Instant ahora) {
            p.setVistas(vistas);
            p.setMeGusta(meGusta);
            p.setComentarios(comentarios);
            p.setEspectadores("en_vivo".equals(directo) ? espectadores : null);
            p.setCifrasEn(ahora);
        }

        /**
         * Le pone al video el título, la descripción y la miniatura que tiene
         * ahora en YouTube. Las reglas de la API no dejan guardarlos más de
         * 30 días sin volver a pedirlos (ver directorio/CifrasDeVideos), y si
         * el canal cambió el título, así se ve el nuevo.
         *
         * Lo que YouTube no manda no se toca: sin título en la respuesta queda
         * el de siempre, y sin miniatura, la que había.
         */
        public void copiarDatos(Publicacion p) {
            if (titulo != null && !titulo.isBlank() && !SIN_TITULO.equals(titulo)) p.setTitulo(titulo);
            if (descripcion != null) p.setDescripcion(descripcion.isEmpty() ? null : descripcion);
            if (miniatura != null) p.setMiniaturaUrl(miniatura);
        }
    }

    /** El título que se pone cuando YouTube no manda ninguno. */
    static final String SIN_TITULO = "Video nuevo";

    /**
     * Lo que se le pide a videos.list. Pedir más partes no cuesta más: la
     * llamada vale 1 unidad pida lo que pida, así que las cifras (statistics)
     * vienen siempre, también al llegar un video o al vigilar un directo.
     */
    static final String PARTES = "snippet,liveStreamingDetails,contentDetails,statistics";

    /**
     * Metadatos completos de un video. Coste: 1 unidad.
     *
     * Este paso es obligatorio: con lo que trae el XML de WebSub no se puede
     * armar una notificación presentable.
     */
    public DetalleDeVideo detallesDeVideo(String videoId) {
        JsonNode respuesta = pedir(BASE + "/videos"
                + "?part=" + PARTES
                + "&id=" + codificar(videoId)
                + "&key=" + config.youtube().apiKey());

        JsonNode item = primerItem(respuesta);
        if (item == null) {
            // Pasa cuando el video es privado, se borró en segundos o es un
            // Short todavía en proceso. No es un error.
            log.warn("videos.list no devolvió resultados para {}", videoId);
            return null;
        }

        return aDetalle(videoId, item);
    }

    /**
     * Estado actual de varios videos en una sola llamada. Coste: 1 unidad por
     * cada 50 IDs, que es lo que hace barato vigilar los directos.
     *
     * Devuelve null si la llamada falló, y un mapa (quizá vacío) si funcionó.
     * La diferencia importa: un video ausente en una respuesta correcta es un
     * video borrado o privado; un fallo de red no dice nada de ninguno.
     */
    public Map<String, DetalleDeVideo> detallesDeVideos(List<String> videoIds) {
        Map<String, DetalleDeVideo> detalles = new LinkedHashMap<>();

        for (int desde = 0; desde < videoIds.size(); desde += 50) {
            List<String> lote = videoIds.subList(desde, Math.min(desde + 50, videoIds.size()));

            JsonNode respuesta = pedir(BASE + "/videos"
                    + "?part=" + PARTES
                    + "&maxResults=50"
                    + "&id=" + codificar(String.join(",", lote))
                    + "&key=" + config.youtube().apiKey());

            if (respuesta == null) return null;

            JsonNode items = respuesta.get("items");
            if (items == null || !items.isArray()) continue;

            for (JsonNode item : items) {
                String id = texto(item, "id");
                if (id != null) detalles.put(id, aDetalle(id, item));
            }
        }
        return detalles;
    }

    /** Un item de videos.list. Sin red: se prueba con el JSON de la API. */
    static DetalleDeVideo aDetalle(String videoId, JsonNode item) {
        JsonNode snippet = item.get("snippet");
        JsonNode enVivo = item.get("liveStreamingDetails");
        String duracion = texto(item.path("contentDetails"), "duration");

        // liveStreamingDetails solo existe en directos y estrenos. Las marcas
        // de tiempo dicen en qué punto está: sin inicio real, aún no arranca;
        // con inicio y sin final, está al aire; con final, ya terminó.
        String directo;
        if (enVivo == null) directo = "no";
        else if (enVivo.has("actualEndTime")) directo = "terminado";
        else if (enVivo.has("actualStartTime")) directo = "en_vivo";
        else directo = "programado";

        JsonNode cifras = item.path("statistics");

        return new DetalleDeVideo(
                videoId,
                textoODefecto(snippet, "title", SIN_TITULO),
                recortar(texto(snippet, "description"), 1500),
                texto(snippet, "channelId"),
                texto(snippet, "channelTitle"),
                mejorMiniatura(snippet),
                texto(snippet, "publishedAt"),
                duracion,
                "en_vivo".equals(directo),
                esCorto(duracion) ? "short" : "video",
                directo,
                numero(cifras, "viewCount"),
                numero(cifras, "likeCount"),
                numero(cifras, "commentCount"),
                enVivo != null ? numero(enVivo, "concurrentViewers") : null
        );
    }

    /**
     * Una cifra de la API. YouTube las manda como texto ("12345"), y omite la
     * que el canal oculta: entonces es null, no cero.
     */
    static Long numero(JsonNode nodo, String campo) {
        if (nodo == null) return null;
        JsonNode valor = nodo.get(campo);
        if (valor == null || valor.isNull()) return null;
        if (valor.isNumber()) return valor.asLong();
        try {
            return Long.parseLong(valor.asText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Lo que dura un video en segundos, de "PT1H2M3S". Null si no se sabe. */
    public static Long segundos(String duracionIso) {
        if (duracionIso == null || duracionIso.isBlank()) return null;
        try {
            long s = Duration.parse(duracionIso).getSeconds();
            return s > 0 ? s : null;
        } catch (Exception e) {
            // Duration no entiende los días con fecha ("P1DT2H" sí; "P1W" no).
            return null;
        }
    }

    /** Datos públicos de un canal, para prellenar el formulario del panel. */
    public Dtos.DatosDeCanal detallesDeCanal(String channelId) {
        JsonNode respuesta = pedir(BASE + "/channels"
                + "?part=snippet,statistics"
                + "&id=" + codificar(channelId)
                + "&key=" + config.youtube().apiKey());

        JsonNode item = primerItem(respuesta);
        if (item == null) return null;

        JsonNode snippet = item.get("snippet");
        return new Dtos.DatosDeCanal(
                channelId,
                textoODefecto(snippet, "title", ""),
                recortar(texto(snippet, "description"), 800),
                mejorMiniatura(snippet),
                texto(snippet, "customUrl"),
                texto(item.path("statistics"), "subscriberCount")
        );
    }

    /**
     * El nombre en YouTube de cada canal. Coste: 1 unidad por cada 50 canales.
     *
     * @return channelId → nombre de los que YouTube conoce; los que no vienen
     *         no existen o son privados. null si la API no contestó: entonces
     *         no se sabe nada de ninguno.
     */
    public Map<String, String> titulosDeCanales(List<String> channelIds) {
        Map<String, String> titulos = new LinkedHashMap<>();

        for (int desde = 0; desde < channelIds.size(); desde += 50) {
            List<String> lote = channelIds.subList(desde, Math.min(desde + 50, channelIds.size()));

            JsonNode respuesta = pedir(BASE + "/channels"
                    + "?part=snippet"
                    + "&maxResults=50"
                    + "&id=" + codificar(String.join(",", lote))
                    + "&key=" + config.youtube().apiKey());

            if (respuesta == null) return null;

            JsonNode items = respuesta.get("items");
            if (items == null || !items.isArray()) continue;

            for (JsonNode item : items) {
                String id = texto(item, "id");
                String titulo = texto(item.path("snippet"), "title");
                if (id != null && titulo != null && !titulo.isBlank()) titulos.put(id, titulo.strip());
            }
        }
        return titulos;
    }

    /**
     * Resuelve un @handle a su channelId (UC...). Coste: 1 unidad.
     * WebSub exige el ID canónico; los handles no valen como hub.topic.
     */
    public String resolverHandle(String handle) {
        String limpio = handle.startsWith("@") ? handle.substring(1) : handle;

        JsonNode respuesta = pedir(BASE + "/channels"
                + "?part=id&forHandle=@" + codificar(limpio)
                + "&key=" + config.youtube().apiKey());

        JsonNode item = primerItem(respuesta);
        return item != null ? texto(item, "id") : null;
    }

    // -------------------------------------------------------------------------
    // En nombre del usuario
    // -------------------------------------------------------------------------

    /** Tope de subscriptions.list: 50 resultados por página. */
    static final int CANALES_POR_LLAMADA = 50;

    /** El token de Google del usuario no sirve: caducó, lo revocó o no trae el permiso. */
    public static class TokenRechazado extends RuntimeException {
        public TokenRechazado(String motivo) { super(motivo); }
    }

    /** YouTube no contestó o no quiso (cuota agotada, caída). No es culpa del usuario. */
    public static class FalloDeYouTube extends RuntimeException {
        public FalloDeYouTube(String motivo) { super(motivo); }
    }

    /**
     * De los canales dados, a cuáles está suscrita la cuenta dueña del token.
     * Coste: 1 unidad por cada 50 canales.
     *
     * Es la única llamada que no usa la API key sino el token de acceso del
     * propio usuario: sus suscripciones son privadas y YouTube solo las
     * entrega a quien él autorizó. La cuota, eso sí, sale del mismo proyecto.
     *
     * Preguntamos solo por los canales del directorio (forChannelId) en vez de
     * bajar la lista entera de suscripciones: cuesta menos y no pasa por
     * nuestras manos nada que no vayamos a usar.
     */
    public Set<String> suscripcionesDe(String tokenDeAcceso, Collection<String> canales) {
        List<String> pendientes = canales.stream().distinct().toList();
        Set<String> suscritos = new HashSet<>();

        for (int i = 0; i < pendientes.size(); i += CANALES_POR_LLAMADA) {
            List<String> lote = pendientes.subList(i, Math.min(i + CANALES_POR_LLAMADA, pendientes.size()));

            // URI ya armada y no una plantilla: RestClient volvería a codificar
            // una cadena, y aquí ya va cada ID codificado.
            URI uri = URI.create(BASE + "/subscriptions"
                    + "?part=snippet&mine=true&maxResults=" + CANALES_POR_LLAMADA
                    + "&forChannelId=" + String.join(",", lote.stream().map(this::codificar).toList()));

            JsonNode respuesta;
            try {
                respuesta = http.get().uri(uri)
                        .header("Authorization", "Bearer " + tokenDeAcceso)
                        .retrieve()
                        .body(JsonNode.class);
            } catch (RestClientResponseException e) {
                int estado = e.getStatusCode().value();
                String cuerpo = e.getResponseBodyAsString().toLowerCase(Locale.ROOT);

                // subscriberNotFound: la cuenta de Google no tiene canal de
                // YouTube, así que no está suscrita a nada. No es un error.
                if (estado == 404) continue;

                if (estado == 401 || (estado == 403 && cuerpo.contains("insufficient"))) {
                    throw new TokenRechazado("YouTube rechazó el token del usuario (" + estado + ")");
                }

                log.error("subscriptions.list respondió {}: {}", estado, recortar(cuerpo, 300));
                throw new FalloDeYouTube("subscriptions.list respondió " + estado);
            } catch (RestClientException e) {
                log.error("subscriptions.list no contestó: {}", e.getMessage());
                throw new FalloDeYouTube("subscriptions.list no contestó");
            }

            JsonNode items = respuesta != null ? respuesta.get("items") : null;
            if (items == null || !items.isArray()) continue;

            for (JsonNode item : items) {
                String canal = texto(item.path("snippet").path("resourceId"), "channelId");
                if (canal != null) suscritos.add(canal);
            }
        }

        return suscritos;
    }

    // -------------------------------------------------------------------------

    private JsonNode pedir(String url) {
        try {
            return http.get().uri(url).retrieve().body(JsonNode.class);
        } catch (Exception e) {
            log.error("Llamada a la Data API fallida: {}", e.getMessage());
            return null;
        }
    }

    private JsonNode primerItem(JsonNode respuesta) {
        if (respuesta == null) return null;
        JsonNode items = respuesta.get("items");
        return items != null && items.isArray() && !items.isEmpty() ? items.get(0) : null;
    }

    private static String mejorMiniatura(JsonNode snippet) {
        if (snippet == null) return null;
        JsonNode miniaturas = snippet.get("thumbnails");
        if (miniaturas == null) return null;

        for (String tamano : TAMANOS_MINIATURA) {
            String url = texto(miniaturas.path(tamano), "url");
            if (url != null) return url;
        }
        return null;
    }

    /**
     * Primer filtro: un Short dura tres minutos o menos. Pero un video normal
     * también puede durar eso, así que esto solo dice "podría serlo": lo
     * confirma esShort().
     */
    private static boolean esCorto(String duracionIso) {
        if (duracionIso == null || duracionIso.isBlank()) return false;
        try {
            long segundos = Duration.parse(duracionIso).getSeconds();
            return segundos > 0 && segundos <= 180;
        } catch (Exception e) {
            return false;
        }
    }

    private static String texto(JsonNode nodo, String campo) {
        if (nodo == null) return null;
        JsonNode valor = nodo.get(campo);
        return valor != null && !valor.isNull() ? valor.asText() : null;
    }

    private static String textoODefecto(JsonNode nodo, String campo, String porDefecto) {
        String valor = texto(nodo, campo);
        return valor != null ? valor : porDefecto;
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null) return "";
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }

    private String codificar(String valor) {
        return UriUtils.encodeQueryParam(valor, StandardCharsets.UTF_8);
    }
}
