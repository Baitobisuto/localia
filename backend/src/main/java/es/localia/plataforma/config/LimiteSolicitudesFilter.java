package es.localia.plataforma.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Component
public class LimiteSolicitudesFilter extends OncePerRequestFilter {
    static final String CABECERA_IP_CLIENTE = "X-Cliente-IP";
    static final String CABECERA_TOKEN = "X-Frontend-Token";
    private static final Logger log = LoggerFactory.getLogger(LimiteSolicitudesFilter.class);
    private static final Pattern IP = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");
    private static final int MAXIMO_CLAVES = 10_000;

    private record Ventana(long inicio, int cuenta) {}

    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final int maximoCliente;
    private final int maximoOrigen;
    private final int maximoGlobal;
    private final long ventanaMs;
    private final byte[] token;
    private final Clock reloj;

    @Autowired
    public LimiteSolicitudesFilter(
            @Value("${localia.solicitudes.limite.por-cliente:5}") int maximoCliente,
            @Value("${localia.solicitudes.limite.por-origen:20}") int maximoOrigen,
            @Value("${localia.solicitudes.limite.global:100}") int maximoGlobal,
            @Value("${localia.solicitudes.limite.ventana:PT10M}") Duration ventana,
            @Value("${localia.solicitudes.token-frontend:}") String token) {
        this(maximoCliente, maximoOrigen, maximoGlobal, ventana, token, Clock.systemUTC());
    }

    LimiteSolicitudesFilter(int maximoCliente, int maximoOrigen, int maximoGlobal, Duration ventana, String token, Clock reloj) {
        this.maximoCliente = maximoCliente;
        this.maximoOrigen = maximoOrigen;
        this.maximoGlobal = maximoGlobal;
        this.ventanaMs = ventana.toMillis();
        this.token = token == null ? new byte[0] : token.trim().getBytes(StandardCharsets.UTF_8);
        this.reloj = reloj;
    }

    // Limita solo los POST públicos de solicitudes; el catálogo de lectura no se ve afectado.
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !request.getRequestURI().startsWith("/api/solicitudes-");
    }

    // Rechaza con 429 cuando el cliente o el total superan su cupo en la ventana actual.
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long ahora = reloj.millis();
        String clave = identificarCliente(request);
        int maximo = clave.startsWith("cliente:") ? maximoCliente : maximoOrigen;
        if (!registrar(clave, maximo, ahora) || !registrar("global", maximoGlobal, ahora)) {
            log.warn("operacion=limitar_solicitud tipo_clave={}", clave.substring(0, clave.indexOf(':')));
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(Math.max(1, ventanaMs / 1000)));
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"DEMASIADAS_SOLICITUDES\",\"mensaje\":\"Has enviado varias solicitudes seguidas. Inténtalo de nuevo más tarde.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    // Usa la IP del visitante solo si la envía el frontend con su token; si no, la IP del par TCP resuelta por Tomcat.
    String identificarCliente(HttpServletRequest request) {
        String ip = request.getHeader(CABECERA_IP_CLIENTE);
        String recibido = request.getHeader(CABECERA_TOKEN);
        if (token.length > 0 && recibido != null && ip != null && IP.matcher(ip).matches()
                && MessageDigest.isEqual(token, recibido.getBytes(StandardCharsets.UTF_8))) {
            return "cliente:" + ip;
        }
        return "origen:" + request.getRemoteAddr();
    }

    // Suma una petición en una ventana fija y depura claves caducadas para acotar la memoria.
    private boolean registrar(String clave, int maximo, long ahora) {
        if (ventanas.size() > MAXIMO_CLAVES) ventanas.entrySet().removeIf(e -> ahora - e.getValue().inicio() >= ventanaMs);
        Ventana ventana = ventanas.compute(clave, (k, v) ->
                v == null || ahora - v.inicio() >= ventanaMs ? new Ventana(ahora, 1) : new Ventana(v.inicio(), v.cuenta() + 1));
        return ventana.cuenta() <= maximo;
    }
}
