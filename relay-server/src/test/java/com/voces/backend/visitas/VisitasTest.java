package com.voces.backend.visitas;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Qué se cuenta de cada visita al sitio, y que nada de eso diga quién fue (hito 7). */
class VisitasTest {

    private static final String ANDROID =
            "Mozilla/5.0 (Linux; Android 14; SM-A145M) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36";
    private static final String IPHONE =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1";
    private static final String WINDOWS =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36";

    // --- Reglas -------------------------------------------------------------------

    @Test
    @DisplayName("Solo se cuentan páginas del sitio; las fichas con dirección propia, sin barra final")
    void paginas() {
        assertEquals("/", ReglasDeVisitas.pagina("/"));
        assertEquals("/", ReglasDeVisitas.pagina("/index.html"));
        assertEquals("/novedades/", ReglasDeVisitas.pagina("/novedades"));
        assertEquals("/novedades/", ReglasDeVisitas.pagina("/novedades/?ver=cortos#arriba"));
        assertEquals("/en/whats-new/", ReglasDeVisitas.pagina("/en/whats-new/"));
        assertEquals("/creador/juan-perez", ReglasDeVisitas.pagina("/creador/juan-perez/"));
        assertEquals("/en/outlet/canal-once", ReglasDeVisitas.pagina("/en/outlet/canal-once"));
        assertEquals("/creador/", ReglasDeVisitas.pagina("/creador/?id=0c6d"), "la ficha de ?id= no dice de quién");

        assertEquals(ReglasDeVisitas.OTRA, ReglasDeVisitas.pagina("/wp-login.php"));
        assertEquals(ReglasDeVisitas.OTRA, ReglasDeVisitas.pagina("/a/b/c/d/"));
        assertEquals(ReglasDeVisitas.OTRA, ReglasDeVisitas.pagina("/<script>/"));
        assertEquals(ReglasDeVisitas.OTRA, ReglasDeVisitas.pagina("/" + "x".repeat(130)));
        assertEquals(ReglasDeVisitas.OTRA, ReglasDeVisitas.pagina(null));
    }

    @Test
    @DisplayName("El idioma sale de la página")
    void idioma() {
        assertEquals("en", ReglasDeVisitas.idioma("/en/"));
        assertEquals("en", ReglasDeVisitas.idioma("/en/live/"));
        assertEquals("es", ReglasDeVisitas.idioma("/"));
        assertEquals("es", ReglasDeVisitas.idioma("/en-vivo/"), "en-vivo no es inglés");
    }

    @Test
    @DisplayName("De dónde llegó: un nombre de una lista cerrada, nunca la dirección")
    void origen() {
        assertEquals("google", ReglasDeVisitas.origen("https://www.google.com.mx/", ""));
        assertEquals("google", ReglasDeVisitas.origen("android-app://com.google.android.googlequicksearchbox/", ""));
        assertEquals("facebook", ReglasDeVisitas.origen("https://l.facebook.com/l.php?u=algo", ""));
        assertEquals("facebook", ReglasDeVisitas.origen("https://m.facebook.com/", null));
        assertEquals("x", ReglasDeVisitas.origen("https://t.co/abc", ""));
        assertEquals("youtube", ReglasDeVisitas.origen("https://www.youtube.com/", ""));
        assertEquals(ReglasDeVisitas.OTRO_SITIO, ReglasDeVisitas.origen("https://blog-de-alguien.example/post?id=4", ""));
        assertEquals(ReglasDeVisitas.OTRO_SITIO, ReglasDeVisitas.origen("no es una dirección", ""));
        assertEquals(ReglasDeVisitas.OTRO_SITIO, ReglasDeVisitas.origen("https://notfacebook.com/", ""),
                "por dominio, no por pedazo de texto");
        assertEquals(ReglasDeVisitas.DIRECTO, ReglasDeVisitas.origen("", ""));
        assertEquals(ReglasDeVisitas.DIRECTO, ReglasDeVisitas.origen(null, null));
    }

    @Test
    @DisplayName("La campaña del enlace gana a la página anterior; dentro del sitio no hay llegada")
    void campanaYNavegacionInterna() {
        assertEquals("campaña: eeuu-dic", ReglasDeVisitas.origen("https://l.facebook.com/", "EEUU-dic"));
        assertEquals("campaña: whatsapp", ReglasDeVisitas.origen("", "whatsapp"));
        assertEquals("facebook", ReglasDeVisitas.origen("https://facebook.com/", "<b>raro</b>"), "una campaña rara no se guarda");

        assertNull(ReglasDeVisitas.origen("https://vocesdeizquierda.com/novedades/", ""));
        assertNull(ReglasDeVisitas.origen("https://www.vocesdeizquierda.com/", "algo"));
        assertNull(ReglasDeVisitas.origen("http://localhost:5173/", ""));
    }

    @Test
    @DisplayName("El equipo: Android, iPhone, computadora u otro")
    void dispositivo() {
        assertEquals("android", ReglasDeVisitas.dispositivo(ANDROID));
        assertEquals("iphone", ReglasDeVisitas.dispositivo(IPHONE));
        assertEquals("computadora", ReglasDeVisitas.dispositivo(WINDOWS));
        assertEquals("computadora", ReglasDeVisitas.dispositivo("Mozilla/5.0 (X11; Linux x86_64) Firefox/133.0"));
        assertEquals("otro", ReglasDeVisitas.dispositivo("Mozilla/5.0 (PlayStation 5)"));
        assertEquals("otro", ReglasDeVisitas.dispositivo(null));
    }

    @Test
    @DisplayName("Los bots y las vistas previas de las redes no cuentan")
    void bots() {
        assertTrue(ReglasDeVisitas.esBot("Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)"));
        assertTrue(ReglasDeVisitas.esBot("facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"));
        assertTrue(ReglasDeVisitas.esBot("WhatsApp/2.23.20.0"));
        assertTrue(ReglasDeVisitas.esBot("curl/8.5.0"));
        assertTrue(ReglasDeVisitas.esBot("Mozilla/5.0 (Linux; Android 11) Chrome-Lighthouse"));
        assertTrue(ReglasDeVisitas.esBot(null));
        assertTrue(ReglasDeVisitas.esBot(""));
        assertFalse(ReglasDeVisitas.esBot(ANDROID));
        assertFalse(ReglasDeVisitas.esBot(IPHONE));
    }

    @Test
    @DisplayName("La huella cambia con la sal del día: sin ella no se vuelve a la IP")
    void huella() {
        byte[] lunes = new byte[32], martes = new byte[32];
        martes[0] = 1;
        long a = ReglasDeVisitas.huella(lunes, "201.141.10.5", ANDROID);
        assertEquals(a, ReglasDeVisitas.huella(lunes, "201.141.10.5", ANDROID));
        assertNotEquals(a, ReglasDeVisitas.huella(martes, "201.141.10.5", ANDROID));
        assertNotEquals(a, ReglasDeVisitas.huella(lunes, "201.141.10.6", ANDROID));
        assertNotEquals(a, ReglasDeVisitas.huella(lunes, "201.141.10.5", IPHONE));
    }

    // --- Cuenta del día -------------------------------------------------------------

    private static Clock a(String instante) {
        return Clock.fixed(Instant.parse(instante), ZoneOffset.UTC);
    }

    private static int cuenta(Map<CuentaDeVisitas.Clave, Integer> m, LocalDate dia, String tipo, String clave) {
        return m.getOrDefault(new CuentaDeVisitas.Clave(dia, tipo, clave), 0);
    }

    @Test
    @DisplayName("Páginas, personas, de dónde llegaron y con qué equipo, en totales del día")
    void cuentaDelDia() {
        // 20:00 UTC = 13:00 en Hermosillo.
        CuentaDeVisitas c = new CuentaDeVisitas(a("2026-12-06T20:00:00Z"));
        c.anotar("/", "https://www.google.com/", "", "201.1.1.1", ANDROID);
        c.anotar("/novedades/", "https://vocesdeizquierda.com/", "", "201.1.1.1", ANDROID);
        c.anotar("/en/", "", "", "8.8.4.4", IPHONE);
        c.anotar("/", "", "", "66.249.66.1", "Googlebot/2.1");

        Map<CuentaDeVisitas.Clave, Integer> m = c.sacar();
        LocalDate hoy = LocalDate.of(2026, 12, 6);
        assertEquals(3, cuenta(m, hoy, CuentaDeVisitas.VISTAS, ""), "el bot no cuenta");
        assertEquals(2, cuenta(m, hoy, CuentaDeVisitas.VISITANTES, ""));
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.PAGINA, "/"));
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.PAGINA, "/novedades/"));
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.ORIGEN, "google"));
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.ORIGEN, ReglasDeVisitas.DIRECTO));
        assertEquals(2, m.keySet().stream().filter(k -> k.tipo().equals(CuentaDeVisitas.ORIGEN))
                .mapToInt(m::get).sum(), "pasar a Novedades desde el Inicio no es una llegada");
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.DISPOSITIVO, "android"), "una vez por persona");
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.DISPOSITIVO, "iphone"));
        assertEquals(2, cuenta(m, hoy, CuentaDeVisitas.IDIOMA, "es"));
        assertEquals(1, cuenta(m, hoy, CuentaDeVisitas.IDIOMA, "en"));

        assertTrue(c.sacar().isEmpty(), "lo que se sacó ya no está pendiente");
        assertTrue(m.keySet().stream().noneMatch(k -> k.clave().contains("201.") || k.clave().contains("Mozilla")),
                "ni la IP ni el navegador se guardan");
    }

    @Test
    @DisplayName("El día va en la hora de Hermosillo, y al cambiar de día la misma persona cuenta otra vez")
    void cambioDeDia() {
        // 06:30 UTC del 7 = 23:30 del 6 en Hermosillo.
        CuentaDeVisitas noche = new CuentaDeVisitas(a("2026-12-07T06:30:00Z"));
        noche.anotar("/", "", "", "201.1.1.1", ANDROID);
        assertEquals(1, cuenta(noche.sacar(), LocalDate.of(2026, 12, 6), CuentaDeVisitas.VISITANTES, ""));

        CuentaDeVisitas manana = new CuentaDeVisitas(a("2026-12-07T08:00:00Z"));
        manana.anotar("/", "", "", "201.1.1.1", ANDROID);
        assertEquals(1, cuenta(manana.sacar(), LocalDate.of(2026, 12, 7), CuentaDeVisitas.VISITANTES, ""));
    }

    @Test
    @DisplayName("Un script que inventa páginas no llena la tabla")
    void topeDePaginas() {
        CuentaDeVisitas c = new CuentaDeVisitas(a("2026-12-06T20:00:00Z"));
        for (int i = 0; i < CuentaDeVisitas.TOPE_PAGINAS + 50; i++) {
            c.anotar("/creador/inventado-" + i, "", "", "201.1.1.1", ANDROID);
        }
        Map<CuentaDeVisitas.Clave, Integer> m = c.sacar();
        long paginas = m.keySet().stream().filter(k -> k.tipo().equals(CuentaDeVisitas.PAGINA)).count();
        assertEquals(CuentaDeVisitas.TOPE_PAGINAS + 1, paginas, "las que pasan del tope van a «otra»");
        assertEquals(50, cuenta(m, LocalDate.of(2026, 12, 6), CuentaDeVisitas.PAGINA, ReglasDeVisitas.OTRA));
    }

    @Test
    @DisplayName("Lo que no se pudo guardar vuelve y se suma con lo nuevo")
    void devolver() {
        CuentaDeVisitas c = new CuentaDeVisitas(a("2026-12-06T20:00:00Z"));
        c.anotar("/", "", "", "201.1.1.1", ANDROID);
        Map<CuentaDeVisitas.Clave, Integer> fallido = c.sacar();
        c.anotar("/", "", "", "201.1.1.2", ANDROID);
        c.devolver(fallido);
        assertEquals(2, cuenta(c.sacar(), LocalDate.of(2026, 12, 6), CuentaDeVisitas.VISTAS, ""));
    }

    // --- Lo que ve el panel -------------------------------------------------------------

    @Test
    @DisplayName("El resumen trae todos los días del periodo y suma lo demás")
    void resumen() {
        LocalDate d1 = LocalDate.of(2026, 12, 4), d3 = LocalDate.of(2026, 12, 6);
        ResumenDeVisitas r = ResumenDeVisitas.de(List.of(
                new ResumenDeVisitas.DeLaBase(d1, CuentaDeVisitas.VISTAS, "", 10),
                new ResumenDeVisitas.DeLaBase(d1, CuentaDeVisitas.VISITANTES, "", 4),
                new ResumenDeVisitas.DeLaBase(d3, CuentaDeVisitas.VISTAS, "", 5),
                new ResumenDeVisitas.DeLaBase(d3, CuentaDeVisitas.VISITANTES, "", 3),
                new ResumenDeVisitas.DeLaBase(d1, CuentaDeVisitas.PAGINA, "/", 6),
                new ResumenDeVisitas.DeLaBase(d3, CuentaDeVisitas.PAGINA, "/", 2),
                new ResumenDeVisitas.DeLaBase(d3, CuentaDeVisitas.PAGINA, "/novedades/", 3),
                new ResumenDeVisitas.DeLaBase(d3, CuentaDeVisitas.ORIGEN, "google", 2),
                new ResumenDeVisitas.DeLaBase(LocalDate.of(2026, 11, 1), CuentaDeVisitas.VISTAS, "", 99)),
                d1, d3);

        assertEquals(3, r.porDia().size(), "también el día sin visitas");
        assertEquals(new ResumenDeVisitas.Dia("2026-12-05", 0, 0), r.porDia().get(1));
        assertEquals(15, r.vistas(), "fuera del periodo no cuenta");
        assertEquals(7, r.visitantes());
        assertEquals(List.of(new ResumenDeVisitas.Fila("/", 8), new ResumenDeVisitas.Fila("/novedades/", 3)), r.paginas());
        assertEquals(List.of(new ResumenDeVisitas.Fila("google", 2)), r.origenes());
        assertEquals(List.of(), r.dispositivos());
        assertEquals("America/Hermosillo", r.zona());
    }
}
