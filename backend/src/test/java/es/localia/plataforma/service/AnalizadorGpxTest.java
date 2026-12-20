package es.localia.plataforma.service;

import es.localia.plataforma.exception.ErrorNegocio;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.StringJoiner;

import static org.assertj.core.api.Assertions.*;

// GPX sintéticos de prueba (no son recorridos reales): distancia geodésica, desnivel suavizado sin ruido, sin altitudes no
// hay desnivel, y el lector rechaza DTD/entidades externas, ficheros que no son GPX y coordenadas imposibles.
class AnalizadorGpxTest {

    private static byte[] gpx(String puntos) {
        return ("<?xml version=\"1.0\"?><gpx version=\"1.1\" xmlns=\"http://www.topografix.com/GPX/1/1\"><metadata><name>Prueba</name></metadata>"
                + "<trk><name>Recorrido sintético</name><trkseg>" + puntos + "</trkseg></trk></gpx>").getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void distanciaGeodesicaYDesnivelSuavizado() {
        // 101 puntos a lo largo del ecuador (0,0 → 0,0.1 ≈ 11,12 km), subida lineal de 0 a 500 m con ruido de ±2 m.
        StringJoiner p = new StringJoiner("");
        for (int i = 0; i <= 100; i++) p.add("<trkpt lat=\"0\" lon=\"" + (i * 0.001) + "\"><ele>" + (i * 5 + (i % 2 == 0 ? 2 : -2)) + "</ele></trkpt>");
        AnalizadorGpx.Analisis a = AnalizadorGpx.analizar(gpx(p.toString()));
        assertThat(a.puntos()).isEqualTo(101);
        assertThat(a.distanciaM()).isBetween(11_110, 11_125);
        assertThat(a.desnivelPositivoM()).isBetween(480, 505);
        assertThat(a.desnivelNegativoM()).isLessThan(10);
        assertThat(a.altitudMaxM()).isEqualTo(502);
        assertThat(a.circular()).isFalse();
        assertThat(a.nombre()).isEqualTo("Prueba");
        assertThat(a.metodo()).contains("Calculado del GPX");
    }

    @Test
    void sinAltitudesSuficientesNoHayDesnivel() {
        String p = "<trkpt lat=\"40.7\" lon=\"-3.6\"/><trkpt lat=\"40.71\" lon=\"-3.6\"><ele>800</ele></trkpt><trkpt lat=\"40.72\" lon=\"-3.6\"/>";
        AnalizadorGpx.Analisis a = AnalizadorGpx.analizar(gpx(p));
        assertThat(a.distanciaM()).isBetween(2_200, 2_240);
        assertThat(a.desnivelPositivoM()).isNull();
        assertThat(a.altitudMinM()).isNull();
    }

    @Test
    void rechazaDtdEntidadesYFicherosNoValidos() {
        String xxe = "<?xml version=\"1.0\"?><!DOCTYPE gpx [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><gpx><trk><trkseg>"
                + "<trkpt lat=\"0\" lon=\"0\"><ele>&x;</ele></trkpt><trkpt lat=\"0\" lon=\"0.01\"/></trkseg></trk></gpx>";
        assertThatThrownBy(() -> AnalizadorGpx.analizar(xxe.getBytes(StandardCharsets.UTF_8))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> AnalizadorGpx.analizar("<kml/>".getBytes(StandardCharsets.UTF_8))).isInstanceOf(ErrorNegocio.class).hasMessageContaining("no es un GPX");
        assertThatThrownBy(() -> AnalizadorGpx.analizar("no xml".getBytes(StandardCharsets.UTF_8))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> AnalizadorGpx.analizar(gpx("<trkpt lat=\"95\" lon=\"0\"/><trkpt lat=\"0\" lon=\"0\"/>"))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> AnalizadorGpx.analizar(gpx("<trkpt lat=\"0\" lon=\"0\"/>"))).isInstanceOf(ErrorNegocio.class).hasMessageContaining("al menos 2");
        assertThatThrownBy(() -> AnalizadorGpx.analizar(new byte[AnalizadorGpx.MAXIMO_BYTES + 1])).isInstanceOf(ErrorNegocio.class).hasMessageContaining("5 MB");
    }

    @Test
    void usaLaRutaSiNoHayTrackYDetectaCircuitos() {
        byte[] g = ("<gpx><rte><rtept lat=\"40\" lon=\"-3\"/><rtept lat=\"40.01\" lon=\"-3\"/><rtept lat=\"40\" lon=\"-3.0001\"/></rte></gpx>").getBytes(StandardCharsets.UTF_8);
        AnalizadorGpx.Analisis a = AnalizadorGpx.analizar(g);
        assertThat(a.puntos()).isEqualTo(3);
        assertThat(a.circular()).isTrue();
    }
}
