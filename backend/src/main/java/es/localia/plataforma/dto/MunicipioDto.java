package es.localia.plataforma.dto;

import java.math.BigDecimal;

// Datos públicos de un municipio. Las coordenadas del centro urbano (fuente pública anotada en la tabla) solo se envían en
// el listado de municipios, para sugerir pueblos cercanos; dentro de eventos y comercios van a null.
public record MunicipioDto(Long id, String nombre, String slug, BigDecimal latitud, BigDecimal longitud) {
    public MunicipioDto(Long id, String nombre, String slug) { this(id, nombre, slug, null, null); }
}
