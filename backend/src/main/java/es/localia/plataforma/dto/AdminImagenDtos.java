package es.localia.plataforma.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.time.LocalDate;
import java.util.List;

// Contratos de subida, revisión y edición de fotos.
public final class AdminImagenDtos {
    private AdminImagenDtos() {}

    // Derechos y descripción obligatorios: sin autoría, licencia y fuente o autorización no hay foto.
    public record MetadatosImagenDto(@NotBlank @Size(max = 300) @TextoSolicitud String textoAlternativo,
                                     @NotBlank @Pattern(regexp = "PROPIA|AUTORIZADA|LICENCIA_LIBRE") String estadoPermiso,
                                     @NotBlank @Size(max = 300) @TextoSolicitud String autor,
                                     @NotBlank @Size(max = 120) @TextoSolicitud String licencia,
                                     @Size(max = 2000) @URL(protocol = "https") String fuenteUrl,
                                     @Size(max = 500) @TextoSolicitud String autorizacionPublicacion,
                                     @Size(max = 500) @TextoSolicitud String requisitosAtribucion,
                                     @PastOrPresent LocalDate fechaCaptura,
                                     boolean muestraEstablecimiento) {
        public MetadatosImagenDto {
            fuenteUrl = NormalizacionSolicitud.limpiar(fuenteUrl);
            autorizacionPublicacion = NormalizacionSolicitud.limpiar(autorizacionPublicacion);
            requisitosAtribucion = NormalizacionSolicitud.limpiar(requisitosAtribucion);
        }
    }

    public record EdicionImagenDto(@NotBlank @Size(max = 300) @TextoSolicitud String textoAlternativo,
                                   @NotBlank @Size(max = 300) @TextoSolicitud String autor,
                                   @NotBlank @Size(max = 120) @TextoSolicitud String licencia,
                                   @Size(max = 500) @TextoSolicitud String requisitosAtribucion,
                                   @PastOrPresent LocalDate fechaCaptura, boolean muestraEstablecimiento) {}

    public record AprobacionDto(boolean portada) {}
    public record RechazoDto(@NotBlank @Size(max = 300) @TextoSolicitud String motivo) {}
    public record OrdenDto(@NotNull @Size(max = 50) List<@NotNull Long> ids) {}
}
