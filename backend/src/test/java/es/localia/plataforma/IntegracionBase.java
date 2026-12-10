package es.localia.plataforma;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

// Base de los tests de integración de la fase 4: un PostgreSQL 17 efímero compartido por todas las clases que la extienden,
// migrado desde cero con Flyway (V1 → última) y con validación de Hibernate activa. Nunca usa bases reales.
@SpringBootTest(properties = {"localia.media.directorio=${java.io.tmpdir}/proximolar-media-test"})
@AutoConfigureMockMvc
public abstract class IntegracionBase {
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    static { POSTGRES.start(); }

    // Conecta el contexto al contenedor compartido usando solo las migraciones de producción.
    @DynamicPropertySource
    static void configurarBaseDatos(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
    }
}
