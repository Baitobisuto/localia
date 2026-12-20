package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdminCatalogoDtos.MunicipioAdminDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CoberturaCarrerasDtos.InformeCoberturaDto;
import es.localia.plataforma.service.CoberturaCarrerasService;
import es.localia.plataforma.service.GeografiaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// Informe de cobertura de carreras y alta guiada de municipios oficiales (autorización en AutorizacionApiFilter).
@RestController
@RequestMapping("/api/admin")
public class AdminCoberturaCarrerasController {
    private final CoberturaCarrerasService cobertura;
    private final GeografiaService geografia;

    public AdminCoberturaCarrerasController(CoberturaCarrerasService cobertura, GeografiaService geografia) {
        this.cobertura = cobertura;
        this.geografia = geografia;
    }

    @GetMapping("/carreras/cobertura")
    public InformeCoberturaDto cobertura() { return cobertura.informe(); }

    @PostMapping("/geografia/municipios/{codigoIne}")
    @ResponseStatus(HttpStatus.CREATED)
    public MunicipioAdminDto darDeAlta(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin,
                                       @PathVariable String codigoIne) {
        return geografia.darDeAlta(admin, codigoIne);
    }
}
