package com.voces.backend.visitas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que enseña el panel de las visitas del sitio en un periodo: cada día y,
 * sumado en todo el periodo, las páginas, de dónde llegaron, los equipos y
 * los idiomas. Solo totales: no hay nada de quién visitó.
 *
 * @param porDia       un día por fila, del más viejo al de hoy, también los
 *                     días sin visitas
 * @param visitantes   la suma de las personas de cada día: quien vino dos
 *                     días cuenta dos veces
 * @param paginas      las {@link #PAGINAS} más vistas
 */
public record ResumenDeVisitas(
        String desde,
        String hasta,
        String zona,
        long vistas,
        long visitantes,
        List<Dia> porDia,
        List<Fila> paginas,
        List<Fila> origenes,
        List<Fila> dispositivos,
        List<Fila> idiomas
) {

    static final int PAGINAS = 25;

    /** {@code dia} en ISO (2026-12-06), en la zona de CuentaDeVisitas. */
    public record Dia(String dia, long vistas, long visitantes) {}

    public record Fila(String clave, long cuenta) {}

    /** Una fila de visitas_del_sitio tal como sale de la base. */
    public record DeLaBase(LocalDate dia, String tipo, String clave, long cuenta) {}

    /** Sin base ni Spring: lo arma ContadorDeVisitas con lo que leyó. */
    public static ResumenDeVisitas de(List<DeLaBase> filas, LocalDate desde, LocalDate hasta) {
        Map<LocalDate, long[]> dias = new LinkedHashMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) dias.put(d, new long[2]);

        Map<String, Map<String, Long>> porTipo = new HashMap<>();
        for (DeLaBase f : filas) {
            if (f.dia().isBefore(desde) || f.dia().isAfter(hasta)) continue;
            switch (f.tipo()) {
                case CuentaDeVisitas.VISTAS -> dias.get(f.dia())[0] += f.cuenta();
                case CuentaDeVisitas.VISITANTES -> dias.get(f.dia())[1] += f.cuenta();
                default -> porTipo.computeIfAbsent(f.tipo(), t -> new HashMap<>())
                        .merge(f.clave(), f.cuenta(), Long::sum);
            }
        }

        List<Dia> porDia = new ArrayList<>();
        long vistas = 0, visitantes = 0;
        for (Map.Entry<LocalDate, long[]> e : dias.entrySet()) {
            porDia.add(new Dia(e.getKey().toString(), e.getValue()[0], e.getValue()[1]));
            vistas += e.getValue()[0];
            visitantes += e.getValue()[1];
        }

        return new ResumenDeVisitas(desde.toString(), hasta.toString(), CuentaDeVisitas.ZONA.getId(),
                vistas, visitantes, porDia,
                ordenadas(porTipo.get(CuentaDeVisitas.PAGINA), PAGINAS),
                ordenadas(porTipo.get(CuentaDeVisitas.ORIGEN), Integer.MAX_VALUE),
                ordenadas(porTipo.get(CuentaDeVisitas.DISPOSITIVO), Integer.MAX_VALUE),
                ordenadas(porTipo.get(CuentaDeVisitas.IDIOMA), Integer.MAX_VALUE));
    }

    /** De más a menos; a igual cuenta, por nombre, para que no bailen. */
    private static List<Fila> ordenadas(Map<String, Long> cuentas, int cuantas) {
        if (cuentas == null) return List.of();
        return cuentas.entrySet().stream()
                .map(e -> new Fila(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Fila::cuenta).reversed().thenComparing(Fila::clave))
                .limit(cuantas)
                .toList();
    }
}
