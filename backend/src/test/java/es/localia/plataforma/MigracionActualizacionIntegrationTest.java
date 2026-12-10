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
        assertThat(resultado.targetSchemaVersion, is("11"));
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
}
