package com.voces.backend.publico;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Las fichas con dirección propia y su vista previa, y el mapa del sitio.
 * Usa las páginas de verdad de web/ cuando están (al correr desde
 * relay-server/), para enterarse si alguien cambia la plantilla.
 */
class PaginaDeFichaTest {

    private static final String SITIO = "https://vocesdeizquierda.com";
    private static final Path WEB = Path.of("..", "web");
    private static final UUID ID = UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e");

    private static final String PLANTILLA = """
            <!DOCTYPE html>
            <html lang="es" data-en="/en/creator/">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Creador | Voces de Izquierda</title>
            <meta name="description" content="Genérica">
            <meta name="robots" content="noindex, follow">
            <meta property="og:title" content="Creador | Voces de Izquierda">
            <meta property="og:image" content="https://vocesdeizquierda.com/icono-512.png">
            <link rel="stylesheet" href="/sitio.css">
            </head>
            <body>
            <a class="idioma" href="/en/creator/" lang="en">English</a>
            <main id="contenido" class="principal" data-seccion="creador">
              <h1>Creador</h1>
              <div class="contenido" data-contenido aria-busy="true"></div>
            </main>
            </body>
            </html>
            """;

    private static PublicoDtos.Canal canal(String url, UUID dueno) {
        return new PublicoDtos.Canal(UUID.randomUUID(), "youtube", "Juan en YouTube", null, url, "@juan",
                "UC1", "general", dueno, null, List.of());
    }

    private static PaginaDeFicha.Datos juan(PaginaDeFicha.Idioma idioma) {
        return new PaginaDeFicha.Datos(PaginaDeFicha.Tipo.CREADOR, idioma, "juan-perez", ID, "Juan \"El Profe\" Pérez",
                "Análisis político <todos> los días.", "https://yt3.ggpht.com/abc=s88-c-k-c0x00ffffff-no-rj",
                List.of(canal("https://www.youtube.com/@juan", ID),
                        canal("javascript:alert(1)", ID),
                        canal("https://www.youtube.com/@otro", UUID.randomUUID())));
    }

    @Test
    @DisplayName("La ficha lleva sus etiquetas y ninguna de las genéricas")
    void etiquetas() {
        String p = PaginaDeFicha.armar(PLANTILLA, juan(PaginaDeFicha.Idioma.ES), SITIO);

        assertTrue(p.contains("<title>Juan &quot;El Profe&quot; Pérez | Voces de Izquierda</title>"), p);
        assertTrue(p.contains("<meta name=\"description\" content=\"Análisis político &lt;todos&gt; los días.\">"));
        assertTrue(p.contains("<link rel=\"canonical\" href=\"https://vocesdeizquierda.com/creador/juan-perez\">"));
        assertTrue(p.contains("hreflang=\"en\" href=\"https://vocesdeizquierda.com/en/creator/juan-perez\""));
        assertTrue(p.contains("<meta property=\"og:url\" content=\"https://vocesdeizquierda.com/creador/juan-perez\">"));
        assertTrue(p.contains("<meta property=\"og:image\" content=\"https://yt3.ggpht.com/abc=s400-c-k-c0x00ffffff-no-rj\">"),
                "foto de 400 px");
        assertTrue(p.contains("<meta name=\"twitter:card\" content=\"summary\">"));

        // Una sola vez cada una: las genéricas se fueron.
        assertEquals(1, veces(p, "<title>"));
        assertEquals(1, veces(p, "name=\"description\""));
        assertEquals(1, veces(p, "property=\"og:title\""));
        assertEquals(1, veces(p, "property=\"og:image\""));
        assertFalse(p.contains("noindex"), "la ficha se indexa");
        assertFalse(p.contains("Genérica"));

        // Lo demás de la página sigue ahí.
        assertTrue(p.contains("<link rel=\"stylesheet\" href=\"/sitio.css\">"));
        assertTrue(p.indexOf("<title>") > p.indexOf("name=\"viewport\""), "después del viewport");
    }

    @Test
    @DisplayName("contenido.js recibe el id; el h1, el nombre; el idioma, la misma ficha")
    void cuerpo() {
        String p = PaginaDeFicha.armar(PLANTILLA, juan(PaginaDeFicha.Idioma.ES), SITIO);
        assertTrue(p.contains("data-seccion=\"creador\" data-id=\"" + ID + "\""));
        assertTrue(p.contains("<h1>Juan &quot;El Profe&quot; Pérez</h1>"));
        assertTrue(p.contains("data-en=\"/en/creator/juan-perez\""), "idioma.js manda a la misma ficha");
        assertTrue(p.contains("<a class=\"idioma\" href=\"/en/creator/juan-perez\""));

        // El resumen para quien no tiene JavaScript, sin enlaces que no sean http(s).
        assertTrue(p.contains("<p class=\"ficha-bio\">Análisis político &lt;todos&gt; los días.</p>"));
        assertTrue(p.contains("<a href=\"https://www.youtube.com/@juan\">Juan en YouTube · YouTube</a>"));
        assertFalse(p.contains("javascript:"));
    }

    @Test
    @DisplayName("En inglés, la ficha enlaza a la de español")
    void ingles() {
        String plantilla = PLANTILLA.replace("lang=\"es\" data-en=\"/en/creator/\"", "lang=\"en\"")
                .replace("href=\"/en/creator/\" lang=\"en\"", "href=\"/creador/\" lang=\"es\"");
        String p = PaginaDeFicha.armar(plantilla, juan(PaginaDeFicha.Idioma.EN), SITIO);
        assertTrue(p.contains("<link rel=\"canonical\" href=\"https://vocesdeizquierda.com/en/creator/juan-perez\">"));
        assertTrue(p.contains("<meta property=\"og:locale\" content=\"en_US\">"));
        assertTrue(p.contains("<a class=\"idioma\" href=\"/creador/juan-perez\""));
        assertTrue(p.contains("<h2>Channels</h2>"));
    }

    @Test
    @DisplayName("Los datos estructurados son JSON que no cierra el script")
    void datosEstructurados() {
        String p = PaginaDeFicha.armar(PLANTILLA, juan(PaginaDeFicha.Idioma.ES), SITIO);
        int inicio = p.indexOf("<script type=\"application/ld+json\">");
        int fin = p.indexOf("</script>", inicio);
        String json = p.substring(inicio, fin);
        assertTrue(json.contains("\"@type\":\"ProfilePage\""));
        assertTrue(json.contains("\"@type\":\"Person\""));
        assertTrue(json.contains("\"name\":\"Juan \\\"El Profe\\\" Pérez\""));
        assertTrue(json.contains("\\u003ctodos\\u003e"), "sin < ni > sueltos");
        assertTrue(json.contains("\"sameAs\":[\"https://www.youtube.com/@juan\"]"), "solo sus canales: " + json);
        assertFalse(json.contains("</"));
    }

    @Test
    @DisplayName("Sin bio, una frase con el nombre; muy larga, se recorta")
    void descripcion() {
        PaginaDeFicha.Datos sinBio = new PaginaDeFicha.Datos(PaginaDeFicha.Tipo.MEDIO, PaginaDeFicha.Idioma.ES,
                "canal-once", ID, "Canal Once", "  ", null, List.of());
        assertEquals("Canal Once: sus canales, sus creadores y sus últimos videos en Voces de Izquierda.",
                PaginaDeFicha.descripcion(sinBio));

        String larga = "palabra ".repeat(60);
        String corta = PaginaDeFicha.recortar(larga.trim(), PaginaDeFicha.LARGO_DESCRIPCION);
        assertTrue(corta.length() <= PaginaDeFicha.LARGO_DESCRIPCION, corta);
        assertTrue(corta.endsWith("palabra…"), corta);
    }

    @Test
    @DisplayName("La foto de la vista previa siempre es https; si no, el ícono del sitio")
    void imagen() {
        assertEquals(SITIO + "/icono-512.png", PaginaDeFicha.imagen(null, SITIO));
        assertEquals(SITIO + "/icono-512.png", PaginaDeFicha.imagen("http://foto.com/a.jpg", SITIO));
        assertEquals("https://leftapp.vocesdeizquierda.com/api/fotos/1",
                PaginaDeFicha.imagen("https://leftapp.vocesdeizquierda.com/api/fotos/1", SITIO));
        assertEquals("https://yt3.googleusercontent.com/x=s400",
                PaginaDeFicha.imagen("https://yt3.googleusercontent.com/x=s88", SITIO));
        assertEquals("https://otro.com/x=s88", PaginaDeFicha.imagen("https://otro.com/x=s88", SITIO),
                "solo se agranda la de Google");
    }

    @Test
    @DisplayName("Una dirección que no lleva a nadie: sin índice y sin id")
    void noEncontrada() {
        String p = PaginaDeFicha.noEncontrada(PLANTILLA, PaginaDeFicha.Tipo.CREADOR, PaginaDeFicha.Idioma.ES);
        assertTrue(p.contains("<meta name=\"robots\" content=\"noindex\">"));
        assertEquals(1, veces(p, "<title>"));
        assertFalse(p.contains("data-id="));
        assertFalse(p.contains("og:"));
    }

    @Test
    @DisplayName("Sin plantilla, una página mínima que manda a la ficha de siempre")
    void minima() {
        String base = PaginaDeFicha.minima(PaginaDeFicha.Tipo.MEDIO, PaginaDeFicha.Idioma.EN, ID);
        assertTrue(base.contains("url=/en/outlet/?id=" + ID));
        PaginaDeFicha.Datos d = new PaginaDeFicha.Datos(PaginaDeFicha.Tipo.MEDIO, PaginaDeFicha.Idioma.EN,
                "canal-once", ID, "Canal Once", "Noticias", null, List.of());
        String p = PaginaDeFicha.armar(base, d, SITIO);
        assertTrue(p.contains("<meta property=\"og:title\" content=\"Canal Once | Voces de Izquierda\">"));
        assertTrue(p.contains("\"@type\":\"Organization\""));
    }

    @Test
    @DisplayName("Con las páginas de verdad de web/, en los dos idiomas")
    void plantillasDeVerdad() throws Exception {
        assumeTrue(Files.isDirectory(WEB.resolve("creador")), "sin web/ junto a relay-server");
        for (PaginaDeFicha.Tipo tipo : PaginaDeFicha.Tipo.values()) {
            for (PaginaDeFicha.Idioma idioma : PaginaDeFicha.Idioma.values()) {
                String plantilla = Files.readString(WEB.resolve(PaginaDeFicha.archivo(tipo, idioma)));
                PaginaDeFicha.Datos d = new PaginaDeFicha.Datos(tipo, idioma, "ana-lopez", ID, "Ana López",
                        "Bio", null, List.of(canal("https://www.youtube.com/@ana", ID)));
                String p = PaginaDeFicha.armar(plantilla, d, SITIO);
                String donde = tipo + " " + idioma;
                String otra = PaginaDeFicha.ruta(tipo,
                        idioma == PaginaDeFicha.Idioma.ES ? PaginaDeFicha.Idioma.EN : PaginaDeFicha.Idioma.ES, "ana-lopez");

                assertEquals(1, veces(p, "<title>"), donde);
                assertEquals(1, veces(p, "property=\"og:image\""), donde);
                assertFalse(p.contains("noindex"), donde);
                assertTrue(p.contains("data-id=\"" + ID + "\""), donde);
                assertTrue(p.contains("<h1>Ana López</h1>"), donde);
                assertTrue(p.contains("href=\"" + otra + "\""), "enlace al otro idioma: " + donde);
                if (idioma == PaginaDeFicha.Idioma.ES) assertTrue(p.contains("data-en=\"" + otra + "\""), donde);
                assertTrue(p.contains("<p class=\"ficha-bio\">Bio</p>"), donde);
            }
        }
    }

    // --- Plantillas en disco ---------------------------------------------------

    @Test
    @DisplayName("Las plantillas se releen cuando cambian y, si faltan, no truena")
    void plantillasEnDisco(@TempDir Path carpeta) throws Exception {
        PlantillasDelSitio plantillas = new PlantillasDelSitio(carpeta);
        assertNull(plantillas.plantilla(PaginaDeFicha.Tipo.CREADOR, PaginaDeFicha.Idioma.ES));

        Path archivo = carpeta.resolve("creador/index.html");
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, "uno");
        Files.setLastModifiedTime(archivo, FileTime.from(Instant.parse("2026-01-01T00:00:00Z")));
        assertEquals("uno", plantillas.plantilla(PaginaDeFicha.Tipo.CREADOR, PaginaDeFicha.Idioma.ES));

        Files.writeString(archivo, "dos");
        Files.setLastModifiedTime(archivo, FileTime.from(Instant.parse("2026-01-02T00:00:00Z")));
        assertEquals("dos", plantillas.plantilla(PaginaDeFicha.Tipo.CREADOR, PaginaDeFicha.Idioma.ES));

        assertNull(new PlantillasDelSitio((Path) null).plantilla(PaginaDeFicha.Tipo.MEDIO, PaginaDeFicha.Idioma.EN));
    }

    // --- Buscar en el directorio -----------------------------------------------

    @Test
    @DisplayName("La ficha se busca por su dirección, cada tipo en su lista")
    void buscar() {
        PublicoDtos.Creador ana = new PublicoDtos.Creador(ID, "ana", "Ana", null, "Bio", null, null, List.of(), List.of());
        UUID medio = UUID.randomUUID();
        PublicoDtos.Medio once = new PublicoDtos.Medio(medio, "ana", "Ana TV", "Noticias", null, null, null,
                List.of(), List.of());
        PublicoDtos.Directorio d = new PublicoDtos.Directorio(List.of(ana), List.of(once), List.of(), Instant.now());

        assertEquals(ID, PaginasDelSitio.buscar(d, PaginaDeFicha.Tipo.CREADOR, "ana", PaginaDeFicha.Idioma.ES).id());
        assertEquals(medio, PaginasDelSitio.buscar(d, PaginaDeFicha.Tipo.MEDIO, "ana", PaginaDeFicha.Idioma.ES).id());
        assertNull(PaginasDelSitio.buscar(d, PaginaDeFicha.Tipo.CREADOR, "otra", PaginaDeFicha.Idioma.ES));

        assertEquals("https://testweb.vocesdeizquierda.com",
                PaginasDelSitio.sinBarraFinal(" https://testweb.vocesdeizquierda.com/ "));
        assertEquals("https://vocesdeizquierda.com", PaginasDelSitio.sinBarraFinal(""));
        assertEquals(PaginaDeFicha.Idioma.EN, PaginaDeFicha.Idioma.de("en"));
        assertEquals(PaginaDeFicha.Idioma.ES, PaginaDeFicha.Idioma.de("fr"));
    }

    // --- Mapa del sitio ---------------------------------------------------------

    @Test
    @DisplayName("El mapa del sitio lleva secciones y fichas, cada una con su otro idioma")
    void mapa() {
        String x = MapaDelSitio.armar(SITIO, List.of("juan-perez"), List.of("canal-once"));
        assertTrue(x.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"));
        assertTrue(x.contains("<loc>https://vocesdeizquierda.com/</loc>"));
        assertTrue(x.contains("<loc>https://vocesdeizquierda.com/en/whats-new/</loc>"));
        assertTrue(x.contains("<loc>https://vocesdeizquierda.com/creador/juan-perez</loc>"));
        assertTrue(x.contains("<loc>https://vocesdeizquierda.com/en/creator/juan-perez</loc>"));
        assertTrue(x.contains("<loc>https://vocesdeizquierda.com/medio/canal-once</loc>"));
        assertTrue(x.contains("<xhtml:link rel=\"alternate\" hreflang=\"en\" href=\"https://vocesdeizquierda.com/en/outlet/canal-once\"/>"));
        assertEquals((MapaDelSitio.SECCIONES.size() + 2) * 2, veces(x, "<url>"));
        assertFalse(x.contains("/canal/"), "las fichas de canal no van");
    }

    @Test
    @DisplayName("Cada sección del mapa existe en web/")
    void seccionesExisten() {
        assumeTrue(Files.isDirectory(WEB), "sin web/ junto a relay-server");
        for (MapaDelSitio.Par p : MapaDelSitio.SECCIONES) {
            assertTrue(Files.exists(WEB.resolve(p.es().substring(1)).resolve("index.html")), p.es());
            assertTrue(Files.exists(WEB.resolve(p.en().substring(1)).resolve("index.html")), p.en());
        }
    }

    private static int veces(String texto, String buscado) {
        int n = 0;
        for (int i = texto.indexOf(buscado); i >= 0; i = texto.indexOf(buscado, i + 1)) n++;
        return n;
    }
}
