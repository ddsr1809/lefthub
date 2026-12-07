package com.voces.backend.visitas;

import com.voces.backend.acceso.DetectorDeBots;

import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Qué se anota de cada visita al sitio, y cómo se resume en palabras que no
 * dicen quién la hizo. Lo usa CuentaDeVisitas.
 *
 * De una visita llegan: la ruta de la página, la página de la que venía
 * (document.referrer), el utm_source del enlace, la IP y el navegador. Lo
 * único que se guarda es:
 *
 * <ul>
 *   <li><b>la página</b>, solo si es de las del sitio (una sección o la ficha
 *       de un creador o medio); cualquier otra cosa cuenta como «otra»;</li>
 *   <li><b>de dónde llegó</b>, como un nombre de una lista cerrada (google,
 *       facebook, whatsapp…, «otro sitio», «directo») o el nombre de la
 *       campaña. Nunca la dirección de la página anterior;</li>
 *   <li><b>el tipo de equipo</b>: android, iphone, computadora u otro;</li>
 *   <li><b>el idioma</b> de la página.</li>
 * </ul>
 *
 * La IP y el navegador solo sirven para contar personas distintas en el día
 * ({@link #huella}) y para no contar bots ({@link #esBot}); no se guardan.
 *
 * Lógica pura, sin Spring, para poder probarla sola.
 */
public final class ReglasDeVisitas {

    private ReglasDeVisitas() {}

    /** Lo que no es una página conocida del sitio. */
    public static final String OTRA = "otra";
    public static final String DIRECTO = "directo";
    public static final String OTRO_SITIO = "otro sitio";
    public static final String CAMPANA = "campaña: ";

    /** Hasta tres tramos de minúsculas, números y guiones: /en/creator/juan-perez. */
    private static final Pattern RUTA = Pattern.compile("^(/[a-z0-9][a-z0-9-]{0,79}){0,3}/?$");

    /** Las fichas con dirección propia van sin barra final, como las sirve Apache. */
    private static final Pattern FICHA =
            Pattern.compile("^/(creador|medio|en/creator|en/outlet)/[a-z0-9]+(-[a-z0-9]+)*$");

    private static final Pattern NOMBRE_DE_CAMPANA = Pattern.compile("^[a-z0-9][a-z0-9._-]{0,39}$");

    /** Lo que DetectorDeBots no ve: las vistas previas de las redes y las pruebas de velocidad. */
    private static final Pattern VISTA_PREVIA = Pattern.compile(
            // Sin «telegram» ni «instagram»: sus navegadores internos los usan personas.
            "facebookexternalhit|facebookcatalog|whatsapp/|slack|skypeuripreview"
                    + "|lighthouse|pagespeed|gtmetrix|pingdom|uptime|preview|prerender|google-read-aloud"
                    + "|mediapartners|adsbot|feedfetcher");

    /** Sitios conocidos: nombre → dominios. El primero que coincide gana. */
    private record Sitio(String nombre, List<String> dominios) {}

    private static final List<Sitio> SITIOS = List.of(
            new Sitio("facebook", List.of("facebook.com", "fb.com", "fb.me", "messenger.com")),
            new Sitio("instagram", List.of("instagram.com")),
            new Sitio("whatsapp", List.of("whatsapp.com", "whatsapp.net", "wa.me")),
            new Sitio("x", List.of("x.com", "twitter.com", "t.co")),
            new Sitio("youtube", List.of("youtube.com", "youtu.be")),
            new Sitio("tiktok", List.of("tiktok.com")),
            new Sitio("telegram", List.of("telegram.org", "telegram.me", "t.me")),
            new Sitio("threads", List.of("threads.net", "threads.com")),
            new Sitio("reddit", List.of("reddit.com")),
            new Sitio("bing", List.of("bing.com")),
            new Sitio("duckduckgo", List.of("duckduckgo.com")),
            new Sitio("yahoo", List.of("yahoo.com")));

    /** La página, como se cuenta. Ver la explicación de la clase. */
    public static String pagina(String ruta) {
        if (ruta == null) return OTRA;
        String r = ruta.trim().toLowerCase(Locale.ROOT);
        int corte = indice(r, '?', '#');
        if (corte >= 0) r = r.substring(0, corte);
        if (r.endsWith("/index.html")) r = r.substring(0, r.length() - "index.html".length());
        if (r.isEmpty()) r = "/";
        if (r.length() > 120 || !RUTA.matcher(r).matches()) return OTRA;

        String sinBarra = r.length() > 1 && r.endsWith("/") ? r.substring(0, r.length() - 1) : r;
        if (FICHA.matcher(sinBarra).matches()) return sinBarra;
        return r.endsWith("/") ? r : r + "/";
    }

    /** "en" en las páginas en inglés; si no, "es". */
    public static String idioma(String pagina) {
        return pagina != null && pagina.startsWith("/en/") ? "en" : "es";
    }

    /**
     * De dónde llegó la persona. null si venía de otra página del mismo
     * sitio: eso no es una llegada y no se cuenta como origen.
     *
     * @param referencia la página anterior (document.referrer); vacía si
     *                   escribió la dirección, usó un marcador o la app de
     *                   donde vino no la manda (WhatsApp casi nunca la manda)
     * @param campana    el utm_source del enlace, si lo traía
     */
    public static String origen(String referencia, String campana) {
        String host = host(referencia);
        if (host != null && esDelSitio(host)) return null;

        String c = campana == null ? "" : campana.trim().toLowerCase(Locale.ROOT);
        if (NOMBRE_DE_CAMPANA.matcher(c).matches()) return CAMPANA + c;

        if (referencia == null || referencia.isBlank()) return DIRECTO;
        if (host == null) return OTRO_SITIO;
        // Google en todas sus formas: google.com.mx, news.google.com, la app
        // de Google en Android (android-app://com.google.android.googlequicksearchbox).
        if (host.contains("google")) return "google";
        for (Sitio s : SITIOS) {
            for (String d : s.dominios()) {
                if (host.equals(d) || host.endsWith("." + d)) return s.nombre();
            }
        }
        return OTRO_SITIO;
    }

    /** android, iphone (también iPad), computadora u otro. */
    public static String dispositivo(String agente) {
        if (agente == null) return "otro";
        String a = agente.toLowerCase(Locale.ROOT);
        if (a.contains("iphone") || a.contains("ipad") || a.contains("ipod")) return "iphone";
        // Antes que «linux»: el navegador de Android también lo dice.
        if (a.contains("android")) return "android";
        if (a.contains("windows") || a.contains("macintosh") || a.contains("mac os x")
                || a.contains("linux") || a.contains("cros")) return "computadora";
        return "otro";
    }

    /** Un programa y no una persona: no se cuenta. */
    public static boolean esBot(String agente) {
        if (DetectorDeBots.evaluar(agente, null) != null) return true;
        return VISTA_PREVIA.matcher(agente.toLowerCase(Locale.ROOT)).find();
    }

    /**
     * Un número para saber si dos visitas del mismo día son de la misma
     * persona. Sale de la IP y el navegador mezclados con la sal del día: sin
     * la sal no se puede volver a la IP, y la sal se tira al cambiar de día.
     * Dos personas en la misma red y con el mismo teléfono cuentan como una.
     */
    public static long huella(byte[] sal, String ip, String agente) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(sal);
            sha.update((byte) 0);
            sha.update((ip == null ? "" : ip).getBytes(StandardCharsets.UTF_8));
            sha.update((byte) 0);
            sha.update((agente == null ? "" : agente).getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(sha.digest()).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Java sin SHA-256", e);
        }
    }

    static boolean esDelSitio(String host) {
        return host.equals("vocesdeizquierda.com") || host.endsWith(".vocesdeizquierda.com")
                || host.equals("localhost") || host.equals("127.0.0.1");
    }

    private static String host(String referencia) {
        if (referencia == null || referencia.isBlank()) return null;
        try {
            String h = URI.create(referencia.trim()).getHost();
            return h == null ? null : h.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int indice(String texto, char a, char b) {
        int i = texto.indexOf(a), j = texto.indexOf(b);
        if (i < 0) return j;
        if (j < 0) return i;
        return Math.min(i, j);
    }
}
