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

    // Fase final: operaciones masivas de fuentes con validación, clasificación determinista (Bustarviejo/Torrejón de Ardoz
    // como patrón, con datos ficticios), filtros de la bandeja, rechazo masivo y aprobación masiva solo a borrador.
    @Test
    void operacionesMasivasClasificacionYAprobacionMasivaABorrador() throws Exception {
        String candidatos = credencial("CANDIDATOS");
        long molarRss = jdbc.queryForObject("select min(id) from fuente_evento where municipio_id = (select id from municipio where slug = 'el-molar') and estrategia = 'RSS'", Long.class);
        long mirafloresRss = jdbc.queryForObject("select id from fuente_evento where url_feed = 'https://www.mirafloresdelasierra.es/feed/'", Long.class);
        long vellon = jdbc.queryForObject("select id from fuente_evento where url = 'https://elvellon.es/'", Long.class);

        // Habilitar en bloque: El Molar sí; Miraflores (RIESGO anotado) y El Vellón (manual, TLS) no; id inexistente informado.
        JsonNode masivo = json.readTree(mvc.perform(post("/api/admin/fuentes/masivo").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("ids", List.of(molarRss, mirafloresRss, vellon, 999999L), "accion", "HABILITAR_INGESTA"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(masivo.get("correctos").asInt()).isEqualTo(1);
        assertThat(masivo.get("fallidos").asInt()).isEqualTo(3);
        assertThat(jdbc.queryForObject("select ingesta_habilitada from fuente_evento where id = ?", Boolean.class, mirafloresRss)).isFalse();
        assertThat(jdbc.queryForObject("select count(*) from auditoria_administracion where entidad = 'FUENTE_EVENTO' and entidad_id = ? and detalle like '%operación masiva%'",
                Integer.class, molarRss)).isPositive();
        // Más de 100 ids: rechazado por validación.
        mvc.perform(post("/api/admin/fuentes/masivo").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("ids", java.util.stream.LongStream.rangeClosed(1, 101).boxed().toList(), "accion", "DESHABILITAR_INGESTA"))))
                .andExpect(status().isBadRequest());

        LocalDate fecha = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(12);
        var lote = Map.of("fuenteId", molarRss, "candidatos", List.of(
                Map.of("idExterno", "fuera-" + sufijo, "titulo", "Excursión a Torrejón de Ardoz " + sufijo, "fechaInicio", fecha.toString(),
                        "url", "https://example.org/fuera-" + sufijo),
                Map.of("idExterno", "concierto-" + sufijo, "titulo", "Concierto de ejemplo " + sufijo, "fechaInicio", fecha.toString(),
                        "lugar", "Plaza de ejemplo", "url", "https://example.org/concierto-" + sufijo),
                Map.of("idExterno", "pleno-" + sufijo, "titulo", "Pleno ordinario " + sufijo, "url", "https://example.org/pleno-" + sufijo)));
        mvc.perform(post("/api/ingesta/candidatos").header("Authorization", "Bearer " + candidatos).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(lote))).andExpect(status().isOk()).andExpect(jsonPath("$.nuevos").value(3));

        // La excursión fuera del área no hereda el municipio de la fuente.
        assertThat(jdbc.queryForObject("select clasificacion from candidato_evento where id_externo = ?", String.class, "fuera-" + sufijo)).isEqualTo("FUERA_DE_AREA");
        assertThat(jdbc.queryForObject("select municipio_id from candidato_evento where id_externo = ?", Long.class, "fuera-" + sufijo)).isNull();
        assertThat(jdbc.queryForObject("select clasificacion from candidato_evento where id_externo = ?", String.class, "pleno-" + sufijo)).isEqualTo("AVISO_ADMINISTRATIVO");

        // Filtros de la bandeja y DTO con sugerencias y evidencia separadas.
        mvc.perform(get("/api/admin/candidatos?q=" + sufijo + "&clasificacion=PROXIMO_EVENTO&fuenteId=" + molarRss).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].sugerencias.categoriaSugerida").value("Música y conciertos"))
                .andExpect(jsonPath("$.elementos[0].evidencia.estrategia").value("LOTE_N8N"));
        mvc.perform(get("/api/admin/candidatos?q=" + sufijo + "&falta=MUNICIPIO").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.total").value(1));

        long fuera = jdbc.queryForObject("select id from candidato_evento where id_externo = ?", Long.class, "fuera-" + sufijo);
        long concierto = jdbc.queryForObject("select id from candidato_evento where id_externo = ?", Long.class, "concierto-" + sufijo);
        long pleno = jdbc.queryForObject("select id from candidato_evento where id_externo = ?", Long.class, "pleno-" + sufijo);

        // Aprobación masiva: sin confirmación, 400; con ella solo el concierto pasa y queda como BORRADOR.
        mvc.perform(post("/api/admin/candidatos/aprobacion-masiva").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("ids", List.of(concierto), "confirmacion", false)))).andExpect(status().isBadRequest());
        JsonNode aprobacion = json.readTree(mvc.perform(post("/api/admin/candidatos/aprobacion-masiva").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("ids", List.of(concierto, fuera), "confirmacion", true))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(aprobacion.get("correctos").asInt()).isEqualTo(1);
        long evento = aprobacion.get("resultados").get(0).get("eventoId").asLong();
        assertThat(jdbc.queryForObject("select estado_publicacion from evento where id = ?", String.class, evento)).isEqualTo("BORRADOR");
        assertThat(jdbc.queryForObject("select estado from candidato_evento where id = ?", String.class, fuera)).isEqualTo("PENDIENTE");

        // Rechazo masivo con motivo; el aprobado no se puede rechazar.
        JsonNode rechazo = json.readTree(mvc.perform(post("/api/admin/candidatos/rechazo-masivo").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("ids", List.of(fuera, pleno, concierto), "motivo", "Fuera del ámbito o aviso"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(rechazo.get("correctos").asInt()).isEqualTo(2);
        assertThat(jdbc.queryForObject("select motivo_revision from candidato_evento where id = ?", String.class, pleno)).isEqualTo("Fuera del ámbito o aviso");

        // Historial y ficha de la fuente: origen legible sin secretos, búsqueda paginada.
        mvc.perform(get("/api/admin/fuentes/" + molarRss).header("Authorization", "Bearer " + admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fuente.estadoIngesta").value("HABILITADA"))
                .andExpect(jsonPath("$.ejecuciones.elementos[0].origenTipo").value("AUTOMATIZACION"))
                .andExpect(jsonPath("$.ejecuciones.elementos[0].origenLegible").value("Automatización (n8n)"));
        mvc.perform(get("/api/admin/fuentes/busqueda?ingesta=true&estrategia=RSS&q=molar").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.elementos[0].id").value(molarRss));
        mvc.perform(get("/api/admin/fuentes/busqueda?resultado=NUNCA").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
        mvc.perform(post("/api/admin/candidatos/reclasificar").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());

        mvc.perform(post("/api/admin/fuentes/masivo").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("ids", List.of(molarRss), "accion", "DESHABILITAR_INGESTA")))).andExpect(jsonPath("$.correctos").value(1));
    }

    // Revisión de seguridad final: dos aprobaciones simultáneas del mismo candidato (doble envío, dos pestañas o dos
    // administradores) crean un único borrador; la segunda encuentra el candidato ya aprobado (409). Pendiente de ejecutar
    // con Docker.
    @Test
    void aprobacionesSimultaneasDelMismoCandidatoCreanUnSoloBorrador() throws Exception {
        String candidatos = credencial("CANDIDATOS");
        long fuente = jdbc.queryForObject("select min(id) from fuente_evento where municipio_id = (select id from municipio where slug = 'el-molar') and estrategia = 'RSS'", Long.class);
        String titulo = "Concierto simultaneo " + sufijo;
        jdbc.update("update fuente_evento set ingesta_habilitada = true where id = ?", fuente);
        try {
            var lote = Map.of("fuenteId", fuente, "candidatos", List.of(Map.of("idExterno", "doble-" + sufijo, "titulo", titulo,
                    "fechaInicio", LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(20).toString(), "lugar", "Plaza", "url", "https://example.org/doble-" + sufijo)));
            mvc.perform(post("/api/ingesta/candidatos").header("Authorization", "Bearer " + candidatos).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(lote))).andExpect(status().isOk()).andExpect(jsonPath("$.nuevos").value(1));
        } finally {
            jdbc.update("update fuente_evento set ingesta_habilitada = false where id = ?", fuente);
        }
        long candidato = jdbc.queryForObject("select id from candidato_evento where id_externo = ?", Long.class, "doble-" + sufijo);
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'otros'", Long.class);
        String cuerpo = json.writeValueAsString(Map.of("municipioId", municipio, "categoriaId", categoria));

        var salida = new java.util.concurrent.CountDownLatch(1);
        var hilos = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            List<java.util.concurrent.Future<Integer>> estados = new java.util.ArrayList<>();
            for (int i = 0; i < 2; i++) {
                estados.add(hilos.submit(() -> {
                    salida.await();
                    return mvc.perform(post("/api/admin/candidatos/" + candidato + "/aprobar").header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andReturn().getResponse().getStatus();
                }));
            }
            salida.countDown();
            List<Integer> resultado = new java.util.ArrayList<>();
            for (var f : estados) resultado.add(f.get(30, java.util.concurrent.TimeUnit.SECONDS));
            assertThat(resultado).containsExactlyInAnyOrder(200, 409);
        } finally {
            hilos.shutdownNow();
        }
        assertThat(jdbc.queryForObject("select count(*) from evento where titulo = ?", Integer.class, titulo)).isEqualTo(1);
    }
}
