package es.localia.plataforma.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 11)
public class PrivacidadSolicitudesFilter extends OncePerRequestFilter {
    // Evita indexación y almacenamiento de respuestas, incluidos errores, en solicitudes, recordatorios, administración, ingesta
    // y analítica.
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ruta = RutaCanonicaFilter.ruta(request);
        if (ruta.startsWith("/api/solicitudes-") || ruta.startsWith("/api/admin") || ruta.startsWith("/api/ingesta") || ruta.startsWith("/api/analitica")
                || ruta.startsWith("/api/recordatorios")) {
            response.setHeader("X-Robots-Tag", "noindex, nofollow, noarchive");
            response.setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(request, response);
    }
}
