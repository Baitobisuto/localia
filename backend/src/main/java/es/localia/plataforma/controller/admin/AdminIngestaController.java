package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminEventoDtos.EventoAdminDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.IngestaDtos.*;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.service.AdminIngestaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Fuentes de eventos, ejecuciones de ingesta y bandeja de candidatos en el panel.
@RestController
@RequestMapping("/api/admin")
public class AdminIngestaController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminIngestaService servicio;

    public AdminIngestaController(AdminIngestaService servicio) { this.servicio = servicio; }

    @GetMapping("/fuentes")
    public List<FuenteAdminDto> fuentes() { return servicio.listarFuentes(); }

    @PostMapping("/fuentes")
    public ResponseEntity<FuenteAdminDto> crear(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody FuenteEntradaDto d) {
        return ResponseEntity.status(201).body(servicio.crearFuente(admin, d));
    }

    @PutMapping("/fuentes/{id}")
    public FuenteAdminDto actualizar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody FuenteEntradaDto d) {
        return servicio.actualizarFuente(admin, id, d);
    }

    @PostMapping("/fuentes/{id}/ejecutar")
    public ResultadoEjecucionDto ejecutar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        return servicio.ejecutarAhora(admin, id);
    }

    @GetMapping("/ejecuciones-ingesta")
    public Pagina<EjecucionDto> ejecuciones(@RequestParam(defaultValue = "0") @Min(0) int pagina, @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.listarEjecuciones(pagina, tamano);
    }

    @GetMapping("/candidatos")
    public Pagina<CandidatoDto> candidatos(@RequestParam(defaultValue = "PENDIENTE") @Size(max = 20) String estado,
                                          @RequestParam(defaultValue = "") @Size(max = 20) String origen,
                                          @RequestParam(defaultValue = "0") @Min(0) int pagina, @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.listarCandidatos(estado, origen, pagina, tamano);
    }

    @PutMapping("/candidatos/{id}")
    public CandidatoDto revisar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody RevisionCandidatoDto d) {
        return servicio.revisar(admin, id, d);
    }

    @PostMapping("/candidatos/{id}/aprobar")
    public EventoAdminDto aprobar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody AprobacionCandidatoDto d) {
        return servicio.aprobar(admin, id, d);
    }
}
