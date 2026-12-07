package com.voces.backend.visitas;

import com.voces.backend.acceso.RegistroDeAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * La única ruta del sitio que anota algo: cada página avisa al abrirse
 * (sitio.js), y aquí se suma a los totales del día. Ver ContadorDeVisitas.
 *
 * Va bajo /api/publico como el resto del sitio, con su mismo límite por IP,
 * su CORS y el modo mantenimiento, y es GET a propósito: SeguridadConfig
 * niega cualquier otro método ahí. No devuelve nada (204) ni se guarda en
 * caché. No pide ni pone cookies.
 *
 * @see com.voces.backend.publico.SitioPublico
 */
@RestController
@RequestMapping("/api/publico")
public class VisitasDelSitio {

    private final ContadorDeVisitas contador;

    public VisitasDelSitio(ContadorDeVisitas contador) {
        this.contador = contador;
    }

    /**
     * @param p la página (location.pathname)
     * @param r de dónde venía (document.referrer)
     * @param u el utm_source del enlace, si lo traía
     */
    @GetMapping("/visita")
    public ResponseEntity<Void> visita(@RequestParam(defaultValue = "") String p,
                                       @RequestParam(defaultValue = "") String r,
                                       @RequestParam(defaultValue = "") String u,
                                       HttpServletRequest peticion) {
        contador.anotar(recortar(p), recortar(r), recortar(u),
                RegistroDeAcceso.ipDelCliente(peticion), peticion.getHeader("User-Agent"));
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    /** Lo que llegue muy largo no es una página del sitio: se corta antes de leerlo. */
    private static String recortar(String texto) {
        return texto.length() > 500 ? texto.substring(0, 500) : texto;
    }
}
