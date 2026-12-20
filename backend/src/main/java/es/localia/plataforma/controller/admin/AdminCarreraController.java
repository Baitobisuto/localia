package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminCarreraDtos.CarreraEntradaDto;
import es.localia.plataforma.dto.AdminCarreraDtos.EstadoCarreraAdminDto;
import es.localia.plataforma.dto.AdminCarreraDtos.ExclusionEntradaDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CarreraDtos.CarreraDto;
import es.localia.plataforma.service.AdminCarreraService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Capa de carrera de un evento en el panel (la autorización la aplica AutorizacionApiFilter en /api/admin/**).
@RestController
@RequestMapping("/api/admin/eventos/{id}/carrera")
public class AdminCarreraController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminCarreraService servicio;

    public AdminCarreraController(AdminCarreraService servicio) { this.servicio = servicio; }

    @GetMapping
    public EstadoCarreraAdminDto estado(@PathVariable Long id) { return servicio.estado(id); }

    @PutMapping
    public CarreraDto guardar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody CarreraEntradaDto d) {
        return servicio.guardar(admin, id, d);
    }

    @DeleteMapping
    public ResponseEntity<Void> eliminar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        servicio.eliminar(admin, id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/exclusion")
    public ResponseEntity<Void> excluir(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                        @Valid @RequestBody ExclusionEntradaDto d) {
        servicio.excluir(admin, id, d.motivo());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/exclusion")
    public ResponseEntity<Void> readmitir(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        servicio.readmitir(admin, id);
        return ResponseEntity.noContent().build();
    }
}
