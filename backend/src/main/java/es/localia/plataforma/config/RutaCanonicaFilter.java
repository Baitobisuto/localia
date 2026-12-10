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
import java.util.Locale;

// Primer filtro de la cadena: rechaza rutas ambiguas (codificadas con %, con parámetros «;», barras dobles o invertidas,
// segmentos «.»/«..») para que la ruta que ven los filtros de seguridad sea exactamente la que enruta Spring MVC.
// Ninguna URL legítima de la API las necesita: slugs e identificadores son [a-z0-9-] y los filtros van en la query.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RutaCanonicaFilter extends OncePerRequestFilter {

    // Ruta ya decodificada y normalizada por el contenedor, en minúsculas. Es la que deben usar los filtros para decidir.
    public static String ruta(HttpServletRequest request) {
        String info = request.getPathInfo();
        String ruta = request.getServletPath() + (info == null ? "" : info);
        // Sin ruta de servlet (algunos entornos de prueba) se usa la URI, que este filtro ya ha exigido que no sea ambigua.
        return (ruta.isEmpty() ? request.getRequestURI() : ruta).toLowerCase(Locale.ROOT);
    }

    // Verdadero si la URI en bruto puede interpretarse de forma distinta por los filtros y por el enrutado.
    static boolean ambigua(String uriBruta) {
        if (uriBruta == null || uriBruta.isEmpty()) return true;
        return uriBruta.contains("%") || uriBruta.contains(";") || uriBruta.contains("//") || uriBruta.contains("\\")
                || uriBruta.contains("/./") || uriBruta.contains("/../") || uriBruta.endsWith("/.") || uriBruta.endsWith("/..");
    }

    // Responde 400 sin detalles ante una ruta ambigua; el resto sigue la cadena normal.
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (ambigua(request.getRequestURI())) {
            response.setStatus(400);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"RUTA_NO_VALIDA\",\"mensaje\":\"Ruta no válida\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
