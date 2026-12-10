package es.localia.plataforma.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

// Contratos HTTP de inicio de sesión y cuenta del administrador.
public final class AdminSesionDtos {
    private AdminSesionDtos() {}

    public record CredencialesDto(@NotBlank @Size(max = 60) String usuario, @NotBlank @Size(max = 128) String contrasena) {}
    public record AdministradorDto(String usuario, String nombreVisible, boolean debeCambiarContrasena) {}
    public record SesionIniciadaDto(String token, Instant expiraEn, AdministradorDto administrador) {}
    public record CambioContrasenaDto(@NotBlank @Size(max = 128) String actual, @NotBlank @Size(min = 12, max = 128) String nueva) {}
}
