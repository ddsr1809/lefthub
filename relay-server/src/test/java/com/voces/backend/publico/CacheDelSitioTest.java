package com.voces.backend.publico;

import com.voces.backend.modelo.Clase;
import com.voces.backend.modelo.Dtos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * La caché de la API pública y las reglas puras del sitio: cuántos videos se
 * piden, el orden de «En vivo» y el paso de los DTO de la app a los del sitio.
 */
class CacheDelSitioTest {

    private static final Instant AHORA = Instant.parse("2026-12-04T08:00:00Z");

    /** Un reloj que se puede adelantar. */
    private static final class Reloj extends Clock {
        Instant ahora = AHORA;
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    // --- Caché ------------------------------------------------------------------

    @Test
    @DisplayName("Lo guardado se reusa mientras está vigente y se vuelve a calcular al vencer")
    void vigencia() {
        Reloj reloj = new Reloj();
        CacheDelSitio cache = new CacheDelSitio(reloj);
        AtomicInteger calculos = new AtomicInteger();

        assertEquals(1, cache.leer("a", Duration.ofMinutes(1), calculos::incrementAndGet));
        reloj.ahora = AHORA.plusSeconds(59);
        assertEquals(1, cache.leer("a", Duration.ofMinutes(1), calculos::incrementAndGet));
        assertEquals(1, calculos.get(), "dentro del minuto no va a la base");

        reloj.ahora = AHORA.plusSeconds(60);
        assertEquals(2, cache.leer("a", Duration.ofMinutes(1), calculos::incrementAndGet));
    }

    @Test
    @DisplayName("Cada clave va aparte")
    void claves() {
        CacheDelSitio cache = new CacheDelSitio(new Reloj());
        assertEquals("hoy", cache.leer("lo-mas-visto:HOY", Duration.ofMinutes(5), () -> "hoy"));
        assertEquals("semana", cache.leer("lo-mas-visto:SEMANA", Duration.ofMinutes(5), () -> "semana"));
        assertEquals("hoy", cache.leer("lo-mas-visto:HOY", Duration.ofMinutes(5), () -> "otra cosa"));
    }

    @Test
    @DisplayName("Un error no se guarda: la siguiente visita lo vuelve a intentar")
    void errores() {
        CacheDelSitio cache = new CacheDelSitio(new Reloj());
        assertThrows(IllegalStateException.class, () -> cache.leer("x", Duration.ofMinutes(5), () -> {
            throw new IllegalStateException("la base no contesta");
        }));
        assertEquals("bien", cache.leer("x", Duration.ofMinutes(5), () -> "bien"));
    }

    @Test
    @DisplayName("Tiene un tope: al llenarse tira lo vencido o, si no basta, todo")
    void tope() {
        Reloj reloj = new Reloj();
        CacheDelSitio cache = new CacheDelSitio(reloj);
        for (int i = 0; i < CacheDelSitio.TOPE; i++) cache.leer("k" + i, Duration.ofMinutes(5), () -> 1);
        assertEquals(CacheDelSitio.TOPE, cache.tamano());

        cache.leer("una-mas", Duration.ofMinutes(5), () -> 1);
        assertTrue(cache.tamano() <= CacheDelSitio.TOPE);
    }

    // --- Reglas del sitio ---------------------------------------------------------

    @Test
    @DisplayName("Novedades trae 30 si no se dice y nunca más de 60")
    void cuantas() {
        assertEquals(SitioService.NOVEDADES_POR_DEFECTO, SitioService.cuantasNovedades(0));
        assertEquals(SitioService.NOVEDADES_POR_DEFECTO, SitioService.cuantasNovedades(-5));
        assertEquals(10, SitioService.cuantasNovedades(10));
        assertEquals(SitioService.NOVEDADES_MAXIMO, SitioService.cuantasNovedades(10_000));
    }

    @Test
    @DisplayName("«En vivo» va por clase (general, televisión pública, política) y después por nombre")
    void ordenEnVivo() {
        List<PublicoDtos.Video> lista = List.of(
                directo("v1", "Zeta", Clase.POLITICA),
                directo("v2", "Álvaro", Clase.TELEVISION_PUBLICA),
                directo("v3", "beto", Clase.GENERAL),
                directo("v4", "Ana", Clase.GENERAL),
                directo("v5", "Ana", null));

        assertEquals(List.of("v4", "v3", "v2", "v1", "v5"),
                SitioService.ordenarEnVivo(lista).stream().map(PublicoDtos.Video::videoId).toList());
    }

    @Test
    @DisplayName("Sin clase, o con una que no se conoce, va al final y no truena")
    void claseDesconocida() {
        assertEquals(0, SitioService.ordenDeClase(Clase.GENERAL));
        assertEquals(Clase.TODAS.size(), SitioService.ordenDeClase(null));
        assertEquals(Clase.TODAS.size(), SitioService.ordenDeClase("otra"));
    }

    @Test
    @DisplayName("Del DTO de la app al del sitio pasan solo los campos elegidos")
    void mapeo() {
        UUID creador = UUID.randomUUID();
        UUID medio = UUID.randomUUID();
        Dtos.CanalDto canal = new Dtos.CanalDto(UUID.randomUUID(), "youtube", "Canal", "https://youtube.com/@c",
                "@c", "UC123", creador, medio, null, "Canal en YouTube", Clase.GENERAL);
        Dtos.CreadorDto dto = new Dtos.CreadorDto(creador, "Ana", "politica", "Bio", "https://foto",
                List.of(), List.of(canal), List.of(medio), null, Clase.POLITICA);

        PublicoDtos.Creador publico = SitioService.creador(dto, "ana");
        assertEquals("Ana", publico.nombre());
        assertEquals("ana", publico.slug());
        assertEquals(Clase.POLITICA, publico.clase());
        assertEquals(List.of(medio), publico.medios());
        assertEquals(1, publico.canales().size());

        PublicoDtos.Canal k = publico.canales().get(0);
        assertEquals("UC123", k.channelId());
        assertEquals(medio, k.medioId());
        assertEquals(List.of(), k.conCreadores(), "sin creadores vinculados, lista vacía y no null");
    }

    private static PublicoDtos.Video directo(String id, String nombre, String clase) {
        return new PublicoDtos.Video(id, "t", null, "https://youtube.com/watch?v=" + id, "youtube",
                "video", "en_vivo", true, false, AHORA, null, null,
                null, null, nombre, null, null, null, null, clase);
    }
}
