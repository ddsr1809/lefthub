package com.voces.backend.cuenta;

import com.voces.backend.modelo.Reporte;
import com.voces.backend.modelo.Repositorios;
import com.voces.backend.modelo.Usuario;
import com.voces.backend.seguridad.EstadoDeSesiones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/**
 * Borrar una cuenta por completo. Lo piden la app (DELETE /api/cuenta) y el
 * sitio (DELETE /api/web/cuenta): es la misma cuenta en los dos.
 *
 * Revoca el vínculo con Apple si lo hay y elimina al usuario. Es irreversible
 * y no pasa por soporte, como exige la Guideline 5.1.1(v). No es una
 * desactivación ni una pausa.
 *
 * Los favoritos se van en cascada por la clave foránea; los reportes quedan
 * anónimos porque su referencia es ON DELETE SET NULL, así el historial de
 * moderación no se pierde al borrar una cuenta.
 */
@Service
public class BorradoDeCuenta {

    private static final Logger log = LoggerFactory.getLogger(BorradoDeCuenta.class);

    private final Repositorios.Usuarios usuarios;
    private final Repositorios.Reportes reportes;
    private final AppleService apple;
    private final EstadoDeSesiones estados;

    public BorradoDeCuenta(Repositorios.Usuarios usuarios, Repositorios.Reportes reportes,
                           AppleService apple, EstadoDeSesiones estados) {
        this.usuarios = usuarios;
        this.reportes = reportes;
        this.apple = apple;
        this.estados = estados;
    }

    @Transactional
    public void borrar(UUID uid) {
        Usuario usuario = usuarios.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Esa cuenta ya no existe."));

        if (usuario.getAppleRefresh() != null && !usuario.getAppleRefresh().isBlank()) {
            try {
                apple.revocar(usuario.getAppleRefresh());
                log.info("Vínculo con Apple revocado para {}", uid);
            } catch (Exception e) {
                // Si Apple falla seguimos adelante: dejar la cuenta a medio
                // borrar sería peor para el usuario. Queda registrado para
                // reintentarlo desde el panel.
                log.error("Revocación en Apple fallida para {}", uid, e);

                Reporte incidencia = new Reporte();
                incidencia.setMotivo("apple_revoke_failed");
                incidencia.setDetalle(recortar(e.getMessage(), 300));
                reportes.save(incidencia);
            }
        }

        usuarios.delete(usuario);
        estados.olvidar(uid);
        log.info("Cuenta {} eliminada por completo", uid);
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null) return null;
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
