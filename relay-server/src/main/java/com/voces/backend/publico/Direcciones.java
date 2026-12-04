package com.voces.backend.publico;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * El nombre de cada creador y cada medio en la dirección del sitio:
 * «Juan Pérez» → /creador/juan-perez.
 *
 * No se guarda en la base: sale del nombre cada vez. Si el equipo le cambia
 * el nombre a alguien, cambia su dirección (y la vieja da 404).
 *
 * Si dos tienen el mismo nombre, el más antiguo se queda con la dirección
 * limpia y los siguientes llevan -2, -3...: así un creador nuevo nunca le
 * quita la dirección al que ya estaba.
 *
 * Sin Spring ni base, para poder probarlo solo.
 */
public final class Direcciones {

    /** Lo más largo que puede ser, para que la dirección se lea completa. */
    static final int LARGO_MAXIMO = 60;

    /** Lo que acepta una dirección: minúsculas, números y guiones. */
    public static final Pattern VALIDA = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");
    private static final Pattern OTROS = Pattern.compile("[^a-z0-9]+");

    /** Uno a quien darle dirección. */
    public record Entrada(UUID id, String nombre, Instant creadoEn) {}

    private Direcciones() {}

    /**
     * El nombre listo para la dirección, sin acentos ni signos. Vacío si no
     * queda nada (un nombre solo con emojis, por ejemplo).
     */
    public static String limpiar(String nombre) {
        if (nombre == null) return "";
        // ß, æ y compañía no se separan con NFD; se cambian antes.
        String s = nombre.replace("ß", "ss").replace("Æ", "AE").replace("æ", "ae")
                .replace("Ø", "O").replace("ø", "o").replace("Œ", "OE").replace("œ", "oe");
        s = MARCAS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("");
        s = OTROS.matcher(s.toLowerCase(Locale.ROOT)).replaceAll("-");
        s = recortarGuiones(s);
        if (s.length() > LARGO_MAXIMO) {
            s = s.substring(0, LARGO_MAXIMO);
            // Que no quede media palabra si se puede evitar.
            int ultimo = s.lastIndexOf('-');
            if (ultimo > LARGO_MAXIMO / 2) s = s.substring(0, ultimo);
            s = recortarGuiones(s);
        }
        return s;
    }

    /**
     * La dirección de cada uno, sin repetidas. Los que se llaman igual se
     * ordenan por antigüedad (y, si empatan, por id).
     */
    public static Map<UUID, String> asignar(List<Entrada> entradas) {
        List<Entrada> orden = entradas.stream()
                .filter(e -> e.id() != null)
                .sorted(Comparator.comparing((Entrada e) -> e.creadoEn() == null ? Instant.MAX : e.creadoEn())
                        .thenComparing(e -> e.id().toString()))
                .toList();

        // Primero se apartan las limpias, para que «Juan 2» no se quede sin
        // la suya porque el segundo «Juan» llegó antes a pedirla.
        Map<String, UUID> limpias = new HashMap<>();
        for (Entrada e : orden) {
            String base = base(e);
            limpias.putIfAbsent(base, e.id());
        }

        Set<String> usadas = new HashSet<>(limpias.keySet());
        Map<UUID, String> resultado = new HashMap<>();
        for (Entrada e : orden) {
            String base = base(e);
            if (e.id().equals(limpias.get(base))) {
                resultado.put(e.id(), base);
                continue;
            }
            int n = 2;
            String candidata;
            do {
                candidata = base + "-" + n++;
            } while (usadas.contains(candidata));
            usadas.add(candidata);
            resultado.put(e.id(), candidata);
        }
        return resultado;
    }

    /** Si el texto puede ser una dirección. Lo demás ni se busca. */
    public static boolean valida(String direccion) {
        return direccion != null && direccion.length() <= LARGO_MAXIMO + 6
                && VALIDA.matcher(direccion).matches();
    }

    private static String base(Entrada e) {
        String limpia = limpiar(e.nombre());
        // Sin nada que usar, el principio del id: feo, pero no choca.
        return limpia.isEmpty() ? e.id().toString().substring(0, 8) : limpia;
    }

    private static String recortarGuiones(String s) {
        int i = 0, j = s.length();
        while (i < j && s.charAt(i) == '-') i++;
        while (j > i && s.charAt(j - 1) == '-') j--;
        return s.substring(i, j);
    }
}
