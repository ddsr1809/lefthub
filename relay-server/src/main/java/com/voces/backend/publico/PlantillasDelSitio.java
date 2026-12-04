package com.voces.backend.publico;

import com.voces.backend.config.RelayProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Las páginas de web/ que sirven de plantilla a las fichas con dirección
 * propia: creador/index.html, medio/index.html y las de inglés.
 *
 * Salen de la carpeta del clon del sitio montada en el contenedor
 * (SITIO_CARPETA). Se releen cuando cambian en disco, así que un
 * {@code git pull} del sitio llega a las fichas sin reiniciar el servidor.
 *
 * Si la carpeta no está o falta el archivo, devuelve null y
 * PaginasDelSitio usa la página mínima.
 */
@Component
public class PlantillasDelSitio {

    private static final Logger log = LoggerFactory.getLogger(PlantillasDelSitio.class);

    private record Leida(FileTime cambio, String html) {}

    private final Path carpeta;
    private final Map<Path, Leida> leidas = new ConcurrentHashMap<>();
    /** Para avisar una sola vez en el registro de cada archivo que falta. */
    private final Map<Path, Boolean> avisadas = new ConcurrentHashMap<>();

    /** Hay otro constructor (el de las pruebas): Spring usa este. */
    @Autowired
    public PlantillasDelSitio(RelayProperties config) {
        String c = config.sitio().carpeta();
        this.carpeta = c == null || c.isBlank() ? null : Path.of(c);
    }

    PlantillasDelSitio(Path carpeta) {
        this.carpeta = carpeta;
    }

    /** La plantilla de esa ficha, o null si no se puede leer. */
    public String plantilla(PaginaDeFicha.Tipo tipo, PaginaDeFicha.Idioma idioma) {
        if (carpeta == null) return null;
        Path archivo = carpeta.resolve(PaginaDeFicha.archivo(tipo, idioma)).normalize();
        try {
            FileTime cambio = Files.getLastModifiedTime(archivo);
            Leida l = leidas.get(archivo);
            if (l != null && l.cambio().equals(cambio)) return l.html();
            String html = Files.readString(archivo, StandardCharsets.UTF_8);
            leidas.put(archivo, new Leida(cambio, html));
            avisadas.remove(archivo);
            return html;
        } catch (IOException | RuntimeException e) {
            if (avisadas.putIfAbsent(archivo, Boolean.TRUE) == null) {
                log.warn("No se pudo leer la plantilla de la ficha {}: {}. Se usa la página mínima. "
                        + "Revisa SITIO_CARPETA y el volumen del sitio.", archivo, e.toString());
            }
            return null;
        }
    }
}
