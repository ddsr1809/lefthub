package com.voces.backend.publico;

import com.voces.backend.directorio.AjustesService;
import com.voces.backend.directorio.Catalogo;
import com.voces.backend.directorio.EtiquetasService;
import com.voces.backend.directorio.LoMasVisto;
import com.voces.backend.modelo.Canal;
import com.voces.backend.modelo.Clase;
import com.voces.backend.modelo.Creador;
import com.voces.backend.modelo.Dtos;
import com.voces.backend.modelo.Productora;
import com.voces.backend.modelo.Publicacion;
import com.voces.backend.modelo.Repositorios;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Collator;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Lo que lee el sitio: el directorio y lo que publicó, sin nada de cuentas.
 *
 * Sale de la base, como en la app, y no gasta cuota de YouTube: las vistas y
 * los directos ya los guardan CifrasDeVideos y el vigilante de directos.
 *
 * Las reglas de qué se ve son las del resto del directorio (Catalogo.Vista):
 * lo que el equipo ocultó no asoma por ningún lado. Lo que cambia es que
 * aquí no hay a quién seguir: las novedades son las de todo el directorio.
 *
 * Cada método abre su transacción y entrega records ya armados: la caché
 * (SitioController) guarda el resultado, nunca entidades de JPA.
 */
@Service
public class SitioService {

    /** Cuántos videos trae la ficha de un creador, un medio o un canal. */
    static final int VIDEOS_DE_FICHA = 12;

    /** Cuántos trae Novedades si no se dice, y cuántos como mucho. */
    static final int NOVEDADES_POR_DEFECTO = 30;
    static final int NOVEDADES_MAXIMO = 60;

    /** Para las consultas cuando una de sus dos listas no tiene nada: no admiten una vacía. */
    private static final UUID NINGUNO = new UUID(0L, 0L);

    private final Catalogo catalogo;
    private final Repositorios.Publicaciones publicaciones;
    private final EtiquetasService etiquetas;
    private final AjustesService ajustes;

    public SitioService(Catalogo catalogo, Repositorios.Publicaciones publicaciones,
                        EtiquetasService etiquetas, AjustesService ajustes) {
        this.catalogo = catalogo;
        this.publicaciones = publicaciones;
        this.etiquetas = etiquetas;
        this.ajustes = ajustes;
    }

    // -------------------------------------------------------------------------
    // Directorio
    // -------------------------------------------------------------------------

    /**
     * Creadores y medios visibles, cada uno con sus canales, y las etiquetas
     * encendidas. Los creadores van por nombre, como en la base; los medios
     * también. Una productora que aparece en el directorio de la app como un
     * creador más aquí va solo en medios: el sitio no tiene apps viejas que
     * atender.
     */
    @Transactional(readOnly = true)
    public PublicoDtos.Directorio directorio() {
        Catalogo.Vista vista = catalogo.vista();
        Slugs slugs = slugs(vista);

        List<PublicoDtos.Creador> creadores = vista.creadores().stream()
                .filter(Creador::isActivo)
                .map(c -> creador(vista.ficha(c), slugs.creadores().get(c.getId())))
                .toList();

        List<PublicoDtos.Medio> medios = mediosVisibles(vista).stream()
                .map(p -> medio(vista.ficha(p), slugs.medios().get(p.getId())))
                .toList();

        List<PublicoDtos.Etiqueta> encendidas = etiquetas.paraLaApp().stream()
                .map(e -> new PublicoDtos.Etiqueta(e.id(), e.nombre(),
                        e.creadores(), e.productoras(), e.canales()))
                .toList();

        return new PublicoDtos.Directorio(creadores, medios, encendidas, Instant.now());
    }

    @Transactional(readOnly = true)
    public PublicoDtos.FichaDeCreador creador(UUID id) {
        Catalogo.Vista vista = catalogo.vista();

        Creador creador = vista.creadorVisible(id);
        if (creador == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese creador no está en el directorio.");
        }

        // Lo de sus canales y lo de los canales de otros en los que aparece,
        // si su dueño sigue visible: lo mismo que la ficha en la app.
        List<UUID> compartidos = vista.compartidosCon(id).stream()
                .filter(vista::vivo)
                .map(Canal::getId)
                .toList();
        List<Publicacion> lista = publicaciones.delFeed(
                List.of(id), compartidos.isEmpty() ? List.of(NINGUNO) : compartidos, false,
                PageRequest.of(0, VIDEOS_DE_FICHA));

        Slugs slugs = slugs(vista);
        return new PublicoDtos.FichaDeCreador(creador(vista.ficha(creador), slugs.creadores().get(id)),
                videos(lista, vista, slugs));
    }

    /** Un medio visible, aunque en la app no salga en la lista de creadores. */
    @Transactional(readOnly = true)
    public PublicoDtos.FichaDeMedio medio(UUID id) {
        Catalogo.Vista vista = catalogo.vista();

        Productora productora = vista.productoraVisible(id);
        if (productora == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese medio no está en el directorio.");
        }

        List<UUID> suyos = vista.canalesDeProductora(id).stream()
                .filter(vista::vivo)
                .map(Canal::getId)
                .toList();
        List<Publicacion> lista = suyos.isEmpty() ? List.of()
                : publicaciones.delFeed(List.of(NINGUNO), suyos, false, PageRequest.of(0, VIDEOS_DE_FICHA));

        Slugs slugs = slugs(vista);
        return new PublicoDtos.FichaDeMedio(medio(vista.ficha(productora), slugs.medios().get(id)),
                videos(lista, vista, slugs));
    }

    @Transactional(readOnly = true)
    public PublicoDtos.FichaDeCanal canal(UUID id) {
        Catalogo.Vista vista = catalogo.vista();

        Canal canal = vista.canal(id);
        if (canal == null || !vista.vivo(canal)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ese canal no está en el directorio.");
        }

        // La ficha del canal se toma de la de su dueño, que ya sabe qué
        // creadores y qué medio enseñar.
        Dtos.CanalDto dto = canal.getCreadorId() != null
                ? buscar(vista.ficha(vista.creador(canal.getCreadorId())).canales(), id)
                : buscar(vista.ficha(vista.productora(canal.getProductoraId())).canales(), id);
        String dueno = canal.getCreadorId() != null
                ? vista.creador(canal.getCreadorId()).getNombre()
                : vista.productora(canal.getProductoraId()).getNombre();

        List<Publicacion> lista = publicaciones.delCanal(id, PageRequest.of(0, VIDEOS_DE_FICHA));
        return new PublicoDtos.FichaDeCanal(dto != null ? canal(dto) : null, dueno, videos(lista, vista, slugs(vista)));
    }

    // -------------------------------------------------------------------------
    // Videos
    // -------------------------------------------------------------------------

    /** Cuántos videos de Novedades se piden, dentro de lo permitido. */
    static int cuantasNovedades(int pedidos) {
        if (pedidos <= 0) return NOVEDADES_POR_DEFECTO;
        return Math.min(pedidos, NOVEDADES_MAXIMO);
    }

    /**
     * Lo último publicado en todo el directorio, más nuevo primero. Los cortos
     * van en su propia lista y solo si el equipo los tiene encendidos.
     *
     * @param cuantos ya pasado por cuantasNovedades
     */
    @Transactional(readOnly = true)
    public List<PublicoDtos.Video> novedades(int cuantos, boolean cortos) {
        if (cortos && !ajustes.cortos()) return List.of();

        Catalogo.Vista vista = catalogo.vista();
        List<UUID> canales = vista.canalesVivos();
        List<UUID> creadores = vista.creadoresVisibles();
        if (canales.isEmpty() && creadores.isEmpty()) return List.of();

        return videos(publicaciones.delDirectorio(
                canales.isEmpty() ? List.of(NINGUNO) : canales,
                creadores.isEmpty() ? List.of(NINGUNO) : creadores,
                cortos, PageRequest.of(0, cuantos)), vista, slugs(vista));
    }

    /**
     * Lo que está al aire. Sin cuenta no hay «lo que sigues» ni «tus
     * suscripciones», así que el orden es el de las listas de la app: por
     * clase (general, televisión pública, política) y dentro de cada una por
     * nombre, para que las tarjetas no bailen cuando el sitio refresca.
     */
    @Transactional(readOnly = true)
    public List<PublicoDtos.Video> enVivo() {
        Catalogo.Vista vista = catalogo.vista();
        List<UUID> canales = vista.canalesVivos();
        List<UUID> creadores = vista.creadoresVisibles();
        if (canales.isEmpty() && creadores.isEmpty()) return List.of();

        List<PublicoDtos.Video> lista = videos(publicaciones.enVivo(
                canales.isEmpty() ? List.of(NINGUNO) : canales,
                creadores.isEmpty() ? List.of(NINGUNO) : creadores), vista, slugs(vista));
        return ordenarEnVivo(lista);
    }

    static List<PublicoDtos.Video> ordenarEnVivo(Collection<PublicoDtos.Video> directos) {
        Collator porNombre = Collator.getInstance(Locale.forLanguageTag("es"));
        porNombre.setStrength(Collator.PRIMARY);

        return directos.stream()
                .sorted(Comparator.<PublicoDtos.Video>comparingInt(v -> ordenDeClase(v.clase()))
                        .thenComparing(v -> v.creadorNombre() == null ? "" : v.creadorNombre(), porNombre)
                        .thenComparing(v -> v.videoId() == null ? "" : v.videoId()))
                .toList();
    }

    /** General primero; una clase que no se conoce, al final. */
    static int ordenDeClase(String clase) {
        // List.of no admite null ni para preguntar: indexOf(null) lanza
        // NullPointerException en vez de devolver -1.
        if (clase == null) return Clase.TODAS.size();
        int i = Clase.TODAS.indexOf(clase);
        return i < 0 ? Clase.TODAS.size() : i;
    }

    /** Lo más visto de todo el directorio, con las reglas de la app (LoMasVisto). */
    @Transactional(readOnly = true)
    public List<PublicoDtos.Video> loMasVisto(LoMasVisto.Periodo periodo, int cuantos) {
        Catalogo.Vista vista = catalogo.vista();
        List<UUID> canales = vista.canalesVivos();
        List<UUID> creadores = vista.creadoresVisibles();
        if (canales.isEmpty() && creadores.isEmpty()) return List.of();

        return videos(publicaciones.masVistas(
                canales.isEmpty() ? List.of(NINGUNO) : canales,
                creadores.isEmpty() ? List.of(NINGUNO) : creadores,
                periodo.desde(Instant.now()),
                PageRequest.of(0, LoMasVisto.cuantos(cuantos))), vista, slugs(vista));
    }

    /** Las cifras de la portada. Los cortos cuentan aparte y solo si están encendidos. */
    @Transactional(readOnly = true)
    public PublicoDtos.Totales totales() {
        Catalogo.Vista vista = catalogo.vista();
        List<UUID> canales = vista.canalesVivos();
        List<UUID> creadores = vista.creadoresVisibles();
        long medios = mediosVisibles(vista).size();
        if (canales.isEmpty() && creadores.isEmpty()) {
            return new PublicoDtos.Totales(0, 0, 0, medios, 0, 0, Instant.now());
        }

        Collection<UUID> k = canales.isEmpty() ? List.of(NINGUNO) : canales;
        Collection<UUID> c = creadores.isEmpty() ? List.of(NINGUNO) : creadores;
        return new PublicoDtos.Totales(
                publicaciones.contarDelDirectorio(k, c, false),
                ajustes.cortos() ? publicaciones.contarDelDirectorio(k, c, true) : 0,
                creadores.size(),
                medios,
                canales.size(),
                publicaciones.enVivo(k, c).size(),
                Instant.now());
    }

    // -------------------------------------------------------------------------
    // De los DTO de la app a los del sitio, campo por campo
    // -------------------------------------------------------------------------

    private static List<Productora> mediosVisibles(Catalogo.Vista vista) {
        Collator porNombre = Collator.getInstance(Locale.forLanguageTag("es"));
        porNombre.setStrength(Collator.PRIMARY);
        return vista.productoras().stream()
                .filter(Productora::isActivo)
                .sorted(Comparator.comparing(p -> p.getNombre() == null ? "" : p.getNombre(), porNombre))
                .toList();
    }

    /** La dirección de cada creador y cada medio visible. Ver Direcciones. */
    record Slugs(Map<UUID, String> creadores, Map<UUID, String> medios) {}

    static Slugs slugs(Catalogo.Vista vista) {
        Map<UUID, String> creadores = Direcciones.asignar(vista.creadores().stream()
                .filter(Creador::isActivo)
                .map(c -> new Direcciones.Entrada(c.getId(), c.getNombre(), c.getCreadoEn()))
                .toList());
        Map<UUID, String> medios = Direcciones.asignar(mediosVisibles(vista).stream()
                .map(p -> new Direcciones.Entrada(p.getId(), p.getNombre(), p.getCreadoEn()))
                .toList());
        return new Slugs(creadores, medios);
    }

    private static Dtos.CanalDto buscar(List<Dtos.CanalDto> canales, UUID id) {
        return canales.stream().filter(k -> id.equals(k.id())).findFirst().orElse(null);
    }

    static PublicoDtos.Canal canal(Dtos.CanalDto k) {
        return new PublicoDtos.Canal(k.id(), k.plataforma(), k.nombre(), k.titulo(), k.url(),
                k.handle(), k.channelId(), k.clase(), k.creadorId(), k.productoraId(),
                k.creadores() != null ? k.creadores() : List.of());
    }

    static PublicoDtos.Creador creador(Dtos.CreadorDto c, String slug) {
        return new PublicoDtos.Creador(c.id(), slug, c.nombre(), c.categoria(), c.bio(), c.fotoUrl(),
                c.clase(), c.canales().stream().map(SitioService::canal).toList(),
                c.productoras() != null ? c.productoras() : List.of());
    }

    static PublicoDtos.Medio medio(Dtos.ProductoraDto p, String slug) {
        return new PublicoDtos.Medio(p.id(), slug, p.nombre(), p.descripcion(), p.logoUrl(), p.categoria(),
                p.clase(), p.canales().stream().map(SitioService::canal).toList(),
                p.creadores() != null ? p.creadores() : List.of());
    }

    /**
     * Cada video con el nombre de quien lo publicó, su medio si es visible y
     * la clase de su canal. Igual que DirectorioController.aDtos, sin los
     * campos internos (estado, reportes, avisos).
     */
    static List<PublicoDtos.Video> videos(List<Publicacion> lista, Catalogo.Vista vista, Slugs slugs) {
        Instant ahora = Instant.now();
        return lista.stream().map(p -> {
            Canal canal = vista.canal(p.getCanalId());
            Productora medio = canal != null ? vista.productoraVisible(canal.getProductoraId()) : null;
            Creador creador = vista.creador(p.getCreadorId());
            String nombre = creador != null ? creador.getNombre() : (medio != null ? medio.getNombre() : null);
            String clase = canal != null
                    ? Clase.deCanal(canal, vista.creador(canal.getCreadorId()), vista.productora(canal.getProductoraId()))
                    : (creador != null ? creador.getClase() : null);

            boolean movido = Publicacion.MOVIDO.equals(p.getEstado())
                    && p.getDestinoUrl() != null && !p.getDestinoUrl().isBlank();

            return new PublicoDtos.Video(
                    p.getVideoId(), p.getTitulo(), p.getMiniaturaUrl(),
                    movido ? p.getDestinoUrl() : p.getUrl(),
                    movido && p.getDestinoPlataforma() != null ? p.getDestinoPlataforma() : p.getPlataforma(),
                    p.getTipo(), p.getDirecto(), p.isEnVivo(), movido, p.getPublicadoEn(),
                    // Solo si son de los últimos 30 días: reglas de la API de YouTube.
                    p.vistasVigentes(ahora), p.getDuracionSegundos(),
                    p.getCreadorId(), creador != null ? slugs.creadores().get(creador.getId()) : null,
                    nombre, p.getCanalId(),
                    medio != null ? medio.getId() : null,
                    medio != null ? slugs.medios().get(medio.getId()) : null,
                    medio != null ? medio.getNombre() : null,
                    clase);
        }).toList();
    }
}
