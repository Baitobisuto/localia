package es.localia.plataforma.config;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CredencialAutenticada;
import es.localia.plataforma.service.AutenticacionService;
import es.localia.plataforma.service.CredencialIngestaService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AutorizacionApiFilterTest {
    private static final String TOKEN = "tokenDePruebaSuficientementeLargo_123";
    private final AutenticacionService autenticacion = mock(AutenticacionService.class);
    private final CredencialIngestaService credenciales = mock(CredencialIngestaService.class);
    private final AutorizacionApiFilter filtro = new AutorizacionApiFilter(autenticacion, credenciales);

    private MockHttpServletResponse ejecutar(MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());
        return response;
    }

    private MockHttpServletRequest peticion(String metodo, String ruta, String token) {
        MockHttpServletRequest r = new MockHttpServletRequest(metodo, ruta);
        if (token != null) r.addHeader("Authorization", "Bearer " + token);
        return r;
    }

    @Test
    void rechazaRutasAdministrativasSinSesionIncluidasVariantesDeRuta() throws Exception {
        when(autenticacion.validarSesion(anyString())).thenReturn(Optional.empty());
        for (String ruta : new String[]{"/api/admin/comercios", "/api/admin/", "/API/ADMIN/comercios", "/api/admin/sesion"}) {
            MockHttpServletResponse r = ejecutar(peticion("GET", ruta, null));
            assertThat(r.getStatus()).as(ruta).isEqualTo(401);
            assertThat(r.getContentAsString()).contains("NO_AUTENTICADO");
        }
        assertThat(ejecutar(peticion("DELETE", "/api/admin/comercios/1", TOKEN)).getStatus()).isEqualTo(401);
    }

    @Test
    void dejaPasarElInicioDeSesionYLasRutasPublicas() throws Exception {
        assertThat(ejecutar(peticion("POST", "/api/admin/sesion", null)).getStatus()).isEqualTo(200);
        assertThat(ejecutar(peticion("GET", "/api/comercios", null)).getStatus()).isEqualTo(200);
        assertThat(ejecutar(peticion("POST", "/api/solicitudes-comercio", null)).getStatus()).isEqualTo(200);
        verifyNoInteractions(autenticacion, credenciales);
    }

    @Test
    void exigeCambiarLaContrasenaInicialAntesDeOperar() throws Exception {
        when(autenticacion.validarSesion(TOKEN)).thenReturn(Optional.of(new AdministradorAutenticado(1L, "admin", "Admin", true, "h")));
        assertThat(ejecutar(peticion("GET", "/api/admin/comercios", TOKEN)).getStatus()).isEqualTo(403);
        assertThat(ejecutar(peticion("PUT", "/api/admin/sesion/contrasena", TOKEN)).getStatus()).isEqualTo(200);
    }

    @Test
    void publicaLaIdentidadDelAdministradorParaElControlador() throws Exception {
        var admin = new AdministradorAutenticado(1L, "admin", "Admin", false, "h");
        when(autenticacion.validarSesion(TOKEN)).thenReturn(Optional.of(admin));
        MockHttpServletRequest r = peticion("GET", "/api/admin/comercios", TOKEN);
        assertThat(ejecutar(r).getStatus()).isEqualTo(200);
        assertThat(r.getAttribute(AutorizacionApiFilter.ATRIBUTO_ADMIN)).isEqualTo(admin);
    }

    @Test
    void laIngestaNoAceptaSesionesDeAdministradorYSiSuCredencial() throws Exception {
        when(autenticacion.validarSesion(TOKEN)).thenReturn(Optional.of(new AdministradorAutenticado(1L, "admin", "Admin", false, "h")));
        when(credenciales.validar(TOKEN)).thenReturn(Optional.empty());
        assertThat(ejecutar(peticion("POST", "/api/ingesta/candidatos", TOKEN)).getStatus()).isEqualTo(401);
        when(credenciales.validar(TOKEN)).thenReturn(Optional.of(new CredencialAutenticada(2L, "n8n", Set.of("CANDIDATOS"))));
        assertThat(ejecutar(peticion("POST", "/api/ingesta/candidatos", TOKEN)).getStatus()).isEqualTo(200);
    }

    @Test
    void ignoraCabecerasMalformadasYRechazaPreflight() throws Exception {
        MockHttpServletRequest basica = new MockHttpServletRequest("GET", "/api/admin/comercios");
        basica.addHeader("Authorization", "Basic YWRtaW46YWRtaW4=");
        assertThat(ejecutar(basica).getStatus()).isEqualTo(401);
        assertThat(ejecutar(peticion("GET", "/api/admin/comercios", "corto")).getStatus()).isEqualTo(401);
        assertThat(ejecutar(peticion("OPTIONS", "/api/admin/comercios", null)).getStatus()).isEqualTo(403);
        verify(autenticacion, never()).validarSesion(anyString());
    }
}
