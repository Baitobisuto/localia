package es.localia.plataforma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.io.InputStream;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Descarga contenido de fuentes registradas sin permitir SSRF: solo http(s) a hosts de la lista de fuentes, puertos
// estándar, direcciones IP públicas (comprobadas tras resolver DNS y en cada redirección), tamaño y tiempo limitados,
// y respeto de robots.txt. El contenido descargado es dato no fiable: nunca se interpreta como instrucciones.
// Riesgo residual documentado: el cliente HTTP resuelve de nuevo el nombre al conectar (DNS rebinding); se mitiga con la
// lista cerrada de hosts que solo un administrador puede ampliar.
@Component
public class ClienteHttpSeguro {
    public record Respuesta(String cuerpo, String tipoContenido, URI url) {}

    public static class DescargaRechazada extends RuntimeException {
        public DescargaRechazada(String mensaje) { super(mensaje); }
    }

    private static final Logger log = LoggerFactory.getLogger(ClienteHttpSeguro.class);
    private static final int MAXIMO_REDIRECCIONES = 3;
    private static final Pattern CHARSET = Pattern.compile("charset=([\\w-]+)", Pattern.CASE_INSENSITIVE);
    private final HttpClient cliente;
    private final String agente;
    private final int maximoBytes;

    public ClienteHttpSeguro(@Value("${localia.ingesta.agente:ProxiMolarAgenda/1.0 (+https://proximolar.es)}") String agente,
                             @Value("${localia.ingesta.maximo-bytes:2097152}") int maximoBytes) {
        this.cliente = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(8)).build();
        this.agente = agente;
        this.maximoBytes = maximoBytes;
    }

    // Descarga una URL siguiendo como máximo tres redirecciones, validando cada destino.
    public Respuesta descargar(URI url, Set<String> hostsPermitidos) {
        URI actual = url;
        if (!permitidoPorRobots(actual, hostsPermitidos)) throw new DescargaRechazada("robots.txt no permite consultar esta ruta");
        for (int salto = 0; salto <= MAXIMO_REDIRECCIONES; salto++) {
            validarDestino(actual, hostsPermitidos);
            HttpResponse<InputStream> respuesta = enviar(actual);
            int estado = respuesta.statusCode();
            if (estado >= 300 && estado < 400) {
                String destino = respuesta.headers().firstValue("Location").orElseThrow(() -> new DescargaRechazada("Redirección sin destino"));
                cerrar(respuesta);
                actual = actual.resolve(destino);
                continue;
            }
            if (estado != 200) {
                cerrar(respuesta);
                throw new DescargaRechazada("La fuente respondió HTTP " + estado);
            }
            String tipo = respuesta.headers().firstValue("Content-Type").orElse("");
            return new Respuesta(leerLimitado(respuesta, tipo), tipo, actual);
        }
        throw new DescargaRechazada("Demasiadas redirecciones");
    }

    // Comprueba esquema, puerto, host en la lista cerrada y que todas sus direcciones sean públicas.
    static void validarDestino(URI url, Set<String> hostsPermitidos) {
        String esquema = url.getScheme() == null ? "" : url.getScheme().toLowerCase(Locale.ROOT);
        if (!esquema.equals("https") && !esquema.equals("http")) throw new DescargaRechazada("Solo se permiten URL http(s)");
        if (url.getRawUserInfo() != null) throw new DescargaRechazada("URL con credenciales no permitida");
        int puerto = url.getPort();
        if (puerto != -1 && puerto != 80 && puerto != 443) throw new DescargaRechazada("Puerto no permitido");
        String host = url.getHost() == null ? "" : url.getHost().toLowerCase(Locale.ROOT);
        if (host.isEmpty() || !hostsPermitidos.contains(host)) throw new DescargaRechazada("Host no registrado como fuente: " + host);
        try {
            for (InetAddress direccion : InetAddress.getAllByName(host)) {
                if (!esDireccionPublica(direccion)) throw new DescargaRechazada("El host resuelve a una dirección no pública");
            }
        } catch (UnknownHostException e) {
            throw new DescargaRechazada("No se puede resolver el host");
        }
    }

    // Rechaza loopback, privadas, enlace local, CGNAT, multicast, reservadas, documentación, ULA IPv6 y prefijos de traducción o túnel.
    static boolean esDireccionPublica(InetAddress d) {
        if (d.isAnyLocalAddress() || d.isLoopbackAddress() || d.isLinkLocalAddress() || d.isSiteLocalAddress() || d.isMulticastAddress()) return false;
        byte[] b = d.getAddress();
        if (b.length == 4) {
            int a = b[0] & 0xFF, s = b[1] & 0xFF;
            if (a == 0 || a == 10 || a == 127 || a >= 224) return false;
            if (a == 100 && s >= 64 && s <= 127) return false;          // 100.64.0.0/10 (CGNAT)
            if (a == 172 && s >= 16 && s <= 31) return false;           // 172.16.0.0/12
            if (a == 192 && s == 168) return false;
            if (a == 169 && s == 254) return false;
            if (a == 192 && s == 0 && (b[2] & 0xFF) == 0) return false; // 192.0.0.0/24
            if (a == 198 && (s == 18 || s == 19)) return false;         // 198.18.0.0/15
            int t = b[2] & 0xFF;                                        // redes de documentación (TEST-NET-1/2/3)
            if ((a == 192 && s == 0 && t == 2) || (a == 198 && s == 51 && t == 100) || (a == 203 && s == 0 && t == 113)) return false;
            return true;
        }
        if ((b[0] & 0xFE) == 0xFC) return false;                        // fc00::/7 (ULA)
        if ((b[0] & 0xFF) == 0xFE && (b[1] & 0xC0) == 0x80) return false; // fe80::/10
        if ((b[0] & 0xFF) == 0x20 && (b[1] & 0xFF) == 0x02) return false; // 2002::/16 (6to4: encapsula IPv4 arbitraria)
        if ((b[0] & 0xFF) == 0x20 && (b[1] & 0xFF) == 0x01 && b[2] == 0 && b[3] == 0) return false; // 2001::/32 (Teredo)
        if ((b[0] & 0xFF) == 0x20 && (b[1] & 0xFF) == 0x01 && (b[2] & 0xFF) == 0x0D && (b[3] & 0xFF) == 0xB8) return false; // 2001:db8::/32
        if ((b[0] & 0xFF) == 0x00 && (b[1] & 0xFF) == 0x64 && (b[2] & 0xFF) == 0xFF && (b[3] & 0xFF) == 0x9B) return false; // 64:ff9b::/96
        boolean prefijoCero = true;
        for (int i = 0; i < 10; i++) prefijoCero &= b[i] == 0;
        if (prefijoCero && (((b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF) || (b[10] == 0 && b[11] == 0))) return false; // IPv4 mapeada o compatible
        return (b[0] & 0xE0) == 0x20;                                   // solo unicast global 2000::/3
    }

    // Lee robots.txt del host (en caché 10 min; sin robots.txt o ilegible = permitido): si un bloque para «*» o para nuestro
    // agente prohíbe la ruta, no se descarga.
    boolean permitidoPorRobots(URI url, Set<String> hostsPermitidos) {
        URI robots = url.resolve("/robots.txt");
        String ruta = url.getRawPath() == null || url.getRawPath().isEmpty() ? "/" : url.getRawPath();
        validarDestino(robots, hostsPermitidos);
        String clave = robots.getScheme() + "://" + robots.getHost().toLowerCase(Locale.ROOT);
        CacheRobots enCache = ROBOTS.get(clave);
        if (enCache != null && enCache.caduca().isAfter(java.time.Instant.now())) return rutaPermitida(enCache.contenido(), ruta, agente);
        String contenido;
        try {
            HttpResponse<InputStream> r = enviar(robots);
            if (r.statusCode() != 200) { cerrar(r); contenido = ""; }
            else contenido = leerLimitado(r, r.headers().firstValue("Content-Type").orElse(""));
        } catch (DescargaRechazada e) {
            throw e;
        } catch (RuntimeException e) {
            contenido = "";
        }
        if (ROBOTS.size() > 200) ROBOTS.clear(); // acotado: solo hay hosts registrados
        ROBOTS.put(clave, new CacheRobots(contenido, java.time.Instant.now().plus(Duration.ofMinutes(10))));
        return rutaPermitida(contenido, ruta, agente);
    }

    // robots.txt por host durante 10 minutos: la lectura de varias páginas del mismo sitio no lo descarga cada vez.
    private record CacheRobots(String contenido, java.time.Instant caduca) {}
    private static final java.util.concurrent.ConcurrentHashMap<String, CacheRobots> ROBOTS = new java.util.concurrent.ConcurrentHashMap<>();

    // Evaluación simplificada de robots.txt (prefijos Disallow/Allow; gana la regla más larga).
    static boolean rutaPermitida(String robots, String ruta, String agente) {
        String nuestro = agente.split("/")[0].toLowerCase(Locale.ROOT);
        boolean aplica = false, bloqueEspecifico = false;
        int mejor = -1;
        boolean permitido = true;
        for (String crudo : robots.split("\\r?\\n")) {
            String linea = crudo.replaceAll("#.*", "").strip();
            int dosPuntos = linea.indexOf(':');
            if (dosPuntos < 0) continue;
            String campo = linea.substring(0, dosPuntos).strip().toLowerCase(Locale.ROOT), valor = linea.substring(dosPuntos + 1).strip();
            if (campo.equals("user-agent")) {
                String ua = valor.toLowerCase(Locale.ROOT);
                if (ua.equals(nuestro)) { if (!bloqueEspecifico) { mejor = -1; permitido = true; } bloqueEspecifico = true; aplica = true; }
                else aplica = ua.equals("*") && !bloqueEspecifico;
            } else if (aplica && (campo.equals("disallow") || campo.equals("allow")) && !valor.isEmpty() && ruta.startsWith(valor) && valor.length() > mejor) {
                mejor = valor.length();
                permitido = campo.equals("allow");
            }
        }
        return permitido;
    }

    private HttpResponse<InputStream> enviar(URI url) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(15)).header("User-Agent", agente)
                    .header("Accept", "text/calendar, application/json, application/rss+xml, application/xml, text/html;q=0.8").GET().build();
            return cliente.send(peticion, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            log.warn("operacion=descargar_fuente resultado=error excepcion={}", e.getClass().getSimpleName());
            throw new DescargaRechazada("No se ha podido conectar con la fuente");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DescargaRechazada("Descarga interrumpida");
        }
    }

    // Cierra el cuerpo si la lectura completa supera 30 s (un servidor que envía byte a byte no retiene el hilo).
    private static final java.util.concurrent.ScheduledExecutorService VIGILANTE = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ingesta-limite-lectura");
        t.setDaemon(true);
        return t;
    });
    private static final Duration LECTURA_MAXIMA = Duration.ofSeconds(30);

    // Lee como máximo el límite configurado y en un tiempo máximo; si la respuesta es mayor o más lenta, se rechaza entera.
    private String leerLimitado(HttpResponse<InputStream> respuesta, String tipo) {
        java.util.concurrent.atomic.AtomicBoolean agotado = new java.util.concurrent.atomic.AtomicBoolean();
        var limite = VIGILANTE.schedule(() -> { agotado.set(true); cerrar(respuesta); }, LECTURA_MAXIMA.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
        try (InputStream cuerpo = respuesta.body()) {
            byte[] datos;
            try { datos = cuerpo.readNBytes(maximoBytes + 1); } finally { limite.cancel(false); }
            if (agotado.get()) throw new DescargaRechazada("La descarga tardó demasiado");
            if (datos.length > maximoBytes) throw new DescargaRechazada("La respuesta supera el tamaño máximo");
            Matcher m = CHARSET.matcher(tipo);
            Charset juego = StandardCharsets.UTF_8;
            if (m.find()) { try { juego = Charset.forName(m.group(1)); } catch (RuntimeException ignorado) { /* UTF-8 por defecto */ } }
            return new String(datos, juego);
        } catch (IOException e) {
            throw new DescargaRechazada(agotado.get() ? "La descarga tardó demasiado" : "Error al leer la respuesta");
        }
    }

    private static void cerrar(HttpResponse<InputStream> r) {
        try { r.body().close(); } catch (IOException ignorado) { /* nada que liberar */ }
    }
}
