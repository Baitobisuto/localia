package es.localia.plataforma.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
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
@Order(Ordered.HIGHEST_PRECEDENCE + 15)
public class LimiteSolicitudesFilter extends OncePerRequestFilter {
    static final String CABECERA_IP_CLIENTE = "X-Cliente-IP";
    static final String CABECERA_TOKEN = "X-Frontend-Token";
    // Visitante identificado por el frontend con su token (IPv6 agrupada por /64); null si no se pudo verificar.
    public static final String ATRIBUTO_CLIENTE = "localia.clienteVerificado";
    // Clave del cliente que ha superado el límite (cliente:IP verificada u origen:IP del par TCP); la usa el bloqueo de acceso.
    public static final String ATRIBUTO_CLAVE = "localia.claveCliente";
    // TRUE si el backend tiene configurado el token compartido con el frontend.
    public static final String ATRIBUTO_TOKEN_CONFIGURADO = "localia.tokenFrontendConfigurado";
    private static final Logger log = LoggerFactory.getLogger(LimiteSolicitudesFilter.class);
    private static final Pattern IP = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");
    // A partir de MAXIMO_CLAVES se depuran las ventanas caducadas, como mucho una vez por segundo (un recorrido completo en
    // cada petición sería CPU gratis para quien llene el mapa). Con MAXIMO_CLAVES_DURO claves vivas no se crean claves de
    // visitante nuevas: el cupo global se sigue aplicando y la memoria queda acotada (hallazgo B3).
    static final int MAXIMO_CLAVES = 10_000;
    static final int MAXIMO_CLAVES_DURO = 50_000;
    private static final long INTERVALO_DEPURACION_MS = 1_000;

    private record Ventana(long inicio, int cuenta) {}
    // Cupos por visitante, por IP de origen y global para cada tipo de escritura pública.
    record Regla(String nombre, int cliente, int origen, int global) {}

    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final Regla solicitudes;
    private final Regla acceso;
    private final Regla analitica;
    private final long ventanaMs;
    private final byte[] token;
    private final Clock reloj;
    private volatile long ultimaDepuracion = Long.MIN_VALUE / 2;

    @Autowired
    public LimiteSolicitudesFilter(
            @Value("${localia.solicitudes.limite.por-cliente:5}") int maximoCliente,
            @Value("${localia.solicitudes.limite.por-origen:20}") int maximoOrigen,
            @Value("${localia.solicitudes.limite.global:100}") int maximoGlobal,
            @Value("${localia.solicitudes.limite.ventana:PT10M}") Duration ventana,
            @Value("${localia.solicitudes.token-frontend:}") String token,
            @Value("${localia.admin.limite-acceso.por-cliente:10}") int accesoCliente,
            @Value("${localia.admin.limite-acceso.por-origen:30}") int accesoOrigen,
            @Value("${localia.admin.limite-acceso.global:100}") int accesoGlobal,
            @Value("${localia.analitica.limite.por-cliente:300}") int analiticaCliente,
            @Value("${localia.analitica.limite.por-origen:5000}") int analiticaOrigen,
            @Value("${localia.analitica.limite.global:20000}") int analiticaGlobal) {
        this(new Regla("solicitudes", maximoCliente, maximoOrigen, maximoGlobal),
                new Regla("acceso", accesoCliente, accesoOrigen, accesoGlobal),
                new Regla("analitica", analiticaCliente, analiticaOrigen, analiticaGlobal), ventana, token, Clock.systemUTC());
    }

    // Constructor de pruebas con los cupos de solicitudes; el resto de reglas usa sus valores por defecto.
    LimiteSolicitudesFilter(int maximoCliente, int maximoOrigen, int maximoGlobal, Duration ventana, String token, Clock reloj) {
        this(new Regla("solicitudes", maximoCliente, maximoOrigen, maximoGlobal), new Regla("acceso", 10, 30, 100),
                new Regla("analitica", 300, 5000, 20000), ventana, token, reloj);
    }

    LimiteSolicitudesFilter(Regla solicitudes, Regla acceso, Regla analitica, Duration ventana, String token, Clock reloj) {
        this.solicitudes = solicitudes;
        this.acceso = acceso;
        this.analitica = analitica;
        this.ventanaMs = ventana.toMillis();
        this.token = token == null ? new byte[0] : token.trim().getBytes(StandardCharsets.UTF_8);
        this.reloj = reloj;
    }

    // Limita solo los POST públicos (solicitudes, inicio de sesión y analítica); el catálogo de lectura no se ve afectado.
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || regla(request) == null;
    }

    // Asocia cada ruta de escritura pública a su regla de cupos.
    private Regla regla(HttpServletRequest request) {
        String ruta = RutaCanonicaFilter.ruta(request);
        if (ruta.startsWith("/api/solicitudes-")) return solicitudes;
        if (ruta.startsWith(AutorizacionApiFilter.RUTA_SESION)) return acceso;
        if (ruta.startsWith("/api/analitica")) return analitica;
        if (ruta.startsWith("/api/recordatorios")) return solicitudes;
        return null;
    }

    // Rechaza con 429 cuando el cliente o el total superan su cupo en la ventana actual (en el acceso, total por tipo de clave).
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long ahora = reloj.millis();
        Regla regla = regla(request);
        String clave = identificarCliente(request);
        request.setAttribute(ATRIBUTO_TOKEN_CONFIGURADO, token.length > 0);
        request.setAttribute(ATRIBUTO_CLAVE, clave);
        if (clave.startsWith("cliente:")) request.setAttribute(ATRIBUTO_CLIENTE, clave);
        int maximo = clave.startsWith("cliente:") ? regla.cliente() : regla.origen();
        // En el acceso, el cupo global se separa por tipo de clave: quien llama directamente a la API (origen:) no puede agotar
        // el cupo de los inicios de sesión que llegan por el panel con el token del frontend (cliente:), como el administrador.
        String global = regla == acceso ? regla.nombre() + "|global|" + clave.substring(0, clave.indexOf(':')) : regla.nombre() + "|global";
        // El cupo global agotado se comprueba antes de crear la clave del visitante: así el número de claves vivas queda
        // acotado por la suma de cupos globales y un cliente rechazado por su propio cupo no consume el global.
        depurar(ahora);
        if (agotado(global, regla.global(), ahora) || !registrar(regla.nombre() + "|" + clave, maximo, ahora, true)
                || !registrar(global, regla.global(), ahora, false)) {
            log.warn("operacion=limitar_solicitud regla={} tipo_clave={}", regla.nombre(), clave.substring(0, clave.indexOf(':')));
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(Math.max(1, ventanaMs / 1000)));
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"DEMASIADAS_SOLICITUDES\",\"mensaje\":\"Has enviado varias solicitudes seguidas. Inténtalo de nuevo más tarde.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    // Número de claves guardadas (para las pruebas de memoria acotada).
    int clavesEnMemoria() { return ventanas.size(); }

    // Usa la IP del visitante solo si la envía el frontend con su token; si no, la IP del par TCP resuelta por Tomcat.
    String identificarCliente(HttpServletRequest request) {
        String ip = request.getHeader(CABECERA_IP_CLIENTE);
        String recibido = request.getHeader(CABECERA_TOKEN);
        if (token.length > 0 && recibido != null && ip != null && IP.matcher(ip).matches()
                && MessageDigest.isEqual(token, recibido.getBytes(StandardCharsets.UTF_8))) {
            return "cliente:" + agrupar(ip);
        }
        return "origen:" + agrupar(request.getRemoteAddr());
    }

    // Agrupa IPv6 por su prefijo /64 (una conexión doméstica suele tener un /64 entero); IPv4 se deja igual.
    static String agrupar(String ip) {
        if (ip == null || !ip.contains(":")) return ip;
        try {
            byte[] b = java.net.InetAddress.getByName(ip).getAddress(); // literal: no hay consulta DNS
            if (b.length != 16) return ip;
            return java.util.HexFormat.of().formatHex(b, 0, 8) + "::/64";
        } catch (java.net.UnknownHostException e) {
            return ip;
        }
    }

    // Verdadero si la clave ya ha alcanzado su máximo en la ventana actual (consulta sin sumar).
    private boolean agotado(String clave, int maximo, long ahora) {
        Ventana v = ventanas.get(clave);
        return v != null && ahora - v.inicio() < ventanaMs && v.cuenta() >= maximo;
    }

    // Elimina las ventanas caducadas cuando hay muchas claves, como mucho una vez por intervalo.
    private void depurar(long ahora) {
        if (ventanas.size() <= MAXIMO_CLAVES || ahora - ultimaDepuracion < INTERVALO_DEPURACION_MS) return;
        ultimaDepuracion = ahora;
        ventanas.entrySet().removeIf(e -> ahora - e.getValue().inicio() >= ventanaMs);
    }

    // Suma una petición en una ventana fija. Con el tope duro de claves alcanzado, la clave nueva de un visitante no se guarda
    // y se admite (no bloquea a visitantes legítimos); las claves globales se guardan siempre y siguen limitando el total.
    private boolean registrar(String clave, int maximo, long ahora, boolean visitante) {
        if (visitante && ventanas.size() >= MAXIMO_CLAVES_DURO && !ventanas.containsKey(clave)) return true;
        Ventana ventana = ventanas.compute(clave, (k, v) ->
                v == null || ahora - v.inicio() >= ventanaMs ? new Ventana(ahora, 1) : new Ventana(v.inicio(), v.cuenta() + 1));
        return ventana.cuenta() <= maximo;
    }
}
