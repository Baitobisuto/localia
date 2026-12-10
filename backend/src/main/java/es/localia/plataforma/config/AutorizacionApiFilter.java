package es.localia.plataforma.config;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CredencialAutenticada;
import es.localia.plataforma.service.AutenticacionService;
import es.localia.plataforma.service.CredencialIngestaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Optional;

// Única puerta de autorización del backend: /api/admin/** exige sesión de administrador y /api/ingesta/** una credencial
// de ingesta. Nada depende de comprobaciones del frontend. El resto de rutas no se ve afectado.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AutorizacionApiFilter extends OncePerRequestFilter {
    public static final String ATRIBUTO_ADMIN = "localia.administrador";
    public static final String ATRIBUTO_CREDENCIAL = "localia.credencialIngesta";
    static final String RUTA_SESION = "/api/admin/sesion";
    private static final Logger log = LoggerFactory.getLogger(AutorizacionApiFilter.class);

    private final AutenticacionService autenticacion;
    private final CredencialIngestaService credenciales;

    public AutorizacionApiFilter(AutenticacionService autenticacion, CredencialIngestaService credenciales) {
        this.autenticacion = autenticacion;
        this.credenciales = credenciales;
    }

    // Solo intercepta las rutas protegidas (incluidas sus variantes con barra final o mayúsculas, que nunca quedan abiertas).
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI().toLowerCase();
        return !ruta.startsWith("/api/admin") && !ruta.startsWith("/api/ingesta");
    }

    // Autentica por token Bearer, aplica el cambio obligatorio de contraseña y responde 401/403 en JSON sin detalles.
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ruta = request.getRequestURI().toLowerCase();
        if ("OPTIONS".equals(request.getMethod())) {
            responder(response, 403, "PROHIBIDO", "Ruta no disponible desde el navegador");
            return;
        }
        if (ruta.equals(RUTA_SESION) && "POST".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        Optional<String> token = extraerToken(request);
        if (ruta.startsWith("/api/admin")) {
            Optional<AdministradorAutenticado> admin = token.flatMap(autenticacion::validarSesion);
            if (admin.isEmpty()) {
                responder(response, 401, "NO_AUTENTICADO", "Inicia sesión para continuar");
                return;
            }
            if (admin.get().debeCambiarContrasena() && !ruta.startsWith(RUTA_SESION)) {
                responder(response, 403, "CAMBIO_CONTRASENA_OBLIGATORIO", "Cambia la contraseña inicial antes de continuar");
                return;
            }
            request.setAttribute(ATRIBUTO_ADMIN, admin.get());
        } else {
            Optional<CredencialAutenticada> credencial = token.flatMap(credenciales::validar);
            if (credencial.isEmpty()) {
                log.warn("operacion=autenticar_ingesta resultado=rechazada");
                responder(response, 401, "NO_AUTENTICADO", "Credencial de ingesta no válida");
                return;
            }
            request.setAttribute(ATRIBUTO_CREDENCIAL, credencial.get());
        }
        chain.doFilter(request, response);
    }

    // Lee «Authorization: Bearer <token>» con una longitud acotada; cualquier otro formato se ignora.
    static Optional<String> extraerToken(HttpServletRequest request) {
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) return Optional.empty();
        String token = cabecera.substring(7).strip();
        return token.matches("[A-Za-z0-9_-]{20,100}") ? Optional.of(token) : Optional.empty();
    }

    private static void responder(HttpServletResponse response, int estado, String codigo, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setHeader("Cache-Control", "no-store");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"codigo\":\"" + codigo + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
