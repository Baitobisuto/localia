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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Ingesta real contra PostgreSQL sin red: ámbitos de credencial, fuente sin ingesta habilitada, lote de candidatos con
// deduplicación, aprobación como borrador (nunca publicado) y envío público pendiente. Datos ficticios con sufijo aleatorio.
class IngestaIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;
    private String admin;
    private String sufijo;

    @BeforeEach
    void prepararSesion() throws Exception {
        sufijo = UUID.randomUUID().toString().substring(0, 6);
        String usuario = "ingesta-" + sufijo;
        String inicial = autenticacion.crearAdministrador(usuario, "Ingesta de prueba");
        admin = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("usuario", usuario, "contrasena", inicial)))).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("actual", inicial, "nueva", "Clave-de-ingesta-2027")))).andExpect(status().isNoContent());
    }

    private String credencial(String... ambitos) throws Exception {
        return json.readTree(mvc.perform(post("/api/admin/credenciales-ingesta").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("nombre", "n8n-" + sufijo + "-" + ambitos[0].toLowerCase(), "ambitos", List.of(ambitos)))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void loteDeCandidatosConAmbitosDeduplicacionYAprobacionComoBorrador() throws Exception {
        String informes = credencial("LEER_INFORMES");
        String candidatos = credencial("CANDIDATOS");
        long fuente = jdbc.queryForObject("select min(id) from fuente_evento where municipio_id = (select id from municipio where slug = 'el-molar') and estrategia = 'RSS'", Long.class);
        LocalDate fecha = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(15);
        var lote = Map.of("fuenteId", fuente, "candidatos", List.of(
                Map.of("idExterno", "p-" + sufijo, "titulo", "Prueba ingesta " + sufijo, "fechaInicio", fecha.toString(), "horaInicio", "18:00",
                        "lugar", "Plaza", "url", "https://example.org/" + sufijo),
                Map.of("titulo", "Pasado " + sufijo, "fechaInicio", "2020-01-01")));

        // Ámbito equivocado y credencial de administrador: rechazados.
        mvc.perform(get("/api/ingesta/fuentes").header("Authorization", "Bearer " + informes)).andExpect(status().isForbidden());
        mvc.perform(get("/api/ingesta/fuentes").header("Authorization", "Bearer " + admin)).andExpect(status().isUnauthorized());
        // La fuente nace sin ingesta habilitada.
        mvc.perform(post("/api/ingesta/candidatos").header("Authorization", "Bearer " + candidatos).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(lote))).andExpect(status().isConflict());

        jdbc.update("update fuente_evento set ingesta_habilitada = true where id = ?", fuente);
        mvc.perform(post("/api/ingesta/candidatos").header("Authorization", "Bearer " + candidatos).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(lote))).andExpect(status().isOk())
                .andExpect(jsonPath("$.nuevos").value(1)).andExpect(jsonPath("$.descartados").value(1)).andExpect(jsonPath("$.publicados").value(0));
        mvc.perform(post("/api/ingesta/candidatos").header("Authorization", "Bearer " + candidatos).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(lote))).andExpect(jsonPath("$.duplicados").value(1)).andExpect(jsonPath("$.nuevos").value(0));

        long candidato = jdbc.queryForObject("select id from candidato_evento where id_externo = ?", Long.class, "p-" + sufijo);
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'otros'", Long.class);
        JsonNode evento = json.readTree(mvc.perform(post("/api/admin/candidatos/" + candidato + "/aprobar").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("municipioId", municipio, "categoriaId", categoria))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(evento.get("estadoPublicacion").asText()).isEqualTo("BORRADOR");
        assertThat(evento.get("origen").asText()).isEqualTo("INGESTA");
        assertThat(jdbc.queryForObject("select estado from candidato_evento where id = ?", String.class, candidato)).isEqualTo("APROBADO");

        mvc.perform(get("/api/ingesta/informes/calidad").header("Authorization", "Bearer " + informes)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fuentesConIngesta").isNumber());
        jdbc.update("update fuente_evento set ingesta_habilitada = false where id = ?", fuente);
    }

    @Test
    void envioPublicoQuedaPendienteYNoSePublica() throws Exception {
        LocalDate fecha = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(30);
        var envio = Map.of("titulo", "Taller de prueba " + sufijo, "municipio", "el-molar", "fechaInicio", fecha.toString(), "lugar", "Casa de cultura",
                "descripcion", "Descripción del taller de prueba", "personaContacto", "Persona", "email", "prueba@example.com", "consentimientoPrivacidad", true);
        mvc.perform(post("/api/solicitudes-evento").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(envio))).andExpect(status().isAccepted());
        assertThat(jdbc.queryForObject("select estado from candidato_evento where titulo = ?", String.class, "Taller de prueba " + sufijo)).isEqualTo("PENDIENTE");
        assertThat(jdbc.queryForObject("select count(*) from evento where titulo = ?", Integer.class, "Taller de prueba " + sufijo)).isZero();
        // Municipio inactivo o inventado: rechazado.
        var otro = new java.util.HashMap<>(envio);
        otro.put("municipio", "bustarviejo");
        mvc.perform(post("/api/solicitudes-evento").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(otro))).andExpect(status().isBadRequest());
    }
}
