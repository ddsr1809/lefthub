package com.voces.backend.cuentaweb;

import com.voces.backend.auth.ServicioJwt;
import com.voces.backend.auth.VerificadorIdentidad;
import com.voces.backend.config.RelayProperties;
import com.voces.backend.config.SeguridadConfig.Sesion;
import com.voces.backend.cuenta.BorradoDeCuenta;
import com.voces.backend.directorio.Catalogo;
import com.voces.backend.directorio.VideosVistos;
import com.voces.backend.modelo.Canal;
import com.voces.backend.modelo.Dtos;
import com.voces.backend.modelo.Repositorios;
import com.voces.backend.modelo.Usuario;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * La cuenta en el sitio (ver CuentaWeb). Es la misma cuenta de la app: quien
 * entra con la misma cuenta de Google ve en los dos lados a quién sigue y qué
 * videos ya vio.
 *
 * <ul>
 *   <li>POST   /api/web/entrar: con el token de Google Identity Services.</li>
 *   <li>GET    /api/web/cuenta: el correo, a quién sigue y los videos vistos.
 *       401 sin sesión: el sitio enseña «Entrar».</li>
 *   <li>PUT/DELETE /api/web/seguidos/{creador|medio|canal}/{id}</li>
 *   <li>PUT    /api/web/vistos/{videoId}: al abrir un video desde el sitio.</li>
 *   <li>POST   /api/web/vistos: varios de una vez. El sitio guarda en el
 *       navegador los que abrió sin que la marca llegara (la página se fue
 *       a YouTube) y los manda al cargar la siguiente.</li>
 *   <li>POST   /api/web/salir: borra la cookie de este navegador.</li>
 *   <li>DELETE /api/web/cuenta: borra la cuenta por completo, también en la app.</li>
 * </ul>
 *
 * Seguir desde aquí solo guarda a quién se sigue. Los avisos los recibe el
 * teléfono: la app se suscribe sola a los temas de FCM al leer el perfil
 * (DirectorioRepo.sincronizarTopics), la próxima vez que se abra.
 *
 * Desde el sitio no se guardan la IP, la compañía de internet ni el
 * navegador de la persona, a diferencia de la app (acceso/RegistroDeAcceso).
 */
@RestController
@RequestMapping("/api/web")
public class CuentaWebController {

    private static final Logger log = LoggerFactory.getLogger(CuentaWebController.class);

    private final Repositorios.Usuarios usuarios;
    private final Repositorios.Creadores creadores;
    private final Repositorios.Productoras productoras;
    private final Catalogo catalogo;
    private final VideosVistos vistos;
    private final VerificadorIdentidad verificador;
    private final ServicioJwt jwt;
    private final BorradoDeCuenta borrado;
    private final boolean cookieSegura;

    public CuentaWebController(Repositorios.Usuarios usuarios, Repositorios.Creadores creadores,
                               Repositorios.Productoras productoras, Catalogo catalogo,
                               VideosVistos vistos, VerificadorIdentidad verificador,
                               ServicioJwt jwt, BorradoDeCuenta borrado, RelayProperties config) {
        this.usuarios = usuarios;
        this.creadores = creadores;
        this.productoras = productoras;
        this.catalogo = catalogo;
        this.vistos = vistos;
        this.verificador = verificador;
        this.jwt = jwt;
        this.borrado = borrado;
        this.cookieSegura = config.web().cookieSegura();
    }

    /** Lo que manda el sitio al entrar: el token (credential) de Google Identity Services. */
    public record Entrar(String credencial) {}

    /** Varios videos vistos de una vez. */
    public record Vistos(List<String> videos) {}

    /** Los que se aceptan en una sola petición: el sitio guarda como mucho 100. */
    static final int VISTOS_DE_UNA_VEZ = 100;

    /**
     * La cuenta, como la ve el sitio. Solo lo que el sitio usa.
     *
     * @param creadores a quién sigue (los favoritos de la app)
     * @param medios    los medios (productoras) que sigue
     * @param canales   los canales de YouTube que sigue por sí solos
     * @param vistos    los videos que abrió o marcó como vistos, del más reciente al más viejo
     * @param nueva     al entrar: la cuenta se creó ahora, todavía no se usó en la app
     */
    public record Cuenta(String correo, List<UUID> creadores, List<UUID> medios, List<UUID> canales,
                         List<String> vistos, boolean nueva) {}

    @PostMapping("/entrar")
    @Transactional
    public Cuenta entrar(@RequestBody(required = false) Entrar peticion, HttpServletResponse respuesta) {
        String credencial = peticion == null ? null : peticion.credencial();
        if (credencial == null || credencial.isBlank() || credencial.length() > 4096) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta la cuenta de Google.");
        }
        VerificadorIdentidad.Identidad identidad = verificador.verificarGoogle(credencial.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "No pudimos verificar tu cuenta de Google. Inténtalo otra vez."));

        // La misma cuenta que la app: la de este proveedor y este sub. Si
        // todavía no existe (nunca entró con Google en la app), se crea sin
        // teléfono. Cuando entre con Google en la app, AuthController la
        // encuentra y le suma lo que tenía como invitado.
        boolean nueva = false;
        Usuario usuario = usuarios.findByProveedorAndProveedorSub(identidad.proveedor(), identidad.sub()).orElse(null);
        if (usuario == null) {
            usuario = new Usuario();
            usuario.setProveedor(identidad.proveedor());
            usuario.setProveedorSub(identidad.sub());
            nueva = true;
        }
        if (identidad.email() != null && !identidad.email().isBlank()) usuario.setEmail(identidad.email());
        usuario.setVistoEn(Instant.now());
        usuario = usuarios.save(usuario);

        respuesta.addHeader(HttpHeaders.SET_COOKIE,
                CuentaWeb.cookie(jwt.emitirWeb(usuario), Duration.ofDays(jwt.diasDeSesionWeb()), cookieSegura));
        if (nueva) log.info("Cuenta nueva desde el sitio: {}", usuario.getId());
        return cuentaDe(usuario, nueva);
    }

    @GetMapping("/cuenta")
    @Transactional(readOnly = true)
    public Cuenta cuenta() {
        return cuentaDe(usuarioActual(), false);
    }

    /**
     * Seguir: lo mismo que hace la app (DirectorioController). Un «creador»
     * que en realidad es un medio del directorio se guarda como medio, como
     * hace la app.
     */
    @PutMapping("/seguidos/{tipo}/{id}")
    @Transactional
    public Dtos.RespuestaSimple seguir(@PathVariable String tipo, @PathVariable UUID id) {
        Usuario usuario = usuarioActual();
        switch (tipo) {
            case "creador" -> {
                if (creadores.existsById(id)) usuario.getFavoritos().add(id);
                else if (productoras.existsById(id)) usuario.getProductorasSeguidas().add(id);
                else throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese creador no existe.");
            }
            case "medio" -> {
                if (!productoras.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese medio no existe.");
                usuario.getProductorasSeguidas().add(id);
            }
            case "canal" -> {
                Canal canal = catalogo.vista().canal(id);
                if (canal == null || canal.getCanalDeYouTube() == null) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese canal no existe.");
                }
                usuario.getCanalesSeguidos().add(id);
            }
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se puede seguir eso.");
        }
        return Dtos.RespuestaSimple.de("Listo. Los avisos te llegan en la app.");
    }

    @DeleteMapping("/seguidos/{tipo}/{id}")
    @Transactional
    public Dtos.RespuestaSimple dejarDeSeguir(@PathVariable String tipo, @PathVariable UUID id) {
        Usuario usuario = usuarioActual();
        switch (tipo) {
            case "creador" -> {
                usuario.getFavoritos().remove(id);
                usuario.getProductorasSeguidas().remove(id);
            }
            case "medio" -> usuario.getProductorasSeguidas().remove(id);
            case "canal" -> usuario.getCanalesSeguidos().remove(id);
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se puede seguir eso.");
        }
        return Dtos.RespuestaSimple.de("Listo. Ya no lo sigues.");
    }

    /** Apuntar un video como visto. aMano: la persona tocó «Ya lo vi». */
    @PutMapping("/vistos/{videoId}")
    public Dtos.RespuestaSimple marcarVisto(@PathVariable String videoId,
                                            @RequestParam(defaultValue = "false") boolean aMano) {
        if (!VideosVistos.idValido(videoId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ese video no es válido.");
        }
        vistos.marcar(exigir(), List.of(videoId), aMano);
        return Dtos.RespuestaSimple.de("Apuntado.");
    }

    @PostMapping("/vistos")
    public Dtos.RespuestaSimple marcarVistos(@RequestBody(required = false) Vistos peticion) {
        UUID uid = exigir();
        if (peticion == null || peticion.videos() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan los videos.");
        }
        if (peticion.videos().size() > VISTOS_DE_UNA_VEZ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Son demasiados videos de una vez.");
        }
        int n = vistos.marcar(uid, peticion.videos(), false);
        return Dtos.RespuestaSimple.de(n == 1 ? "Un video apuntado." : n + " videos apuntados.");
    }

    /**
     * Salir en este navegador: borra la cookie. No hace falta sesión (una
     * caducada también se borra). Para cerrar las demás sesiones está la app.
     */
    @PostMapping("/salir")
    public Dtos.RespuestaSimple salir(HttpServletResponse respuesta) {
        respuesta.addHeader(HttpHeaders.SET_COOKIE, CuentaWeb.cookieBorrada(cookieSegura));
        return Dtos.RespuestaSimple.de("Saliste de tu cuenta en este navegador.");
    }

    /** Borra la cuenta por completo, también en la app (ver BorradoDeCuenta). */
    @DeleteMapping("/cuenta")
    public Dtos.RespuestaSimple borrar(HttpServletResponse respuesta) {
        UUID uid = exigir();
        borrado.borrar(uid);
        respuesta.addHeader(HttpHeaders.SET_COOKIE, CuentaWeb.cookieBorrada(cookieSegura));
        log.info("Cuenta {} borrada desde el sitio", uid);
        return Dtos.RespuestaSimple.de("Tu cuenta quedó borrada.");
    }

    // -------------------------------------------------------------------------

    private Cuenta cuentaDe(Usuario usuario, boolean nueva) {
        return new Cuenta(
                usuario.getEmail(),
                List.copyOf(usuario.getFavoritos()),
                List.copyOf(usuario.getProductorasSeguidas()),
                List.copyOf(usuario.getCanalesSeguidos()),
                vistos.de(usuario.getId()).stream().map(VideosVistos.Marca::videoId).toList(),
                nueva);
    }

    /**
     * La cuenta de la sesión. Aquí solo llega una sesión del sitio (FiltroJwt
     * no acepta otra en /api/web), así que sin ella, 401.
     */
    private static UUID exigir() {
        UUID uid = Sesion.uidActual();
        if (uid == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Entra con tu cuenta de Google.");
        }
        return uid;
    }

    private Usuario usuarioActual() {
        UUID uid = exigir();
        return usuarios.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Esa cuenta ya no existe."));
    }
}
