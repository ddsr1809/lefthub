package com.voces.backend.config;

import com.voces.backend.seguridad.EstadoDeSesiones;
import com.voces.backend.auth.ServicioJwt;
import com.voces.backend.cuentaweb.CuentaWeb;
import com.voces.backend.publico.SitioPublico;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee el token de sesion de la cabecera Authorization y monta la autenticacion
 * de Spring.
 *
 * Una firma valida no basta: la cuenta tiene que seguir existiendo, y nadie
 * tiene que haber cerrado sus sesiones despues de emitir el token (ver
 * seguridad/EstadoDeSesiones). ROLE_ADMIN exige las dos cosas: que el token
 * se emitiera con el rol (claim 'adm', solo al entrar con Google o Apple) y
 * que la cuenta lo siga teniendo en la base. Quitar el rol en el panel surte
 * efecto en segundos, no cuando caduca el token.
 *
 * Un token que no pasa se trata como una peticion sin sesion: las rutas que
 * la exigen contestan 401 y la app abre una nueva.
 *
 * La cuenta del sitio (/api/web, ver cuentaweb/CuentaWeb) va al revés: ahí
 * el token sale de su cookie y nunca de la cabecera, y solo vale uno del
 * sitio (claim 'web'). En el resto de la API, uno del sitio no vale. Así,
 * una sesión del navegador no abre las rutas de la app, ni una de la app
 * las del sitio.
 */
public class FiltroJwt extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final ServicioJwt jwt;
    private final EstadoDeSesiones estados;

    public FiltroJwt(ServicioJwt jwt, EstadoDeSesiones estados) {
        this.jwt = jwt;
        this.estados = estados;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest peticion,
            @NonNull HttpServletResponse respuesta,
            @NonNull FilterChain cadena
    ) throws ServletException, IOException {

        boolean delSitio = CuentaWeb.es(peticion.getServletPath());
        String token = delSitio ? CuentaWeb.tokenDe(peticion) : deLaCabecera(peticion);

        if (token != null) {
            jwt.verificar(token)
               .filter(sesion -> sesion.web() == delSitio)
               .ifPresent(sesion -> {
                   // Si la base no responde, la excepcion sube y la peticion
                   // falla con 500: mejor que un 401, que haria a la app
                   // olvidar una sesion que sigue siendo buena.
                   EstadoDeSesiones.Estado estado = estados.de(sesion.usuarioId()).orElse(null);
                   if (estado == null || estado.revoca(sesion.emitido())) return;

                   List<SimpleGrantedAuthority> permisos = new ArrayList<>();
                   permisos.add(new SimpleGrantedAuthority("ROLE_USUARIO"));
                   if (!sesion.web() && sesion.esAdmin() && estado.esAdmin()) {
                       permisos.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                   }
                   SecurityContextHolder.getContext().setAuthentication(
                           new UsernamePasswordAuthenticationToken(
                                   sesion.usuarioId(), null, permisos));
               });
        }

        cadena.doFilter(peticion, respuesta);
    }

    private static String deLaCabecera(HttpServletRequest peticion) {
        String cabecera = peticion.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith(PREFIJO)) return null;
        return cabecera.substring(PREFIJO.length()).trim();
    }

    /**
     * El webhook no lleva token: se autentica por HMAC. La API pública del
     * sitio no usa sesión: si un navegador mandara una, ni se mira (ni se
     * consulta la base por ella).
     */
    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest peticion) {
        String ruta = peticion.getServletPath();
        return ruta.startsWith("/websub") || SitioPublico.es(ruta);
    }
}
