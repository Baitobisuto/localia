package es.localia.plataforma.service;

import es.localia.plataforma.exception.ErrorNegocio;
import java.nio.charset.StandardCharsets;

// Comprueba la firma real de un WebP estático y lee sus dimensiones de la cabecera sin decodificarlo.
// El panel ya decodifica, reescala y elimina metadatos; aquí se rechaza cualquier fichero que no sea exactamente eso.
public final class ValidadorWebp {
    public record Dimensiones(int ancho, int alto) {}

    private ValidadorWebp() {}

    // Valida contenedor RIFF/WEBP, tamaño declarado, tipo de trama y ausencia de animación o metadatos EXIF/XMP.
    public static Dimensiones validar(byte[] datos) {
        if (datos == null || datos.length < 30) throw invalido();
        if (!texto(datos, 0, 4).equals("RIFF") || !texto(datos, 8, 4).equals("WEBP")) throw invalido();
        long tamanoRiff = entero32(datos, 4);
        if (tamanoRiff + 8 != datos.length) throw invalido();
        String trama = texto(datos, 12, 4);
        return switch (trama) {
            case "VP8 " -> {
                if ((datos[23] & 0xFF) != 0x9D || (datos[24] & 0xFF) != 0x01 || (datos[25] & 0xFF) != 0x2A) throw invalido();
                yield new Dimensiones(entero16(datos, 26) & 0x3FFF, entero16(datos, 28) & 0x3FFF);
            }
            case "VP8L" -> {
                if ((datos[20] & 0xFF) != 0x2F) throw invalido();
                int b1 = datos[21] & 0xFF, b2 = datos[22] & 0xFF, b3 = datos[23] & 0xFF, b4 = datos[24] & 0xFF;
                yield new Dimensiones(1 + (((b2 & 0x3F) << 8) | b1), 1 + (((b4 & 0x0F) << 10) | (b3 << 2) | ((b2 & 0xC0) >> 6)));
            }
            case "VP8X" -> {
                int indicadores = datos[20] & 0xFF;
                // 0x02 animación, 0x04 XMP, 0x08 EXIF: el panel nunca los genera.
                if ((indicadores & 0x0E) != 0) throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST, "IMAGEN_INVALIDA",
                        "La imagen contiene animación o metadatos; vuelve a subirla desde el panel");
                yield new Dimensiones(1 + entero24(datos, 24), 1 + entero24(datos, 27));
            }
            default -> throw invalido();
        };
    }

    private static ErrorNegocio invalido() {
        return new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST, "IMAGEN_INVALIDA", "El fichero no es una imagen WebP válida");
    }

    private static String texto(byte[] d, int desde, int longitud) {
        return new String(d, desde, longitud, StandardCharsets.US_ASCII);
    }

    private static int entero16(byte[] d, int i) {
        return (d[i] & 0xFF) | (d[i + 1] & 0xFF) << 8;
    }

    private static int entero24(byte[] d, int i) {
        return (d[i] & 0xFF) | (d[i + 1] & 0xFF) << 8 | (d[i + 2] & 0xFF) << 16;
    }

    private static long entero32(byte[] d, int i) {
        return ((long) entero16(d, i)) | ((long) entero16(d, i + 2)) << 16;
    }
}
