package es.localia.plataforma;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@Sql("/datos-test.sql")
class CatalogoIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    // Conecta el contexto real a PostgreSQL vacío para probar Flyway y validación JPA.
    @DynamicPropertySource
    static void configurarBaseDatos(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
    }

    // Comprueba arranque, respuesta pública y exclusión de registros inactivos.
    @Test
    void contextoYListadoFuncionan() throws Exception {
        mvc.perform(get("/api/comercios")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].nombre", not(hasItem("Oculto"))))
                .andExpect(jsonPath("$[?(@.slug == 'cafe-prueba')].horarios[0].diaSemana", contains(1)))
                .andExpect(jsonPath("$[?(@.slug == 'cafe-prueba')].fechaAlta", hasSize(1)));
        mvc.perform(get("/api/municipios")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(12)));
    }

    // Verifica cada filtro real, valores falsos, combinación y búsqueda literal.
    @ParameterizedTest
    @CsvSource({
        "buscar=CAFÉ,1", "categoria=salud,1", "municipio=el-molar,2", "destacado=true,1",
        "verificado=true,1", "destacado=false,2", "verificado=false,2",
        "municipio=el-molar&categoria=restauracion&destacado=true,1", "buscar=inexistente,0", "buscar=%,0", "buscar=tiendas,1"
    })
    void filtrosFuncionan(String filtros, int cantidad) throws Exception {
        mvc.perform(get("/api/comercios?" + filtros)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(cantidad)));
    }

    // Comprueba las rutas de navegación y que la ficha incluye relaciones ordenadas.
    @Test
    void detalleYRutasMunicipalesFuncionan() throws Exception {
        mvc.perform(get("/api/comercios/cafe-prueba")).andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Café de prueba"))
                .andExpect(jsonPath("$.horarios[0].diaSemana").value(1))
                .andExpect(jsonPath("$.imagenes[0].url").value("/images/restaurante.svg"))
                .andExpect(jsonPath("$.fuentes[0].tipoFuente").value("OTRO"));
        mvc.perform(get("/api/municipios/el-molar/comercios/cafe-prueba")).andExpect(status().isOk());
        mvc.perform(get("/api/municipios/el-molar/comercios")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/municipios/el-molar/categorias/salud/comercios")).andExpect(jsonPath("$", hasSize(1)));
    }

    // Evita exponer fichas ausentes, inactivas o pertenecientes a otro municipio.
    @ParameterizedTest
    @CsvSource({"/api/comercios/no-existe", "/api/comercios/oculto", "/api/municipios/otro/comercios/cafe-prueba"})
    void inexistentesDevuelven404(String ruta) throws Exception {
        mvc.perform(get(ruta)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
    }

    // Comprueba ambigüedad entre municipios y resolución mediante la ruta completa.
    @Test
    void slugAmbiguoExigeMunicipio() throws Exception {
        mvc.perform(get("/api/comercios/compartido")).andExpect(status().isConflict());
        mvc.perform(get("/api/municipios/el-molar/comercios/compartido")).andExpect(status().isOk());
    }

    // Comprueba validación, métodos de escritura y política CORS por origen.
    @Test
    void validacionYSoloLecturaYCors() throws Exception {
        mvc.perform(get("/api/comercios?destacado=incorrecto")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/comercios").param("buscar", "a".repeat(121))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/comercios").param("municipio", "NO valido")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/comercios")).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/api/comercios").header("Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mvc.perform(options("/api/comercios").header("Origin", "https://no-autorizado.example")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }

    // Comprueba cabeceras y ausencia de herramientas administrativas incluso en errores públicos.
    @Test
    void cabecerasYHerramientasInternas() throws Exception {
        for (String ruta : new String[]{"/api/comercios", "/actuator", "/actuator/health", "/swagger-ui/index.html", "/v3/api-docs"}) {
            var resultado = mvc.perform(get(ruta))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                    .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                    .andExpect(header().doesNotExist("Set-Cookie"));
            if (!ruta.startsWith("/api/")) resultado.andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"))
                    .andExpect(jsonPath("$.trace").doesNotExist());
        }
        mvc.perform(get("/api/comercios").secure(true))
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000"));
        mvc.perform(get("/api/comercios").header("X-Forwarded-Proto", "https"))
                .andExpect(header().doesNotExist("Strict-Transport-Security"));
    }

    // Verifica preflight de lectura sin credenciales y rechazo de escritura y cabeceras ajenas.
    @Test
    void preflightRestringido() throws Exception {
        mvc.perform(options("/api/comercios").header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        mvc.perform(options("/api/solicitudes-comercio").header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")).andExpect(status().isForbidden());
        mvc.perform(options("/api/comercios").header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isForbidden());
    }

    // Comprueba que V5 y V6 crean BM Urban con su horario oficial completo y DIA sin horario inventado.
    @Test
    void migracionesSupermercadosConservanSoloHorariosOficiales() {
        String consulta = "SELECT count(*) FROM horario_comercio h JOIN comercio c ON c.id = h.comercio_id WHERE c.slug = ?";
        assertThat(jdbc.queryForObject(consulta, Integer.class, "bm-urban-el-molar"), is(7));
        assertThat(jdbc.queryForObject(consulta, Integer.class, "supermercado-dia-el-molar"), is(0));
    }

    // Comprueba que V8 importa el lote ampliado con trazabilidad mínima y horarios oficiales sin duplicados.
    @Test
    void migracionAmpliacionImportaComerciosConFuentes() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comercio WHERE NOT demo", Integer.class), is(89));
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM comercio c WHERE NOT c.demo
                AND (SELECT count(*) FROM fuente_comercio f WHERE f.comercio_id = c.id) < 1""", Integer.class), is(0));
        String horarios = "SELECT count(*) FROM horario_comercio h JOIN comercio c ON c.id = h.comercio_id WHERE c.slug = ?";
        assertThat(jdbc.queryForObject(horarios, Integer.class, "cafe-plaza"), is(13));
        assertThat(jdbc.queryForObject(horarios, Integer.class, "estacion-de-servicio-repsol-n-i-km-40-2"), is(7));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM categoria WHERE slug IN ('alojamiento', 'mascotas')", Integer.class), is(2));
        assertThat(jdbc.queryForObject("SELECT subcategoria FROM comercio WHERE slug = 'bm-urban-el-molar'", String.class), is("Supermercado"));
    }

    // Comprueba V10 y V11: horarios verificados sin duplicar, notas literales, foto histórica y revisión de Taller Miguel.
    @Test
    void migracionesRevisionYHorariosVerificados() {
        assertThat(jdbc.queryForObject("""
                SELECT count(DISTINCT c.id) FROM comercio c JOIN horario_comercio h ON h.comercio_id = c.id
                WHERE NOT c.demo""", Integer.class), is(22));
        String horarios = "SELECT count(*) FROM horario_comercio h JOIN comercio c ON c.id = h.comercio_id WHERE c.slug = ?";
        assertThat(jdbc.queryForObject(horarios, Integer.class, "peluqueria-roxy"), is(7));
        assertThat(jdbc.queryForObject(horarios, Integer.class, "cafe-plaza"), is(13));
        assertThat(jdbc.queryForObject("SELECT nota_horario FROM comercio WHERE slug = 'mapfre-el-molar'", String.class),
                startsWith("Horario de verano"));
        assertThat(jdbc.queryForObject("SELECT verificado FROM comercio WHERE slug = 'taller-miguel'", Boolean.class), is(false));
        assertThat(jdbc.queryForObject("SELECT telefono FROM comercio WHERE slug = 'molar-gym'", String.class), is("615845172"));
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM imagen_comercio WHERE fecha_captura = DATE '2002-07-11'
                AND estado_permiso = 'LICENCIA_LIBRE'""", Integer.class), is(1));
    }

    // Comprueba V32: ocho salones de belleza de El Molar con dos fuentes o más, sin verificar, sin horario inventado y con la
    // dirección de Zebra Barber sin número (el 26 de la C/ Ramón Gabriel no está confirmado).
    @Test
    @Sql(statements = "SELECT 1")
    void migracionPeluqueriasElMolarConTrazabilidad() {
        String nuevos = "('zebra-barber', 'peluqueria-de-caballeros-javier', 'peluqueria-del-norte', 'nuria-peluqueria-y-estetica', "
                + "'salon-d-patty', 'peluqueria-de-caballeros-el-molar-43', 'mayra-centeno-centro-de-estetica', 'monails-esthetic')";
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comercio c JOIN categoria k ON k.id = c.categoria_id WHERE k.slug = 'belleza' "
                + "AND c.activo AND NOT c.verificado AND c.fecha_verificacion IS NULL AND c.slug IN " + nuevos, Integer.class), is(8));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comercio c WHERE c.slug IN " + nuevos
                + " AND (SELECT count(*) FROM fuente_comercio f WHERE f.comercio_id = c.id) < 2", Integer.class), is(0));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM horario_comercio h JOIN comercio c ON c.id = h.comercio_id WHERE c.slug IN "
                + nuevos, Integer.class), is(0));
        assertThat(jdbc.queryForObject("SELECT direccion FROM comercio WHERE slug = 'zebra-barber'", String.class), is("C/ Ramón Gabriel"));
    }
}
