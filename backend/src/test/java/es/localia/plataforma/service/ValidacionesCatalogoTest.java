package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminComercioDtos.FranjaEntradaDto;
import es.localia.plataforma.dto.AdminComercioDtos.HorarioEspecialEntradaDto;
import es.localia.plataforma.exception.ErrorNegocio;
import org.junit.jupiter.api.Test;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Reglas puras de la gestión del catálogo: slugs, horarios, firma WebP y comparación de nombres.
class ValidacionesCatalogoTest {

    @Test
    void generaSlugsAsciiYValidaPatron() {
        assertEquals("panaderia-la-espiga-n-2", Slugs.generar("  Panadería «La Espiga» nº 2 ", 160));
        assertEquals("ano-nuevo", Slugs.generar("Año Nuevo", 160));
        assertEquals("abc", Slugs.generar("abc-def", 4));
        assertTrue(Slugs.esValido("el-molar", 120));
        assertFalse(Slugs.esValido("El-Molar", 120));
        assertFalse(Slugs.esValido("el--molar", 120));
        assertTrue(Slugs.RESERVADOS_MUNICIPIO.contains("admin"));
    }

    @Test
    void comparaNombresSinTildesNiSignos() {
        assertEquals(AdminComercioService.normalizarNombre("Café Bar ¡Pepe!"), AdminComercioService.normalizarNombre("cafe bar pepe"));
    }

    private static FranjaEntradaDto franja(int dia, String a, String c) {
        return new FranjaEntradaDto((short) dia, LocalTime.parse(a), LocalTime.parse(c), false);
    }

    @Test
    void aceptaHorarioPartidoYRechazaSolapesYFranjasInvertidas() {
        assertDoesNotThrow(() -> ValidadorHorarios.validarSemana(List.of(franja(1, "17:00", "20:00"), franja(1, "09:00", "14:00"),
                new FranjaEntradaDto((short) 7, null, null, true))));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarSemana(List.of(franja(2, "09:00", "14:00"), franja(2, "13:00", "20:00"))));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarSemana(List.of(franja(3, "22:00", "02:00"))));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarSemana(List.of(franja(4, "09:00", "14:00"),
                new FranjaEntradaDto((short) 4, null, null, true))));
    }

    @Test
    void rechazaHorariosEspecialesSolapadosOInvertidos() {
        LocalDate d = LocalDate.of(2026, 12, 24);
        var cierre = new HorarioEspecialEntradaDto(d, d.plusDays(1), true, null, null, "Navidad");
        assertDoesNotThrow(() -> ValidadorHorarios.validarEspeciales(List.of(cierre)));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarEspeciales(List.of(cierre,
                new HorarioEspecialEntradaDto(d.plusDays(1), d.plusDays(2), true, null, null, null))));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarEspeciales(List.of(
                new HorarioEspecialEntradaDto(d, d.minusDays(1), true, null, null, null))));
        assertThrows(ErrorNegocio.class, () -> ValidadorHorarios.validarEspeciales(List.of(
                new HorarioEspecialEntradaDto(d, d, false, null, null, null))));
    }

    // Construye una cabecera WebP sin pérdida (VP8L) con las dimensiones indicadas.
    static byte[] webpSinPerdida(int ancho, int alto) {
        ByteBuffer b = ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(32).put("WEBP".getBytes(StandardCharsets.US_ASCII))
                .put("VP8L".getBytes(StandardCharsets.US_ASCII)).putInt(20).put((byte) 0x2F);
        int bits = (ancho - 1) | (alto - 1) << 14;
        b.putInt(bits);
        return b.array();
    }

    @Test
    void leeDimensionesWebpYRechazaOtrosFormatos() {
        var d = ValidadorWebp.validar(webpSinPerdida(1280, 853));
        assertEquals(1280, d.ancho());
        assertEquals(853, d.alto());
        byte[] png = new byte[40];
        System.arraycopy(new byte[]{(byte) 0x89, 'P', 'N', 'G'}, 0, png, 0, 4);
        assertThrows(ErrorNegocio.class, () -> ValidadorWebp.validar(png));
        byte[] truncado = java.util.Arrays.copyOf(webpSinPerdida(640, 480), 36);
        assertThrows(ErrorNegocio.class, () -> ValidadorWebp.validar(truncado));
    }

    // WebP con pérdida real (40×24) generado con sharp, igual que en el panel.
    @Test
    void aceptaWebpRealGeneradoPorElPanel() {
        byte[] real = java.util.Base64.getDecoder().decode("UklGRj4AAABXRUJQVlA4IDIAAAAwAwCdASooABgAPtFmrVEoJaQipWgBABoJZwDQGBJjvKoAAJnq//jf81/oUBfG1LMAAA==");
        var d = ValidadorWebp.validar(real);
        assertEquals(40, d.ancho());
        assertEquals(24, d.alto());
    }

    @Test
    void rechazaWebpAnimadoOConMetadatos() {
        ByteBuffer b = ByteBuffer.allocate(38).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(30).put("WEBP".getBytes(StandardCharsets.US_ASCII))
                .put("VP8X".getBytes(StandardCharsets.US_ASCII)).putInt(10).put((byte) 0x08);
        assertThrows(ErrorNegocio.class, () -> ValidadorWebp.validar(b.array()));
    }
}
