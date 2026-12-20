package es.localia.plataforma.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

// Genera y valida slugs de URL. Centraliza las palabras reservadas para que ningún municipio o categoría tape una ruta fija.
public final class Slugs {
    public static final String PATRON = "[a-z0-9]+(?:-[a-z0-9]+)*";
    // Primer segmento de la web pública (rutas fijas de Next.js y del backend).
    public static final Set<String> RESERVADOS_MUNICIPIO = Set.of("admin", "agenda", "api", "comercios", "alta-comercio", "publicidad",
            "privacidad", "solicitudes", "media", "images", "sitemap", "sitemap-xml", "robots", "robots-txt", "opengraph-image", "icon",
            "eventos", "buscar", "favicon-ico", "next", "static", "carreras");
    // Segundo segmento bajo /{municipio}/ (rutas fijas de cada guía municipal).
    public static final Set<String> RESERVADOS_CATEGORIA = Set.of("comercios", "agenda", "abierto-ahora", "eventos", "admin", "profesionales");

    private Slugs() {}

    // Convierte un texto en slug ASCII: sin tildes, minúsculas, guiones simples y longitud acotada.
    public static String generar(String texto, int maximo) {
        String base = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replace('ñ', 'n').replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (base.length() > maximo) base = base.substring(0, maximo).replaceAll("-+$", "");
        return base;
    }

    // Indica si un valor es un slug válido de la longitud permitida.
    public static boolean esValido(String slug, int maximo) {
        return slug != null && slug.length() <= maximo && slug.matches(PATRON);
    }
}
