package es.localia.plataforma.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Contratos de la capa de carrera en el panel. Fuente y fecha de verificación son obligatorias; lo que no consta va a null.
public final class AdminCarreraDtos {
    private AdminCarreraDtos() {}

    public record RecorridoEntradaDto(@NotBlank @Size(max = 120) @TextoSolicitud String nombre, @Min(0) @Max(100) int orden,
                                      @NotNull @Pattern(regexp = "CARRERA|MARCHA") String modalidad,
                                      @Min(100) @Max(400000) Integer distanciaM, @Min(0) @Max(30000) Integer desnivelPositivoM,
                                      LocalTime horaSalida,
                                      @DecimalMin("0") @DecimalMax("99999") @Digits(integer = 5, fraction = 2) BigDecimal precioMin,
                                      @DecimalMin("0") @DecimalMax("99999") @Digits(integer = 5, fraction = 2) BigDecimal precioMax,
                                      @Size(max = 300) @TextoSolicitud String notaPrecio, @Size(max = 120) @TextoSolicitud String terreno,
                                      @Size(max = 2000) @URL(protocol = "https") String urlGpx, @Size(max = 300) @TextoSolicitud String nota) {}

    // Sustituye la capa de carrera completa de un evento. Los recorridos se identifican por su nombre dentro de la edición:
    // uno con el mismo nombre conserva su id (y el UID de calendario); los que faltan se eliminan.
    public record CarreraEntradaDto(@Pattern(regexp = "ASFALTO|TRAIL|CROSS|OBSTACULOS|PISTA|MIXTA") String disciplina,
                                    @Size(max = 120) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String serie,
                                    @Size(max = 120) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String nucleo,
                                    boolean nocturna, boolean solidaria, boolean infantil, boolean sanSilvestre, boolean fechaConfirmada,
                                    @NotNull @Pattern(regexp = "DESCONOCIDO|PROXIMAMENTE|ABIERTA|CERRADA|COMPLETA") String estadoInscripcion,
                                    LocalDate inscripcionAbre, LocalDate inscripcionCierra, LocalTime inscripcionCierraHora,
                                    @Size(max = 2000) @URL(protocol = "https") String urlInscripcion,
                                    @Size(max = 2000) @URL(protocol = "https") String urlReglamento,
                                    @Size(max = 2000) @URL(protocol = "https") String urlResultados,
                                    @Size(max = 300) @TextoSolicitud String nota,
                                    @NotBlank @Size(max = 2000) @URL(protocol = "https") String fuenteUrl,
                                    @NotNull @PastOrPresent LocalDate fechaVerificacion,
                                    @NotNull @Size(max = 12) List<@Valid RecorridoEntradaDto> recorridos) {}

    // Situación de un evento en la vertical de carreras para el panel: REVISADA (capa guardada), DETECTADA (el título
    // parece una carrera a pie), EXCLUIDA (decisión editorial) o NO_DETECTADA. Incluye las series y núcleos elegibles.
    public record EstadoCarreraAdminDto(String situacion, es.localia.plataforma.dto.CarreraDtos.CarreraDto carrera, String motivoExclusion,
                                        String excluidaPor, List<OpcionDto> series, List<OpcionDto> nucleos) {}

    public record OpcionDto(String slug, String nombre) {}

    // Decisión editorial «no es una carrera a pie» para un evento deportivo detectado por su título.
    public record ExclusionEntradaDto(@NotBlank @Size(max = 300) String motivo) {}
}
