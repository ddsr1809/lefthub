package com.voces.backend.publico;

import com.voces.backend.directorio.LoMasVisto;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * La API pública de solo lectura del sitio vocesdeizquierda.com.
 *
 * Sin sesión, sin firma de la app y sin App Check: la lee un navegador
 * cualquiera. A cambio:
 *
 * <ul>
 *   <li>solo GET, y solo los datos de PublicoDtos;</li>
 *   <li>cada respuesta se guarda de 1 a 5 minutos (CacheDelSitio) y se manda
 *       con Cache-Control para que el navegador y Apache tampoco repitan;</li>
 *   <li>un límite de peticiones por IP (LimiteDePeticiones.paraElSitio);</li>
 *   <li>CORS solo para el sitio (CORS_ORIGENES_PUBLICO);</li>
 *   <li>el modo mantenimiento la apaga igual que a las apps (503).</li>
 * </ul>
 *
 * Qué rutas son públicas lo decide SitioPublico. SitioPublicoTest comprueba
 * que solo las de este controlador lo son, y que aquí no hay más que GET.
 */
@RestController
@RequestMapping("/api/publico")
public class SitioController {

    /** «En vivo» se vuelve a pedir cada minuto: no puede ir más atrás. */
    static final Duration EN_VIVO = Duration.ofMinutes(1);
    static final Duration NOVEDADES = Duration.ofMinutes(2);
    /** Lo que cambia despacio: el directorio, las fichas, lo más visto, los totales. */
    static final Duration LENTO = Duration.ofMinutes(5);

    private final SitioService sitio;
    private final CacheDelSitio cache = new CacheDelSitio();

    public SitioController(SitioService sitio) {
        this.sitio = sitio;
    }

    /** Creadores y medios visibles, con sus canales, y las etiquetas encendidas. */
    @GetMapping("/directorio")
    public ResponseEntity<PublicoDtos.Directorio> directorio() {
        return guardado("directorio", LENTO, sitio::directorio);
    }

    /** Lo último publicado en todo el directorio, sin los cortos. */
    @GetMapping("/novedades")
    public ResponseEntity<List<PublicoDtos.Video>> novedades(@RequestParam(defaultValue = "0") int limite) {
        int cuantos = SitioService.cuantasNovedades(limite);
        return guardado("novedades:" + cuantos, NOVEDADES, () -> sitio.novedades(cuantos, false));
    }

    /** Los cortos, aparte. Vacío si el equipo los tiene apagados. */
    @GetMapping("/cortos")
    public ResponseEntity<List<PublicoDtos.Video>> cortos(@RequestParam(defaultValue = "0") int limite) {
        int cuantos = SitioService.cuantasNovedades(limite);
        return guardado("cortos:" + cuantos, NOVEDADES, () -> sitio.novedades(cuantos, true));
    }

    @GetMapping("/en-vivo")
    public ResponseEntity<List<PublicoDtos.Video>> enVivo() {
        return guardado("en-vivo", EN_VIVO, sitio::enVivo);
    }

    /** ?periodo=hoy (las últimas 24 horas, por defecto) o ?periodo=semana. */
    @GetMapping("/lo-mas-visto")
    public ResponseEntity<List<PublicoDtos.Video>> loMasVisto(@RequestParam(defaultValue = "hoy") String periodo,
                                                              @RequestParam(defaultValue = "0") int limite) {
        LoMasVisto.Periodo p = LoMasVisto.Periodo.de(periodo);
        int cuantos = LoMasVisto.cuantos(limite);
        return guardado("lo-mas-visto:" + p + ":" + cuantos, LENTO, () -> sitio.loMasVisto(p, cuantos));
    }

    @GetMapping("/creadores/{id}")
    public ResponseEntity<PublicoDtos.FichaDeCreador> creador(@PathVariable UUID id) {
        return guardado("creador:" + id, LENTO, () -> sitio.creador(id));
    }

    @GetMapping("/medios/{id}")
    public ResponseEntity<PublicoDtos.FichaDeMedio> medio(@PathVariable UUID id) {
        return guardado("medio:" + id, LENTO, () -> sitio.medio(id));
    }

    @GetMapping("/canales/{id}")
    public ResponseEntity<PublicoDtos.FichaDeCanal> canal(@PathVariable UUID id) {
        return guardado("canal:" + id, LENTO, () -> sitio.canal(id));
    }

    @GetMapping("/totales")
    public ResponseEntity<PublicoDtos.Totales> totales() {
        return guardado("totales", LENTO, sitio::totales);
    }

    /**
     * La respuesta guardada o recién calculada, con Cache-Control público
     * por el mismo tiempo. Un 404 no llega aquí: sube como excepción, sin
     * guardarse, y lo arma ManejadorDeErrores.
     */
    private <T> ResponseEntity<T> guardado(String clave, Duration vigencia, Supplier<T> calcular) {
        T cuerpo = cache.leer(clave, vigencia, calcular);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(vigencia).cachePublic())
                .body(cuerpo);
    }
}
