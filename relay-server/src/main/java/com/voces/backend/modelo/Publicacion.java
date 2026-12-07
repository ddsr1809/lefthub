package com.voces.backend.modelo;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Un video detectado por WebSub y enriquecido con la Data API. */
@Entity
@Table(name = "publicaciones")
public class Publicacion {

    public static final String OK = "ok";
    public static final String MOVIDO = "moved";
    public static final String RETIRADO = "removed";

    // Un video normal o un video corto (Short). Los cortos van aparte: ni en
    // las novedades ni en los avisos de siempre.
    public static final String TIPO_VIDEO = "video";
    public static final String TIPO_CORTO = "short";

    // Ciclo de vida de un directo. Un video normal se queda en NO.
    public static final String DIRECTO_NO = "no";
    public static final String DIRECTO_PROGRAMADO = "programado";
    public static final String DIRECTO_EN_VIVO = "en_vivo";
    public static final String DIRECTO_TERMINADO = "terminado";

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "video_id", nullable = false, unique = true)
    private String videoId;

    /** Vacío cuando el canal es de una productora y no tiene creador. */
    @Column(name = "creador_id")
    private UUID creadorId;

    /**
     * De qué canal salió. Vacío si ese canal ya no está en el directorio: la
     * publicación sigue siendo de su creador.
     */
    @Column(name = "canal_id")
    private UUID canalId;

    @Column(nullable = false)
    private String plataforma = "youtube";

    @Column(nullable = false, columnDefinition = "text")
    private String titulo = "Video nuevo";

    @Column(columnDefinition = "text")
    private String descripcion;

    @Column(name = "miniatura_url", columnDefinition = "text")
    private String miniaturaUrl;

    @Column(columnDefinition = "text")
    private String url;

    private String duracion;

    /** La misma duración en segundos, para ordenar. La pone setDuracion. Ver V22. */
    @Column(name = "duracion_segundos")
    private Integer duracionSegundos;

    @Column(nullable = false)
    private String tipo = "video";

    @Column(name = "en_vivo", nullable = false)
    private boolean enVivo = false;

    @Column(nullable = false)
    private String estado = OK;

    /** Redireccion de emergencia si la plataforma original tumba el video. */
    @Column(name = "destino_url", columnDefinition = "text")
    private String destinoUrl;

    @Column(name = "destino_plataforma")
    private String destinoPlataforma;

    @Column(nullable = false)
    private boolean notificado = false;

    @Column(nullable = false)
    private String directo = DIRECTO_NO;

    /** Ya se mandó el aviso de "está en vivo ahora" para este video. */
    @Column(name = "directo_avisado", nullable = false)
    private boolean directoAvisado = false;

    @Column(nullable = false)
    private int reportes = 0;

    @Column(name = "publicado_en")
    private Instant publicadoEn;

    @Column(name = "detectado_en", nullable = false)
    private Instant detectadoEn = Instant.now();

    /** Cuándo se volvió a pedir a YouTube un video que llegó sin datos. Ver RevisionDeVideos. */
    @Column(name = "datos_revisados_en")
    private Instant datosRevisadosEn;

    // Las cifras públicas de YouTube, como estaban en `cifrasEn`. Las pone al
    // día CifrasDeVideos; null es que YouTube no las da (el canal las oculta)
    // o que todavía no se han pedido. El panel las ve todas; la app, solo
    // las vistas y solo en «Lo más visto».
    private Long vistas;

    @Column(name = "me_gusta")
    private Long meGusta;

    private Long comentarios;

    /** Cuántos lo veían en directo en `cifrasEn`. Solo mientras está al aire. */
    private Long espectadores;

    @Column(name = "cifras_en")
    private Instant cifrasEn;

    /** El equipo eligió a mano si es corto o no: nada automático se lo cambia. */
    @Column(name = "tipo_a_mano", nullable = false)
    private boolean tipoAMano = false;

    public Long getVistas() { return vistas; }
    public void setVistas(Long vistas) { this.vistas = vistas; }

    public Long getMeGusta() { return meGusta; }
    public void setMeGusta(Long meGusta) { this.meGusta = meGusta; }

    public Long getComentarios() { return comentarios; }
    public void setComentarios(Long comentarios) { this.comentarios = comentarios; }

    public Long getEspectadores() { return espectadores; }
    public void setEspectadores(Long espectadores) { this.espectadores = espectadores; }

    public Instant getCifrasEn() { return cifrasEn; }
    public void setCifrasEn(Instant cifrasEn) { this.cifrasEn = cifrasEn; }

    /**
     * Hasta cuándo valen unas cifras de YouTube. Las reglas de la API
     * (Developer Policies III.E.4) no dejan guardar ni enseñar estadísticas
     * de más de 30 días sin volver a pedirlas. CifrasDeVideos las vuelve a
     * pedir antes (ver CifrasDeVideos.REFRESCAR); esto es la red por si esa
     * pasada no pudo: lo que ven la app y el sitio pasa por vistasVigentes.
     */
    public static final java.time.Duration CIFRAS_VIGENTES = java.time.Duration.ofDays(30);

    /** Las vistas, si se pidieron hace menos de {@link #CIFRAS_VIGENTES}; si no, null. */
    public Long vistasVigentes(Instant ahora) {
        if (vistas == null || cifrasEn == null) return null;
        return cifrasEn.isAfter(ahora.minus(CIFRAS_VIGENTES)) ? vistas : null;
    }

    public Instant getDatosRevisadosEn() { return datosRevisadosEn; }
    public void setDatosRevisadosEn(Instant datosRevisadosEn) { this.datosRevisadosEn = datosRevisadosEn; }

    public boolean isTipoAMano() { return tipoAMano; }
    public void setTipoAMano(boolean tipoAMano) { this.tipoAMano = tipoAMano; }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getVideoId() { return videoId; }
    public void setVideoId(String videoId) { this.videoId = videoId; }

    public UUID getCreadorId() { return creadorId; }
    public void setCreadorId(UUID creadorId) { this.creadorId = creadorId; }

    public UUID getCanalId() { return canalId; }
    public void setCanalId(UUID canalId) { this.canalId = canalId; }

    public String getPlataforma() { return plataforma; }
    public void setPlataforma(String plataforma) { this.plataforma = plataforma; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getMiniaturaUrl() { return miniaturaUrl; }
    public void setMiniaturaUrl(String miniaturaUrl) { this.miniaturaUrl = miniaturaUrl; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getDuracion() { return duracion; }
    public void setDuracion(String duracion) {
        this.duracion = duracion;
        this.duracionSegundos = segundosDe(duracion);
    }

    public Integer getDuracionSegundos() { return duracionSegundos; }

    /** "PT1H2M3S" → 3723. Null si no se sabe o es cero (un directo sin terminar es "P0D"). */
    public static Integer segundosDe(String iso) {
        if (iso == null || iso.isBlank()) return null;
        try {
            long s = java.time.Duration.parse(iso.trim()).getSeconds();
            return s > 0 && s <= Integer.MAX_VALUE ? (int) s : null;
        } catch (Exception e) {
            return null;
        }
    }

    public String getTipo() { return tipo; }

    @Transient
    public boolean esCorto() { return TIPO_CORTO.equals(tipo); }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public boolean isEnVivo() { return enVivo; }
    public void setEnVivo(boolean enVivo) { this.enVivo = enVivo; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getDestinoUrl() { return destinoUrl; }
    public void setDestinoUrl(String destinoUrl) { this.destinoUrl = destinoUrl; }

    public String getDestinoPlataforma() { return destinoPlataforma; }
    public void setDestinoPlataforma(String destinoPlataforma) { this.destinoPlataforma = destinoPlataforma; }

    public boolean isNotificado() { return notificado; }
    public void setNotificado(boolean notificado) { this.notificado = notificado; }

    public String getDirecto() { return directo; }
    public void setDirecto(String directo) { this.directo = directo; }

    public boolean isDirectoAvisado() { return directoAvisado; }
    public void setDirectoAvisado(boolean directoAvisado) { this.directoAvisado = directoAvisado; }

    public int getReportes() { return reportes; }
    public void setReportes(int reportes) { this.reportes = reportes; }

    public Instant getPublicadoEn() { return publicadoEn; }
    public void setPublicadoEn(Instant publicadoEn) { this.publicadoEn = publicadoEn; }

    public Instant getDetectadoEn() { return detectadoEn; }
    public void setDetectadoEn(Instant detectadoEn) { this.detectadoEn = detectadoEn; }
}
