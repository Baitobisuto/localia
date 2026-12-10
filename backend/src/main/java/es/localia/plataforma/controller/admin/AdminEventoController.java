package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminEventoDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.EventoDtos.CategoriaEventoDto;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.service.AdminEventoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Gestión de la agenda desde el panel.
@RestController
@RequestMapping("/api/admin/eventos")
public class AdminEventoController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminEventoService servicio;

    public AdminEventoController(AdminEventoService servicio) { this.servicio = servicio; }

    @GetMapping
    public Pagina<EventoFilaDto> listar(@RequestParam(defaultValue = "") @Size(max = 120) String buscar, @RequestParam(required = false) Long municipioId,
                                        @RequestParam(defaultValue = "PROXIMOS") @Pattern(regexp = "[A-Z_]{1,20}") String estado,
                                        @RequestParam(defaultValue = "0") @Min(0) int pagina, @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.listar(buscar, municipioId, estado, pagina, tamano);
    }

    @GetMapping("/categorias")
    public List<CategoriaEventoDto> categorias() { return servicio.categorias(); }

    @GetMapping("/{id}")
    public EventoAdminDto obtener(@PathVariable Long id) { return servicio.obtener(id); }

    @PostMapping
    public ResponseEntity<EventoAdminDto> crear(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody EventoEntradaDto d) {
        return ResponseEntity.status(201).body(servicio.crear(admin, d));
    }

    @PutMapping("/{id}")
    public EventoAdminDto actualizar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody EventoEntradaDto d) {
        return servicio.actualizar(admin, id, d);
    }

    @PostMapping("/{id}/publicar")
    public EventoAdminDto publicar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) { return servicio.publicar(admin, id); }

    @PostMapping("/{id}/despublicar")
    public EventoAdminDto despublicar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                      @RequestParam(defaultValue = "false") boolean archivar) {
        return servicio.despublicar(admin, id, archivar);
    }

    @PutMapping("/{id}/estado")
    public EventoAdminDto cambiarEstado(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody CambioEstadoDto d) {
        return servicio.cambiarEstado(admin, id, d);
    }

    @PostMapping("/{id}/duplicar")
    public ResponseEntity<EventoAdminDto> duplicar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        return ResponseEntity.status(201).body(servicio.duplicar(admin, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        servicio.eliminar(admin, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    public EventoAdminDto restaurar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) { return servicio.restaurar(admin, id); }
}
