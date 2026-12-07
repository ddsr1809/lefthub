package com.voces.backend.publico;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Lo que devuelve la API pública del sitio (/api/publico/**).
 *
 * Van aparte de modelo/Dtos a propósito, aunque se parezcan: aquí cada campo
 * se eligió uno por uno para un sitio que lee cualquiera, sin cuenta. Si
 * mañana se agrega un campo a un DTO de la app (algo de la cuenta, de los
 * reportes, del chat), no aparece aquí solo. SitioPublicoTest revisa que
 * estos records solo lleven textos, números, fechas, ids y otros records de
 * este archivo, y ningún nombre de campo de datos personales.
 *
 * Nada de usuarios, IP, correo, chat ni reportes. Solo el directorio que el
 * equipo eligió y lo que publicó en YouTube.
 */
public final class PublicoDtos {

    private PublicoDtos() {}

    /** Un canal del directorio. */
    public record Canal(
            UUID id,
            String plataforma,
            /** El nombre que le puso el equipo. */
            String nombre,
            /** Su nombre en YouTube, si ya se sabe. */
            String titulo,
            String url,
            String handle,
            /** El id del canal en YouTube (UC...): para «Suscribirme en YouTube». */
            String channelId,
            /** General, television_publica o politica: la suya o la de su dueño. */
            String clase,
            /** Su dueño, si es de un creador. */
            UUID creadorId,
            /** El medio al que pertenece, si está visible. */
            UUID medioId,
            /** Los demás creadores visibles que salen en él. */
            List<UUID> conCreadores
    ) {}

    /** Un creador visible, con sus canales y después los de otros en los que aparece. */
    public record Creador(
            UUID id,
            /** Su nombre en la dirección del sitio: /creador/{slug}. Ver Direcciones. */
            String slug,
            String nombre,
            String categoria,
            String bio,
            String fotoUrl,
            String clase,
            List<Canal> canales,
            /** Los medios visibles en los que figura. */
            List<UUID> medios
    ) {}

    /** Un medio (productora) visible, con sus canales: los propios y los de sus creadores. */
    public record Medio(
            UUID id,
            /** Su nombre en la dirección del sitio: /medio/{slug}. */
            String slug,
            String nombre,
            String descripcion,
            String logoUrl,
            String categoria,
            String clase,
            List<Canal> canales,
            /** Los creadores visibles que figuran en él. */
            List<UUID> creadores
    ) {}

    /** Una etiqueta encendida, con lo visible que la lleva. Para los filtros del sitio. */
    public record Etiqueta(
            UUID id,
            String nombre,
            List<UUID> creadores,
            List<UUID> medios,
            List<UUID> canales
    ) {}

    /**
     * Un video. El sitio no lo reproduce: {@code url} abre YouTube (o, si el
     * equipo lo movió porque YouTube lo tumbó, a donde se movió).
     */
    public record Video(
            String videoId,
            String titulo,
            String miniaturaUrl,
            String url,
            String plataforma,
            /** "video" o "short". */
            String tipo,
            /** "no", "programado", "en_vivo" o "terminado". */
            String directo,
            boolean enVivo,
            /** El equipo lo movió a otra plataforma: {@code url} ya apunta allí. */
            boolean movido,
            Instant publicadoEn,
            /** Vistas en YouTube la última vez que se pidieron; null si no se sabe o tienen más de 30 días. */
            Long vistas,
            /** Cuánto dura, en segundos; null en un directo o si no se sabe. */
            Integer duracionSegundos,
            UUID creadorId,
            /** La dirección de la ficha del creador; null si no tiene. */
            String creadorSlug,
            /** El creador o, en el canal propio de un medio, el medio. */
            String creadorNombre,
            UUID canalId,
            UUID medioId,
            /** La dirección de la ficha del medio; null si no tiene. */
            String medioSlug,
            String medioNombre,
            /** La clase de su canal: con esto se agrupa «En vivo». */
            String clase
    ) {}

    /** El directorio completo, de una vez: es un catálogo curado, de decenas de entradas. */
    public record Directorio(
            List<Creador> creadores,
            List<Medio> medios,
            List<Etiqueta> etiquetas,
            Instant generadoEn
    ) {}

    public record FichaDeCreador(Creador creador, List<Video> videos) {}

    public record FichaDeMedio(Medio medio, List<Video> videos) {}

    /** {@code dueno}: el nombre del creador o del medio de quien es el canal. */
    public record FichaDeCanal(Canal canal, String dueno, List<Video> videos) {}

    /** Las cifras de la portada del dashboard. */
    public record Totales(
            long videos,
            long cortos,
            long creadores,
            long medios,
            long canales,
            long enVivo,
            Instant generadoEn
    ) {}
}
