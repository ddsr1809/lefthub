package com.voces.backend.cuenta;

import com.voces.backend.seguridad.EstadoDeSesiones;
import com.voces.backend.config.SeguridadConfig.Sesion;
import com.voces.backend.modelo.Dtos;
import com.voces.backend.modelo.Reporte;
import com.voces.backend.modelo.Repositorios;
import com.voces.backend.modelo.Usuario;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CuentaController {

    private static final Logger log = LoggerFactory.getLogger(CuentaController.class);

    private final Repositorios.Usuarios usuarios;
    private final Repositorios.Publicaciones publicaciones;
    private final Repositorios.Reportes reportes;
    private final EstadoDeSesiones estados;
    private final BorradoDeCuenta borrado;

    public CuentaController(Repositorios.Usuarios usuarios,
                            Repositorios.Publicaciones publicaciones,
                            Repositorios.Reportes reportes,
                            EstadoDeSesiones estados,
                            BorradoDeCuenta borrado) {
        this.usuarios = usuarios;
        this.publicaciones = publicaciones;
        this.reportes = reportes;
        this.estados = estados;
        this.borrado = borrado;
    }

    /**
     * Cerrar sesión en todos los teléfonos y navegadores donde esté abierta
     * esta cuenta, este incluido. Para quien perdió el teléfono o cree que
     * alguien más entró en su cuenta.
     *
     * Los tokens emitidos hasta ahora dejan de valer al momento, y ningún
     * teléfono queda ligado a la cuenta: para volver a entrar hay que
     * hacerlo con Google o Apple. A una cuenta de invitado no se le puede
     * hacer: sin teléfono ligado, no habría forma de recuperarla.
     */
    @PostMapping("/cuenta/cerrar-sesiones")
    @Transactional
    public Dtos.RespuestaSimple cerrarSesiones() {
        UUID uid = Sesion.exigir();
        Usuario usuario = usuarios.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Esa cuenta ya no existe."));
        if (usuario.esAnonimo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Una cuenta de invitado solo está en este teléfono. Guárdala con Google o Apple primero.");
        }
        usuario.cerrarSesiones(Instant.now());
        estados.olvidar(uid);
        log.info("Sesiones cerradas por la propia cuenta {}", uid);
        return Dtos.RespuestaSimple.de("Listo. Se cerró la sesión en todos los teléfonos y navegadores.");
    }

    /**
     * Reporte de enlace roto.
     *
     * Es la puerta de entrada al sistema de redirección de emergencia: cuando
     * llegan reportes, el equipo apunta ese contenido a otra plataforma y avisa
     * a toda la audiencia de una vez.
     */
    @PostMapping("/reportes")
    @Transactional
    public Dtos.RespuestaSimple reportar(@Valid @RequestBody Dtos.Reporte peticion) {
        UUID uid = Sesion.exigir();

        boolean sinVideo = peticion.videoId() == null || peticion.videoId().isBlank();
        if (sinVideo && peticion.creadorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Falta el contenido reportado.");
        }

        Reporte reporte = new Reporte();
        reporte.setUsuarioId(uid);
        reporte.setVideoId(peticion.videoId());
        reporte.setCreadorId(peticion.creadorId());
        reporte.setMotivo(recortar(peticion.motivoSeguro(), 500));
        reportes.save(reporte);

        // Contador rápido para que el panel muestre los casos calientes primero.
        if (!sinVideo) {
            publicaciones.sumarReporte(peticion.videoId());
        }

        return Dtos.RespuestaSimple.de("Gracias. Vamos a revisar ese enlace.");
    }

    /** Borrado completo de la cuenta. Ver BorradoDeCuenta. */
    @DeleteMapping("/cuenta")
    public Dtos.RespuestaSimple borrarCuenta() {
        borrado.borrar(Sesion.exigir());
        return Dtos.RespuestaSimple.de("Cuenta borrada.");
    }

    private String recortar(String texto, int maximo) {
        if (texto == null) return null;
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
