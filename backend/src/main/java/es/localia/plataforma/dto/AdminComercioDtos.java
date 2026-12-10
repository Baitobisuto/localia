package es.localia.plataforma.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Contratos HTTP de la gestión de negocios en el panel. Nunca se exponen entidades.
public final class AdminComercioDtos {
    private AdminComercioDtos() {}

    public static final String TELEFONO = "\\+?[0-9() .-]{7,30}";
    public static final String WHATSAPP = "\\+[0-9]{8,15}";
    public static final String TIPOS_FUENTE = "WEB_OFICIAL|AYUNTAMIENTO|GOOGLE_MAPS|RED_SOCIAL|OTRO";

    public record FuenteEntradaDto(@NotBlank @Pattern(regexp = TIPOS_FUENTE) String tipoFuente,
                                   @NotBlank @Size(max = 2000) @URL(protocol = "https") String url,
                                   @NotNull @PastOrPresent LocalDate fechaConsulta) {}

    // Datos editables de una ficha. Los opcionales vacíos se guardan como null (dato desconocido).
    public record ComercioEntradaDto(
            @NotNull Long municipioId, @NotNull Long categoriaId,
            @NotBlank @Size(max = 160) @TextoSolicitud String nombre,
            @Size(max = 160) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
            @Size(max = 5000) @TextoSolicitud String descripcion,
            @Size(max = 300) @TextoSolicitud String direccion,
            @Pattern(regexp = "|[0-9]{5}") String codigoPostal,
            @Size(max = 30) @Pattern(regexp = "|" + TELEFONO) String telefono,
            @Size(max = 30) @Pattern(regexp = "|" + WHATSAPP, message = "WhatsApp con prefijo de país, p. ej. +34600000000") String whatsapp,
            @Size(max = 254) @Email String email,
            @Size(max = 2000) @URL(protocol = "https") String web,
            @Size(max = 2000) @URL(protocol = "https") String instagram,
            @Size(max = 2000) @URL(protocol = "https") String facebook,
            @Size(max = 2000) @URL(protocol = "https") String googleMapsUrl,
            boolean destacado, boolean activo, boolean verificado, @PastOrPresent LocalDate fechaVerificacion,
            @Size(max = 120) @TextoSolicitud String subcategoria,
            @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 6) BigDecimal latitud,
            @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 6) BigDecimal longitud,
            @Size(max = 500) @TextoSolicitud String servicios,
            @Size(max = 300) @TextoSolicitud String notaHorario,
            @Valid FuenteEntradaDto fuenteNueva,
            Long solicitudId) {
        // Normaliza los textos: recorta y convierte los vacíos en null.
        public ComercioEntradaDto {
            nombre = NormalizacionSolicitud.limpiar(nombre);
            slug = NormalizacionSolicitud.limpiar(slug);
            descripcion = NormalizacionSolicitud.limpiar(descripcion);
            direccion = NormalizacionSolicitud.limpiar(direccion);
            codigoPostal = NormalizacionSolicitud.limpiar(codigoPostal);
            telefono = NormalizacionSolicitud.limpiar(telefono);
            whatsapp = NormalizacionSolicitud.limpiar(whatsapp);
            email = NormalizacionSolicitud.limpiar(email);
            web = NormalizacionSolicitud.limpiar(web);
            instagram = NormalizacionSolicitud.limpiar(instagram);
            facebook = NormalizacionSolicitud.limpiar(facebook);
            googleMapsUrl = NormalizacionSolicitud.limpiar(googleMapsUrl);
            subcategoria = NormalizacionSolicitud.limpiar(subcategoria);
            servicios = NormalizacionSolicitud.limpiar(servicios);
            notaHorario = NormalizacionSolicitud.limpiar(notaHorario);
        }
    }

    public record FranjaEntradaDto(@Min(1) @Max(7) short diaSemana, LocalTime horaApertura, LocalTime horaCierre, boolean cerrado) {}
    public record HorarioEspecialEntradaDto(@NotNull LocalDate fechaInicio, @NotNull LocalDate fechaFin, boolean cerrado,
                                            LocalTime horaApertura, LocalTime horaCierre, @Size(max = 200) @TextoSolicitud String motivo) {}
    public record HorariosEntradaDto(@NotNull @Size(max = 35) List<@Valid FranjaEntradaDto> franjas,
                                     @NotNull @Size(max = 60) List<@Valid HorarioEspecialEntradaDto> especiales) {}
    public record FusionDto(@NotNull Long destinoId) {}
    public record ConfirmacionDto(@NotBlank @Size(max = 160) String confirmacion) {}

    public record ReferenciaDto(Long id, String nombre, String slug) {}
    public record FranjaDto(short diaSemana, LocalTime horaApertura, LocalTime horaCierre, boolean cerrado) {}
    public record HorarioEspecialDto(Long id, LocalDate fechaInicio, LocalDate fechaFin, boolean cerrado, LocalTime horaApertura, LocalTime horaCierre, String motivo) {}
    public record FuenteDto(Long id, String tipoFuente, String url, LocalDate fechaConsulta) {}
    public record ImagenAdminDto(Long id, String url, String textoAlternativo, int orden, String estadoPermiso, String autor, String licencia,
                                 String fuenteUrl, String autorizacionPublicacion, String requisitosAtribucion, LocalDate fechaVerificacion,
                                 LocalDate fechaCaptura, boolean muestraEstablecimiento) {}
    public record SubidaDto(Long id, String fichero, int ancho, int alto, int bytes, String textoAlternativo, String estadoPermiso, String autor,
                            String licencia, String fuenteUrl, String autorizacionPublicacion, LocalDate fechaCaptura, String estado,
                            String subidaPor, Instant creadaEn) {}
    public record RedireccionDto(String municipioSlug, String slugAntiguo, String motivo, Instant creadaEn) {}

    // Ficha completa para el formulario de edición.
    public record ComercioAdminDto(Long id, ReferenciaDto municipio, ReferenciaDto categoria, String nombre, String slug, String descripcion,
                                   String direccion, String codigoPostal, String telefono, String whatsapp, String email, String web,
                                   String instagram, String facebook, String googleMapsUrl, boolean destacado, boolean activo, boolean demo,
                                   boolean verificado, LocalDate fechaVerificacion, String subcategoria, BigDecimal latitud, BigDecimal longitud,
                                   String servicios, String notaHorario, Instant eliminadoEn, Instant createdAt, Instant updatedAt,
                                   List<FranjaDto> horarios, List<HorarioEspecialDto> horariosEspeciales, List<FuenteDto> fuentes,
                                   List<ImagenAdminDto> imagenes, List<SubidaDto> subidasPendientes, List<RedireccionDto> redirecciones,
                                   String rutaPublica) {}

    // Fila del listado administrativo.
    public record ComercioFilaDto(Long id, String nombre, String slug, String municipio, String municipioSlug, String categoria,
                                  boolean activo, boolean verificado, boolean destacado, boolean demo, boolean conHorario,
                                  Instant eliminadoEn, Instant updatedAt) {}

    // Pareja de posibles duplicados con el motivo de la coincidencia.
    public record PosibleDuplicadoDto(ComercioFilaDto a, ComercioFilaDto b, String motivo) {}
}
