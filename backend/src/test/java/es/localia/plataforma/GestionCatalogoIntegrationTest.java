package es.localia.plataforma;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.localia.plataforma.service.AutenticacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Gestión real del catálogo contra PostgreSQL: alta con trazabilidad, cambio de slug con redirección, papelera, fusión
// y bandeja de solicitudes. Usa datos de prueba propios (nombres con sufijo aleatorio), nunca negocios reales inventados.
class GestionCatalogoIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;

    private String token;
    private long municipioId;
    private long categoriaId;
    private String sufijo;

    @BeforeEach
    void prepararSesion() throws Exception {
        sufijo = UUID.randomUUID().toString().substring(0, 6);
        String usuario = "gestor-" + sufijo;
        String inicial = autenticacion.crearAdministrador(usuario, "Gestión de prueba");
        token = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("usuario", usuario, "contrasena", inicial))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("actual", inicial, "nueva", "Clave-de-prueba-2027")))).andExpect(status().isNoContent());
        municipioId = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        categoriaId = jdbc.queryForObject("select min(id) from categoria where activo", Long.class);
    }

    private Map<String, Object> ficha(String nombre, boolean activo, boolean conFuente) {
        Map<String, Object> d = new HashMap<>();
        d.put("municipioId", municipioId);
        d.put("categoriaId", categoriaId);
        d.put("nombre", nombre);
        d.put("activo", activo);
        d.put("telefono", "918 000 000");
        if (conFuente) d.put("fuenteNueva", Map.of("tipoFuente", "OTRO", "url", "https://example.com/prueba-" + sufijo, "fechaConsulta", "2026-12-01"));
        return d;
    }

    private JsonNode enviar(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder peticion, Object cuerpo, int estado) throws Exception {
        var respuesta = mvc.perform(peticion.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo))).andExpect(status().is(estado)).andReturn().getResponse().getContentAsString();
        return respuesta.isEmpty() ? null : json.readTree(respuesta);
    }

    @Test
    void publicarExigeFuenteYCambiarSlugConservaLaUrlAntigua() throws Exception {
        enviar(post("/api/admin/comercios"), ficha("Prueba sin fuente " + sufijo, true, false), 400);
        JsonNode creado = enviar(post("/api/admin/comercios"), ficha("Prueba gestión " + sufijo, true, true), 201);
        String slugAntiguo = creado.get("slug").asText();
        long id = creado.get("id").asLong();
        assertThat(creado.get("fuentes")).hasSize(1);
        mvc.perform(get("/api/municipios/el-molar/comercios/" + slugAntiguo)).andExpect(status().isOk());

        Map<String, Object> cambio = ficha("Prueba gestión " + sufijo, true, false);
        cambio.put("slug", "prueba-renombrada-" + sufijo);
        enviar(put("/api/admin/comercios/" + id), cambio, 200);
        mvc.perform(get("/api/redirecciones/comercios/el-molar/" + slugAntiguo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ruta").value("/el-molar/comercios/prueba-renombrada-" + sufijo));

        // Papelera: deja de publicarse, la redirección ya no resuelve y no se puede borrar definitivamente porque tiene fuentes.
        mvc.perform(delete("/api/admin/comercios/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/municipios/el-molar/comercios/prueba-renombrada-" + sufijo)).andExpect(status().isNotFound());
        mvc.perform(get("/api/redirecciones/comercios/el-molar/" + slugAntiguo)).andExpect(status().isNotFound());
        enviar(post("/api/admin/comercios/" + id + "/borrar-definitivamente"), Map.of("confirmacion", "prueba-renombrada-" + sufijo), 409);
        JsonNode restaurado = enviar(post("/api/admin/comercios/" + id + "/restaurar"), Map.of(), 200);
        assertThat(restaurado.get("activo").asBoolean()).isFalse();
        assertThat(jdbc.queryForObject("select count(*) from auditoria_administracion where entidad = 'COMERCIO' and entidad_id = ?", Integer.class, id))
                .isGreaterThanOrEqualTo(4);
    }

    @Test
    void verificadoRequiereFechaYHorariosSeValidan() throws Exception {
        Map<String, Object> datos = ficha("Prueba verificado " + sufijo, false, true);
        datos.put("verificado", true);
        enviar(post("/api/admin/comercios"), datos, 400);
        datos.put("fechaVerificacion", "2026-12-01");
        long id = enviar(post("/api/admin/comercios"), datos, 201).get("id").asLong();
        enviar(put("/api/admin/comercios/" + id + "/horarios"), Map.of("franjas", java.util.List.of(
                Map.of("diaSemana", 1, "horaApertura", "09:00", "horaCierre", "14:00", "cerrado", false),
                Map.of("diaSemana", 1, "horaApertura", "13:00", "horaCierre", "20:00", "cerrado", false)), "especiales", java.util.List.of()), 400);
        JsonNode ok = enviar(put("/api/admin/comercios/" + id + "/horarios"), Map.of("franjas", java.util.List.of(
                Map.of("diaSemana", 1, "horaApertura", "09:00", "horaCierre", "14:00", "cerrado", false)), "especiales", java.util.List.of()), 200);
        assertThat(ok.get("horarios")).hasSize(1);
    }

    @Test
    void fusionMueveFuentesYRedirigeElOrigen() throws Exception {
        long destino = enviar(post("/api/admin/comercios"), ficha("Destino " + sufijo, true, true), 201).get("id").asLong();
        Map<String, Object> o = ficha("Origen " + sufijo, false, false);
        o.put("fuenteNueva", Map.of("tipoFuente", "WEB_OFICIAL", "url", "https://example.org/origen-" + sufijo, "fechaConsulta", "2026-12-02"));
        JsonNode origen = enviar(post("/api/admin/comercios"), o, 201);
        JsonNode fusion = enviar(post("/api/admin/comercios/" + origen.get("id").asLong() + "/fusionar"), Map.of("destinoId", destino), 200);
        assertThat(fusion.get("fuentes")).hasSize(2);
        mvc.perform(get("/api/redirecciones/comercios/el-molar/" + origen.get("slug").asText()))
                .andExpect(jsonPath("$.ruta").value(fusion.get("rutaPublica").asText()));
        assertThat(jdbc.queryForObject("select eliminado_en is not null and not activo from comercio where id = ?", Boolean.class, origen.get("id").asLong())).isTrue();
    }

    @Test
    void bandejaDeSolicitudesCambiaEstadoYNoAceptaEstadosInventados() throws Exception {
        jdbc.update("""
                INSERT INTO solicitud_comercio (nombre_negocio, persona_contacto, email, telefono, categoria, direccion, descripcion,
                    consentimiento_privacidad, version_privacidad, motivo, ficha_slug)
                VALUES ('Solicitud de prueba', 'Persona', 'prueba@example.com', '600000000', 'Tiendas', 'Calle 1', 'Corrección', TRUE,
                    '2026-09-15', 'correccion', 'una-ficha')""");
        long id = jdbc.queryForObject("select max(id) from solicitud_comercio", Long.class);
        mvc.perform(get("/api/admin/solicitudes/comercio?motivo=correccion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.elementos[0].motivo").value("correccion"));
        enviar(put("/api/admin/solicitudes/comercio/" + id), Map.of("estado", "INVENTADO"), 400);
        JsonNode r = enviar(put("/api/admin/solicitudes/comercio/" + id), Map.of("estado", "EN_REVISION", "notaInterna", "Llamar"), 200);
        assertThat(r.get("estado").asText()).isEqualTo("EN_REVISION");
        assertThat(r.get("revisadaPor").asText()).startsWith("gestor-");
    }

    @Test
    void mediosNoSirvenFicherosNoAprobados() throws Exception {
        mvc.perform(get("/media/0123456789abcdef0123456789abcdef-640.webp")).andExpect(status().isNotFound());
        mvc.perform(get("/media/..%2F..%2Fetc%2Fpasswd")).andExpect(status().is4xxClientError());
    }
}
