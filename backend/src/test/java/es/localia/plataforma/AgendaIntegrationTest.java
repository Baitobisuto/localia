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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Ciclo de vida real de un evento contra PostgreSQL: borrador invisible, publicación solo con fuente, cancelación visible,
// reprogramación con fecha anterior y papelera. Los eventos son datos de prueba con título aleatorio, nunca reales.
class AgendaIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;
    private String token;
    private String sufijo;

    @BeforeEach
    void prepararSesion() throws Exception {
        sufijo = UUID.randomUUID().toString().substring(0, 6);
        String usuario = "agenda-" + sufijo;
        String inicial = autenticacion.crearAdministrador(usuario, "Agenda de prueba");
        token = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("usuario", usuario, "contrasena", inicial)))).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("actual", inicial, "nueva", "Clave-de-agenda-2027")))).andExpect(status().isNoContent());
    }

    private JsonNode enviar(MockHttpServletRequestBuilder peticion, Object cuerpo, int estado) throws Exception {
        String r = mvc.perform(peticion.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo)))
                .andExpect(status().is(estado)).andReturn().getResponse().getContentAsString();
        return r.isEmpty() ? null : json.readTree(r);
    }

    @Test
    void cicloDeVidaDeUnEvento() throws Exception {
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'musica'", Long.class);
        LocalDate fecha = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(20);
        Map<String, Object> datos = new HashMap<>(Map.of("municipioId", municipio, "categoriaId", categoria, "titulo", "Prueba agenda " + sufijo,
                "fechaInicio", fecha.toString(), "horaInicio", "19:00", "destacado", false));
        JsonNode creado = enviar(post("/api/admin/eventos"), datos, 201);
        long id = creado.get("id").asLong();
        String slug = creado.get("slug").asText();
        assertThat(slug).endsWith("-" + fecha.getYear());
        assertThat(creado.get("estadoPublicacion").asText()).isEqualTo("BORRADOR");
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(status().isNotFound());

        enviar(post("/api/admin/eventos/" + id + "/publicar"), Map.of(), 400);
        datos.put("fuenteUrl", "https://example.com/agenda-" + sufijo);
        datos.put("fechaConsulta", LocalDate.now(ZoneId.of("Europe/Madrid")).toString());
        datos.put("gratuito", true);
        enviar(put("/api/admin/eventos/" + id), datos, 200);
        enviar(post("/api/admin/eventos/" + id + "/publicar"), Map.of(), 200);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(status().isOk())
                .andExpect(jsonPath("$.terminado").value(false)).andExpect(jsonPath("$.gratuito").value(true));
        mvc.perform(get("/api/eventos?gratis=true&municipio=el-molar&tamano=500")).andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").exists());

        // Publicado: la URL no puede cambiar.
        datos.put("slug", "otro-" + sufijo);
        enviar(put("/api/admin/eventos/" + id), datos, 409);
        datos.remove("slug");

        enviar(put("/api/admin/eventos/" + id + "/estado"), Map.of("estado", "CANCELADO", "nota", "Suspendido por la organización"), 200);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(jsonPath("$.estadoEvento").value("CANCELADO"));
        enviar(put("/api/admin/eventos/" + id + "/estado"), Map.of("estado", "REPROGRAMADO", "fechaInicio", fecha.plusDays(7).toString()), 200);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(jsonPath("$.fechaInicioAnterior").value(fecha.toString()));

        mvc.perform(delete("/api/admin/eventos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select estado_publicacion from evento where id = ?", String.class, id)).isEqualTo("BORRADOR");
        assertThat(jdbc.queryForObject("select count(*) from auditoria_administracion where entidad = 'EVENTO' and entidad_id = ?", Integer.class, id)).isGreaterThanOrEqualTo(6);
    }

    @Test
    void laApiPublicaDeAgendaEsDeSoloLectura() throws Exception {
        mvc.perform(post("/api/eventos").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/eventos?periodo=inventado")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/eventos/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(17));
    }
}
