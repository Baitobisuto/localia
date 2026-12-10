package es.localia.plataforma.dto;

import es.localia.plataforma.dto.EventoDtos.EventoResumenDto;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Contratos de la analítica agregada, el descubrimiento público y las campañas de promoción.
public final class AnaliticaDtos {
    private AnaliticaDtos() {}

    private static final String SLUG = "[a-z0-9]+(?:-[a-z0-9]+)*";

    // Evento de medición enviado por el frontend. No admite textos libres: solo tipo, identificadores, slugs y canal.
    public record EventoMetricaDto(
            @NotBlank @Pattern(regexp = "VISTA_PAGINA|VISTA_COMERCIO|VISTA_EVENTO|VISTA_MUNICIPIO|BUSQUEDA|CLIC_LLAMAR|CLIC_WHATSAPP|CLIC_COMO_LLEGAR|CLIC_WEB|CLIC_INSCRIPCION|CLIC_COMPARTIR|IMPRESION_PROMOCION") String tipo,
            @Positive Long comercioId, @Positive Long eventoId,
            @Size(max = 120) @Pattern(regexp = SLUG) String municipio, @Size(max = 120) @Pattern(regexp = SLUG) String categoria,
            @Positive Long campanaId, @Pattern(regexp = "directo|whatsapp|facebook|instagram|qr|cartel|boletin|otro") String origen) {}

    // Una posición promocionada, con la etiqueta que debe mostrarse siempre junto a ella.
    public record PromocionDto(Long campanaId, String tipo, String etiqueta, ComercioResumenDto comercio, EventoResumenDto evento) {}

    public record CategoriaDestacadaDto(String nombre, String slug) {}

    // Secciones de descubrimiento. Cada lista indica su criterio para no presentar lo editorial o promocionado como popular.
    public record DescubrirDto(List<ComercioResumenDto> comercios, String criterioComercios, List<ComercioResumenDto> tendencia,
                               List<CategoriaDestacadaDto> categorias, String criterioCategorias, List<ComercioResumenDto> recientes,
                               List<EventoResumenDto> eventos, String criterioEventos, List<EventoResumenDto> finDeSemana,
                               List<PromocionDto> promociones) {}

    public record FilaInformeDto(Long id, String nombre, long vistas, long interacciones) {}
    public record DiaInformeDto(LocalDate fecha, long vistas, long interacciones) {}
    public record TotalDto(Long id, String nombre, long total) {}

    public record InformeAnaliticaDto(LocalDate desde, LocalDate hasta, Long municipioId, boolean incluyePrueba, Map<String, Long> totalesPorTipo,
                                      List<DiaInformeDto> porDia, List<FilaInformeDto> comercios, List<FilaInformeDto> eventos,
                                      List<TotalDto> categoriasBuscadas, List<TotalDto> municipios, Map<String, Long> origenes) {}

    // Una métrica del informe de un negocio: total del periodo, parte llegada desde promociones y total del periodo de
    // comparación (null si no se compara).
    public record MetricaComercioDto(String tipo, long total, long desdePromocion, Long anterior) {}
    public record DiaComercioDto(LocalDate fecha, long vistas, long contactos, long compartidos) {}

    // Informe individual de un negocio para el panel (y para presentárselo al propio negocio). Solo cifras medidas.
    public record InformeComercioDto(Long comercioId, String nombre, String slug, String municipio, String municipioSlug, String categoria,
                                     boolean activo, LocalDate desde, LocalDate hasta, String comparacion, LocalDate desdeComparacion,
                                     LocalDate hastaComparacion, boolean incluyePrueba, List<MetricaComercioDto> metricas,
                                     List<DiaComercioDto> porDia, Map<String, Long> canales, Map<String, Long> canalesComparacion) {}

    public record CampanaAdminDto(Long id, String nombre, String tipo, Long comercioId, String comercio, Long eventoId, String evento, String ubicacion,
                                  Long municipioId, String municipio, Long categoriaId, String categoria, int prioridad, LocalDate fechaInicio,
                                  LocalDate fechaFin, boolean activa, boolean vigente, String notas, String creadaPor, Instant createdAt,
                                  long impresiones, long interacciones) {}

    public record CampanaEntradaDto(@NotBlank @Size(max = 160) @TextoSolicitud String nombre, @NotBlank @Pattern(regexp = "EDITORIAL|PROMOCION|PATROCINADO") String tipo,
                                    Long comercioId, Long eventoId, @NotBlank @Pattern(regexp = "INICIO|MUNICIPIO|CATEGORIA|AGENDA") String ubicacion,
                                    Long municipioId, Long categoriaId, @Min(0) @Max(100) int prioridad, @NotNull LocalDate fechaInicio,
                                    @NotNull LocalDate fechaFin, boolean activa, @Size(max = 1000) @TextoSolicitud String notas) {}
}
