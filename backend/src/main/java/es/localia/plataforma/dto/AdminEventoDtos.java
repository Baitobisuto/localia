package es.localia.plataforma.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Contratos de gestión de eventos en el panel.
public final class AdminEventoDtos {
    private AdminEventoDtos() {}

    // Datos editables. «gratuito» admite null (no consta); fuente y fecha de consulta son obligatorias para publicar.
    public record EventoEntradaDto(@NotNull Long municipioId, @NotNull Long categoriaId,
                                   @NotBlank @Size(max = 200) @TextoSolicitud String titulo,
                                   @Size(max = 180) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
                                   @Size(max = 300) @TextoSolicitud String resumen,
                                   @Size(max = 5000) @TextoSolicitud String descripcion,
                                   @NotNull LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin,
                                   @Size(max = 200) @TextoSolicitud String lugar, @Size(max = 300) @TextoSolicitud String direccion,
                                   @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
                                   @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitud,
                                   Boolean gratuito, @Size(max = 120) @TextoSolicitud String precio,
                                   @Size(max = 200) @TextoSolicitud String organizador,
                                   @Size(max = 2000) @URL(protocol = "https") String urlInformacion,
                                   @Size(max = 2000) @URL(protocol = "https") String urlEntradas,
                                   @Size(max = 2000) @URL(protocol = "https") String imagenUrl,
                                   @Size(max = 300) @TextoSolicitud String imagenCredito,
                                   @Size(max = 500) @TextoSolicitud String accesibilidad,
                                   @Size(max = 200) @TextoSolicitud String fuenteNombre,
                                   @Size(max = 2000) @URL(protocol = "https") String fuenteUrl,
                                   @PastOrPresent LocalDate fechaConsulta, boolean destacado) {
        public EventoEntradaDto {
            slug = NormalizacionSolicitud.limpiar(slug);
            resumen = NormalizacionSolicitud.limpiar(resumen);
            descripcion = NormalizacionSolicitud.limpiar(descripcion);
            lugar = NormalizacionSolicitud.limpiar(lugar);
            direccion = NormalizacionSolicitud.limpiar(direccion);
            precio = NormalizacionSolicitud.limpiar(precio);
            organizador = NormalizacionSolicitud.limpiar(organizador);
            urlInformacion = NormalizacionSolicitud.limpiar(urlInformacion);
            urlEntradas = NormalizacionSolicitud.limpiar(urlEntradas);
            imagenUrl = NormalizacionSolicitud.limpiar(imagenUrl);
            imagenCredito = NormalizacionSolicitud.limpiar(imagenCredito);
            accesibilidad = NormalizacionSolicitud.limpiar(accesibilidad);
            fuenteNombre = NormalizacionSolicitud.limpiar(fuenteNombre);
            fuenteUrl = NormalizacionSolicitud.limpiar(fuenteUrl);
        }
    }

    // Cambio de estado del evento: CANCELADO, APLAZADO, REPROGRAMADO (con nuevas fechas) o PROGRAMADO.
    public record CambioEstadoDto(@NotBlank @Pattern(regexp = "PROGRAMADO|CANCELADO|APLAZADO|REPROGRAMADO") String estado,
                                  @Size(max = 300) @TextoSolicitud String nota,
                                  LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin) {}

    public record EventoFilaDto(Long id, String titulo, String slug, String municipio, String municipioSlug, String categoria,
                                LocalDate fechaInicio, LocalTime horaInicio, String estadoPublicacion, String estadoEvento,
                                boolean terminado, boolean conFuente, String origen, Instant eliminadoEn) {}

    public record EventoAdminDto(Long id, ReferenciaDto municipio, ReferenciaDto categoria, String titulo, String slug, String resumen,
                                 String descripcion, LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin,
                                 Instant finEfectivo, boolean terminado, String lugar, String direccion, BigDecimal latitud, BigDecimal longitud,
                                 Boolean gratuito, String precio, String organizador, String urlInformacion, String urlEntradas,
                                 String imagenUrl, String imagenCredito, String accesibilidad, String estadoPublicacion, String estadoEvento,
                                 LocalDate fechaInicioAnterior, String notaEstado, String fuenteNombre, String fuenteUrl, LocalDate fechaConsulta,
                                 String origen, boolean destacado, Instant eliminadoEn, String creadoPor, String actualizadoPor,
                                 Instant publicadoEn, Instant createdAt, Instant updatedAt, String rutaPublica) {}

    public record ReferenciaDto(Long id, String nombre, String slug) {}
}
