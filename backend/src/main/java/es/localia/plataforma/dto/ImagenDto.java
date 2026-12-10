package es.localia.plataforma.dto;

// Imagen pública con la atribución necesaria; estadoPermiso distingue ilustraciones de fotografías reales
// y fechaCaptura permite marcar como históricas las fotos antiguas.
public record ImagenDto(String url, String textoAlternativo, int orden, String estadoPermiso, boolean muestraEstablecimiento,
                        String autor, String licencia, String fuenteUrl, String requisitosAtribucion, java.time.LocalDate fechaCaptura) {}
