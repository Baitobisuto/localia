package es.localia.plataforma;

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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Medición agregada contra PostgreSQL: contador diario sin datos personales, separación del tráfico de prueba,
// validación de entrada, campañas etiquetadas y secciones de descubrimiento.
class AnaliticaIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;
    private String admin;

    @BeforeEach
    void prepararSesion() throws Exception {
        String usuario = "analitica-" + UUID.randomUUID().toString().substring(0, 6);
        String inicial = autenticacion.crearAdministrador(usuario, "Analítica de prueba");
        admin = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("usuario", usuario, "contrasena", inicial)))).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("actual", inicial, "nueva", "Clave-de-analitica-2027")))).andExpect(status().isNoContent());
    }

    @Test
    void cuentaSinDatosPersonalesYSeparaElTraficoDePrueba() throws Exception {
        long comercio = jdbc.queryForObject("select min(id) from comercio where activo", Long.class);
        String cuerpo = json.writeValueAsString(Map.of("tipo", "CLIC_LLAMAR", "comercioId", comercio, "origen", "whatsapp"));
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/analitica/eventos").contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isNoContent());
        }
        // Sin ANALITICA_PRODUCCION=true todo es tráfico de prueba, agregado en una sola fila.
        assertThat(jdbc.queryForObject("select total from metrica_diaria where tipo = 'CLIC_LLAMAR' and comercio_id = ? and origen = 'whatsapp' and prueba",
                Integer.class, comercio)).isGreaterThanOrEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from metrica_diaria where not prueba", Integer.class)).isZero();
        // Ninguna columna puede guardar IP, agente de usuario, ruta o texto buscado.
        assertThat(jdbc.queryForList("select column_name from information_schema.columns where table_name = 'metrica_diaria'", String.class))
                .containsExactlyInAnyOrder("id", "fecha", "tipo", "comercio_id", "evento_id", "municipio_id", "categoria_id", "campana_id", "origen", "prueba", "total");

        String hoy = LocalDate.now(ZoneId.of("Europe/Madrid")).toString();
        mvc.perform(get("/api/admin/analitica").param("desde", hoy).param("hasta", hoy).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalesPorTipo.CLIC_LLAMAR").doesNotExist());
        mvc.perform(get("/api/admin/analitica").param("desde", hoy).param("hasta", hoy).param("incluirPrueba", "true").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.totalesPorTipo.CLIC_LLAMAR").isNumber());
        mvc.perform(get("/api/admin/analitica").param("desde", hoy).param("hasta", hoy)).andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaTextoLibreYignoraObjetivosInexistentes() throws Exception {
        mvc.perform(post("/api/analitica/eventos").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tipo", "BUSQUEDA", "categoria", "texto libre con espacios")))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/analitica/eventos").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tipo", "INVENTADO")))).andExpect(status().isBadRequest());
        int antes = jdbc.queryForObject("select count(*) from metrica_diaria", Integer.class);
        mvc.perform(post("/api/analitica/eventos").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tipo", "VISTA_COMERCIO", "comercioId", 999999999)))).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from metrica_diaria", Integer.class)).isEqualTo(antes);
    }

    @Test
    void campanaVigenteSeMuestraEtiquetadaYSeExcluyeDeLoPopular() throws Exception {
        long comercio = jdbc.queryForObject("select min(id) from comercio where activo", Long.class);
        String hoy = LocalDate.now(ZoneId.of("Europe/Madrid")).toString();
        Map<String, Object> campana = new HashMap<>(Map.of("nombre", "Campaña de prueba", "tipo", "PROMOCION", "comercioId", comercio, "ubicacion", "INICIO",
                "prioridad", 60, "fechaInicio", hoy, "fechaFin", hoy, "activa", true));
        long id = json.readTree(mvc.perform(post("/api/admin/campanas").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(campana))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/promociones").param("ubicacion", "INICIO")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.campanaId == " + id + ")].etiqueta").value("Promocionado"));
        mvc.perform(get("/api/descubrir")).andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios[?(@.id == " + comercio + ")]").isEmpty());
        // Pausada: desaparece de inmediato.
        campana.put("activa", false);
        mvc.perform(put("/api/admin/campanas/" + id).header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(campana))).andExpect(status().isOk());
        mvc.perform(get("/api/promociones").param("ubicacion", "INICIO")).andExpect(jsonPath("$[?(@.campanaId == " + id + ")]").isEmpty());
        // Sin objetivo o con dos objetivos: rechazada.
        campana.put("eventoId", 1);
        mvc.perform(post("/api/admin/campanas").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(campana))).andExpect(status().isBadRequest());
    }
}
