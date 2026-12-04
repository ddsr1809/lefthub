package com.voces.backend.publico;

import java.util.List;

/**
 * El mapa del sitio (sitemap.xml) que se da de alta en Search Console: las
 * secciones y la ficha de cada creador y cada medio visible, en español y en
 * inglés, cada una con su versión en el otro idioma (hreflang).
 *
 * Las fichas de canal no van: su dirección sigue siendo ?id= y llevan
 * noindex. Tampoco las páginas que no cambian de nombre en inglés, porque
 * todas lo hacen.
 *
 * Sin Spring ni base, para poder probarlo solo.
 */
public final class MapaDelSitio {

    /** Cada página fija del sitio: su dirección en español y en inglés. */
    record Par(String es, String en) {}

    static final List<Par> SECCIONES = List.of(
            new Par("/", "/en/"),
            new Par("/novedades/", "/en/whats-new/"),
            new Par("/en-vivo/", "/en/live/"),
            new Par("/lo-mas-visto/", "/en/most-viewed/"),
            new Par("/directorio/", "/en/directory/"),
            new Par("/la-app/", "/en/the-app/"),
            new Par("/privacidad/", "/en/privacy/"),
            new Par("/condiciones/", "/en/terms/"),
            new Par("/contacto/", "/en/contact/"));

    private MapaDelSitio() {}

    /**
     * @param sitio     https://vocesdeizquierda.com, sin barra final
     * @param creadores las direcciones de los creadores visibles (juan-perez)
     * @param medios    las de los medios visibles
     */
    public static String armar(String sitio, List<String> creadores, List<String> medios) {
        StringBuilder x = new StringBuilder(4096);
        x.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        x.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\" ")
                .append("xmlns:xhtml=\"http://www.w3.org/1999/xhtml\">\n");
        for (Par p : SECCIONES) par(x, sitio, p);
        for (String slug : creadores) par(x, sitio, ficha(PaginaDeFicha.Tipo.CREADOR, slug));
        for (String slug : medios) par(x, sitio, ficha(PaginaDeFicha.Tipo.MEDIO, slug));
        x.append("</urlset>\n");
        return x.toString();
    }

    private static Par ficha(PaginaDeFicha.Tipo tipo, String slug) {
        return new Par(PaginaDeFicha.ruta(tipo, PaginaDeFicha.Idioma.ES, slug),
                PaginaDeFicha.ruta(tipo, PaginaDeFicha.Idioma.EN, slug));
    }

    /** Las dos versiones, cada una con un <url> que nombra a ambas. */
    private static void par(StringBuilder x, String sitio, Par p) {
        String es = PaginaDeFicha.html(sitio + p.es());
        String en = PaginaDeFicha.html(sitio + p.en());
        for (String loc : List.of(es, en)) {
            x.append("  <url>\n    <loc>").append(loc).append("</loc>\n");
            x.append("    <xhtml:link rel=\"alternate\" hreflang=\"es\" href=\"").append(es).append("\"/>\n");
            x.append("    <xhtml:link rel=\"alternate\" hreflang=\"en\" href=\"").append(en).append("\"/>\n");
            x.append("    <xhtml:link rel=\"alternate\" hreflang=\"x-default\" href=\"").append(es).append("\"/>\n");
            x.append("  </url>\n");
        }
    }
}
