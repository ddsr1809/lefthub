package com.voces.backend.visitas;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Las visitas del día que todavía no se guardan en la base, en memoria.
 *
 * Cada visita suma uno a unos cuantos totales del día ({@link Clave}):
 *
 * <ul>
 *   <li>{@code vistas}: páginas abiertas;</li>
 *   <li>{@code visitantes}: personas distintas en el día, por su huella
 *       (ReglasDeVisitas.huella). Las huellas del día viven solo aquí y se
 *       tiran, con la sal, al cambiar de día;</li>
 *   <li>{@code pagina} e {@code idioma}: por cada página abierta;</li>
 *   <li>{@code origen}: solo al llegar de fuera (no al pasar de una página
 *       del sitio a otra);</li>
 *   <li>{@code dispositivo}: una vez por persona en el día.</li>
 * </ul>
 *
 * ContadorDeVisitas saca lo pendiente cada minuto ({@link #sacar()}) y lo
 * suma en la base. Si el servidor se reinicia, se pierde ese minuto y las
 * huellas del día: quien vuelva ese día cuenta como persona nueva.
 *
 * Los días van en la hora de Hermosillo, como el resto del servidor.
 *
 * Sin Spring ni base, para poder probarlo solo. Va con synchronized: el sitio
 * recibe pocas visitas por segundo y cada una es un puñado de sumas.
 */
public class CuentaDeVisitas {

    public static final ZoneId ZONA = ZoneId.of("America/Hermosillo");

    /** Páginas distintas en un día. Más allá, cuentan como «otra»: que un script no llene la tabla. */
    static final int TOPE_PAGINAS = 2_000;

    /** Personas distintas que se recuerdan en un día. Más allá, ya no se cuentan nuevas. */
    static final int TOPE_VISITANTES = 500_000;

    public static final String VISTAS = "vistas";
    public static final String VISITANTES = "visitantes";
    public static final String PAGINA = "pagina";
    public static final String ORIGEN = "origen";
    public static final String DISPOSITIVO = "dispositivo";
    public static final String IDIOMA = "idioma";

    /** Una fila de visitas_del_sitio. {@code clave} va vacía en vistas y visitantes. */
    public record Clave(LocalDate dia, String tipo, String clave) {}

    private final Clock reloj;
    private final SecureRandom azar = new SecureRandom();

    private LocalDate dia;
    private byte[] sal;
    private final Set<Long> visitantes = new HashSet<>();
    private final Set<String> paginas = new HashSet<>();
    private Map<Clave, Integer> pendientes = new HashMap<>();

    public CuentaDeVisitas() {
        this(Clock.system(ZONA));
    }

    CuentaDeVisitas(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Anota una página abierta. Un bot no cuenta.
     *
     * @param ruta       location.pathname
     * @param referencia document.referrer
     * @param campana    el utm_source del enlace
     */
    public synchronized void anotar(String ruta, String referencia, String campana, String ip, String agente) {
        if (ReglasDeVisitas.esBot(agente)) return;
        LocalDate hoy = LocalDate.now(reloj.withZone(ZONA));
        if (!hoy.equals(dia)) empezarDia(hoy);

        String pagina = ReglasDeVisitas.pagina(ruta);
        if (!paginas.contains(pagina)) {
            if (paginas.size() >= TOPE_PAGINAS) pagina = ReglasDeVisitas.OTRA;
            else paginas.add(pagina);
        }

        sumar(VISTAS, "");
        sumar(PAGINA, pagina);
        sumar(IDIOMA, ReglasDeVisitas.idioma(pagina));

        String origen = ReglasDeVisitas.origen(referencia, campana);
        if (origen != null) sumar(ORIGEN, origen);

        if (visitantes.size() < TOPE_VISITANTES && visitantes.add(ReglasDeVisitas.huella(sal, ip, agente))) {
            sumar(VISITANTES, "");
            sumar(DISPOSITIVO, ReglasDeVisitas.dispositivo(agente));
        }
    }

    /** Lo pendiente, para guardarlo; aquí queda vacío. */
    public synchronized Map<Clave, Integer> sacar() {
        Map<Clave, Integer> fuera = pendientes;
        pendientes = new HashMap<>();
        return fuera;
    }

    /** Lo que no se pudo guardar vuelve, para el siguiente intento. */
    public synchronized void devolver(Map<Clave, Integer> noGuardado) {
        noGuardado.forEach((k, n) -> pendientes.merge(k, n, Integer::sum));
    }

    /** El día de hoy en la zona de las visitas. */
    public LocalDate hoy() {
        return LocalDate.now(reloj.withZone(ZONA));
    }

    private void empezarDia(LocalDate hoy) {
        dia = hoy;
        sal = new byte[32];
        azar.nextBytes(sal);
        visitantes.clear();
        paginas.clear();
    }

    private void sumar(String tipo, String clave) {
        pendientes.merge(new Clave(dia, tipo, clave), 1, Integer::sum);
    }
}
