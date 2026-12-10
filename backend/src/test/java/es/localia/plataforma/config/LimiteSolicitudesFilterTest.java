package es.localia.plataforma.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimiteSolicitudesFilterTest {
    private final AtomicLong ahora = new AtomicLong(1_000_000);
    private final Clock reloj = new Clock() {
        public ZoneOffset getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId zona) { return this; }
        public Instant instant() { return Instant.ofEpochMilli(ahora.get()); }
    };

    // Crea un POST de solicitud con IP de origen y cabeceras opcionales del frontend.
    private MockHttpServletRequest peticion(String origen, String ipCliente, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/solicitudes-comercio");
        request.setRemoteAddr(origen);
        if (ipCliente != null) request.addHeader(LimiteSolicitudesFilter.CABECERA_IP_CLIENTE, ipCliente);
        if (token != null) request.addHeader(LimiteSolicitudesFilter.CABECERA_TOKEN, token);
        return request;
    }

    // Ejecuta el filtro y devuelve el estado HTTP resultante.
    private int ejecutar(LimiteSolicitudesFilter filtro, MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    @Test
    void bloqueaAlSuperarElCupoDelOrigenYRecuperaTrasLaVentana() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(2, 3, 100, Duration.ofMinutes(10), "", reloj);
        for (int i = 0; i < 3; i++) assertEquals(200, ejecutar(filtro, peticion("203.0.113.5", null, null)));
        assertEquals(429, ejecutar(filtro, peticion("203.0.113.5", null, null)));
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.6", null, null)));
        ahora.addAndGet(Duration.ofMinutes(10).toMillis());
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.5", null, null)));
    }

    @Test
    void ignoraLaIpDelClienteSinTokenValido() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(1, 2, 100, Duration.ofMinutes(10), "secreto", reloj);
        assertEquals("origen:198.51.100.1", filtro.identificarCliente(peticion("198.51.100.1", "192.0.2.9", "otro")));
        assertEquals("origen:198.51.100.1", filtro.identificarCliente(peticion("198.51.100.1", "192.0.2.9", null)));
        assertEquals("origen:198.51.100.1", filtro.identificarCliente(peticion("198.51.100.1", "<script>", "secreto")));
        LimiteSolicitudesFilter sinToken = new LimiteSolicitudesFilter(1, 2, 100, Duration.ofMinutes(10), "", reloj);
        assertEquals("origen:198.51.100.1", sinToken.identificarCliente(peticion("198.51.100.1", "192.0.2.9", "")));
    }

    @Test
    void limitaPorVisitanteCuandoElFrontendSeIdentifica() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(1, 50, 100, Duration.ofMinutes(10), "secreto", reloj);
        assertEquals(200, ejecutar(filtro, peticion("198.51.100.1", "192.0.2.9", "secreto")));
        assertEquals(429, ejecutar(filtro, peticion("198.51.100.1", "192.0.2.9", "secreto")));
        assertEquals(200, ejecutar(filtro, peticion("198.51.100.1", "192.0.2.10", "secreto")));
    }

    @Test
    void aplicaUnLimiteGlobalYNoAfectaAlCatalogo() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(5, 5, 2, Duration.ofMinutes(10), "", reloj);
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.1", null, null)));
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.2", null, null)));
        assertEquals(429, ejecutar(filtro, peticion("203.0.113.3", null, null)));
        MockHttpServletRequest lectura = new MockHttpServletRequest("GET", "/api/comercios");
        assertEquals(200, ejecutar(filtro, lectura));
    }

    @Test
    void limitaLosIntentosDeInicioDeSesionConCupoPropio() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(new LimiteSolicitudesFilter.Regla("solicitudes", 5, 5, 100),
                new LimiteSolicitudesFilter.Regla("acceso", 2, 2, 100), new LimiteSolicitudesFilter.Regla("analitica", 5, 5, 100),
                Duration.ofMinutes(10), "", reloj);
        MockHttpServletRequest login = new MockHttpServletRequest("POST", "/api/admin/sesion");
        login.setRemoteAddr("203.0.113.9");
        assertEquals(200, ejecutar(filtro, login));
        assertEquals(200, ejecutar(filtro, login));
        assertEquals(429, ejecutar(filtro, login));
        // El cupo de solicitudes es independiente del de acceso.
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.9", null, null)));
    }

    // Revisión de M3 (N2): agotar el cupo global de acceso llamando directamente a la API no deja sin acceso al panel.
    @Test
    void elCupoGlobalDeAccesoDirectoNoBloqueaAlPanel() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(new LimiteSolicitudesFilter.Regla("solicitudes", 5, 5, 100),
                new LimiteSolicitudesFilter.Regla("acceso", 10, 30, 3), new LimiteSolicitudesFilter.Regla("analitica", 5, 5, 100),
                Duration.ofMinutes(10), "secreto", reloj);
        for (int i = 1; i <= 3; i++) {
            MockHttpServletRequest directo = new MockHttpServletRequest("POST", "/api/admin/sesion");
            directo.setRemoteAddr("203.0.113." + i);
            assertEquals(200, ejecutar(filtro, directo));
        }
        MockHttpServletRequest otro = new MockHttpServletRequest("POST", "/api/admin/sesion");
        otro.setRemoteAddr("203.0.113.99");
        assertEquals(429, ejecutar(filtro, otro));
        MockHttpServletRequest panel = new MockHttpServletRequest("POST", "/api/admin/sesion");
        panel.setRemoteAddr("10.0.0.5");
        panel.addHeader(LimiteSolicitudesFilter.CABECERA_IP_CLIENTE, "198.51.100.1");
        panel.addHeader(LimiteSolicitudesFilter.CABECERA_TOKEN, "secreto");
        assertEquals(200, ejecutar(filtro, panel));
    }

    // IPv4 distinta para cada índice (10.x.y.z), para simular muchos orígenes.
    private static String ip(int i) {
        return "10." + ((i >> 16) & 255) + "." + ((i >> 8) & 255) + "." + (i & 255);
    }

    // B3: con el cupo global agotado, los orígenes nuevos se rechazan sin crear su clave (memoria acotada por el cupo global).
    @Test
    void elCupoGlobalAgotadoNoCreaClavesDeVisitantesNuevos() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(5, 5, 3, Duration.ofMinutes(10), "", reloj);
        int admitidas = 0;
        for (int i = 0; i < 2_000; i++) if (ejecutar(filtro, peticion(ip(i), null, null)) == 200) admitidas++;
        assertEquals(3, admitidas);
        assertTrue(filtro.clavesEnMemoria() <= 4, "claves: " + filtro.clavesEnMemoria());
    }

    // B3: aunque los cupos globales configurados sean enormes, las claves de visitante no superan el tope duro y el cupo
    // global se sigue aplicando; pasada la ventana, la depuración libera la memoria.
    @Test
    void lasClavesDeVisitanteTienenUnTopeDuroYSeDepuranAlCaducar() throws Exception {
        LimiteSolicitudesFilter filtro = new LimiteSolicitudesFilter(5, 5, 1_000_000, Duration.ofMinutes(10), "", reloj);
        for (int i = 0; i < LimiteSolicitudesFilter.MAXIMO_CLAVES_DURO + 500; i++) assertEquals(200, ejecutar(filtro, peticion(ip(i), null, null)));
        assertTrue(filtro.clavesEnMemoria() <= LimiteSolicitudesFilter.MAXIMO_CLAVES_DURO + 1, "claves: " + filtro.clavesEnMemoria());
        ahora.addAndGet(Duration.ofMinutes(10).toMillis());
        assertEquals(200, ejecutar(filtro, peticion("203.0.113.200", null, null)));
        assertTrue(filtro.clavesEnMemoria() <= 2, "claves tras depurar: " + filtro.clavesEnMemoria());
    }
}
