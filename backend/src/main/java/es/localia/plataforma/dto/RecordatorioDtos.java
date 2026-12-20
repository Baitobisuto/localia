package es.localia.plataforma.dto;

import jakarta.validation.constraints.*;
import java.util.List;

// Recordatorios de carreras: alta con consentimiento expreso, confirmación y baja por token.
public final class RecordatorioDtos {
    private RecordatorioDtos() {}

    public record SuscripcionEntradaDto(@NotNull Long eventoId, @NotBlank @Email @Size(max = 254) String email,
                                        @NotEmpty @Size(max = 5) List<@Pattern(regexp = "APERTURA|CIERRE_48H|CARRERA_7D|CARRERA_24H|CAMBIO") String> tipos,
                                        @AssertTrue boolean consentimiento) {}

    public record TokenDto(@NotBlank @Size(max = 100) String token) {}

    // Estado visible en las páginas de confirmación y baja (sin email).
    public record EstadoSuscripcionDto(String estado, String titulo, String rutaFicha, List<String> tipos) {}
}
