package es.localia.plataforma.dto;

// Geografía oficial para el autocompletado y el alta guiada de municipios.
public final class GeografiaDtos {
    private GeografiaDtos() {}

    // slugPublicado: slug del municipio en la web si está dado de alta y activo (null si no tiene página).
    public record MunicipioOficialDto(String codigoIne, String nombre, String provincia, String provinciaSlug, String comunidad,
                                      String comunidadSlug, String slugPublicado) {}
}
