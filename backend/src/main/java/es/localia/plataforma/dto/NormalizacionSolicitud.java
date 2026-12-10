package es.localia.plataforma.dto;

public final class NormalizacionSolicitud {
    private NormalizacionSolicitud() {}

    // Recorta espacios periféricos y conserva null para datos opcionales ausentes.
    public static String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }
}
