package es.localia.plataforma;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

// Reproduce la actualización real de producción: base en V5 con datos de uso, y migración hasta la última versión.
@Testcontainers
class MigracionActualizacionIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    // Configura Flyway como Spring Boot (mismas ubicaciones) hasta la versión indicada; null significa la última.
    private Flyway flyway(String objetivo) {
        var configuracion = Flyway.configure().dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration");
        if (objetivo != null) configuracion.target(objetivo);
        return configuracion.load();
    }

    // Comprueba que V6+ se aplican sobre V5 sin perder solicitudes ni alterar datos publicados, y que repetirlas no duplica nada.
    @Test
    void actualizaDesdeV5ConservandoDatosYEsIdempotente() throws Exception {
        flyway("5").migrate();
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        jdbc.update("""
                INSERT INTO solicitud_comercio (nombre_negocio, persona_contacto, email, telefono, categoria, direccion,
                    descripcion, consentimiento_privacidad, version_privacidad)
                VALUES ('Negocio de prueba', 'Persona', 'prueba@example.com', '600000000', 'Tiendas', 'Calle 1',
                    'Solicitud previa a la actualización', TRUE, '2026-09-15')""");
        List<Map<String, Object>> antes = jdbc.queryForList(
                "SELECT slug, nombre, telefono, direccion FROM comercio ORDER BY slug");

        var resultado = flyway(null).migrate();
        assertThat(resultado.success, is(true));
        assertThat(Integer.parseInt(resultado.targetSchemaVersion), greaterThanOrEqualTo(11));
        flyway(null).validate();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM solicitud_comercio", Integer.class), is(1));
        assertThat(jdbc.queryForList("SELECT slug, nombre, telefono, direccion FROM comercio WHERE id <= "
                + "(SELECT max(id) FROM comercio WHERE slug IN ('bm-urban-el-molar', 'supermercado-dia-el-molar')) ORDER BY slug"),
                is(antes));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comercio WHERE NOT demo", Integer.class), is(81));

        String conteo = """
                SELECT (SELECT count(*) FROM comercio) || '/' || (SELECT count(*) FROM fuente_comercio) || '/'
                    || (SELECT count(*) FROM horario_comercio) || '/' || (SELECT count(*) FROM candidato_imagen)""";
        String trasMigrar = jdbc.queryForObject(conteo, String.class);
        for (String script : new String[]{"V8__comercios_el_molar_ampliacion_2026_12.sql", "V11__horarios_verificados_el_molar_2026_12.sql"}) {
            String sql = new ClassPathResource("db/migration/" + script).getContentAsString(StandardCharsets.UTF_8);
            jdbc.execute(sql);
        }
        assertThat(jdbc.queryForObject(conteo, String.class), is(trasMigrar));
        assertThat(flyway(null).migrate().migrationsExecuted, is(0));
    }

    // Ensayo de la fase 4 sobre el estado real de producción (V11): conserva datos, amplía restricciones sin romper filas
    // existentes, crea los municipios nuevos inactivos y es idempotente.
    @Test
    void actualizaDesdeV11ProduccionConservandoDatos() throws Exception {
        try (var limpio = new PostgreSQLContainer<>("postgres:17-alpine")) {
            limpio.start();
            var configuracion = Flyway.configure().dataSource(limpio.getJdbcUrl(), limpio.getUsername(), limpio.getPassword())
                    .locations("classpath:db/migration");
            configuracion.target("11").load().migrate();
            var jdbc = new JdbcTemplate(new DriverManagerDataSource(limpio.getJdbcUrl(), limpio.getUsername(), limpio.getPassword()));
            jdbc.update("""
                    INSERT INTO solicitud_comercio (nombre_negocio, persona_contacto, email, telefono, categoria, direccion,
                        descripcion, consentimiento_privacidad, version_privacidad, estado)
                    VALUES ('Negocio de prueba', 'Persona', 'prueba@example.com', '600000000', 'Tiendas', 'Calle 1',
                        'Solicitud previa', TRUE, '2026-09-15', 'RECHAZADA')""");
            List<Map<String, Object>> antes = jdbc.queryForList("SELECT id, slug, nombre, activo, verificado, telefono FROM comercio ORDER BY id");
            String imagenes = "SELECT count(*) || '/' || count(*) FILTER (WHERE estado_permiso <> 'ILUSTRACION') FROM imagen_comercio";
            String imagenesAntes = jdbc.queryForObject(imagenes, String.class);

            var resultado = Flyway.configure().dataSource(limpio.getJdbcUrl(), limpio.getUsername(), limpio.getPassword())
                    .locations("classpath:db/migration").load().migrate();
            assertThat(resultado.success, is(true));

            assertThat(jdbc.queryForList("SELECT id, slug, nombre, activo, verificado, telefono FROM comercio ORDER BY id"), is(antes));
            assertThat(jdbc.queryForObject(imagenes, String.class), is(imagenesAntes));
            assertThat(jdbc.queryForObject("SELECT estado FROM solicitud_comercio", String.class), is("RECHAZADA"));
            // Los nuevos estados de moderación se aceptan y los inventados se siguen rechazando.
            jdbc.update("UPDATE solicitud_comercio SET estado = 'ARCHIVADA'");
            org.junit.jupiter.api.Assertions.assertThrows(Exception.class, () -> jdbc.update("UPDATE solicitud_comercio SET estado = 'OTRO'"));
            // V14: 12 municipios del norte, V20: 39 de la Sierra Norte y vecinos y V21: El Boalo, todos inactivos salvo el que ya lo estaba.
            assertThat(jdbc.queryForObject("SELECT count(*) FROM municipio", Integer.class), is(52));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM municipio WHERE activo", Integer.class), is(1));
            assertThat(jdbc.queryForObject("SELECT web_oficial FROM municipio WHERE slug = 'el-vellon'", String.class), is(nullValue()));
            assertThat(jdbc.queryForObject("SELECT latitud IS NOT NULL FROM municipio WHERE slug = 'el-molar'", Boolean.class), is(true));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM subcategoria", Integer.class), greaterThan(0));
            // V15: taxonomía de la agenda sin ningún evento sembrado.
            assertThat(jdbc.queryForObject("SELECT count(*) FROM categoria_evento", Integer.class), is(17));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM evento", Integer.class), is(0));
            // V16: 35 fuentes investigadas, V19: el RSS de actividades de La Cabrera, V20: 39 fuentes de los municipios nuevos, V21: 9
            // deportivas y V26: 10 federaciones de carreras verificadas; ninguna con ingesta ni publicación automática.
            assertThat(jdbc.queryForObject("SELECT count(*) FROM fuente_evento", Integer.class), is(94));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM fuente_evento WHERE vertical = 'CARRERAS'", Integer.class), is(10));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM fuente_evento WHERE ingesta_habilitada OR publicacion_automatica", Integer.class), is(0));
            // V17: analítica y campañas nacen vacías (no se generan visitas ni promociones).
            assertThat(jdbc.queryForObject("SELECT count(*) FROM metrica_diaria", Integer.class), is(0));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM campana_promocion", Integer.class), is(0));
            // V18: columnas de clasificación nulas (nada se clasifica ni se inventa al migrar) y valores fuera de la lista rechazados.
            assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name = 'candidato_evento' "
                    + "AND column_name IN ('clasificacion', 'motivo_clasificacion', 'municipio_sugerido_id', 'categoria_sugerida_id', "
                    + "'fecha_detectada', 'fecha_publicacion_origen', 'estrategia_extraccion', 'fragmento_evidencia') AND is_nullable = 'YES'",
                    Integer.class), is(8));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM candidato_evento WHERE clasificacion IS NOT NULL", Integer.class), is(0));
            String insercion = "INSERT INTO candidato_evento (origen, fuente_id, huella, titulo, clasificacion) "
                    + "VALUES ('INGESTA', (SELECT min(id) FROM fuente_evento), repeat(?, 64), 'Candidato ficticio de prueba', ?)";
            assertThat(jdbc.update(insercion, "a", "PROXIMO_EVENTO"), is(1));
            org.junit.jupiter.api.Assertions.assertThrows(Exception.class, () -> jdbc.update(insercion, "b", "INVENTADA"));
            jdbc.update("DELETE FROM candidato_evento");
            // Ningún negocio en papelera puede seguir publicado.
            org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                    () -> jdbc.update("UPDATE comercio SET eliminado_en = now() WHERE id = (SELECT min(id) FROM comercio)"));

            // V14, V20, V21 y las inserciones de V26 son idempotentes: repetirlas no duplica municipios ni fuentes.
            for (String migracion : new String[] {"V14__municipios_norte_de_madrid.sql", "V20__expansion_sierra_norte.sql", "V21__fuentes_deportivas.sql"}) {
                jdbc.execute(new ClassPathResource("db/migration/" + migracion).getContentAsString(StandardCharsets.UTF_8));
            }
            String v26 = new ClassPathResource("db/migration/V26__fuentes_de_carreras.sql").getContentAsString(StandardCharsets.UTF_8);
            jdbc.execute(v26.substring(v26.indexOf("INSERT INTO fuente_evento")));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM municipio", Integer.class), is(52));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM fuente_evento", Integer.class), is(94));
        }
    }
}
