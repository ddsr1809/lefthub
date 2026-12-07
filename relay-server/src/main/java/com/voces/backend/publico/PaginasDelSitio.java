package com.voces.backend.publico;

import com.voces.backend.config.RelayProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Las páginas del sitio que arma el servidor: la ficha de cada creador y cada
 * medio con su dirección propia y su vista previa, y el mapa del sitio.
 *
 * Apache las pide aquí (ver scripts/vps/instalar-web.sh):
 *
 * <pre>
 *   /creador/juan-perez        → /api/publico/pagina/creador/juan-perez
 *   /en/creator/juan-perez     → /api/publico/pagina/creador/juan-perez?idioma=en
 *   /medio/canal-once          → /api/publico/pagina/medio/canal-once
 *   /en/outlet/canal-once      → /api/publico/pagina/medio/canal-once?idioma=en
 *   /sitemap.xml               → /api/publico/sitemap.xml
 * </pre>
 *
 * Van bajo /api/publico para tener las mismas reglas que la API del sitio:
 * solo GET, sin sesión, con el límite por IP. Solo usan lo que ya da
 * SitioService.directorio(), es decir, lo de PublicoDtos. El mantenimiento
 * no las corta (VersionDeApp): la página sale y es contenido.js quien avisa.
 */
@RestController
@RequestMapping("/api/publico")
public class PaginasDelSitio {

    private static final Logger log = LoggerFactory.getLogger(PaginasDelSitio.class);

    private static final MediaType HTML = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);
    private static final MediaType XML = new MediaType(MediaType.APPLICATION_XML, StandardCharsets.UTF_8);

    /**
     * Spring pone a todo lo del servidor «default-src 'none'», que en una
     * página dejaría sin estilos ni scripts. Aquí solo se impide meterla en
     * un marco, como al resto.
     */
    static final String CSP = "frame-ancestors 'none'";

    private final SitioService sitio;
    private final PlantillasDelSitio plantillas;
    private final String url;
    private final CacheDelSitio cache = new CacheDelSitio();

    public PaginasDelSitio(SitioService sitio, PlantillasDelSitio plantillas, RelayProperties config) {
        this.sitio = sitio;
        this.plantillas = plantillas;
        this.url = sinBarraFinal(config.sitio().url());
    }

    @GetMapping("/pagina/creador/{slug}")
    public ResponseEntity<String> creador(@PathVariable String slug,
                                          @RequestParam(defaultValue = "es") String idioma) {
        return ficha(PaginaDeFicha.Tipo.CREADOR, slug, PaginaDeFicha.Idioma.de(idioma));
    }

    @GetMapping("/pagina/medio/{slug}")
    public ResponseEntity<String> medio(@PathVariable String slug,
                                        @RequestParam(defaultValue = "es") String idioma) {
        return ficha(PaginaDeFicha.Tipo.MEDIO, slug, PaginaDeFicha.Idioma.de(idioma));
    }

    /** Las secciones y las fichas de creadores y medios visibles, en los dos idiomas. */
    @GetMapping("/sitemap.xml")
    public ResponseEntity<String> mapa() {
        String xml = cache.leer("mapa", SitioController.LENTO, () -> {
            PublicoDtos.Directorio d = directorio();
            return MapaDelSitio.armar(url,
                    d.creadores().stream().map(PublicoDtos.Creador::slug).toList(),
                    d.medios().stream().map(PublicoDtos.Medio::slug).toList());
        });
        return ResponseEntity.ok()
                .contentType(XML)
                .cacheControl(CacheControl.maxAge(SitioController.LENTO).cachePublic())
                .body(xml);
    }

    // -------------------------------------------------------------------------

    private ResponseEntity<String> ficha(PaginaDeFicha.Tipo tipo, String slug, PaginaDeFicha.Idioma idioma) {
        String plantilla = plantillas.plantilla(tipo, idioma);

        PaginaDeFicha.Datos datos;
        try {
            datos = Direcciones.valida(slug) ? buscar(directorio(), tipo, slug, idioma) : null;
        } catch (RuntimeException e) {
            // La base no contesta: la página sale igual, sin índice, y
            // contenido.js dice qué pasa con su botón para reintentar.
            log.warn("La ficha {} {} salió sin datos: {}", tipo, slug, e.toString());
            String html = plantilla != null ? PaginaDeFicha.noEncontrada(plantilla, tipo, idioma)
                    : PaginaDeFicha.minima(tipo, idioma, null);
            return pagina(HttpStatus.SERVICE_UNAVAILABLE, html);
        }

        if (datos == null) {
            String html = plantilla != null ? PaginaDeFicha.noEncontrada(plantilla, tipo, idioma)
                    : PaginaDeFicha.minima(tipo, idioma, null);
            return pagina(HttpStatus.NOT_FOUND, html);
        }

        String base = plantilla != null ? plantilla : PaginaDeFicha.minima(tipo, idioma, datos.id());
        return pagina(HttpStatus.OK, PaginaDeFicha.armar(base, datos, url));
    }

    private PublicoDtos.Directorio directorio() {
        return cache.leer("directorio", SitioController.LENTO, sitio::directorio);
    }

    static PaginaDeFicha.Datos buscar(PublicoDtos.Directorio d, PaginaDeFicha.Tipo tipo, String slug,
                                      PaginaDeFicha.Idioma idioma) {
        if (tipo == PaginaDeFicha.Tipo.CREADOR) {
            for (PublicoDtos.Creador c : d.creadores()) {
                if (slug.equals(c.slug())) {
                    return new PaginaDeFicha.Datos(tipo, idioma, slug, c.id(), c.nombre(), c.bio(), c.fotoUrl(),
                            c.canales() != null ? c.canales() : List.of());
                }
            }
        } else {
            for (PublicoDtos.Medio m : d.medios()) {
                if (slug.equals(m.slug())) {
                    return new PaginaDeFicha.Datos(tipo, idioma, slug, m.id(), m.nombre(), m.descripcion(),
                            m.logoUrl(), m.canales() != null ? m.canales() : List.of());
                }
            }
        }
        return null;
    }

    private static ResponseEntity<String> pagina(HttpStatus estado, String html) {
        ResponseEntity.BodyBuilder r = ResponseEntity.status(estado)
                .contentType(HTML)
                .header("Content-Security-Policy", CSP)
                .header("Referrer-Policy", "strict-origin-when-cross-origin");
        if (estado == HttpStatus.OK) r.cacheControl(CacheControl.maxAge(SitioController.LENTO).cachePublic());
        else r.cacheControl(CacheControl.noCache());
        return r.body(html);
    }

    static String sinBarraFinal(String s) {
        if (s == null || s.isBlank()) return "https://vocesdeizquierda.com";
        String t = s.trim();
        while (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        return t;
    }
}
