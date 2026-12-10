package es.localia.plataforma.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Contratos de la ingesta de eventos (n8n con credencial de ámbito restringido) y de su revisión en el panel.
public final class IngestaDtos {
    private IngestaDtos() {}

    // Fuente tal como la ve n8n: solo lo necesario para programar ejecuciones.
    public record FuenteIngestaDto(Long id, String nombre, String municipio, String estrategia, String frecuencia, Instant ultimaEjecucion,
                                   String ultimoResultado, int erroresConsecutivos) {}

    public record ResultadoEjecucionDto(Long ejecucionId, Long fuenteId, String estado, int recibidos, int nuevos, int duplicados,
                                        int descartados, int publicados, String error) {}

    // Candidato enviado por n8n para fuentes que se procesan fuera del backend. Se limpia igual que lo descargado.
    public record CandidatoEntradaDto(@Size(max = 300) String idExterno, @NotBlank @Size(max = 400) String titulo,
                                      @Size(max = 10000) String descripcion, LocalDate fechaInicio, LocalTime horaInicio,
                                      LocalDate fechaFin, LocalTime horaFin, @Size(max = 400) String lugar, @Size(max = 600) String direccion,
                                      Boolean gratuito, @Size(max = 240) String precio, @Size(max = 400) String organizador,
                                      @Size(max = 2000) @URL(protocol = "https") String url) {}

    public record LoteCandidatosDto(@NotNull Long fuenteId, @NotNull @Size(max = 200) List<@Valid CandidatoEntradaDto> candidatos) {}

    public record EjecucionSolicitadaDto(@NotNull Long fuenteId) {}

    public record InformeFinDeSemanaDto(LocalDate desde, LocalDate hasta, List<EventoDtos.EventoResumenDto> eventos, long candidatosPendientes,
                                        String textoSugerido) {}

    public record FuenteConProblemaDto(Long id, String nombre, String motivo, Instant ultimaEjecucion, int erroresConsecutivos) {}

    public record InformeCalidadDto(long fuentesConIngesta, List<FuenteConProblemaDto> fuentesConProblemas, long candidatosPendientes,
                                    long candidatosPendientesAntiguos, long eventosProximosPublicados) {}

    // Envío público de un evento: queda como candidato pendiente; nunca se publica sin revisión.
    public record SolicitudEventoDto(@NotBlank @Size(max = 200) @TextoSolicitud String titulo,
                                     @NotBlank @Size(max = 120) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String municipio,
                                     @NotNull @FutureOrPresent LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin,
                                     @NotBlank @Size(max = 200) @TextoSolicitud String lugar,
                                     @NotBlank @Size(max = 2000) @TextoSolicitud String descripcion,
                                     Boolean gratuito, @Size(max = 120) @TextoSolicitud String precio,
                                     @Size(max = 200) @TextoSolicitud String organizador,
                                     @Size(max = 2000) @URL(protocol = "https") String urlInformacion,
                                     @NotBlank @Size(max = 120) @TextoSolicitud String personaContacto,
                                     @NotBlank @Size(max = 254) @Email String email,
                                     @NotNull @AssertTrue Boolean consentimientoPrivacidad,
                                     @Size(max = 0) String sitioWeb) {
        public SolicitudEventoDto {
            titulo = NormalizacionSolicitud.limpiar(titulo);
            lugar = NormalizacionSolicitud.limpiar(lugar);
            descripcion = NormalizacionSolicitud.limpiar(descripcion);
            precio = NormalizacionSolicitud.limpiar(precio);
            organizador = NormalizacionSolicitud.limpiar(organizador);
            urlInformacion = NormalizacionSolicitud.limpiar(urlInformacion);
            personaContacto = NormalizacionSolicitud.limpiar(personaContacto);
            email = NormalizacionSolicitud.limpiar(email);
        }
    }

    // Vistas del panel.
    public record FuenteAdminDto(Long id, String nombre, Long municipioId, String municipio, String tipo, String grupo, String url, String estrategia,
                                 String urlFeed, String frecuencia, String confianza, String restricciones, String evidencia, boolean verificada,
                                 LocalDate fechaRevision, boolean activa, boolean ingestaHabilitada, boolean publicacionAutomatica,
                                 Instant ultimaEjecucion, String ultimoResultado, int erroresConsecutivos) {}

    public record FuenteEntradaDto(Long municipioId, @NotBlank @Size(max = 200) @TextoSolicitud String nombre,
                                   @NotBlank @Pattern(regexp = "[A-Z_]{2,40}") String tipo, @NotBlank @Pattern(regexp = "EVENTOS|DEPORTES") String grupo,
                                   @NotBlank @Size(max = 2000) @URL(regexp = "https?://.+") String url,
                                   @NotBlank @Pattern(regexp = "ICAL|API_WORDPRESS_EVENTOS|RSS|HTML|MANUAL") String estrategia,
                                   @Size(max = 2000) @URL(regexp = "https?://.+") String urlFeed,
                                   @NotBlank @Pattern(regexp = "DIARIA|SEMANAL|MENSUAL|IRREGULAR") String frecuencia,
                                   @NotBlank @Pattern(regexp = "ALTA|MEDIA|BAJA") String confianza,
                                   @Size(max = 1000) @TextoSolicitud String restricciones, @Size(max = 1000) @TextoSolicitud String evidencia,
                                   boolean verificada, @PastOrPresent LocalDate fechaRevision, boolean activa, boolean ingestaHabilitada,
                                   boolean publicacionAutomatica) {
        public FuenteEntradaDto {
            urlFeed = NormalizacionSolicitud.limpiar(urlFeed);
            restricciones = NormalizacionSolicitud.limpiar(restricciones);
            evidencia = NormalizacionSolicitud.limpiar(evidencia);
        }
    }

    public record EjecucionDto(Long id, Long fuenteId, String fuente, String iniciadaPor, Instant iniciadaEn, Instant finalizadaEn, String estado,
                               int recibidos, int nuevos, int duplicados, int descartados, int publicados, String error) {}

    public record CandidatoDto(Long id, String origen, Long fuenteId, String fuente, String titulo, String descripcion, Long municipioId,
                               String municipio, LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin, String lugar,
                               String direccion, Boolean gratuito, String precio, String organizador, String urlOriginal, String estadoEvento,
                               int calidad, String avisos, String estado, String motivoRevision, Long eventoId, String contactoNombre,
                               String contactoEmail, Instant recibidoEn, Instant revisadoEn, String revisadoPor) {}

    public record RevisionCandidatoDto(@NotBlank @Pattern(regexp = "RECHAZADO|DUPLICADO|PENDIENTE") String estado,
                                       @Size(max = 300) @TextoSolicitud String motivo, Long eventoId) {}

    // Al aprobar se crea un borrador de evento con estos datos (el administrador los corrige y completa antes).
    public record AprobacionCandidatoDto(@NotNull Long municipioId, @NotNull Long categoriaId) {}
}
