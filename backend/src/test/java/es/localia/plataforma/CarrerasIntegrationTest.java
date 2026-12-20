package es.localia.plataforma;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.localia.plataforma.service.AutenticacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Vertical de carreras contra PostgreSQL: geografía oficial de V22, capa de carrera desde el panel (idempotente y con ids
// de recorrido estables), API pública (búsqueda, ficha, comparador) e idempotencia de V23. Datos de prueba ficticios.
class CarrerasIntegrationTest extends IntegracionBase {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AutenticacionService autenticacion;
    @Autowired es.localia.plataforma.service.EntregaRecordatorios entregaRecordatorios;
    @Autowired es.localia.plataforma.service.RecordatorioService recordatorios;
    private String token;
    private String sufijo;

    @BeforeEach
    void prepararSesion() throws Exception {
        sufijo = UUID.randomUUID().toString().substring(0, 6);
        String usuario = "carreras-" + sufijo;
        String inicial = autenticacion.crearAdministrador(usuario, "Carreras de prueba");
        token = json.readTree(mvc.perform(post("/api/admin/sesion").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("usuario", usuario, "contrasena", inicial)))).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put("/api/admin/sesion/contrasena").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("actual", inicial, "nueva", "Clave-de-carreras-2027")))).andExpect(status().isNoContent());
    }

    private JsonNode enviar(MockHttpServletRequestBuilder peticion, Object cuerpo, int estado) throws Exception {
        String r = mvc.perform(peticion.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo)))
                .andExpect(status().is(estado)).andReturn().getResponse().getContentAsString();
        return r.isEmpty() ? null : json.readTree(r);
    }

    @Test
    void geografiaOficialSembrada() {
        assertThat(jdbc.queryForObject("select count(*) from comunidad_autonoma", Integer.class)).isEqualTo(19);
        assertThat(jdbc.queryForObject("select count(*) from provincia", Integer.class)).isEqualTo(52);
        assertThat(jdbc.queryForObject("select codigo_ine from municipio where slug = 'el-molar'", String.class)).isEqualTo("28086");
        assertThat(jdbc.queryForObject("select zona_horaria from provincia where slug = 'las-palmas'", String.class)).isEqualTo("Atlantic/Canary");
        assertThat(jdbc.queryForObject("select count(*) from municipio where provincia_id is null and codigo_ine is not null", Integer.class)).isZero();
    }

    @Test
    void capaDeCarreraDesdeElPanelYApiPublica() throws Exception {
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'deporte'", Long.class);
        LocalDate hoy = LocalDate.now(ZoneId.of("Europe/Madrid"));
        LocalDate fecha = hoy.plusDays(25);
        Map<String, Object> evento = new HashMap<>(Map.of("municipioId", municipio, "categoriaId", categoria, "titulo", "Prueba deportiva ficticia " + sufijo,
                "fechaInicio", fecha.toString(), "horaInicio", "10:00", "destacado", false, "fuenteUrl", "https://example.com/carrera-" + sufijo,
                "fechaConsulta", hoy.toString()));
        JsonNode creado = enviar(post("/api/admin/eventos"), evento, 201);
        long id = creado.get("id").asLong();
        String slug = creado.get("slug").asText();
        enviar(post("/api/admin/eventos/" + id + "/publicar"), Map.of(), 200);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isNotFound());

        Map<String, Object> capa = new HashMap<>(Map.of("disciplina", "ASFALTO", "estadoInscripcion", "DESCONOCIDO", "fechaConfirmada", true,
                "fuenteUrl", "https://example.com/reglamento-" + sufijo, "fechaVerificacion", hoy.toString(),
                "recorridos", List.of(Map.of("nombre", "10K", "orden", 1, "modalidad", "CARRERA", "distanciaM", 10000, "precioMin", 12),
                        Map.of("nombre", "Marcha", "orden", 2, "modalidad", "MARCHA"))));
        JsonNode guardada = enviar(put("/api/admin/eventos/" + id + "/carrera"), capa, 200);
        long idRecorrido = guardada.get("recorridos").get(0).get("id").asLong();
        // Repetir la misma entrada no duplica ni cambia el id del recorrido (UID de calendario estable).
        JsonNode repetida = enviar(put("/api/admin/eventos/" + id + "/carrera"), capa, 200);
        assertThat(repetida.get("recorridos")).hasSize(2);
        assertThat(repetida.get("recorridos").get(0).get("id").asLong()).isEqualTo(idRecorrido);
        // Sin sesión no se puede escribir.
        mvc.perform(put("/api/admin/eventos/" + id + "/carrera").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(capa)))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/carreras?provincia=madrid&distancia=10k&tamano=100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')].comunidad.slug").value("madrid"));
        mvc.perform(get("/api/carreras?origen=el-molar&radio=25&tamano=100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')].ubicacionAproximada").value(true));
        mvc.perform(get("/api/carreras?provincia=guadalajara")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/carreras?radio=33&origen=el-molar")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isOk())
                .andExpect(jsonPath("$.recorridos[1].modalidad").value("MARCHA")).andExpect(jsonPath("$.zonaHoraria").value("Europe/Madrid"));
        mvc.perform(get("/api/carreras/comparar?recorridos=" + idRecorrido)).andExpect(status().isOk()).andExpect(jsonPath("$[0].eventoId").value(id));
        mvc.perform(get("/api/carreras/indice")).andExpect(status().isOk()).andExpect(jsonPath("$.comunidades.length()").value(19));

        // Quitar un recorrido lo elimina; retirar la capa deja el evento en la agenda.
        capa.put("recorridos", List.of(Map.of("nombre", "10K", "orden", 1, "modalidad", "CARRERA", "distanciaM", 10000)));
        assertThat(enviar(put("/api/admin/eventos/" + id + "/carrera"), capa, 200).get("recorridos")).hasSize(1);
        enviar(delete("/api/admin/eventos/" + id + "/carrera"), Map.of(), 204);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug)).andExpect(status().isOk());
    }

    @Test
    void unaSanSilvestreSinDistanciaPublicadaApareceComoCarreraYLaExclusionEditorialLaRetira() throws Exception {
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'deporte'", Long.class);
        LocalDate hoy = LocalDate.now(ZoneId.of("Europe/Madrid"));
        Map<String, Object> evento = new HashMap<>(Map.of("municipioId", municipio, "categoriaId", categoria, "titulo", "San Silvestre de prueba " + sufijo,
                "fechaInicio", hoy.plusDays(9).toString(), "horaInicio", "11:00", "destacado", false, "fuenteUrl", "https://example.com/ss-" + sufijo,
                "fechaConsulta", hoy.toString()));
        JsonNode creado = enviar(post("/api/admin/eventos"), evento, 201);
        long id = creado.get("id").asLong();
        String slug = creado.get("slug").asText();
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isNotFound());
        enviar(post("/api/admin/eventos/" + id + "/publicar"), Map.of(), 200);

        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isOk())
                .andExpect(jsonPath("$.datosRevisados").value(false)).andExpect(jsonPath("$.recorridos.length()").value(0))
                .andExpect(jsonPath("$.tematicas[0]").value("san-silvestre"));
        mvc.perform(get("/api/carreras?provincia=madrid&tamano=100")).andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isNotEmpty());
        mvc.perform(get("/api/carreras?origen=el-molar&radio=10&tamano=100")).andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isNotEmpty());
        mvc.perform(get("/api/carreras?tematica=san-silvestre&tamano=100")).andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isNotEmpty());
        mvc.perform(get("/api/carreras?distancia=10k&tamano=100")).andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isEmpty());

        // Recordatorios: sin consentimiento 400; con él 202 y confirmación simulada (nunca un envío real en pruebas).
        String email = "prueba-" + sufijo + "@example.com";
        mvc.perform(post("/api/recordatorios").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(
                Map.of("eventoId", id, "email", email, "tipos", List.of("CARRERA_7D"), "consentimiento", false)))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/recordatorios").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(
                Map.of("eventoId", id, "email", email, "tipos", List.of("CARRERA_7D", "CAMBIO"), "consentimiento", true)))).andExpect(status().isAccepted());
        assertThat(entregaRecordatorios.modo()).isEqualTo("SIMULADO");
        String confirmacion = entregaRecordatorios.simulados().stream().filter(m -> email.equals(m.para())).findFirst().orElseThrow().texto();
        String tokenConfirmacion = confirmacion.replaceAll("(?s).*token=([A-Za-z0-9_-]+).*", "$1");
        mvc.perform(post("/api/recordatorios/confirmar").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("token", tokenConfirmacion))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CONFIRMADA"));
        mvc.perform(post("/api/recordatorios/confirmar").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("token", tokenConfirmacion))))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from suscripcion_recordatorio where evento_id = ? and email is not null", Integer.class, id)).isEqualTo(1);
        // El procesado (desactivado en el planificador) corre contra PostgreSQL real; dos pasadas seguidas no repiten avisos.
        recordatorios.procesar();
        int envios = jdbc.queryForObject("select count(*) from envio_recordatorio", Integer.class);
        recordatorios.procesar();
        assertThat(jdbc.queryForObject("select count(*) from envio_recordatorio", Integer.class)).isEqualTo(envios);

        mvc.perform(get("/api/admin/eventos/" + id + "/carrera").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.situacion").value("DETECTADA")).andExpect(jsonPath("$.carrera.datosRevisados").value(false));
        enviar(put("/api/admin/eventos/" + id + "/carrera/exclusion"), Map.of("motivo", "Prueba: no es una carrera a pie"), 204);
        mvc.perform(get("/api/admin/eventos/" + id + "/carrera").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.situacion").value("EXCLUIDA")).andExpect(jsonPath("$.motivoExclusion").value("Prueba: no es una carrera a pie"));
        mvc.perform(get("/api/carreras?provincia=madrid&tamano=100")).andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isEmpty());
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isNotFound());
        enviar(delete("/api/admin/eventos/" + id + "/carrera/exclusion"), Map.of(), 204);
        mvc.perform(get("/api/municipios/el-molar/eventos/" + slug + "/carrera")).andExpect(status().isOk());
    }

    @Test
    void municipiosOficialesFuentesDeCarrerasYCobertura() throws Exception {
        assertThat(jdbc.queryForObject("select count(*) from municipio_ine", Integer.class)).isEqualTo(8132);
        assertThat(jdbc.queryForObject("select count(*) from municipio m left join municipio_ine i on i.codigo_ine = m.codigo_ine "
                + "where m.codigo_ine is not null and i.codigo_ine is null", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from fuente_evento where vertical = 'CARRERAS' and ingesta_habilitada", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from fuente_evento where vertical = 'CARRERAS'", Integer.class)).isGreaterThanOrEqualTo(10);
        mvc.perform(get("/api/geografia/municipios?q=MOLAR")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigoIne == '28086')].slugPublicado").value("el-molar"));
        mvc.perform(get("/api/geografia/municipios?q=coruna")).andExpect(jsonPath("$[?(@.codigoIne == '15030')].nombre").value("A Coruña"));
        mvc.perform(get("/api/geografia/municipios?q=c")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/admin/carreras/cobertura")).andExpect(status().isUnauthorized());
        // Análisis GPX: solo con sesión de administrador; el fichero no se guarda.
        org.springframework.mock.web.MockMultipartFile gpx = new org.springframework.mock.web.MockMultipartFile("gpx", "r.gpx", "application/gpx+xml",
                "<gpx><trk><trkseg><trkpt lat=\"40\" lon=\"-3\"/><trkpt lat=\"40.01\" lon=\"-3\"/></trkseg></trk></gpx>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/admin/carreras/gpx/analizar").file(gpx)).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/admin/carreras/gpx/analizar").file(gpx).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.distanciaM").value(1112)).andExpect(jsonPath("$.desnivelPositivoM").doesNotExist());
        mvc.perform(get("/api/admin/carreras/cobertura").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.municipiosOficiales").value(8132)).andExpect(jsonPath("$.advertencia").isNotEmpty());
        // Alta guiada: nace inactiva y enlazada; repetirla es un conflicto.
        String codigo = jdbc.queryForObject("select codigo_ine from municipio_ine i where not exists (select 1 from municipio m where m.codigo_ine = i.codigo_ine) "
                + "and i.provincia_id = 19 order by codigo_ine limit 1", String.class);
        JsonNode alta = enviar(post("/api/admin/geografia/municipios/" + codigo), Map.of(), 201);
        assertThat(alta.get("activo").asBoolean()).isFalse();
        assertThat(jdbc.queryForObject("select provincia_id from municipio where codigo_ine = ?", Integer.class, codigo)).isEqualTo(19);
        enviar(post("/api/admin/geografia/municipios/" + codigo), Map.of(), 409);
    }

    @Test
    void v23CompletaSoloEdicionesExistentesYEsIdempotente() throws Exception {
        long municipio = jdbc.queryForObject("select id from municipio where slug = 'el-molar'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'deporte'", Long.class);
        jdbc.update("""
                insert into evento (municipio_id, categoria_evento_id, titulo, slug, fecha_inicio, fin_efectivo, estado_publicacion, fuente_url, fecha_consulta)
                select ?, ?, 'Iberika Trail El Molar', 'iberika-trail-el-molar-2027-prueba', date '2027-11-20', timestamptz '2027-11-20 23:59:59+01', 'BORRADOR',
                       'https://example.com/iberika', date '2026-12-17'
                where not exists (select 1 from evento where titulo = 'Iberika Trail El Molar' and fecha_inicio = date '2027-11-20')""", municipio, categoria);
        String v23 = new ClassPathResource("db/migration/V23__carreras_iberika_trail.sql").getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(v23);
        jdbc.execute(v23);
        Long evento = jdbc.queryForObject("select id from evento where titulo = 'Iberika Trail El Molar' and fecha_inicio = date '2027-11-20'", Long.class);
        assertThat(jdbc.queryForObject("select count(*) from carrera where evento_id = ?", Integer.class, evento)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from recorrido_carrera where evento_id = ?", Integer.class, evento)).isEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from recorrido_carrera where evento_id = ? and distancia_m is not null", Integer.class, evento))
                .as("El Molar 2027 no publica distancias: null, nunca inventadas").isZero();
        assertThat(jdbc.queryForObject("select count(*) from serie_carrera where slug = 'iberika-trail'", Integer.class)).isEqualTo(1);
    }

    @Test
    void municipiosSoloDeCarrerasFueraDeLaGuiaYAgenda() throws Exception {
        // V29: las altas de carreras quedan en el ámbito CARRERAS, enlazadas al INE; los municipios de la guía siguen en GUIA.
        assertThat(jdbc.queryForObject("select count(*) from municipio where ambito = 'CARRERAS' and codigo_ine is not null and provincia_id is not null",
                Integer.class)).isGreaterThanOrEqualTo(9);
        assertThat(jdbc.queryForObject("select ambito from municipio where slug = 'el-molar'", String.class)).isEqualTo("GUIA");
        long madrid = jdbc.queryForObject("select id from municipio where slug = 'madrid' and ambito = 'CARRERAS' and codigo_ine = '28079'", Long.class);
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'deporte'", Long.class);
        ZoneId zona = ZoneId.of("Europe/Madrid");
        LocalDate hoy = LocalDate.now(zona), fecha = hoy.plusDays(30);
        String slug = "carrera-popular-ficticia-" + sufijo;
        boolean activo = jdbc.queryForObject("select activo from municipio where id = ?", Boolean.class, madrid);
        jdbc.update("update municipio set activo = true where id = ?", madrid);
        try {
            jdbc.update("""
                    insert into evento (municipio_id, categoria_evento_id, titulo, slug, fecha_inicio, fin_efectivo, estado_publicacion, fuente_url, fecha_consulta)
                    values (?, ?, ?, ?, ?, ?, 'PUBLICADO', 'https://example.com/carrera-ficticia', ?)""", madrid, categoria, "Carrera popular ficticia " + sufijo,
                    slug, fecha, java.sql.Timestamp.from(fecha.atTime(23, 0).atZone(zona).toInstant()), hoy);
            // Fuera de la guía, la agenda y su resumen; la ficha y /api/carreras sí lo muestran.
            mvc.perform(get("/api/municipios")).andExpect(jsonPath("$[?(@.slug == 'madrid')]").isEmpty());
            mvc.perform(get("/api/eventos?municipio=madrid")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
            mvc.perform(get("/api/municipios/madrid/eventos/" + slug)).andExpect(status().isOk());
            mvc.perform(get("/api/carreras?municipio=madrid&tamano=100")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.elementos[?(@.slug == '" + slug + "')]").isNotEmpty());
            mvc.perform(get("/api/carreras/indice")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.comunidades[?(@.slug == 'madrid')].provincias[0].municipios[?(@.slug == 'madrid')]").isNotEmpty());
        } finally {
            jdbc.update("delete from evento where slug = ?", slug);
            jdbc.update("update municipio set activo = ? where id = ?", activo, madrid);
        }
    }

    @Test
    void v30CompletaSoloEdicionesExistentesYEsIdempotente() throws Exception {
        long categoria = jdbc.queryForObject("select id from categoria_evento where slug = 'deporte'", Long.class);
        jdbc.update("""
                insert into evento (municipio_id, categoria_evento_id, titulo, slug, fecha_inicio, fin_efectivo, estado_publicacion, fuente_url, fecha_consulta)
                select m.id, ?, 'San Silvestre Vallecana Popular', 'san-silvestre-vallecana-popular-2026-prueba', date '2026-12-31',
                       timestamptz '2026-12-31 23:59:59+01', 'BORRADOR', 'https://www.sansilvestrevallecana.com/reglamento_popular.php', date '2026-12-20'
                from municipio m where m.slug = 'madrid'
                  and not exists (select 1 from evento e where e.municipio_id = m.id and e.titulo = 'San Silvestre Vallecana Popular' and e.fecha_inicio = date '2026-12-31')""",
                categoria);
        String v30 = new ClassPathResource("db/migration/V30__carreras_verificadas_2026_12_20.sql").getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(v30);
        jdbc.execute(v30);
        Long evento = jdbc.queryForObject("select e.id from evento e join municipio m on m.id = e.municipio_id where m.slug = 'madrid' "
                + "and e.titulo = 'San Silvestre Vallecana Popular' and e.fecha_inicio = date '2026-12-31'", Long.class);
        assertThat(jdbc.queryForObject("select count(*) from carrera where evento_id = ?", Integer.class, evento)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select disciplina || '|' || san_silvestre || '|' || estado_inscripcion from carrera where evento_id = ?",
                String.class, evento)).isEqualTo("ASFALTO|true|ABIERTA");
        assertThat(jdbc.queryForObject("select count(*) from recorrido_carrera where evento_id = ? and distancia_m = 10000 and hora_salida = time '16:50'",
                Integer.class, evento)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from recorrido_carrera where evento_id = ?", Integer.class, evento)).isEqualTo(1);
    }
}
