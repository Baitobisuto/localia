package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminImagenDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.dto.TextoSolicitud;
import es.localia.plataforma.service.AdminImagenService;
import es.localia.plataforma.service.AdminSolicitudService;
import es.localia.plataforma.service.AdminSolicitudService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Moderación: bandeja de solicitudes y revisión de fotos subidas.
@RestController
@RequestMapping("/api/admin")
public class AdminRevisionController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    public record RevisionDto(@NotBlank @Pattern(regexp = "PENDIENTE|EN_REVISION|APROBADA|RECHAZADA|ARCHIVADA") String estado,
                              @Size(max = 2000) @TextoSolicitud String notaInterna) {}

    private final AdminSolicitudService solicitudes;
    private final AdminImagenService imagenes;

    public AdminRevisionController(AdminSolicitudService solicitudes, AdminImagenService imagenes) {
        this.solicitudes = solicitudes;
        this.imagenes = imagenes;
    }

    // Solicitudes pendientes por bandeja, para la portada del panel.
    @GetMapping("/solicitudes/pendientes")
    public java.util.Map<String, Long> pendientes() { return solicitudes.contarPendientes(); }

    @GetMapping("/solicitudes/comercio")
    public Pagina<SolicitudComercioDto> listarComercio(@RequestParam(defaultValue = "") @Size(max = 20) String estado,
                                                       @RequestParam(defaultValue = "") @Size(max = 20) String motivo,
                                                       @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                                       @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return solicitudes.listarComercio(estado, motivo, pagina, tamano);
    }

    @GetMapping("/solicitudes/comercio/{id}")
    public SolicitudComercioDto obtenerComercio(@PathVariable Long id) { return solicitudes.obtenerComercio(id); }

    @PutMapping("/solicitudes/comercio/{id}")
    public SolicitudComercioDto revisarComercio(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody RevisionDto r) {
        return solicitudes.revisarComercio(admin, id, r.estado(), r.notaInterna());
    }

    @GetMapping("/solicitudes/publicidad")
    public Pagina<SolicitudPublicidadDto> listarPublicidad(@RequestParam(defaultValue = "") @Size(max = 20) String estado,
                                                           @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                                           @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return solicitudes.listarPublicidad(estado, pagina, tamano);
    }

    @PutMapping("/solicitudes/publicidad/{id}")
    public SolicitudPublicidadDto revisarPublicidad(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody RevisionDto r) {
        return solicitudes.revisarPublicidad(admin, id, r.estado(), r.notaInterna());
    }

    // Vista previa privada de una subida (también pendiente), nunca cacheada.
    @GetMapping(path = "/imagenes-subidas/{id}/vista", produces = "image/webp")
    public ResponseEntity<byte[]> vistaPrevia(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType("image/webp")).body(imagenes.vistaPrevia(id));
    }

    @PostMapping("/imagenes-subidas/{id}/aprobar")
    public ResponseEntity<Void> aprobar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @RequestBody AprobacionDto aprobacion) {
        imagenes.aprobar(admin, id, aprobacion.portada());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/imagenes-subidas/{id}/rechazar")
    public ResponseEntity<Void> rechazar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody RechazoDto rechazo) {
        imagenes.rechazar(admin, id, rechazo.motivo());
        return ResponseEntity.noContent().build();
    }
}
