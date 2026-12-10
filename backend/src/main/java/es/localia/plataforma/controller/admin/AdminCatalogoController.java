package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminCatalogoDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.service.AdminCatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Gestión de municipios, categorías y subcategorías.
@RestController
@RequestMapping("/api/admin")
public class AdminCatalogoController {
    private static final String ADMIN = AutorizacionApiFilter.ATRIBUTO_ADMIN;
    private final AdminCatalogoService servicio;

    public AdminCatalogoController(AdminCatalogoService servicio) { this.servicio = servicio; }

    @GetMapping("/municipios")
    public List<MunicipioAdminDto> municipios() { return servicio.listarMunicipios(); }

    @GetMapping("/municipios/{id}")
    public MunicipioAdminDto municipio(@PathVariable Long id) { return servicio.obtenerMunicipio(id); }

    @PostMapping("/municipios")
    public ResponseEntity<MunicipioAdminDto> crearMunicipio(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody MunicipioEntradaDto d) {
        return ResponseEntity.status(201).body(servicio.crearMunicipio(admin, d));
    }

    @PutMapping("/municipios/{id}")
    public MunicipioAdminDto actualizarMunicipio(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody MunicipioEntradaDto d) {
        return servicio.actualizarMunicipio(admin, id, d);
    }

    @GetMapping("/categorias")
    public List<CategoriaAdminDto> categorias() { return servicio.listarCategorias(); }

    @PostMapping("/categorias")
    public ResponseEntity<CategoriaAdminDto> crearCategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @Valid @RequestBody CategoriaEntradaDto d) {
        return ResponseEntity.status(201).body(servicio.crearCategoria(admin, d));
    }

    @PutMapping("/categorias/{id}")
    public CategoriaAdminDto actualizarCategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody CategoriaEntradaDto d) {
        return servicio.actualizarCategoria(admin, id, d);
    }

    @DeleteMapping("/categorias/{id}")
    public ResponseEntity<Void> eliminarCategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        servicio.eliminarCategoria(admin, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/categorias/{id}/subcategorias")
    public CategoriaAdminDto crearSubcategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @Valid @RequestBody SubcategoriaEntradaDto d) {
        return servicio.crearSubcategoria(admin, id, d);
    }

    @PutMapping("/categorias/{id}/subcategorias/{subId}")
    public CategoriaAdminDto actualizarSubcategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id,
                                                    @PathVariable Long subId, @Valid @RequestBody SubcategoriaEntradaDto d) {
        return servicio.actualizarSubcategoria(admin, id, subId, d);
    }

    @DeleteMapping("/categorias/{id}/subcategorias/{subId}")
    public CategoriaAdminDto eliminarSubcategoria(@RequestAttribute(ADMIN) AdministradorAutenticado admin, @PathVariable Long id, @PathVariable Long subId) {
        return servicio.eliminarSubcategoria(admin, id, subId);
    }
}
