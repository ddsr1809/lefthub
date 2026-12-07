package com.voces.backend.seguridad;

import com.voces.backend.acceso.RegistroDeAcceso;
import com.voces.backend.cuentaweb.CuentaWeb;
import com.voces.backend.publico.SitioPublico;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cuántas veces por minuto se puede entrar desde una misma IP.
 *
 * Cada llamada a /api/auth/anonimo con un identificador nuevo crea una cuenta.
 * Sin límite, un script podía llenar la tabla de usuarios, inflar las cifras
 * del panel o probar tokens de Google y Apple sin parar. Aplica solo a las
 * rutas de entrar (/api/auth/...), no al resto de la app.
 *
 * Es generoso a propósito: en México muchos teléfonos salen a internet por la
 * misma IP de su compañía (CGNAT), y una persona mayor que no puede entrar no
 * vuelve. 60 de margen y una más cada dos segundos (unas 43 000 al día por
 * IP). Corta una inundación; no estorba a nadie que use la app.
 *
 * Vive en memoria, como anuncios/Intentos: hay un solo servidor, y si se
 * reinicia lo peor que pasa es que todas las IPs recuperan su margen.
 *
 * <h2>El sitio</h2>
 *
 * La API pública del sitio (/api/publico/**, ver publico/SitioPublico) lleva
 * su propio límite, separado de este: {@link #paraElSitio()}. No hay cuentas
 * que crear, pero sí bots que bajan todo una y otra vez. Una visita pide unas
 * cuantas listas y «En vivo» se refresca cada minuto; con el mismo cuidado
 * por el CGNAT, 120 de margen y dos más por segundo. Las respuestas ya
 * vienen de la caché, así que esto no protege a la base: frena al que abusa.
 *
 * <h2>La cuenta del sitio</h2>
 *
 * /api/web (ver cuentaweb/CuentaWeb) lleva otro, {@link #paraLaCuentaWeb()}:
 * cada página pide la cuenta una vez, y se apunta un video al abrirlo. Entrar
 * con Google también pasa por aquí. 60 de margen y uno más por segundo.
 */
public class LimiteDePeticiones extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LimiteDePeticiones.class);

    static final int MARGEN = 60;
    static final Duration RECARGA = Duration.ofSeconds(2);
    private static final int TOPE = 20_000;
    private static final String RUTAS = "/api/auth/";
    private static final String MENSAJE =
            "Hay demasiadas personas entrando desde tu red. Vuelve a intentarlo en unos segundos.";

    /** Los del sitio: ver «El sitio» arriba. */
    static final int MARGEN_SITIO = 120;
    static final Duration RECARGA_SITIO = Duration.ofMillis(500);
    private static final String MENSAJE_SITIO =
            "Se hicieron demasiadas consultas desde tu red. Vuelve a intentarlo en unos segundos.";

    /** Los de la cuenta del sitio: ver «La cuenta del sitio» arriba. */
    static final int MARGEN_CUENTA_WEB = 60;
    static final Duration RECARGA_CUENTA_WEB = Duration.ofSeconds(1);

    private final Clock reloj;
    private final String rutas;
    private final int margen;
    private final Duration recarga;
    private final String mensaje;
    private final Map<String, Cubeta> cubetas = new ConcurrentHashMap<>();

    /** El de las rutas de entrar. */
    public LimiteDePeticiones() {
        this(Clock.systemUTC());
    }

    LimiteDePeticiones(Clock reloj) {
        this(reloj, RUTAS, MARGEN, RECARGA, MENSAJE);
    }

    LimiteDePeticiones(Clock reloj, String rutas, int margen, Duration recarga, String mensaje) {
        this.reloj = reloj;
        this.rutas = rutas;
        this.margen = margen;
        this.recarga = recarga;
        this.mensaje = mensaje;
    }

    /** El de la API pública del sitio, con su propio margen y sus propias cubetas. */
    public static LimiteDePeticiones paraElSitio() {
        return paraElSitio(Clock.systemUTC());
    }

    static LimiteDePeticiones paraElSitio(Clock reloj) {
        return new LimiteDePeticiones(reloj, SitioPublico.PREFIJO, MARGEN_SITIO, RECARGA_SITIO, MENSAJE_SITIO);
    }

    /** El de la cuenta del sitio (/api/web), con sus propias cubetas. */
    public static LimiteDePeticiones paraLaCuentaWeb() {
        return paraLaCuentaWeb(Clock.systemUTC());
    }

    static LimiteDePeticiones paraLaCuentaWeb(Clock reloj) {
        return new LimiteDePeticiones(reloj, CuentaWeb.PREFIJO, MARGEN_CUENTA_WEB, RECARGA_CUENTA_WEB, MENSAJE_SITIO);
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest peticion) {
        return !peticion.getServletPath().startsWith(rutas);
    }

    /**
     * Hay tres de estos en la cadena. OncePerRequestFilter marca la petición
     * con el nombre de la clase, y el segundo creería que ya pasó por él:
     * cada uno lleva su propia marca, con sus rutas.
     */
    @Override
    protected String getAlreadyFilteredAttributeName() {
        return LimiteDePeticiones.class.getName() + ":" + rutas + ALREADY_FILTERED_SUFFIX;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest peticion,
                                    @NonNull HttpServletResponse respuesta,
                                    @NonNull FilterChain cadena) throws ServletException, IOException {
        String ip = RegistroDeAcceso.ipDelCliente(peticion);
        if (ip != null && !permitir(ip, reloj.instant())) {
            log.warn("Demasiadas peticiones a {} desde una misma IP; se frena un momento", rutas);
            respuesta.setStatus(429);
            respuesta.setHeader("Retry-After", String.valueOf(Math.max(1, recarga.toSeconds()) * 5));
            respuesta.setContentType("application/json");
            respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
            respuesta.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\","
                    + "\"message\":\"" + mensaje + "\"}");
            return;
        }
        cadena.doFilter(peticion, respuesta);
    }

    /** ¿Le queda margen a esta IP? Si sí, lo gasta. */
    boolean permitir(String ip, Instant ahora) {
        if (cubetas.size() >= TOPE) {
            cubetas.values().removeIf(c -> c.llena(ahora));
            if (cubetas.size() >= TOPE) cubetas.clear();
        }
        return cubetas.computeIfAbsent(ip, k -> new Cubeta(margen, recarga, ahora)).gastar(ahora);
    }

    private static final class Cubeta {

        private final int margen;
        private final Duration recarga;
        private double fichas;
        private Instant ultima;

        Cubeta(int margen, Duration recarga, Instant ahora) {
            this.margen = margen;
            this.recarga = recarga;
            this.fichas = margen;
            this.ultima = ahora;
        }

        synchronized boolean gastar(Instant ahora) {
            recargar(ahora);
            if (fichas < 1) return false;
            fichas -= 1;
            return true;
        }

        synchronized boolean llena(Instant ahora) {
            recargar(ahora);
            return fichas >= margen;
        }

        private void recargar(Instant ahora) {
            long transcurrido = Duration.between(ultima, ahora).toMillis();
            if (transcurrido <= 0) return;
            fichas = Math.min(margen, fichas + transcurrido / (double) recarga.toMillis());
            ultima = ahora;
        }
    }
}
