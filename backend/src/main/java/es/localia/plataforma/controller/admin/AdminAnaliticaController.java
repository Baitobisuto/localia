package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.AnaliticaDtos.*;
import es.localia.plataforma.service.AdminCampanaService;
import es.localia.plataforma.service.AnaliticaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

// Informes de analítica y campañas de promoción en el panel.
@RestController
@RequestMapping("/api/admin")
public class AdminAnaliticaController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AnaliticaService analitica;
    private final AdminCampanaService campanas;

    public AdminAnaliticaController(AnaliticaService analitica, AdminCampanaService campanas) {
        this.analitica = analitica;
        this.campanas = campanas;
    }

    @GetMapping("/analitica")
    public InformeAnaliticaDto informe(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                       @RequestParam(required = false) Long municipioId, @RequestParam(defaultValue = "false") boolean incluirPrueba) {
        return analitica.informe(desde, hasta, municipioId, incluirPrueba);
    }

    // Informe individual de un negocio con comparación opcional (lista cerrada de valores).
    @GetMapping("/analitica/comercios/{id}")
    public InformeComercioDto informeComercio(@PathVariable @Positive long id,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                              @RequestParam(defaultValue = "ANTERIOR") @Pattern(regexp = "ANTERIOR|ANIO_ANTERIOR|NINGUNA") String comparar,
                                              @RequestParam(defaultValue = "false") boolean incluirPrueba) {
        return analitica.informeComercio(id, desde, hasta, comparar, incluirPrueba);
    }

    @GetMapping("/campanas")
    public List<CampanaAdminDto> campanas() { return campanas.listar(); }

    @PostMapping("/campanas")
    public ResponseEntity<CampanaAdminDto> crear(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody CampanaEntradaDto d) {
        return ResponseEntity.status(201).body(campanas.crear(admin, d));
    }

    @PutMapping("/campanas/{id}")
    public CampanaAdminDto actualizar(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody CampanaEntradaDto d) {
        return campanas.actualizar(admin, id, d);
    }
}
