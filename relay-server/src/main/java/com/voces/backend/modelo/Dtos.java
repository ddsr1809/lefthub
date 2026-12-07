package com.voces.backend.modelo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Lo que entra y sale por la API.
 *
 * Aquí sí usamos records: los construye Jackson, no JPA, y son inmutables.
 * Los mensajes de validación están escritos para mostrarse tal cual en la
 * pantalla del usuario.
 */
public final class Dtos {

    private Dtos() {}

    /**
     * En el orden en que se muestran. Solo YouTube genera avisos de videos;
     * las demás son enlaces del perfil. Una app que no conozca alguna de las
     * nuevas (x, facebook, threads, telegram) simplemente no la enseña.
     */
    public static final List<String> PLATAFORMAS =
            List.of("youtube", "tiktok", "twitch", "instagram", "x", "facebook", "threads",
                    "telegram", "spotify", "patreon", "web");

    public static final List<String> CATEGORIAS =
            List.of("cine", "comida", "politica", "musica", "salud", "noticias", "tecnologia", "otros");

    // -------------------------------------------------------------------------
    // Autenticación
    // -------------------------------------------------------------------------

    public record EntrarAnonimo(
            @NotBlank(message = "Falta el identificador del dispositivo.")
            @Size(max = 200)
            String deviceId
    ) {}

    /**
     * El idToken de Google o el identityToken de Apple, según la ruta.
     *
     * @param diasSesion cuántos días quiere el panel que dure la sesión (7, 365);
     *                   solo vale para administradores. La app no lo manda.
     */
    public record EntrarConProveedor(
            @NotBlank(message = "Falta el token del proveedor.")
            String token,
            String deviceId,
            String authorizationCode,  // solo Apple, para poder revocar después
            Integer diasSesion
    ) {}

    public record Sesion(
            String token,
            UUID usuarioId,
            String proveedor,
            String email,
            boolean esAdmin,
            boolean favoritosFusionados
    ) {}

    // -------------------------------------------------------------------------
    // Directorio (lo que leen las apps)
    // -------------------------------------------------------------------------

    /**
     * El formato anterior a los canales múltiples: un enlace por plataforma.
     * Se sigue mandando (y aceptando) para las versiones de la app y del panel
     * que todavía no conocen {@code canales}.
     */
    public record ConexionDto(String plataforma, String url, String handle, String channelId) {

        /**
         * El primer canal de cada plataforma, en el orden de siempre. Es lo
         * que una app antigua entiende por "las conexiones del creador".
         */
        public static List<ConexionDto> principales(List<Canal> canales) {
            return PLATAFORMAS.stream()
                    .map(p -> canales.stream().filter(k -> p.equals(k.getPlataforma())).findFirst())
                    .flatMap(Optional::stream)
                    .map(k -> new ConexionDto(k.getPlataforma(), k.getUrl(), k.getHandle(), k.getChannelId()))
                    .toList();
        }
    }

    /**
     * Un canal del directorio.
     *
     * {@code creadorId} es el dueño y falta en el canal propio de una
     * productora; {@code productoraId} falta en el canal que es solo de su
     * creador. {@code creadores} son los demás creadores con los que aparece.
     */
    public record CanalDto(
            UUID id,
            String plataforma,
            String nombre,
            String url,
            String handle,
            String channelId,
            UUID creadorId,
            UUID productoraId,
            List<UUID> creadores,
            /** Su nombre en YouTube, si ya se sabe. */
            String titulo,
            /** Su clase (general, television_publica, politica): la suya o la de su dueño. */
            String clase
    ) {
        /**
         * @param productoraId la del canal, o null si no hay que mostrarla.
         * @param creadores    los creadores visibles con los que además aparece.
         * @param clase        la del canal, ya resuelta con la de su dueño.
         */
        public static CanalDto de(Canal k, UUID productoraId, List<UUID> creadores, String clase) {
            return new CanalDto(k.getId(), k.getPlataforma(), k.getNombre(), k.getUrl(),
                    k.getHandle(), k.getChannelId(), k.getCreadorId(), productoraId, creadores,
                    k.getTitulo(), clase);
        }
    }

    public record CreadorDto(
            UUID id,
            String nombre,
            String categoria,
            String bio,
            String fotoUrl,
            /** Un enlace por plataforma: lo que leen las apps anteriores. */
            List<ConexionDto> conexiones,
            /** Sus canales, en orden, y después los de otros en los que aparece. */
            List<CanalDto> canales,
            /** Productoras visibles en las que figura. */
            List<UUID> productoras,
            /**
             * {@code true} cuando la fila no es un creador sino una productora
             * que aparece en el directorio: su id es el de la productora.
             * Falta en los creadores de verdad.
             */
            Boolean esProductora,
            /** General, television_publica o politica. */
            String clase
    ) {}

    public record ProductoraDto(
            UUID id,
            String nombre,
            String descripcion,
            String logoUrl,
            /** Los canales que le pertenecen: los propios y los de sus creadores. */
            List<CanalDto> canales,
            /** Creadores visibles que figuran en ella. */
            List<UUID> creadores,
            /** Aparece también en el listado de creadores, en {@code categoria}. */
            boolean enDirectorio,
            String categoria,
            /** General, television_publica o politica. */
            String clase
    ) {}

    public record PublicacionDto(
            String videoId,
            UUID creadorId,
            String creadorNombre,
            String plataforma,
            String titulo,
            String miniaturaUrl,
            String url,
            String tipo,
            boolean enVivo,
            String estado,
            String destinoUrl,
            String destinoPlataforma,
            Instant publicadoEn,
            UUID canalId,
            UUID productoraId,
            String productoraNombre,
            /**
             * Cuántas vistas tenía en YouTube la última vez que se pidieron.
             * null si YouTube no las da, todavía no se han pedido o tienen
             * más de 30 días (Publicacion.vistasVigentes). Las de los videos
             * de la última semana tienen como mucho 20 minutos; las de los
             * demás, como mucho 25 días (ver CifrasDeVideos).
             */
            Long vistas,
            /** Cuánto dura, en segundos. null en un directo o si no se sabe. */
            Integer duracionSegundos
    ) {
        /**
         * @param nombreCreador el del creador; en el canal propio de una
         *                      productora, el de la productora, para que quien
         *                      solo lee este campo tenga siempre a quién atribuir
         *                      el video.
         */
        public static PublicacionDto de(Publicacion p, String nombreCreador, Productora productora) {
            return new PublicacionDto(
                    p.getVideoId(), p.getCreadorId(), nombreCreador, p.getPlataforma(),
                    p.getTitulo(), p.getMiniaturaUrl(), p.getUrl(), p.getTipo(),
                    p.isEnVivo(), p.getEstado(), p.getDestinoUrl(), p.getDestinoPlataforma(),
                    p.getPublicadoEn(), p.getCanalId(),
                    productora != null ? productora.getId() : null,
                    productora != null ? productora.getNombre() : null,
                    p.vistasVigentes(Instant.now()),
                    p.getDuracionSegundos());
        }
    }

    /**
     * La actualización de las vistas de todos los videos, desde el panel.
     *
     * @param enMarcha       pidiendo ahora
     * @param total          cuántos videos se están pidiendo en esta vuelta
     * @param hechos         cuántos van
     * @param empezo         cuándo empezó esta vuelta (o la última)
     * @param termino        cuándo terminó la última vuelta, bien o mal
     * @param error          por qué se paró la última vuelta; null si fue bien
     * @param videos         cuántos videos de YouTube hay en el directorio
     * @param unidades       cuánta cuota de YouTube cuesta pedirlos todos
     * @param ultimaCompleta cuándo terminó bien la última vez; null si nunca
     */
    public record CifrasDeTodos(boolean enMarcha, int total, int hechos, int actualizados, int noExisten,
                                Instant empezo, Instant termino, String error,
                                long videos, long unidades, Instant ultimaCompleta) {

        public static CifrasDeTodos parada() {
            return new CifrasDeTodos(false, 0, 0, 0, 0, null, null, null, 0, 0, null);
        }

        public static CifrasDeTodos empezando(int total, Instant empezo) {
            return new CifrasDeTodos(true, total, 0, 0, 0, empezo, null, null, 0, 0, null);
        }

        public CifrasDeTodos avance(int hechos, int actualizados, int noExisten) {
            return new CifrasDeTodos(true, total, hechos, actualizados, noExisten, empezo, null, null, 0, 0, null);
        }

        public CifrasDeTodos terminada(int hechos, int actualizados, int noExisten, Instant termino, String error) {
            return new CifrasDeTodos(false, total, hechos, actualizados, noExisten, empezo, termino, error, 0, 0, null);
        }

        public CifrasDeTodos conError(String error) {
            return new CifrasDeTodos(false, total, hechos, actualizados, noExisten, empezo, Instant.now(), error, 0, 0, null);
        }

        /** Lo de esta vuelta, con lo que se sabe del directorio. */
        public CifrasDeTodos con(long videos, long unidades, Instant ultimaCompleta) {
            return new CifrasDeTodos(enMarcha, total, hechos, actualizados, noExisten, empezo, termino, error,
                    videos, unidades, ultimaCompleta);
        }
    }

    /**
     * Un directo de la pestaña «En vivo».
     *
     * @param grupo app (lo sigue en la app) | youtube (suscrita en YouTube) | otros
     * @param video el directo, igual que en cualquier otra lista de la app
     */
    public record EnVivoDto(String grupo, PublicacionDto video) {}

    /**
     * Un video como lo ve el panel: lo mismo que la app y, además, sus cifras
     * y lo que pasó con él en el servidor. La app no recibe nada de esto.
     *
     * @param duracion         como la da YouTube: "PT12M34S"
     * @param duracionSegundos la misma, en segundos; null si no se sabe
     * @param vistas           null si YouTube no la da o todavía no se ha pedido;
     *                         lo mismo meGusta y comentarios
     * @param espectadores     cuántos lo veían en directo; solo mientras está al aire
     * @param cifrasEn         de cuándo son las cifras
     * @param detectadoEn      cuándo se enteró el servidor (publicadoEn es cuándo lo subió el canal)
     * @param notificado       si salió el aviso a los seguidores
     * @param reportes         cuántas veces lo reportaron como roto
     * @param directo          no | programado | en_vivo | terminado
     * @param canalNombre      el canal de YouTube del que salió
     * @param descripcion      solo en la ficha de un video, no en la lista
     */
    public record PublicacionAdminDto(
            String videoId,
            UUID creadorId,
            String creadorNombre,
            String plataforma,
            String titulo,
            String miniaturaUrl,
            String url,
            String tipo,
            boolean enVivo,
            String estado,
            String destinoUrl,
            String destinoPlataforma,
            Instant publicadoEn,
            UUID canalId,
            UUID productoraId,
            String productoraNombre,
            String duracion,
            Long duracionSegundos,
            Long vistas,
            Long meGusta,
            Long comentarios,
            Long espectadores,
            Instant cifrasEn,
            Instant detectadoEn,
            boolean notificado,
            int reportes,
            String directo,
            String canalNombre,
            String descripcion
    ) {
        public static PublicacionAdminDto de(PublicacionDto base, Publicacion p, String canalNombre,
                                             boolean conDescripcion) {
            return new PublicacionAdminDto(
                    base.videoId(), base.creadorId(), base.creadorNombre(), base.plataforma(),
                    base.titulo(), base.miniaturaUrl(), base.url(), base.tipo(), base.enVivo(),
                    base.estado(), base.destinoUrl(), base.destinoPlataforma(), base.publicadoEn(),
                    base.canalId(), base.productoraId(), base.productoraNombre(),
                    p.getDuracion(), com.voces.backend.youtube.YouTubeClient.segundos(p.getDuracion()),
                    p.getVistas(), p.getMeGusta(), p.getComentarios(), p.getEspectadores(),
                    p.getCifrasEn(), p.getDetectadoEn(), p.isNotificado(), p.getReportes(),
                    p.getDirecto(), canalNombre,
                    conDescripcion ? p.getDescripcion() : null);
        }
    }

    /**
     * Lo que suman los videos de un creador, un canal o un medio, para el panel.
     *
     * @param nombre    null si ya no está en el directorio
     * @param detalle   de quién es el canal, o "oculto" si no se ve en la app
     * @param conCifras cuántos de sus videos tienen vistas (los demás aún no se han pedido)
     * @param ultimo    cuándo publicó el más reciente del periodo
     */
    public record TotalDePublicaciones(
            String por,
            UUID id,
            String nombre,
            String detalle,
            String fotoUrl,
            boolean visible,
            long videos,
            long conCifras,
            long vistas,
            long meGusta,
            long comentarios,
            Instant ultimo
    ) {
        public static TotalDePublicaciones de(com.voces.backend.directorio.ConsultaDePublicaciones.Total t,
                                              String por, com.voces.backend.directorio.Catalogo.Vista vista) {
            String nombre = null, detalle = null, foto = null;
            boolean visible = false;
            switch (por) {
                case "creador" -> {
                    Creador c = vista.creador(t.id());
                    if (c != null) { nombre = c.getNombre(); foto = c.getFotoUrl(); visible = c.isActivo(); }
                }
                case "medio" -> {
                    Productora m = vista.productora(t.id());
                    if (m != null) { nombre = m.getNombre(); foto = m.getLogoUrl(); visible = m.isActivo(); }
                }
                default -> {
                    Canal k = vista.canal(t.id());
                    if (k != null) {
                        nombre = k.getNombre() != null && !k.getNombre().isBlank() ? k.getNombre() : k.getHandle();
                        Creador c = vista.creador(k.getCreadorId());
                        Productora m = vista.productora(k.getProductoraId());
                        detalle = c != null ? c.getNombre() : m != null ? m.getNombre() : null;
                        visible = (c != null && c.isActivo()) || (c == null && m != null && m.isActivo());
                    }
                }
            }
            return new TotalDePublicaciones(por, t.id(), nombre, detalle, foto, visible,
                    t.videos(), t.conCifras(), t.vistas(), t.meGusta(), t.comentarios(), t.ultimo());
        }
    }

    /**
     * Lo que pasó al pedir cifras a YouTube.
     *
     * @param pedidos      videos por los que se preguntó
     * @param actualizados los que YouTube devolvió, con sus cifras de ahora
     * @param noExisten    los que YouTube ya no tiene (borrados o privados)
     * @param sinApi       la Data API no contestó: la clave o la cuota
     * @param ocupada      ya había otra actualización en marcha; esta no hizo nada
     */
    public record CifrasActualizadas(int pedidos, int actualizados, int noExisten,
                                     boolean sinApi, boolean ocupada) {}

    /** Los videos que el panel tiene en pantalla, para pedir sus cifras. */
    public record PedirCifras(
            @Size(max = 200, message = "Son demasiados videos de una vez.")
            List<String> videoIds
    ) {}

    public record PerfilDto(
            UUID id,
            String proveedor,
            String email,
            boolean esAdmin,
            List<UUID> favoritos,
            String escalaTexto,
            String tema,
            boolean avisos,
            /** Productoras que sigue. */
            List<UUID> productoras,
            /**
             * Canales de YouTube que sigue por sí solos. Los de un creador o
             * un medio que sigue no vienen aquí: esos ya los recibe todos.
             */
            List<UUID> canales,
            /** Quiere ver los videos cortos. Solo cuenta si están disponibles. */
            boolean cortos,
            /**
             * El equipo permite los videos cortos. Con esto en false la app no
             * enseña ni el apartado ni la opción, diga lo que diga {@code cortos}.
             */
            boolean cortosDisponibles,
            /**
             * El equipo tiene encendidos los anuncios. La app los muestra
             * solo si esto es true y {@code sinAnuncios} es false.
             */
            boolean anuncios,
            /** Esta cuenta ya no ve anuncios: los compró o canjeó un folio. */
            boolean sinAnuncios,
            /**
             * El servidor puede confirmar compras con Google Play. Con esto
             * en false la app no enseña el botón de comprar; el folio de
             * regalo sigue valiendo.
             */
            boolean compraDisponible,
            /**
             * A esta cuenta se le ofrece la comprobación de suscripciones de
             * YouTube: lo decide el alcance del panel (ver AjustesService).
             * Con esto en false la app no la ofrece ni la hace por su cuenta.
             */
            boolean youtube,
            /**
             * Quiere una notificación por cada video corto. Apagado de entrada;
             * solo cuenta si además ve los cortos y están disponibles.
             */
            boolean avisosCortos,
            /**
             * El equipo le activó el chat y el servidor lo tiene disponible:
             * la app enseña "Hablar con el equipo" en Ajustes.
             */
            boolean chat,
            /**
             * El topic de FCM por el que llega el aviso de "tienes un mensaje
             * del equipo". Sale de un HMAC con el secreto del servidor, así que
             * nadie puede adivinar el de otra cuenta. Null sin chat.
             */
            String chatAviso,
            /** Mensajes del equipo que todavía no ha leído. */
            long chatSinLeer,
            /**
             * Solo para administradores: el topic del aviso de "una cuenta te
             * escribió", que comparten todos los del equipo. Null para el resto.
             */
            String chatAvisoEquipo,
            /** Solo para administradores: conversaciones con algo sin leer. */
            long chatEquipoSinLeer,
            /**
             * Esta cuenta puede recomendar canales: la app enseña "Recomendar
             * un canal". Lo decide el equipo desde el panel (ver
             * RecomendacionesService). Una app anterior lo ignora.
             */
            boolean recomendar,
            /**
             * El equipo la autorizó a agregar creadores, medios y canales desde
             * la app: Ajustes enseña "Agregar al directorio". Una app anterior
             * lo ignora.
             */
            boolean editor,
            /**
             * Esta cuenta ve el apartado de Stickers. Lo decide el alcance del
             * panel (ver stickers/StickersService). Una app anterior lo ignora.
             */
            boolean stickers
    ) {
        /**
         * {@code favoritos} lleva a los creadores y también a las productoras
         * que se siguen: una versión de la app que no conoce las productoras
         * las ve en el directorio como un creador más, y con su id aquí pinta
         * "Siguiendo" y suscribe el teléfono a sus avisos. Quien sí las
         * conoce las tiene aparte en {@code productoras} y las descuenta.
         */
        public static PerfilDto de(Usuario u, boolean cortosDisponibles,
                                   boolean anuncios, boolean compraDisponible,
                                   boolean youtube, ChatDelPerfil chat, boolean recomendar,
                                   boolean editor, boolean stickers) {
            List<UUID> seguidos = new ArrayList<>(u.getFavoritos());
            u.getProductorasSeguidas().forEach(p -> { if (!seguidos.contains(p)) seguidos.add(p); });

            return new PerfilDto(u.getId(), u.getProveedor(), u.getEmail(), u.isEsAdmin(),
                    seguidos, u.getEscalaTexto(), u.getTema(), u.isAvisos(),
                    List.copyOf(u.getProductorasSeguidas()),
                    List.copyOf(u.getCanalesSeguidos()),
                    u.isCortos(), cortosDisponibles,
                    anuncios, u.isSinAnuncios(), compraDisponible, youtube,
                    u.isAvisosCortos(),
                    chat.activo(), chat.activo() ? chat.aviso() : null, chat.sinLeer(),
                    chat.avisoEquipo(), chat.equipoSinLeer(),
                    recomendar, editor, stickers);
        }
    }

    /** Lo del chat que va en el perfil. Lo arma DirectorioController. */
    public record ChatDelPerfil(boolean activo, String aviso, long sinLeer,
                                String avisoEquipo, long equipoSinLeer) {}

    public record Preferencias(String escalaTexto, String tema, Boolean avisos, Boolean cortos,
                               Boolean avisosCortos) {}

    // -------------------------------------------------------------------------
    // Videos vistos (ver directorio/VistosController)
    // -------------------------------------------------------------------------

    /**
     * Lo que la persona ya abrió o marcó como visto.
     *
     * @param videos todos, del más reciente al más viejo
     * @param aMano  los que marcó con "Ya lo vi": un subconjunto de videos
     */
    public record Vistos(List<String> videos, List<String> aMano) {}

    /** Varios videos de una vez, todos abiertos o todos marcados a mano. */
    public record MarcarVistos(List<String> videos, Boolean aMano) {}

    // -------------------------------------------------------------------------
    // Suscripciones de YouTube del usuario
    // -------------------------------------------------------------------------

    /**
     * El token de acceso de Google que la app acaba de obtener en el teléfono,
     * con permiso de solo lectura sobre YouTube. Dura una hora, se usa en el
     * momento y no se guarda.
     */
    public record VerificarYouTube(
            @NotBlank(message = "Falta el permiso de YouTube.")
            @Size(max = 4096, message = "El permiso de YouTube no es válido.")
            String accessToken
    ) {}

    /**
     * A qué canales del directorio está suscrita la persona en YouTube.
     *
     * Van los dos lados porque "no suscrito" y "no lo sabemos" no son lo
     * mismo: lo que no tiene canal de YouTube no aparece en ninguna lista.
     * {@code verificadoEn} falta cuando nunca se ha comprobado.
     *
     * {@code suscritos} y {@code noSuscritos} son ids de CREADORES y hablan de
     * su canal principal de YouTube: es lo que leen las apps anteriores a los
     * canales múltiples. Las dos listas de canales son la respuesta completa.
     */
    public record SuscripcionesYouTube(
            Instant verificadoEn,
            List<UUID> suscritos,
            List<UUID> noSuscritos,
            List<UUID> canalesSuscritos,
            List<UUID> canalesNoSuscritos
    ) {}

    /**
     * El mapa de selección de una cuenta. Ver directorio/MapaDeSeleccion.
     *
     * @param huella              resume todo lo demás, salvo la fecha
     * @param youtubeVerificadoEn cuándo contestó YouTube; null si nunca
     */
    public record Mapa(
            String huella,
            Instant youtubeVerificadoEn,
            List<EntradaDelMapa> creadores,
            List<EntradaDelMapa> medios,
            List<CanalDelMapa> canales
    ) {}

    /**
     * Un creador o un medio en el mapa.
     *
     * @param voces   lo sigue en esta app
     * @param youtube suscrita a su canal principal; null si no se sabe
     */
    public record EntradaDelMapa(UUID id, boolean voces, Boolean youtube) {}

    /**
     * Un canal de YouTube en el mapa.
     *
     * @param voces   recibe sus videos aquí, por la vía que sea
     * @param suelto  lo sigue por sí solo, sin seguir a su creador ni a su medio
     * @param youtube suscrita a él en YouTube; null si no se sabe
     */
    public record CanalDelMapa(UUID id, boolean voces, boolean suelto, Boolean youtube) {}

    // -------------------------------------------------------------------------
    // Moderación
    // -------------------------------------------------------------------------

    public record GuardarCreador(
            UUID id,

            @NotBlank(message = "El creador necesita un nombre.")
            @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres.")
            String nombre,

            String categoria,

            @Size(max = 600, message = "La descripción no puede pasar de 600 caracteres.")
            String bio,

            String fotoUrl,

            /**
             * Formato anterior: un enlace por plataforma. Solo se lee si no
             * viene {@code canales}, y entonces toca nada más el canal
             * principal de cada plataforma.
             */
            Map<String, ConexionDto> conexiones,
            Boolean activo,

            /** La lista completa de canales, en orden. Sustituye a la que había. */
            List<GuardarCanal> canales,

            /** Productoras en las que figura. Si no viene, no se tocan. */
            List<UUID> productoras,

            /** General, television_publica o politica. Si no viene, no se toca. */
            String clase
    ) {
        /** Como antes de la clase: sin ella, no se toca. */
        public GuardarCreador(UUID id, String nombre, String categoria, String bio, String fotoUrl,
                              Map<String, ConexionDto> conexiones, Boolean activo,
                              List<GuardarCanal> canales, List<UUID> productoras) {
            this(id, nombre, categoria, bio, fotoUrl, conexiones, activo, canales, productoras, null);
        }

        public String categoriaOtros() {
            return (categoria == null || categoria.isBlank()) ? "otros" : categoria;
        }

        public boolean estaActivo() { return activo == null || activo; }

        public Map<String, ConexionDto> conexionesSeguras() {
            return conexiones != null ? conexiones : Map.of();
        }
    }

    /**
     * Un canal tal como lo manda el panel.
     *
     * {@code id} es el del canal que se está editando; sin él (o si no es de
     * ese dueño) se busca por channelId o por URL antes de dar uno de alta.
     * {@code productoraId} solo cuenta en los canales de un creador: los de
     * una productora son siempre suyos. {@code creadores} son los demás
     * creadores con los que aparece el canal; si no viene, no se tocan.
     */
    public record GuardarCanal(
            UUID id,
            String plataforma,
            String nombre,
            String url,
            String handle,
            String channelId,
            UUID productoraId,
            List<UUID> creadores,
            /** Null: no se toca; vacía: la de su dueño; si no, esa clase. */
            String clase
    ) {
        /** Como antes de la clase: sin ella, no se toca. */
        public GuardarCanal(UUID id, String plataforma, String nombre, String url, String handle,
                            String channelId, UUID productoraId, List<UUID> creadores) {
            this(id, plataforma, nombre, url, handle, channelId, productoraId, creadores, null);
        }
    }

    /**
     * La ficha de un canal de YouTube, guardada por sí sola.
     *
     * {@code creadorId} es el dueño: quien firma los avisos. Si no tiene, el
     * dueño es la productora, y entonces {@code productoraId} es obligatoria.
     * {@code creadores} son los otros creadores con los que aparece: lo que
     * publica el canal les llega también a quienes los siguen.
     */
    public record GuardarFichaDeCanal(
            UUID id,

            @Size(max = 60, message = "La etiqueta no puede pasar de 60 caracteres.")
            String nombre,

            @NotBlank(message = "Falta el enlace del canal.")
            String url,

            String handle,

            @NotBlank(message = "Falta el ID del canal de YouTube. Búscalo con el buscador.")
            String channelId,

            UUID creadorId,
            UUID productoraId,
            List<UUID> creadores,
            /** Null: no se toca; vacía: la de su dueño; si no, esa clase. */
            String clase
    ) {
        /** Como antes de la clase: sin ella, no se toca. */
        public GuardarFichaDeCanal(UUID id, String nombre, String url, String handle, String channelId,
                                   UUID creadorId, UUID productoraId, List<UUID> creadores) {
            this(id, nombre, url, handle, channelId, creadorId, productoraId, creadores, null);
        }
    }

    public record CanalGuardado(UUID id, String avisoSuscripcion, String avisoReplica) {}

    /**
     * Los ajustes generales del panel: si la app muestra los videos cortos, si
     * muestra anuncios y si ofrece comprobar las suscripciones de YouTube.
     */
    /**
     * @param recomendaciones quién puede recomendar canales: apagado | admins |
     *                        elegidos | todos. Ver AjustesService.
     */
    /**
     * @param youtube         lo de antes: true solo si es para todos. Lo lee un
     *                        panel anterior.
     * @param youtubeAlcance  a quién se ofrece "Conectar con YouTube": apagado
     *                        | admins | elegidos | todos.
     * @param stickers        quién ve los stickers: apagado | admins |
     *                        elegidos | todos.
     */
    public record AjustesDto(boolean cortos, boolean anuncios, boolean youtube, String recomendaciones,
                             String youtubeAlcance, String stickers) {}

    /** Lo que se cambia de los ajustes. Lo que no viene no se toca. */
    public record CambiarAjustes(Boolean cortos, Boolean anuncios, Boolean youtube, String recomendaciones,
                                 String youtubeAlcance, String stickers) {}

    // -------------------------------------------------------------------------
    // Anuncios: quitarlos con una compra o con un folio de regalo
    // -------------------------------------------------------------------------

    /** El folio tal como lo tecleó la persona, con guion o sin él. */
    public record CanjearFolio(
            @NotBlank(message = "Escribe el folio.")
            @Size(max = 40, message = "Ese folio es demasiado largo.")
            String codigo
    ) {}

    /** Lo que la app recibe de Google Play al comprar. */
    public record RegistrarCompra(
            @NotBlank(message = "Falta el producto de la compra.")
            @Size(max = 100, message = "Ese producto no es válido.")
            String producto,

            @NotBlank(message = "Falta el comprobante de la compra.")
            @Size(max = 2000, message = "Ese comprobante no es válido.")
            String token
    ) {}

    /** La respuesta a un canje o a una compra: cómo quedó la cuenta y qué decirle. */
    public record SinAnuncios(boolean sinAnuncios, String mensaje) {}

    public record CrearFolios(
            @Min(value = 1, message = "Pide al menos un folio.")
            @Max(value = 100, message = "Se pueden crear hasta 100 folios cada vez.")
            int cantidad,

            @Size(max = 200, message = "La nota es demasiado larga.")
            String nota
    ) {}

    /** Un folio sin usar. El código va como se reparte: ABCDE-FGHJK. */
    public record FolioDto(String codigo, String nota, Instant creadoEn) {}

    /**
     * La sección Anuncios del panel.
     *
     * @param encendidos       la app muestra anuncios
     * @param comprasListas    el servidor puede confirmar compras con Google Play
     * @param producto         el ID del producto que se vende
     * @param paquete          la app de Play Console en la que se vende
     * @param sinAnuncios      cuentas que ya no los ven, por motivo: compra, folio o panel
     * @param folios           los folios sin usar más recientes
     * @param foliosSinUsar    cuántos hay en total
     */
    public record AnunciosAdminDto(
            boolean encendidos,
            boolean comprasListas,
            String producto,
            String paquete,
            Map<String, Long> sinAnuncios,
            List<FolioDto> folios,
            long foliosSinUsar
    ) {}

    /** Lo que salió de repasar los cortos guardados. */
    public record RevisionDeCortos(int revisados, int corregidos, int sinRespuesta) {}

    /** El último video normal de un canal: con qué se ordenan las listas de la app. */
    public record UltimoVideo(UUID canalId, Instant publicadoEn) {}

    /**
     * Lo que salió de una pasada de RevisionDeVideos.
     *
     * @param revisados   a cuántos se les preguntó en esta pasada
     * @param completados cuántos quedaron con su duración y sus datos
     * @param aCortos     de esos, cuántos resultaron ser videos cortos
     * @param noExisten   los que YouTube ya no tiene (borrados o privados)
     * @param quedan      los que siguen sin datos, para la siguiente pasada
     * @param sinApi      la Data API no contestó: la clave o la cuota
     * @param ocupada     ya había una revisión en marcha; esta no hizo nada
     */
    public record RevisionDeVideos(int revisados, int completados, int aCortos, int noExisten,
                                   long quedan, boolean sinApi, boolean ocupada) {}

    /** Corrige a mano si una publicación es un video normal o un corto. */
    public record CambiarTipo(
            @NotBlank(message = "Di si es un video o un corto.")
            @Pattern(regexp = "video|short", message = "El tipo tiene que ser video o short.")
            String tipo
    ) {}

    public record GuardarProductora(
            UUID id,

            @NotBlank(message = "El medio necesita un nombre.")
            @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres.")
            String nombre,

            @Size(max = 600, message = "La descripción no puede pasar de 600 caracteres.")
            String descripcion,

            String logoUrl,
            Boolean activo,

            /** Sus canales propios, los que no tienen creador. Si no viene, no se tocan. */
            List<GuardarCanal> canales,

            /** Creadores que figuran en ella. Si no viene, no se tocan. */
            List<UUID> creadores,

            /** Aparece en el directorio como un creador más. Si no viene, no se toca. */
            Boolean enDirectorio,

            /** En qué tema del directorio sale. Si no viene, no se toca. */
            String categoria,

            /** General, television_publica o politica. Si no viene, no se toca. */
            String clase
    ) {
        /** Como antes de la clase: sin ella, no se toca. */
        public GuardarProductora(UUID id, String nombre, String descripcion, String logoUrl,
                                 Boolean activo, List<GuardarCanal> canales, List<UUID> creadores,
                                 Boolean enDirectorio, String categoria) {
            this(id, nombre, descripcion, logoUrl, activo, canales, creadores, enDirectorio, categoria, null);
        }

        public boolean estaActivo() { return activo == null || activo; }
    }

    public record MoverContenido(
            @NotBlank(message = "Falta el enlace nuevo.")
            @Pattern(regexp = "^https://.*", message = "El enlace debe empezar por https.")
            String url,

            String plataforma,
            Boolean avisar
    ) {
        public String plataformaDestino() {
            return (plataforma == null || plataforma.isBlank()) ? "web" : plataforma;
        }

        public boolean debeAvisar() { return avisar == null || avisar; }
    }

    /** Un canal con el estado de su suscripción al hub, que es lo que pinta el testigo. */
    public record CanalAdminDto(
            UUID id,
            String plataforma,
            String nombre,
            String url,
            String handle,
            String channelId,
            UUID creadorId,
            String creadorNombre,
            UUID productoraId,
            String estadoSuscripcion,
            Instant expiraEn,
            /** Los otros creadores con los que aparece, visibles o no. */
            List<UUID> creadores,
            /** Su nombre en YouTube, si ya se sabe. */
            String titulo,
            /** La suya; null es la de su dueño. */
            String clase,
            /** La que vale: la suya o la de su dueño. */
            String claseEfectiva
    ) {}

    /**
     * {@code estadoSuscripcion} y {@code expiraEn} resumen todos sus canales
     * de YouTube: si alguno no está activo, se ve ese; si todos lo están, el
     * que vence antes. El detalle por canal va en {@code canales}.
     */
    public record CreadorAdminDto(
            UUID id,
            String nombre,
            String categoria,
            String bio,
            String fotoUrl,
            boolean activo,
            List<ConexionDto> conexiones,
            String estadoSuscripcion,
            Instant expiraEn,
            long seguidores,
            List<CanalAdminDto> canales,
            List<UUID> productoras,
            /** Canales de otros (de una productora, de otro creador) en los que aparece. */
            List<CanalAdminDto> canalesCompartidos,
            /** Cuándo se avisó a todos de que llegó. Null: nunca. */
            Instant anunciadoEn,
            String clase
    ) {}

    public record ProductoraAdminDto(
            UUID id,
            String nombre,
            String descripcion,
            String logoUrl,
            boolean activo,
            /** Todos los canales que le pertenecen; los propios vienen sin creadorId. */
            List<CanalAdminDto> canales,
            List<UUID> creadores,
            long seguidores,
            boolean enDirectorio,
            String categoria,
            String clase
    ) {}

    // -------------------------------------------------------------------------
    // Panel: usuarios
    // -------------------------------------------------------------------------

    /**
     * Una cuenta tal como la ve el panel.
     *
     * No lleva deviceId, proveedorSub ni el refresh token de Apple: son
     * identificadores y credenciales que al equipo no le sirven para atender a
     * nadie, y lo que no sale del servidor no se puede filtrar.
     *
     * Los datos de conexión (ip, pais, asn, red, agente) son los del último
     * acceso; vienen en null en las cuentas que no han abierto la app desde
     * que se empezaron a guardar.
     */
    public record UsuarioAdminDto(
            UUID id,
            String proveedor,
            String email,
            boolean esAdmin,
            int favoritos,
            String escalaTexto,
            String tema,
            Instant creadoEn,
            Instant vistoEn,
            String ip,
            String pais,
            Long asn,
            String red,
            String agente,
            boolean posibleBot,
            String motivoBot,
            /** Ya no ve anuncios, y por qué: compra | folio | panel. */
            boolean sinAnuncios,
            String sinAnunciosOrigen,
            Instant sinAnunciosDesde,
            /** Con qué app entró la última vez; null si la app no lo dijo. */
            String appVersion,
            String appPlataforma,
            /** El equipo le activó el chat interno. */
            boolean chatHabilitado,
            /** El equipo la eligió para recomendar canales. */
            boolean recomendarHabilitado,
            /** El equipo la eligió para ofrecerle "Conectar con YouTube". */
            boolean youtubeHabilitado,
            /** El equipo la autorizó a agregar al directorio desde la app. */
            boolean editorHabilitado,
            /** El equipo la eligió para ver los stickers. */
            boolean stickersHabilitado,
            /**
             * Cómo llegó su última petición (ver seguridad/RegistroDeLlaves):
             * la firma (ok, falta, mala, hora, repetida), App Check (ok,
             * falta, malo, sin_verificar) y cuándo. Null = sin datos.
             */
            String llaveFirma,
            String llaveAppCheck,
            Instant llaveVistaEn,
            /** Con qué número de llave firma (1, 2...). Null: sin firma o sin datos. */
            Short llaveNumero,
            /** De qué app viene su App Check bueno: "Producción", "Pruebas"... */
            String llaveAppCheckApp
    ) {
        public static UsuarioAdminDto de(Usuario u) {
            return new UsuarioAdminDto(u.getId(), u.getProveedor(), u.getEmail(), u.isEsAdmin(),
                    u.getFavoritos().size(), u.getEscalaTexto(), u.getTema(),
                    u.getCreadoEn(), u.getVistoEn(),
                    u.getIp(), u.getPais(), u.getAsn(), u.getRed(), u.getAgente(),
                    u.isPosibleBot(), u.getMotivoBot(),
                    u.isSinAnuncios(), u.getSinAnunciosOrigen(), u.getSinAnunciosDesde(),
                    u.getAppVersion(), u.getAppPlataforma(), u.isChatHabilitado(),
                    u.isRecomendarHabilitado(), u.isYoutubeHabilitado(), u.isEditorHabilitado(),
                    u.isStickersHabilitado(), u.getLlaveFirma(), u.getLlaveAppCheck(), u.getLlaveVistaEn(),
                    u.getLlaveNumero(), com.voces.backend.seguridad.VerificadorAppCheck.nombreDeApp(u.getLlaveAppCheckApp()));
        }
    }

    public record PaginaUsuarios(
            List<UsuarioAdminDto> usuarios,
            long total,
            int pagina,
            int paginas,
            int tamano
    ) {}

    public record CreadorSeguido(UUID id, String nombre, String categoria, boolean activo) {}

    public record UsuarioDetalle(
            UsuarioAdminDto usuario,
            List<CreadorSeguido> sigue,
            long reportes
    ) {}

    /** Día en formato AAAA-MM-DD, ya en la zona horaria que pidió el panel. */
    public record AltasDelDia(String dia, long altas) {}

    public record ResumenUsuarios(
            long total,
            long invitados,
            long conGoogle,
            long conApple,
            long activos24h,
            long activos7d,
            long activos30d,
            long nuevos7d,
            long nuevos30d,
            long conFavoritos,
            long seguimientos,
            long posiblesBots,
            Map<String, Long> porEscalaTexto,
            Map<String, Long> porTema,
            /** Código de país → cuentas, de más a menos. Sin las que no tienen país todavía. */
            Map<String, Long> porPais,
            List<AltasDelDia> altas
    ) {}

    public record Reporte(
            String videoId,
            UUID creadorId,

            @Size(max = 500, message = "El motivo es demasiado largo.")
            String motivo
    ) {
        public String motivoSeguro() {
            return (motivo == null || motivo.isBlank()) ? "enlace_roto" : motivo;
        }
    }

    // -------------------------------------------------------------------------
    // Respuestas
    // -------------------------------------------------------------------------

    public record RespuestaSimple(boolean ok, String mensaje) {
        public static RespuestaSimple de(String mensaje) {
            return new RespuestaSimple(true, mensaje);
        }
    }

    /**
     * Los dos avisos vienen en null cuando todo salió bien. El creador queda
     * guardado aunque traiga alguno: son fallos del hub de YouTube o de la
     * copia a testing, no del guardado.
     */
    public record CreadorGuardado(UUID id, String avisoSuscripcion, String avisoReplica) {}

    /** Igual que {@link CreadorGuardado}, para una productora. */
    public record ProductoraGuardada(UUID id, String avisoSuscripcion, String avisoReplica) {}

    public record ResultadoReplica(int total, int replicados, int fallidos, List<String> errores) {}

    public record DatosDeCanal(
            String channelId,
            String titulo,
            String descripcion,
            String fotoUrl,
            String handle,
            String suscriptores
    ) {}

    /**
     * Una foto de perfil lista para guardarse en el creador.
     *
     * @param url    la dirección de la imagen
     * @param origen de qué red salió
     */
    public record FotoDto(String url, String origen) {}

    // --- Etiquetas ---------------------------------------------------------------

    /** Una etiqueta encendida, tal como la lee la app, con lo visible que la lleva. */
    public record EtiquetaDto(
            UUID id,
            String nombre,
            List<UUID> creadores,
            List<UUID> productoras,
            List<UUID> canales
    ) {}

    /** Una etiqueta tal como la ve el panel: encendida o no, y con todo lo que la lleva. */
    public record EtiquetaAdminDto(
            UUID id,
            String nombre,
            boolean activa,
            int orden,
            List<UUID> creadores,
            List<UUID> productoras,
            List<UUID> canales
    ) {}

    /**
     * Crear una etiqueta (sin {@code id}) o cambiar una. Lo que no viene no se
     * toca. Una nueva nace apagada.
     */
    public record GuardarEtiqueta(
            UUID id,
            String nombre,
            Boolean activa,
            Integer orden,
            List<UUID> creadores,
            List<UUID> productoras,
            List<UUID> canales
    ) {}

    /** Las etiquetas que lleva un creador, una productora o un canal. */
    public record EtiquetasAsignadas(List<UUID> etiquetas) {}

    // --- Borrado masivo --------------------------------------------------------

    /** Qué partes del directorio se quieren borrar de golpe. */
    public record PedirBorrado(List<String> partes) {}

    /** Lo mismo, con el número que dio el servidor al contar. */
    public record ConfirmarBorrado(List<String> partes, String codigo) {}

    /** Cuánto hay (o cuánto se borró) de cada cosa. */
    public record BorradoCuenta(long creadores, long productoras, long canales,
                                long publicaciones, long reportes) {}

    /**
     * @param codigo  el número que hay que escribir para confirmar
     * @param caducaEnSegundos cuánto vale
     */
    public record BorradoPreparado(String codigo, long caducaEnSegundos, List<String> partes,
                                   BorradoCuenta cuenta) {}

    /** @param version la versión del directorio que se cortó justo antes, si se cortó. */
    public record BorradoHecho(BorradoCuenta borrado, Integer version) {}

    /**
     * Lo que se pudo leer de una cuenta para rellenar la ficha. Lo que no se
     * pudo viene en null, y `avisos` dice por qué, en frases para mostrar.
     */
    public record CuentaDto(
            String origen,
            String nombre,
            String descripcion,
            String fotoUrl,
            List<String> avisos
    ) {}

    public record ResultadoRenovacion(int renovados, int fallidos, List<String> errores) {}
}
