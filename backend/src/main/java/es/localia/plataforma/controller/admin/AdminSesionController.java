package es.localia.plataforma.controller.admin;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.config.LimiteSolicitudesFilter;
import es.localia.plataforma.dto.AdminSesionDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.service.AutenticacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/sesion")
public class AdminSesionController {
    private final AutenticacionService autenticacion;

    public AdminSesionController(AutenticacionService autenticacion) { this.autenticacion = autenticacion; }

    // Inicia sesión; único endpoint administrativo sin token, protegido por el límite de peticiones y el bloqueo por (cuenta, cliente).
    @PostMapping
    public ResponseEntity<SesionIniciadaDto> iniciar(@Valid @RequestBody CredencialesDto credenciales,
                                                     @RequestAttribute(value = LimiteSolicitudesFilter.ATRIBUTO_CLAVE, required = false) String cliente) {
        return ResponseEntity.status(201).body(autenticacion.iniciarSesion(credenciales.usuario(), credenciales.contrasena(), cliente));
    }

    // Devuelve la cuenta de la sesión vigente (el panel lo usa para comprobar la sesión).
    @GetMapping
    public AdministradorDto obtener(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin) {
        return autenticacion.obtenerCuenta(admin);
    }

    // Cierra la sesión actual.
    @DeleteMapping
    public ResponseEntity<Void> cerrar(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin) {
        autenticacion.cerrarSesion(admin);
        return ResponseEntity.noContent().build();
    }

    // Cambia la contraseña propia y cierra las demás sesiones.
    @PutMapping("/contrasena")
    public ResponseEntity<Void> cambiarContrasena(@RequestAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN) AdministradorAutenticado admin,
                                                  @Valid @RequestBody CambioContrasenaDto cambio) {
        autenticacion.cambiarContrasena(admin, cambio);
        return ResponseEntity.noContent().build();
    }
}
