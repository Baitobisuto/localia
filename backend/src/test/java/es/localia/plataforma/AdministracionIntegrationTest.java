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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Flujo real de autenticación contra PostgreSQL: alta por CLI, cambio obligatorio, sesión, cierre y aislamiento de la ingesta.
class AdministracionIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;

    private String usuario;
    private String contrasena;

    @BeforeEach
    void crearAdministrador() {
        usuario = "admin-" + UUID.randomUUID().toString().substring(0, 8);
        contrasena = autenticacion.crearAdministrador(usuario, "Administración de prueba");
    }

    // Inicia sesión y devuelve el token emitido.
    String entrar(String clave) throws Exception {
        String cuerpo = mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("usuario", usuario, "contrasena", clave))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    @Test
    void sinSesionNoHayAccesoYLasRutasPublicasSiguenIgual() throws Exception {
        mvc.perform(get("/api/admin/sesion")).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/api/admin/auditoria")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ingesta/candidatos").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comercios")).andExpect(status().isOk());
        mvc.perform(get("/api/municipios")).andExpect(status().isOk());
    }

    @Test
    void flujoCompletoDeSesionConCambioObligatorio() throws Exception {
        String token = entrar(contrasena);
        mvc.perform(get("/api/admin/sesion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.debeCambiarContrasena").value(true));
        mvc.perform(get("/api/admin/auditoria").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("CAMBIO_CONTRASENA_OBLIGATORIO"));
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("actual", contrasena, "nueva", "Una-clave-nueva-2027")))).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/auditoria").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[0].accion").value("CAMBIAR_CONTRASENA"));
        mvc.perform(delete("/api/admin/sesion").header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/sesion").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        Integer conHash = jdbc.queryForObject("select count(*) from sesion_administrador where hash_token = ?", Integer.class, token);
        assertThat(conHash).isZero();
    }

    @Test
    void credencialesIncorrectasNoRevelanSiElUsuarioExiste() throws Exception {
        JsonNode inexistente = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"no-existe\",\"contrasena\":\"x\"}")).andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString());
        JsonNode erronea = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("usuario", usuario, "contrasena", "erronea")))).andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString());
        assertThat(inexistente).isEqualTo(erronea);
        assertThat(jdbc.queryForObject("select intentos_fallidos from administrador where usuario = ?", Integer.class, usuario)).isEqualTo(1);
    }

    @Test
    void unaCredencialDeIngestaNoAbreElPanel() throws Exception {
        String token = entrar(contrasena);
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("actual", contrasena, "nueva", "Una-clave-nueva-2027")))).andExpect(status().isNoContent());
        String creada = mvc.perform(post("/api/admin/credenciales-ingesta").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"n8n-" + usuario + "\",\"ambitos\":[\"CANDIDATOS\"]}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String tokenIngesta = json.readTree(creada).get("token").asText();
        mvc.perform(get("/api/admin/auditoria").header("Authorization", "Bearer " + tokenIngesta)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/ingesta/candidatos").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }
}
