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

    // Vistas del panel. La ESTRATEGIA (cómo se extrae: ICAL, API_WORDPRESS_EVENTOS, RSS, HTML, MANUAL) es distinta del
    // ESTADO DE INGESTA (si la ingesta programada la consulta: HABILITADA, DESHABILITADA, INACTIVA o SOLO_MANUAL).
    // Los campos añadidos van al final para no romper a los clientes existentes.
    public record FuenteAdminDto(Long id, String nombre, Long municipioId, String municipio, String tipo, String grupo, String url, String estrategia,
                                 String urlFeed, String frecuencia, String confianza, String restricciones, String evidencia, boolean verificada,
                                 LocalDate fechaRevision, boolean activa, boolean ingestaHabilitada, boolean publicacionAutomatica,
                                 Instant ultimaEjecucion, String ultimoResultado, int erroresConsecutivos,
                                 String estrategiaEtiqueta, String estadoIngesta, String estadoIngestaEtiqueta, boolean tieneRestricciones,
                                 boolean riesgoSeguridad, String bloqueoHabilitacion, String salud, String saludEtiqueta, boolean improductiva,
                                 EstadisticasFuenteDto estadisticas) {}

    // Totales históricos de una fuente. «candidatosNuevos» son candidatos (pendientes de revisión), no eventos.
    // ultimoResultadoDetalle: OK, SIN_CANDIDATOS (última ejecución sin candidatos nuevos), ERROR o NUNCA.
    public record EstadisticasFuenteDto(long ejecuciones, long recibidos, long candidatosNuevos, long duplicados, long descartados,
                                        long publicados, long ejecucionesConError, long candidatosPendientes, long candidatosAprobados,
                                        long candidatosRechazados, String ultimoResultadoDetalle, Long ultimaDuracionMs,
                                        int ejecucionesRecientesSinCandidatos, int ejecucionesRecientesConsideradas) {}

    // Ficha de una fuente con la primera página de su historial de ejecuciones.
    public record FuenteDetalleDto(FuenteAdminDto fuente, Pagina<EjecucionDto> ejecuciones) {}

    // Operación masiva sobre fuentes. Se valida cada fuente como en la edición individual.
    public record OperacionMasivaFuentesDto(@NotNull @Size(min = 1, max = 100) List<@NotNull Long> ids,
                                            @NotBlank @Pattern(regexp = "HABILITAR_INGESTA|DESHABILITAR_INGESTA|CAMBIAR_FRECUENCIA") String accion,
                                            @Pattern(regexp = "DIARIA|SEMANAL|MENSUAL|IRREGULAR") String frecuencia) {}

    // Resultado por elemento de una operación masiva (eventoId solo en la aprobación a borrador).
    public record ResultadoElementoDto(Long id, boolean correcto, String mensaje, Long eventoId) {}

    public record ResultadoMasivoDto(int solicitados, int correctos, int fallidos, List<ResultadoElementoDto> resultados) {}

    // Rechazo masivo de candidatos pendientes con un motivo común (obligatorio).
    public record RechazoMasivoDto(@NotNull @Size(min = 1, max = 100) List<@NotNull Long> ids,
                                   @NotBlank @Size(max = 300) @TextoSolicitud String motivo) {}

    // Aprobación masiva SOLO a borrador: exige confirmación explícita. categoriaId se usa cuando el candidato no tiene
    // categoría sugerida; si falta y no hay sugerencia, ese candidato falla con su motivo.
    public record AprobacionMasivaDto(@NotNull @Size(min = 1, max = 25) List<@NotNull Long> ids, @NotNull @AssertTrue Boolean confirmacion,
                                      Long categoriaId) {}

    // reclasificados: reprocesados; conFecha: quedan con fecha de evento; duplicados: marcados como equivalentes de otro;
    // recategorizados: eventos publicados automáticamente que salen de «Otros» con la categoría sugerida.
    public record ReclasificacionDto(int reclasificados, int conFecha, int duplicados, int recategorizados) {}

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

    // origenTipo: AUTOMATIZACION (credencial de n8n), MANUAL (administrador) u OTRO. origenLegible es para mostrar
    // («Automatización (n8n)» o «Manual — Nombre»); origenDetalle conserva el identificador técnico (p. ej.
    // «credencial:Proximolar_n8n_Ingesta»), que es el NOMBRE de la credencial, nunca su token. iniciadaPor se mantiene por
    // compatibilidad con el mismo valor que origenDetalle.
    public record EjecucionDto(Long id, Long fuenteId, String fuente, String iniciadaPor, Instant iniciadaEn, Instant finalizadaEn, String estado,
                               int recibidos, int nuevos, int duplicados, int descartados, int publicados, String error,
                               String origenTipo, String origenLegible, String origenDetalle, Long duracionMs, String resultadoDetalle) {}

    public record CandidatoDto(Long id, String origen, Long fuenteId, String fuente, String titulo, String descripcion, Long municipioId,
                               String municipio, LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin, String lugar,
                               String direccion, Boolean gratuito, String precio, String organizador, String urlOriginal, String estadoEvento,
                               int calidad, String avisos, String estado, String motivoRevision, Long eventoId, String contactoNombre,
                               String contactoEmail, Instant recibidoEn, Instant revisadoEn, String revisadoPor,
                               SugerenciasCandidatoDto sugerencias, EvidenciaExtraccionDto evidencia, List<String> faltan,
                               String cambioDetectado, Instant cambioDetectadoEn) {}

    // Sugerencias del clasificador determinista: NO son datos de la fuente y nunca se aplican sin confirmación.
    // clasificacion null = sin clasificar (candidatos anteriores a V18 o envíos públicos).
    public record SugerenciasCandidatoDto(String clasificacion, String clasificacionEtiqueta, String motivoClasificacion, Long municipioSugeridoId,
                                          String municipioSugerido, Long categoriaSugeridaId, String categoriaSugerida, LocalDate fechaDetectada) {}

    // Evidencia de extracción: enlace original, web de la fuente, estrategia usada, fecha de publicación del artículo en el
    // origen (no es la fecha del evento) y fragmento del texto en el que se basó la sugerencia.
    public record EvidenciaExtraccionDto(String urlOriginal, String urlFuente, String estrategia, Instant fechaPublicacionOrigen,
                                         String fragmento, Long ejecucionId) {}

    public record RevisionCandidatoDto(@NotBlank @Pattern(regexp = "RECHAZADO|DUPLICADO|PENDIENTE") String estado,
                                       @Size(max = 300) @TextoSolicitud String motivo, Long eventoId) {}

    // Al aprobar se crea un borrador de evento con estos datos (el administrador los corrige y completa antes).
    // fechaInicio (opcional) permite aprobar un candidato sin fecha estructurada (p. ej. de RSS) tras comprobarla en el
    // enlace original; si se omite, se usa la del candidato.
    public record AprobacionCandidatoDto(@NotNull Long municipioId, @NotNull Long categoriaId, LocalDate fechaInicio) {}
}
