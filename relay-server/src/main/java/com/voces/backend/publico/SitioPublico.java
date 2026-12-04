package com.voces.backend.publico;

/**
 * Qué rutas son de la API pública del sitio vocesdeizquierda.com.
 *
 * Todo lo demás de /api exige sesión y, salvo el panel, la firma de la app y
 * App Check, que el navegador no tiene. Estas no: las lee cualquiera, sin
 * cuenta, y por eso son solo de lectura (GET) y solo con datos públicos (ver
 * PublicoDtos). SeguridadConfig, FiltroJwt, FiltroDeApp, FiltroVersionMinima y
 * LimiteDePeticiones preguntan aquí.
 *
 * Sin Spring ni servlets, para poder probarlo solo.
 */
public final class SitioPublico {

    /** Con la barra al final: /api/publicos no es de aquí. */
    public static final String PREFIJO = "/api/publico/";

    /** El patrón de Spring Security para las mismas rutas. */
    public static final String PATRON = "/api/publico/**";

    private SitioPublico() {}

    /** Si la ruta (sin dominio ni consulta) es de la API pública. */
    public static boolean es(String ruta) {
        return ruta != null && ruta.startsWith(PREFIJO);
    }
}
