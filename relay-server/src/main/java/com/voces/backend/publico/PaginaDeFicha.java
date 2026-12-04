package com.voces.backend.publico;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La página de la ficha de un creador o un medio, con las etiquetas que leen
 * WhatsApp, Facebook y Google: título, descripción, foto, canonical, idiomas
 * y los datos estructurados (schema.org).
 *
 * Esas etiquetas tienen que venir en el HTML: quien arma la vista previa de
 * un enlace no corre JavaScript. Por eso las fichas con dirección propia
 * (/creador/juan-perez) las entrega el servidor. Parte de la misma página
 * de web/ que usa el sitio (la plantilla): le quita las etiquetas genéricas,
 * le pone las de esa persona, el id en el main para que contenido.js sepa a
 * quién pedir, el nombre en el h1 y un resumen con sus canales para quien no
 * tiene JavaScript. Lo demás de la página no se toca.
 *
 * Sin Spring ni base, para poder probarlo solo.
 */
public final class PaginaDeFicha {

    public enum Tipo { CREADOR, MEDIO }

    public enum Idioma { ES, EN;
        public static Idioma de(String texto) {
            return texto != null && texto.trim().toLowerCase(Locale.ROOT).startsWith("en") ? EN : ES;
        }
    }

    /** Lo de la ficha que va en la página. */
    public record Datos(Tipo tipo, Idioma idioma, String slug, UUID id, String nombre,
                        String texto, String foto, List<PublicoDtos.Canal> canales) {}

    static final String SITIO = "Voces de Izquierda";
    /** Lo que suele caber en un resultado de Google o en la vista previa. */
    static final int LARGO_DESCRIPCION = 160;

    private PaginaDeFicha() {}

    // -------------------------------------------------------------------------
    // Direcciones
    // -------------------------------------------------------------------------

    /** La carpeta de la ficha, como en formatos.js: /creador/, /en/outlet/... */
    public static String base(Tipo tipo, Idioma idioma) {
        return switch (tipo) {
            case CREADOR -> idioma == Idioma.EN ? "/en/creator/" : "/creador/";
            case MEDIO -> idioma == Idioma.EN ? "/en/outlet/" : "/medio/";
        };
    }

    public static String ruta(Tipo tipo, Idioma idioma, String slug) {
        return base(tipo, idioma) + slug;
    }

    /** La página de web/ que sirve de plantilla: creador/index.html, en/outlet/index.html... */
    public static String archivo(Tipo tipo, Idioma idioma) {
        return base(tipo, idioma).substring(1) + "index.html";
    }

    // -------------------------------------------------------------------------
    // Armar la página
    // -------------------------------------------------------------------------

    /** La ficha con sus etiquetas. {@code sitio}: https://vocesdeizquierda.com, sin barra final. */
    public static String armar(String plantilla, Datos d, String sitio) {
        String url = sitio + ruta(d.tipo(), d.idioma(), d.slug());
        String es = sitio + ruta(d.tipo(), Idioma.ES, d.slug());
        String en = sitio + ruta(d.tipo(), Idioma.EN, d.slug());
        String titulo = d.nombre() + " | " + SITIO;
        String descripcion = descripcion(d);
        String imagen = imagen(d.foto(), sitio);

        StringBuilder e = new StringBuilder();
        e.append("<title>").append(html(titulo)).append("</title>\n");
        meta(e, "name", "description", descripcion);
        e.append("<link rel=\"canonical\" href=\"").append(html(url)).append("\">\n");
        e.append("<link rel=\"alternate\" hreflang=\"es\" href=\"").append(html(es)).append("\">\n");
        e.append("<link rel=\"alternate\" hreflang=\"en\" href=\"").append(html(en)).append("\">\n");
        e.append("<link rel=\"alternate\" hreflang=\"x-default\" href=\"").append(html(es)).append("\">\n");
        meta(e, "property", "og:type", "profile");
        meta(e, "property", "og:site_name", SITIO);
        meta(e, "property", "og:locale", d.idioma() == Idioma.EN ? "en_US" : "es_MX");
        meta(e, "property", "og:url", url);
        meta(e, "property", "og:title", titulo);
        meta(e, "property", "og:description", descripcion);
        meta(e, "property", "og:image", imagen);
        meta(e, "property", "og:image:alt", d.nombre());
        meta(e, "name", "twitter:card", "summary");
        e.append("<script type=\"application/ld+json\">").append(datosEstructurados(d, url, descripcion, imagen))
                .append("</script>\n");

        String pagina = sinEtiquetasGenericas(plantilla);
        pagina = ponerEnElHead(pagina, e.toString());
        pagina = enlacesDeIdioma(pagina, d.tipo(), d.idioma(), d.slug());
        pagina = conId(pagina, d.id());
        pagina = conTitulo(pagina, d.nombre());
        pagina = conResumen(pagina, resumen(d));
        return pagina;
    }

    /**
     * Una dirección que no lleva a nadie: la misma plantilla, sin índice y sin
     * id, para que contenido.js diga que ya no está y ofrezca el directorio.
     */
    public static String noEncontrada(String plantilla, Tipo tipo, Idioma idioma) {
        String titulo = (idioma == Idioma.EN ? "Not found" : "No lo encontramos") + " | " + SITIO;
        String e = "<title>" + html(titulo) + "</title>\n<meta name=\"robots\" content=\"noindex\">\n";
        return ponerEnElHead(sinEtiquetasGenericas(plantilla), e);
    }

    /**
     * Si no hay plantilla (SITIO_CARPETA vacía o mal montada): una página
     * mínima, con la vista previa, que manda a la ficha de siempre (?id=).
     */
    public static String minima(Tipo tipo, Idioma idioma, UUID id) {
        String destino = base(tipo, idioma) + (id != null ? "?id=" + id : "");
        String lang = idioma == Idioma.EN ? "en" : "es";
        String texto = idioma == Idioma.EN ? "Open the page" : "Abrir la ficha";
        return "<!DOCTYPE html>\n<html lang=\"" + lang + "\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<meta http-equiv=\"refresh\" content=\"0; url=" + html(destino) + "\">\n"
                + "</head>\n<body>\n<main data-seccion=\"" + (tipo == Tipo.MEDIO ? "medio" : "creador") + "\">\n"
                + "<h1></h1>\n<div class=\"contenido\" data-contenido></div>\n"
                + "<p><a href=\"" + html(destino) + "\">" + texto + "</a></p>\n</main>\n</body>\n</html>\n";
    }

    // -------------------------------------------------------------------------
    // Textos
    // -------------------------------------------------------------------------

    /** La bio o la descripción, recortada; si no hay, una frase con el nombre. */
    static String descripcion(Datos d) {
        String texto = d.texto() == null ? "" : d.texto().replaceAll("\\s+", " ").trim();
        if (!texto.isEmpty()) return recortar(texto, LARGO_DESCRIPCION);
        boolean en = d.idioma() == Idioma.EN;
        if (d.tipo() == Tipo.MEDIO) {
            return en ? d.nombre() + ": channels, creators and latest videos on Voces de Izquierda."
                    : d.nombre() + ": sus canales, sus creadores y sus últimos videos en Voces de Izquierda.";
        }
        return en ? d.nombre() + ": channels and latest videos. The Voces de Izquierda app tells you when they post."
                : d.nombre() + ": sus canales y sus últimos videos. La app Voces de Izquierda te avisa cuando publica.";
    }

    /** Hasta {@code largo} caracteres, sin cortar una palabra a la mitad. */
    static String recortar(String texto, int largo) {
        if (texto.length() <= largo) return texto;
        String corto = texto.substring(0, largo - 1);
        int espacio = corto.lastIndexOf(' ');
        if (espacio > largo / 2) corto = corto.substring(0, espacio);
        return corto.replaceAll("[\\s,.;:–-]+$", "") + "…";
    }

    private static final Pattern TAMANO_DE_GOOGLE = Pattern.compile("=s\\d+(-|$)");

    /**
     * La foto para la vista previa. Solo https: WhatsApp y Facebook no cargan
     * otra cosa. Las fotos de YouTube vienen chicas (=s88); se pide una de
     * 400 px, que se ve bien en la vista previa. Sin foto, el ícono del sitio.
     */
    static String imagen(String foto, String sitio) {
        if (foto == null || !foto.startsWith("https://")) return sitio + "/icono-512.png";
        String host = foto.substring("https://".length()).split("[/?#]", 2)[0].toLowerCase(Locale.ROOT);
        if (host.endsWith("ggpht.com") || host.endsWith("googleusercontent.com")) {
            Matcher m = TAMANO_DE_GOOGLE.matcher(foto);
            if (m.find()) return foto.substring(0, m.start()) + "=s400" + m.group(1) + foto.substring(m.end());
        }
        return foto;
    }

    /** ProfilePage con la persona o el medio, y sus canales como sameAs. */
    static String datosEstructurados(Datos d, String url, String descripcion, String imagen) {
        List<String> mismos = new ArrayList<>();
        for (PublicoDtos.Canal k : canales(d)) {
            // En la ficha de un creador, solo los canales que son suyos.
            if (d.tipo() == Tipo.CREADOR && k.creadorId() != null && !k.creadorId().equals(d.id())) continue;
            if (!mismos.contains(k.url())) mismos.add(k.url());
        }
        StringBuilder j = new StringBuilder();
        j.append("{\"@context\":\"https://schema.org\",\"@type\":\"ProfilePage\"");
        j.append(",\"url\":").append(json(url));
        j.append(",\"inLanguage\":").append(json(d.idioma() == Idioma.EN ? "en" : "es"));
        j.append(",\"mainEntity\":{\"@type\":").append(json(d.tipo() == Tipo.MEDIO ? "Organization" : "Person"));
        j.append(",\"name\":").append(json(d.nombre()));
        j.append(",\"description\":").append(json(descripcion));
        j.append(",\"image\":").append(json(imagen));
        if (!mismos.isEmpty()) {
            j.append(",\"sameAs\":[");
            for (int i = 0; i < mismos.size(); i++) {
                if (i > 0) j.append(',');
                j.append(json(mismos.get(i)));
            }
            j.append(']');
        }
        j.append("}}");
        return j.toString();
    }

    /**
     * Lo que se ve antes de que cargue contenido.js, o sin JavaScript: la bio
     * y los enlaces a sus canales. contenido.js lo cambia por la ficha entera.
     */
    static String resumen(Datos d) {
        boolean en = d.idioma() == Idioma.EN;
        StringBuilder r = new StringBuilder();
        String texto = d.texto() == null ? "" : d.texto().trim();
        if (!texto.isEmpty()) r.append("<p class=\"ficha-bio\">").append(html(texto)).append("</p>");
        List<PublicoDtos.Canal> canales = canales(d);
        if (!canales.isEmpty()) {
            r.append("<h2>").append(en ? "Channels" : "Sus canales").append("</h2><ul>");
            for (PublicoDtos.Canal k : canales) {
                String nombre = k.titulo() != null && !k.titulo().isBlank() ? k.titulo()
                        : k.nombre() != null && !k.nombre().isBlank() ? k.nombre() : plataforma(k.plataforma());
                r.append("<li><a href=\"").append(html(k.url())).append("\">").append(html(nombre))
                        .append(" · ").append(html(plataforma(k.plataforma()))).append("</a></li>");
            }
            r.append("</ul>");
        }
        return r.toString();
    }

    /** Los canales con un enlace que se puede abrir (http o https). */
    private static List<PublicoDtos.Canal> canales(Datos d) {
        if (d.canales() == null) return List.of();
        return d.canales().stream()
                .filter(k -> k.url() != null && (k.url().startsWith("https://") || k.url().startsWith("http://")))
                .toList();
    }

    static String plataforma(String p) {
        if (p == null || p.isBlank()) return "";
        return switch (p.toLowerCase(Locale.ROOT)) {
            case "youtube" -> "YouTube";
            case "tiktok" -> "TikTok";
            case "x", "twitter" -> "X";
            default -> Character.toUpperCase(p.charAt(0)) + p.substring(1);
        };
    }

    // -------------------------------------------------------------------------
    // Cambios a la plantilla
    // -------------------------------------------------------------------------

    private static final int I = Pattern.CASE_INSENSITIVE;
    private static final List<Pattern> GENERICAS = List.of(
            Pattern.compile("<title>.*?</title>\\s*", I | Pattern.DOTALL),
            Pattern.compile("<meta\\s+name=\"(?:description|robots|twitter:[^\"]*)\"[^>]*>\\s*", I),
            Pattern.compile("<meta\\s+property=\"og:[^\"]*\"[^>]*>\\s*", I),
            Pattern.compile("<link\\s+rel=\"canonical\"[^>]*>\\s*", I),
            Pattern.compile("<link\\s+rel=\"alternate\"[^>]*hreflang[^>]*>\\s*", I),
            Pattern.compile("<script\\s+type=\"application/ld\\+json\">.*?</script>\\s*", I | Pattern.DOTALL));

    /** Quita título, descripción, robots, og:*, canonical e idiomas de la plantilla. */
    static String sinEtiquetasGenericas(String plantilla) {
        String p = plantilla;
        for (Pattern g : GENERICAS) p = g.matcher(p).replaceAll("");
        return p;
    }

    private static final Pattern VIEWPORT = Pattern.compile("<meta\\s+name=\"viewport\"[^>]*>\\s*\\n?", I);
    private static final Pattern HEAD = Pattern.compile("<head[^>]*>\\s*\\n?", I);

    /** Las etiquetas nuevas, justo después del viewport (o al abrir el head). */
    static String ponerEnElHead(String pagina, String etiquetas) {
        Matcher m = VIEWPORT.matcher(pagina);
        if (!m.find()) {
            m = HEAD.matcher(pagina);
            if (!m.find()) return etiquetas + pagina;
        }
        return pagina.substring(0, m.end()) + etiquetas + pagina.substring(m.end());
    }

    /**
     * El enlace a la otra versión (y data-en, a donde idioma.js manda a quien
     * no lee español) lleva a la misma ficha en el otro idioma.
     */
    static String enlacesDeIdioma(String pagina, Tipo tipo, Idioma idioma, String slug) {
        Idioma otro = idioma == Idioma.EN ? Idioma.ES : Idioma.EN;
        String base = base(tipo, otro);
        String destino = html(ruta(tipo, otro, slug));
        return pagina
                .replace("href=\"" + base + "\"", "href=\"" + destino + "\"")
                .replace("data-en=\"" + base + "\"", "data-en=\"" + destino + "\"");
    }

    private static final Pattern SECCION = Pattern.compile("(data-seccion=\"(?:creador|medio)\")");

    static String conId(String pagina, UUID id) {
        return SECCION.matcher(pagina).replaceFirst("$1 data-id=\"" + id + "\"");
    }

    private static final Pattern H1 = Pattern.compile("<h1>[^<]*</h1>", I);

    static String conTitulo(String pagina, String nombre) {
        return H1.matcher(pagina).replaceFirst(Matcher.quoteReplacement("<h1>" + html(nombre) + "</h1>"));
    }

    private static final Pattern CONTENIDO = Pattern.compile("(<div[^>]*\\bdata-contenido\\b[^>]*>)(\\s*</div>)", I);

    static String conResumen(String pagina, String resumen) {
        Matcher m = CONTENIDO.matcher(pagina);
        if (!m.find()) return pagina;
        return pagina.substring(0, m.end(1)) + resumen + pagina.substring(m.start(2));
    }

    // -------------------------------------------------------------------------
    // Escapar
    // -------------------------------------------------------------------------

    static void meta(StringBuilder e, String atributo, String nombre, String valor) {
        e.append("<meta ").append(atributo).append("=\"").append(nombre).append("\" content=\"")
                .append(html(valor)).append("\">\n");
    }

    /** Texto seguro dentro de HTML, también en atributos entre comillas. */
    public static String html(String texto) {
        if (texto == null) return "";
        StringBuilder s = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '&' -> s.append("&amp;");
                case '<' -> s.append("&lt;");
                case '>' -> s.append("&gt;");
                case '"' -> s.append("&quot;");
                case '\'' -> s.append("&#39;");
                default -> s.append(c);
            }
        }
        return s.toString();
    }

    /**
     * Una cadena de JSON que puede ir dentro de un script: sin {@code <},
     * {@code >} ni {@code &} sueltos, así nada cierra la etiqueta.
     */
    static String json(String texto) {
        if (texto == null) return "null";
        StringBuilder s = new StringBuilder(texto.length() + 8).append('"');
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"' -> s.append("\\\"");
                case '\\' -> s.append("\\\\");
                case '\n' -> s.append("\\n");
                case '\r' -> s.append("\\r");
                case '\t' -> s.append("\\t");
                case '<' -> s.append("\\u003c");
                case '>' -> s.append("\\u003e");
                case '&' -> s.append("\\u0026");
                case ' ' -> s.append("\\u2028");
                case ' ' -> s.append("\\u2029");
                default -> {
                    if (c < 0x20) s.append(String.format("\\u%04x", (int) c));
                    else s.append(c);
                }
            }
        }
        return s.append('"').toString();
    }
}
