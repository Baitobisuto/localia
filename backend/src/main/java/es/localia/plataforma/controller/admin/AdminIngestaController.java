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
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;

// Fuentes de eventos, ejecuciones de ingesta y bandeja de candidatos en el panel.
@RestController
@RequestMapping("/api/admin")
public class AdminIngestaController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminIngestaService servicio;

    public AdminIngestaController(AdminIngestaService servicio) { this.servicio = servicio; }

    // Contrato original: todas las fuentes en un array (ahora con estado de ingesta, salud y estadísticas).
    @GetMapping("/fuentes")
    public List<FuenteAdminDto> fuentes() { return servicio.listarFuentes(); }

    // Listado paginado con búsqueda y filtros (todos opcionales).
    @GetMapping("/fuentes/busqueda")
    public Pagina<FuenteAdminDto> buscarFuentes(@RequestParam(defaultValue = "") @Size(max = 100) String q,
                                                @RequestParam(required = false) @Min(0) Long municipioId,
                                                @RequestParam(defaultValue = "") @Size(max = 30) String estrategia,
                                                @RequestParam(defaultValue = "") @Size(max = 10) String confianza,
                                                @RequestParam(defaultValue = "") @Size(max = 5) String verificada,
                                                @RequestParam(defaultValue = "") @Size(max = 5) String ingesta,
                                                @RequestParam(defaultValue = "") @Size(max = 20) String resultado,
                                                @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                                @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.buscarFuentes(q, municipioId, estrategia, confianza, verificada, ingesta, resultado, pagina, tamano);
    }

    @GetMapping("/fuentes/{id}")
    public FuenteDetalleDto fuente(@PathVariable Long id, @RequestParam(defaultValue = "10") @Min(1) @Max(100) int tamano) {
        return servicio.detalleFuente(id, tamano);
    }

    @GetMapping("/fuentes/{id}/ejecuciones")
    public Pagina<EjecucionDto> ejecucionesDeFuente(@PathVariable Long id, @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                                    @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano) {
        return servicio.ejecucionesDeFuente(id, pagina, tamano);
    }

    @PostMapping("/fuentes/masivo")
    public ResultadoMasivoDto fuentesMasivo(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody OperacionMasivaFuentesDto d) {
        return servicio.operacionMasivaFuentes(admin, d);
    }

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
    public Pagina<EjecucionDto> ejecuciones(@RequestParam(defaultValue = "0") @Min(0) int pagina, @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano,
                                            @RequestParam(required = false) Long fuenteId) {
        return servicio.listarEjecuciones(fuenteId, pagina, tamano);
    }

    @GetMapping("/candidatos")
    public Pagina<CandidatoDto> candidatos(@RequestParam(defaultValue = "PENDIENTE") @Size(max = 20) String estado,
                                          @RequestParam(defaultValue = "") @Size(max = 20) String origen,
                                          @RequestParam(defaultValue = "0") @Min(0) int pagina, @RequestParam(defaultValue = "25") @Min(1) @Max(100) int tamano,
                                          @RequestParam(defaultValue = "") @Size(max = 100) String q,
                                          @RequestParam(required = false) @Min(0) Long municipioId,
                                          @RequestParam(required = false) Long fuenteId,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                          @RequestParam(defaultValue = "0") @Min(0) @Max(100) int calidadMin,
                                          @RequestParam(defaultValue = "100") @Min(0) @Max(100) int calidadMax,
                                          @RequestParam(defaultValue = "") @Size(max = 30) String clasificacion,
                                          @RequestParam(defaultValue = "") @Size(max = 20) String falta) {
        return servicio.listarCandidatos(estado, origen, q, municipioId, fuenteId, desde, hasta, calidadMin, calidadMax, clasificacion, falta, pagina, tamano);
    }

    @PostMapping("/candidatos/rechazo-masivo")
    public ResultadoMasivoDto rechazoMasivo(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody RechazoMasivoDto d) {
        return servicio.rechazoMasivo(admin, d);
    }

    // Solo crea BORRADORES; nunca publica.
    @PostMapping("/candidatos/aprobacion-masiva")
    public ResultadoMasivoDto aprobacionMasiva(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody AprobacionMasivaDto d) {
        return servicio.aprobacionMasiva(admin, d);
    }

    @PostMapping("/candidatos/reclasificar")
    public ReclasificacionDto reclasificar(@RequestAttribute(ADMIN) AdministradorAutenticado admin) {
        return servicio.reclasificar(admin);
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
