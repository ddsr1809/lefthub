package com.voces.backend.cuentaweb;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;

import java.time.Duration;
import java.util.Collection;
import java.util.regex.Pattern;

/**
 * La cuenta en el sitio vocesdeizquierda.com (hito 6): entrar con Google, con
 * la misma cuenta del teléfono, y ver y cambiar ahí a quién se sigue y qué
 * videos ya se vieron.
 *
 * <h2>Por qué una API aparte (/api/web) y no la de la app</h2>
 *
 * El navegador no tiene la llave de la app ni Play Integrity, así que no
 * puede pasar por seguridad/FiltroDeApp. En lugar de abrirle toda la API, el
 * sitio tiene sus propias rutas, pocas y acotadas a esto (ver
 * CuentaWebController). Lo que no está aquí (chat, recomendaciones, compras,
 * el panel) no se puede hacer desde el navegador, aunque alguien robe la
 * sesión.
 *
 * <h2>La sesión</h2>
 *
 * <ul>
 *   <li>Es un token de ServicioJwt con el claim 'web'. Viaja en una cookie
 *       HttpOnly (el JavaScript del sitio no la puede leer, así que un script
 *       inyectado no se la lleva), Secure, SameSite=Strict y con Path=/api/web:
 *       el navegador no la manda a ninguna otra ruta.</li>
 *   <li>FiltroJwt solo la acepta aquí, y solo de la cookie. Un token de la
 *       app no sirve aquí, ni uno del sitio en la app. /api/auth/renovar no
 *       la renueva: al caducar, se vuelve a entrar con Google.</li>
 *   <li>Nunca lleva el rol de administrador.</li>
 *   <li>«Cerrar sesión en todos los teléfonos y navegadores» desde la app
 *       también la cierra (seguridad/EstadoDeSesiones).</li>
 * </ul>
 *
 * El sitio y la API son del mismo sitio para el navegador
 * (vocesdeizquierda.com y leftapp.vocesdeizquierda.com; testweb y testapp),
 * así que la cookie no es de terceros y SameSite=Strict la deja pasar.
 *
 * <h2>Quién puede llamar</h2>
 *
 * FiltroDeLaCuentaWeb, antes de mirar la sesión: el origen tiene que ser el
 * sitio (CORS_ORIGENES_PUBLICO), que es lo que frena que otra página use la
 * sesión de quien la visita, y el token de App Check de la app web de
 * Firebase (reCAPTCHA Enterprise), según el modo del panel. Y un límite de
 * peticiones por IP.
 */
public final class CuentaWeb {

    private CuentaWeb() {}

    public static final String PREFIJO = "/api/web/";
    public static final String PATRON = "/api/web/**";
    public static final String ENTRAR = "/api/web/entrar";
    public static final String SALIR = "/api/web/salir";

    /** El nombre de la cookie de la sesión. */
    public static final String COOKIE = "voces_web";
    /** La única ruta a la que el navegador manda la cookie. */
    static final String RUTA_COOKIE = "/api/web";

    /** Forma de un token de sesión (tres partes en base64url). Lo demás ni se verifica. */
    private static final Pattern FORMA_TOKEN = Pattern.compile("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+");
    private static final int LARGO_MAXIMO = 2048;

    /** Si una ruta (sin dominio ni consulta) es de la cuenta del sitio. */
    public static boolean es(String ruta) {
        return ruta != null && (ruta.startsWith(PREFIJO) || ruta.equals("/api/web"));
    }

    /** La cookie con la sesión, para Set-Cookie. */
    public static String cookie(String token, Duration dura, boolean segura) {
        return ResponseCookie.from(COOKIE, token)
                .path(RUTA_COOKIE)
                .maxAge(dura)
                .httpOnly(true)
                .secure(segura)
                .sameSite("Strict")
                .build()
                .toString();
    }

    /** La misma cookie, vacía y ya caducada: el navegador la borra. */
    public static String cookieBorrada(boolean segura) {
        return cookie("", Duration.ZERO, segura);
    }

    /** El token de la cookie de esta petición, o null si no trae una con forma de token. */
    public static String tokenDe(HttpServletRequest peticion) {
        Cookie[] cookies = peticion.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (COOKIE.equals(c.getName()) && pareceToken(c.getValue())) return c.getValue();
        }
        return null;
    }

    static boolean pareceToken(String valor) {
        return valor != null && valor.length() <= LARGO_MAXIMO && FORMA_TOKEN.matcher(valor).matches();
    }

    /**
     * Si la petición viene del sitio. El navegador manda Origin en toda
     * petición a otro dominio, y la página no lo puede cambiar. Sin Origin
     * (un curl, otra app) tampoco pasa: aquí solo habla el sitio.
     */
    public static boolean delSitio(String origen, Collection<String> origenesDelSitio) {
        return origen != null && !origen.isBlank() && origenesDelSitio.contains(origen.trim());
    }
}
