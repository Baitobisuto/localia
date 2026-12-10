package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.service.AuditoriaService;
import es.localia.plataforma.service.AuditoriaService.EntradaAuditoriaDto;
import es.localia.plataforma.service.CredencialIngestaService;
import es.localia.plataforma.service.CredencialIngestaService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/admin")
public class AdminSistemaController {
    public record NuevaCredencialDto(@NotBlank @Size(max = 80) String nombre, @NotEmpty @Size(max = 3) Set<@NotBlank String> ambitos) {}

    private final AuditoriaService auditoria;
    private final CredencialIngestaService credenciales;

    public AdminSistemaController(AuditoriaService auditoria, CredencialIngestaService credenciales) {
        this.auditoria = auditoria;
        this.credenciales = credenciales;
    }

    // Consulta el registro de auditoría paginado, opcionalmente de una entidad concreta.
    @GetMapping("/auditoria")
    public Pagina<EntradaAuditoriaDto> auditoria(@RequestParam(defaultValue = "") @Size(max = 40) @Pattern(regexp = "[A-Z_]*") String entidad,
                                                 @RequestParam(required = false) Long entidadId,
                                                 @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                                 @RequestParam(defaultValue = "50") @Min(1) @Max(200) int tamano) {
        return auditoria.listar(entidad, entidadId, pagina, tamano);
    }

    // Lista las credenciales de automatización.
    @GetMapping("/credenciales-ingesta")
    public List<CredencialDto> credenciales() { return credenciales.listar(); }

    // Crea una credencial; el token solo aparece en esta respuesta.
    @PostMapping("/credenciales-ingesta")
    public ResponseEntity<CredencialCreadaDto> crearCredencial(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin,
                                                               @Valid @RequestBody NuevaCredencialDto datos) {
        return ResponseEntity.status(201).body(credenciales.crear(admin, datos.nombre(), datos.ambitos()));
    }

    // Revoca una credencial: corta la automatización asociada de inmediato.
    @DeleteMapping("/credenciales-ingesta/{id}")
    public ResponseEntity<Void> revocarCredencial(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin, @PathVariable Long id) {
        credenciales.revocar(admin, id);
        return ResponseEntity.noContent().build();
    }
}
