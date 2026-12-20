package es.localia.plataforma.service;

import es.localia.plataforma.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.lang.reflect.Constructor;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

// Resolución de municipios oficiales citados en textos, revalidación, duplicados y salud de fuentes, sin base de datos.
class GeografiaYCoberturaTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 20);

    @Test
    void resuelveSoloUnMunicipioInequivocoYPrefiereElNombreMasLargo() {
        MunicipioIne molar = ine("28086", "El Molar", "el molar | molar el");
        MunicipioIne torrelaguna = ine("28151", "Torrelaguna", "torrelaguna");
        MunicipioIne boalo = ine("28023", "El Boalo", "boalo el | el boalo");
        MunicipioIne lozoya = ine("28078", "Lozoya", "lozoya");
        MunicipioIne lozoyuela = ine("28901", "Lozoyuela-Navas-Sieteiglesias", "lozoyuela navas sieteiglesias");
        List<MunicipioIne> todos = List.of(molar, torrelaguna, boalo, lozoya, lozoyuela);
        assertThat(GeografiaService.resolverEn("Salida: Plaza Mayor, EL MOLAR", todos)).contains(molar);
        assertThat(GeografiaService.resolverEn("Trail de Torrelaguna y El Molar", todos)).as("dos municipios: no se adivina").isEmpty();
        assertThat(GeografiaService.resolverEn("Polideportivo municipal", todos)).isEmpty();
        assertThat(GeografiaService.resolverEn("Carrera en Lozoyuela-Navas-Sieteiglesias", todos)).contains(lozoyuela);
        assertThat(GeografiaService.resolverEn("Molares de la sierra", todos)).as("palabras completas").isEmpty();
    }

    @Test
    void revalidacionYSaludDeFuentes() {
        Carrera vieja = carrera("Trail viejo", HOY.plusDays(30));
        vieja.setFechaVerificacion(HOY.minusDays(60));
        Carrera reciente = carrera("Trail reciente", HOY.plusDays(30));
        reciente.setFechaVerificacion(HOY.minusDays(5));
        Carrera detectada = carrera("San Silvestre", HOY.plusDays(10));
        detectada.setDetectada(true);
        assertThat(CoberturaCarrerasService.motivoRevalidar(vieja, HOY)).contains("45");
        assertThat(CoberturaCarrerasService.motivoRevalidar(reciente, HOY)).isNull();
        assertThat(CoberturaCarrerasService.motivoRevalidar(detectada, HOY)).contains("Detectada");
        assertThat(CoberturaCarrerasService.estadoFuente(true, false, null, 0)).isEqualTo("MANUAL");
        assertThat(CoberturaCarrerasService.estadoFuente(true, true, "ERROR", 3)).isEqualTo("FALLANDO");
        assertThat(CoberturaCarrerasService.estadoFuente(true, true, "OK", 0)).isEqualTo("CORRECTA");
        assertThat(CoberturaCarrerasService.estadoFuente(false, false, null, 0)).isEqualTo("INACTIVA");
    }

    @Test
    void señalaPosiblesDuplicadosSinConfundirCarrerasDistintasDelMismoDia() {
        Carrera a = carrera("San Silvestre de El Molar 2026", HOY.plusDays(11));
        Carrera b = carrera("SAN SILVESTRE EL MOLAR", HOY.plusDays(11));
        Carrera c = carrera("Carrera infantil de Navidad", HOY.plusDays(11));
        Carrera d = carrera("San Silvestre de El Molar", HOY.plusDays(12));
        var duplicados = CoberturaCarrerasService.posiblesDuplicados(List.of(a, b, c, d));
        assertThat(duplicados).hasSize(1);
        assertThat(duplicados.get(0).titulo()).isEqualTo("SAN SILVESTRE EL MOLAR");
    }

    private static final Municipio MOLAR = municipio();

    private static Municipio municipio() {
        Municipio m = new Municipio("El Molar", "el-molar");
        ReflectionTestUtils.setField(m, "id", 1L);
        return m;
    }

    private static long id = 1;

    private static Carrera carrera(String titulo, LocalDate fecha) {
        Evento e = new Evento(MOLAR, null, titulo, "slug-" + id, fecha, "MANUAL");
        ReflectionTestUtils.setField(e, "id", id++);
        return new Carrera(e);
    }

    private static MunicipioIne ine(String codigo, String nombre, String busqueda) {
        try {
            Constructor<MunicipioIne> k = MunicipioIne.class.getDeclaredConstructor();
            k.setAccessible(true);
            MunicipioIne m = k.newInstance();
            ReflectionTestUtils.setField(m, "codigoIne", codigo);
            ReflectionTestUtils.setField(m, "nombre", nombre);
            ReflectionTestUtils.setField(m, "busqueda", busqueda);
            return m;
        } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
    }
}
