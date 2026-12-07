package com.voces.backend.cuentaweb;

import com.voces.backend.seguridad.CifrasDeLaApp;
import com.voces.backend.seguridad.FiltroDeApp;
import com.voces.backend.seguridad.ModosDeLaApp;
import com.voces.backend.seguridad.ModosDeLaApp.Modo;
import com.voces.backend.seguridad.VerificadorAppCheck;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Quién puede llamar a la cuenta del sitio (/api/web). Es lo que FiltroDeApp
 * hace con la app, pero para un navegador. Ver CuentaWeb.
 *
 * <ol>
 *   <li><b>El origen.</b> Solo el sitio (CORS_ORIGENES_PUBLICO). Con la
 *       cookie SameSite=Strict, otra página ya no podría mandar la sesión;
 *       esto lo asegura también en navegadores viejos. 403 si no.</li>
 *   <li><b>App Check del sitio</b> (reCAPTCHA Enterprise), en el modo que se
 *       eligió en el panel: apagado, avisar o exigir. Al exigir, 403 con
 *       X-App-Motivo: web; el sitio pide un token nuevo y repite una vez.
 *       Cerrar sesión no lo necesita: salir siempre tiene que funcionar.</li>
 * </ol>
 *
 * La consulta previa de CORS (OPTIONS) no pasa por aquí: la contesta Spring
 * antes, con la regla de CORS de /api/web.
 */
public class FiltroDeLaCuentaWeb extends OncePerRequestFilter {

    static final String MOTIVO_ORIGEN = "origen";
    static final String MOTIVO_APP_CHECK = "web";

    private final List<String> origenes;
    private final VerificadorAppCheck appCheck;
    private final ModosDeLaApp modos;
    private final CifrasDeLaApp cifras;

    public FiltroDeLaCuentaWeb(List<String> origenes, VerificadorAppCheck appCheck,
                               ModosDeLaApp modos, CifrasDeLaApp cifras) {
        this.origenes = List.copyOf(origenes);
        this.appCheck = appCheck;
        this.modos = modos;
        this.cifras = cifras;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest peticion) {
        return !CuentaWeb.es(peticion.getServletPath())
                || "OPTIONS".equalsIgnoreCase(peticion.getMethod());
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest peticion,
                                    @NonNull HttpServletResponse respuesta,
                                    @NonNull FilterChain cadena) throws ServletException, IOException {
        if (!CuentaWeb.delSitio(peticion.getHeader("Origin"), origenes)) {
            responder(respuesta, MOTIVO_ORIGEN, "Esto solo se puede hacer desde vocesdeizquierda.com.");
            return;
        }

        if (CuentaWeb.SALIR.equals(peticion.getServletPath())) {
            cadena.doFilter(peticion, respuesta);
            return;
        }

        Modo modo = modos.actuales().web();
        if (modo != Modo.APAGADO && appCheck.webConfigurado()) {
            VerificadorAppCheck.Resultado r = appCheck.verificarWeb(peticion.getHeader(VerificadorAppCheck.CABECERA));
            boolean rechazar = modo == Modo.EXIGIR
                    && r != VerificadorAppCheck.Resultado.OK && r != VerificadorAppCheck.Resultado.SIN_VERIFICAR;
            cifras.anotarWeb(r, rechazar);
            if (rechazar) {
                responder(respuesta, MOTIVO_APP_CHECK,
                        "No pudimos comprobar este navegador. Recarga la página e inténtalo otra vez.");
                return;
            }
        }

        cadena.doFilter(peticion, respuesta);
    }

    private static void responder(HttpServletResponse respuesta, String motivo, String mensaje) throws IOException {
        respuesta.setStatus(403);
        respuesta.setHeader(FiltroDeApp.CABECERA_MOTIVO, motivo);
        respuesta.setContentType("application/json");
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write("{\"status\":403,\"message\":\"" + mensaje + "\"}");
    }
}
