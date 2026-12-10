package es.localia.plataforma.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Contratos de gestión de municipios, categorías y subcategorías.
public final class AdminCatalogoDtos {
    private AdminCatalogoDtos() {}

    public record MunicipioEntradaDto(@NotBlank @Size(max = 120) @TextoSolicitud String nombre,
                                      @NotBlank @Size(max = 120) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
                                      boolean activo, @Size(max = 10000) @TextoSolicitud String descripcion,
                                      @Size(max = 10000) @TextoSolicitud String informacionTuristica,
                                      @Size(max = 2000) @URL(protocol = "https") String webOficial,
                                      @Size(max = 2000) @URL(protocol = "https") String instagram,
                                      @Size(max = 2000) @URL(protocol = "https") String facebook,
                                      @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
                                      @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitud,
                                      @Size(max = 2000) @URL(protocol = "https") String imagenUrl,
                                      @Size(max = 300) @TextoSolicitud String imagenCredito,
                                      @Size(max = 70) @TextoSolicitud String seoTitulo,
                                      @Size(max = 170) @TextoSolicitud String seoDescripcion,
                                      @Min(0) @Max(10000) int orden,
                                      @Size(max = 2000) @URL(protocol = "https") String fuenteDatosUrl,
                                      @PastOrPresent LocalDate fechaConsultaDatos) {
        public MunicipioEntradaDto {
            descripcion = NormalizacionSolicitud.limpiar(descripcion);
            informacionTuristica = NormalizacionSolicitud.limpiar(informacionTuristica);
            webOficial = NormalizacionSolicitud.limpiar(webOficial);
            instagram = NormalizacionSolicitud.limpiar(instagram);
            facebook = NormalizacionSolicitud.limpiar(facebook);
            imagenUrl = NormalizacionSolicitud.limpiar(imagenUrl);
            imagenCredito = NormalizacionSolicitud.limpiar(imagenCredito);
            seoTitulo = NormalizacionSolicitud.limpiar(seoTitulo);
            seoDescripcion = NormalizacionSolicitud.limpiar(seoDescripcion);
            fuenteDatosUrl = NormalizacionSolicitud.limpiar(fuenteDatosUrl);
        }
    }

    public record MunicipioAdminDto(Long id, String nombre, String slug, boolean activo, String descripcion, String informacionTuristica,
                                    String webOficial, String instagram, String facebook, BigDecimal latitud, BigDecimal longitud,
                                    String imagenUrl, String imagenCredito, String seoTitulo, String seoDescripcion, int orden,
                                    String fuenteDatosUrl, LocalDate fechaConsultaDatos, long comercios, long comerciosPublicados) {}

    public record CategoriaEntradaDto(@NotBlank @Size(max = 120) @TextoSolicitud String nombre,
                                      @NotBlank @Size(max = 120) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
                                      @Size(max = 50) @Pattern(regexp = "|[a-z-]+") String icono, boolean activo,
                                      @Min(0) @Max(10000) int orden, @Size(max = 500) @TextoSolicitud String descripcion) {}

    public record SubcategoriaDto(Long id, String nombre, int orden, boolean activo, long comercios) {}
    public record CategoriaAdminDto(Long id, String nombre, String slug, String icono, boolean activo, int orden, String descripcion,
                                    long comercios, List<SubcategoriaDto> subcategorias) {}
    public record SubcategoriaEntradaDto(@NotBlank @Size(max = 120) @TextoSolicitud String nombre, @Min(0) @Max(10000) int orden, boolean activo) {}
}
