package es.localia.plataforma.dto;

// Imagen pública con la atribución necesaria; estadoPermiso distingue ilustraciones de fotografías reales.
public record ImagenDto(String url, String textoAlternativo, int orden, String estadoPermiso, boolean muestraEstablecimiento,
                        String autor, String licencia, String fuenteUrl, String requisitosAtribucion) {}
