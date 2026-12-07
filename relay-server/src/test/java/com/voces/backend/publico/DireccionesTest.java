package com.voces.backend.publico;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** El nombre de cada creador y cada medio en la dirección del sitio. */
class DireccionesTest {

    private static final Instant ANTES = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant DESPUES = Instant.parse("2026-06-01T00:00:00Z");

    @Test
    @DisplayName("Sin acentos, sin signos y en minúsculas")
    void limpiar() {
        assertEquals("juan-perez", Direcciones.limpiar("Juan Pérez"));
        assertEquals("nunez-pena", Direcciones.limpiar("  Núñez & Peña  "));
        assertEquals("canal-6-de-julio", Direcciones.limpiar("Canal 6 de Julio"));
        assertEquals("la-jornada", Direcciones.limpiar("¡La Jornada!"));
        assertEquals("el-chamuco", Direcciones.limpiar("El_Chamuco"));
        assertEquals("strasse", Direcciones.limpiar("Straße"));
        assertEquals("francois-cafe", Direcciones.limpiar("François • Café"));
        assertEquals("", Direcciones.limpiar("🎥🔥"));
        assertEquals("", Direcciones.limpiar(null));
    }

    @Test
    @DisplayName("Un nombre muy largo se corta sin dejar media palabra")
    void largo() {
        String nombre = "El canal de noticias y análisis político más escuchado de toda la región norte del país";
        String d = Direcciones.limpiar(nombre);
        assertTrue(d.length() <= Direcciones.LARGO_MAXIMO, d);
        assertTrue(Direcciones.valida(d), d);
        assertTrue(("el-canal-de-noticias-y-analisis-politico-mas-escuchado-de-toda-la-region-norte-del-pais")
                .startsWith(d + "-"), "se corta entre palabras: " + d);
    }

    @Test
    @DisplayName("Con el mismo nombre, el más antiguo se queda con la dirección limpia")
    void repetidos() {
        UUID viejo = UUID.randomUUID();
        UUID nuevo = UUID.randomUUID();
        Map<UUID, String> d = Direcciones.asignar(List.of(
                new Direcciones.Entrada(nuevo, "Ana López", DESPUES),
                new Direcciones.Entrada(viejo, "Ana Lopez", ANTES)));
        assertEquals("ana-lopez", d.get(viejo));
        assertEquals("ana-lopez-2", d.get(nuevo));
    }

    @Test
    @DisplayName("Un nombre que ya termina en -2 no se queda sin la suya")
    void numeroEnElNombre() {
        UUID ana1 = UUID.randomUUID();
        UUID ana2 = UUID.randomUUID();
        UUID ana3 = UUID.randomUUID();
        Map<UUID, String> d = Direcciones.asignar(List.of(
                new Direcciones.Entrada(ana1, "Ana", ANTES),
                new Direcciones.Entrada(ana2, "Ana", ANTES.plusSeconds(1)),
                new Direcciones.Entrada(ana3, "Ana 2", DESPUES)));
        assertEquals("ana", d.get(ana1));
        assertEquals("ana-2", d.get(ana3), "«Ana 2» se llama así");
        assertEquals("ana-3", d.get(ana2));
        assertEquals(3, new HashSet<>(d.values()).size(), "sin repetidas");
    }

    @Test
    @DisplayName("Sin nada que usar del nombre, el principio del id")
    void sinNombre() {
        UUID id = UUID.fromString("1234abcd-0000-0000-0000-000000000000");
        assertEquals("1234abcd", Direcciones.asignar(List.of(new Direcciones.Entrada(id, "★", ANTES))).get(id));
    }

    @Test
    @DisplayName("Solo se busca lo que puede ser una dirección")
    void valida() {
        assertTrue(Direcciones.valida("juan-perez"));
        assertTrue(Direcciones.valida("ana-lopez-2"));
        assertTrue(Direcciones.valida("1234abcd"));

        assertFalse(Direcciones.valida(null));
        assertFalse(Direcciones.valida(""));
        assertFalse(Direcciones.valida("Juan-Perez"));
        assertFalse(Direcciones.valida("-juan"));
        assertFalse(Direcciones.valida("juan--perez"));
        assertFalse(Direcciones.valida("juan/../perez"));
        assertFalse(Direcciones.valida("a".repeat(100)));
    }
}
