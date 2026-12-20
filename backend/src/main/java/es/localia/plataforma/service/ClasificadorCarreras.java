package es.localia.plataforma.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

// Detección determinista y conservadora de carreras a pie entre los eventos deportivos publicados, solo por palabras
// explícitas. Nunca deduce distancias, precios ni horarios; la disciplina solo si el título la nombra.
public final class ClasificadorCarreras {
    private ClasificadorCarreras() {}

    // Lo que el texto dice expresamente; disciplina null = no consta.
    public record Deteccion(String disciplina, boolean nocturna, boolean solidaria, boolean infantil, boolean sanSilvestre) {}

    private static final Pattern CARRERA_A_PIE = Pattern.compile("\\b(san silvestre|trail|cross|maraton|medio maraton|media maraton|"
            + "carrera popular|carreras populares|carrera solidaria|carrera urbana|carrera nocturna|carrera infantil|carrera de montana|"
            + "carrera por montana|carrera de obstaculos|skyrace|kilometro vertical|km vertical|running|legua|milla urbana|\\d{1,3} ?k)\\b");
    // «Carrera» a secas solo cuenta si no aparece ninguna señal de otra modalidad.
    private static final Pattern CARRERA_GENERICA = Pattern.compile("\\bcarreras?\\b");
    private static final Pattern OTRA_MODALIDAD = Pattern.compile("\\b(bici\\w*|btt|mtb|ciclis\\w*|ciclo\\w*|gravel|sacos?|caballos?|cintas|galgos?|"
            + "motos?|motocross|karts?|coches?|autos|rally|patin\\w*|natacion|nado|aguas abiertas|piragu\\w*|remo|canoa|kayak|"
            + "triatlon|duatlon|acuatlon|patos|carretones|orientacion|senderismo|ruta senderista|marcha nordica|padel|tenis|futbol\\w*|"
            + "baloncesto|ajedrez|mus|petanca|hielo|gimnasia|spinning|zumba|baile|aerobic|fitness|yoga|pilates|"
            + "donacion|sangre|lectura|cuentos|cine|fotograf\\w*|dibujo|series)\\b");

    // Devuelve la detección si el título (y, para las temáticas, el resumen) describe una carrera a pie; vacío si no.
    public static Optional<Deteccion> detectar(String titulo, String resumen) {
        String t = normalizar(titulo);
        if (t.isEmpty() || OTRA_MODALIDAD.matcher(t).find()) return Optional.empty();
        if (!CARRERA_A_PIE.matcher(t).find() && !CARRERA_GENERICA.matcher(t).find()) return Optional.empty();
        String todo = t + " " + normalizar(resumen);
        return Optional.of(new Deteccion(disciplina(t), contiene(todo, "nocturn"), contiene(todo, "solidari", "benefic"),
                contiene(t, "infantil", "menores", "chiqui", "peques"), t.contains("san silvestre")));
    }

    // Disciplina solo cuando el título la nombra; «maratón» o «San Silvestre» no bastan para afirmar asfalto.
    static String disciplina(String t) {
        if (Pattern.compile("\\b(trail|skyrace|carreras? (de|por) montana|kilometro vertical|km vertical)\\b").matcher(t).find()) return "TRAIL";
        if (Pattern.compile("\\bcross\\b").matcher(t).find()) return "CROSS";
        if (Pattern.compile("\\bobstaculos\\b").matcher(t).find()) return "OBSTACULOS";
        if (Pattern.compile("\\b(asfalto|carrera urbana|milla urbana)\\b").matcher(t).find()) return "ASFALTO";
        return null;
    }

    private static boolean contiene(String texto, String... raices) {
        return List.of(raices).stream().anyMatch(texto::contains);
    }

    static String normalizar(String v) {
        if (v == null) return "";
        return Normalizer.normalize(v.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]+", " ").trim();
    }
}
