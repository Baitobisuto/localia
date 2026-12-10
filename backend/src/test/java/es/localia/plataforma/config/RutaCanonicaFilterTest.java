package es.localia.plataforma.config;

import es.localia.plataforma.controller.admin.AdminRevisionController;
import es.localia.plataforma.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.net.URI;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

// Regresión del hallazgo crítico C1 de la revisión de seguridad: rutas codificadas o con «;» no deben saltarse la
// autenticación de /api/admin. Sin sesión, ninguna variante puede llegar al controlador.
class RutaCanonicaFilterTest {

    @Test
    void ningunaVarianteDeRutaSeSaltaLaAutenticacion() throws Exception {
        AutenticacionService autenticacion = mock(AutenticacionService.class);
        when(autenticacion.validarSesion(anyString())).thenReturn(Optional.empty());
        AdminSolicitudService solicitudes = mock(AdminSolicitudService.class);
        when(solicitudes.contarPendientes()).thenReturn(Map.of("DATO_PRIVADO", 1L));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminRevisionController(solicitudes, mock(AdminImagenService.class)))
                .addFilters(new RutaCanonicaFilter(), new AutorizacionApiFilter(autenticacion, mock(CredencialIngestaService.class))).build();
        assertEquals(401, mvc.perform(get("/api/admin/solicitudes/pendientes")).andReturn().getResponse().getStatus());
        for (String ruta : new String[]{"/api/%61dmin/solicitudes/pendientes", "/api;x=1/admin/solicitudes/pendientes", "/%61pi/admin/solicitudes/pendientes",
                "/api/admin;x/solicitudes/pendientes", "/api//admin/solicitudes/pendientes", "/api/./admin/solicitudes/pendientes"}) {
            var respuesta = mvc.perform(get(URI.create(ruta))).andReturn().getResponse();
            assertTrue(respuesta.getStatus() == 400 || respuesta.getStatus() == 401, ruta + " -> " + respuesta.getStatus());
            assertFalse(respuesta.getContentAsString().contains("DATO_PRIVADO"), ruta);
        }
        verify(solicitudes, never()).contarPendientes();
    }

    @Test
    void agrupaIpv6PorPrefijo64() {
        assertEquals(LimiteSolicitudesFilter.agrupar("2001:db8:1:2:aaaa::1"), LimiteSolicitudesFilter.agrupar("2001:db8:1:2:bbbb::9"));
        assertNotEquals(LimiteSolicitudesFilter.agrupar("2001:db8:1:2::1"), LimiteSolicitudesFilter.agrupar("2001:db8:1:3::1"));
        assertEquals("1.2.3.4", LimiteSolicitudesFilter.agrupar("1.2.3.4"));
    }

    @Test
    void detectaRutasAmbiguas() {
        assertFalse(RutaCanonicaFilter.ambigua("/api/municipios/el-molar/comercios/bar-1"));
        assertFalse(RutaCanonicaFilter.ambigua("/media/0123456789abcdef0123456789abcdef-640.webp"));
        for (String r : new String[]{"/api/%61dmin", "/api;x/admin", "/api//admin", "/api\\admin", "/api/../admin", "/api/./admin", "/api/.", ""}) {
            assertTrue(RutaCanonicaFilter.ambigua(r), r);
        }
    }
}
