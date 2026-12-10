package es.localia.plataforma.service;

import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Clasificación determinista y explicable de los candidatos de la ingesta (sin servicios externos ni IA): próximo evento,
// evento pasado, aviso administrativo, noticia general, fuera del área o revisión manual. Todo lo que produce es una
// SUGERENCIA para el revisor: no inventa fechas ni municipios y nunca sustituye a los datos extraídos de la fuente.
public final class ClasificadorCandidatos {
    public static final String PROXIMO_EVENTO = "PROXIMO_EVENTO";
    public static final String EVENTO_PASADO = "EVENTO_PASADO";
    public static final String AVISO_ADMINISTRATIVO = "AVISO_ADMINISTRATIVO";
    public static final String NOTICIA_GENERAL = "NOTICIA_GENERAL";
    public static final String FUERA_DE_AREA = "FUERA_DE_AREA";
    public static final String REVISION_MANUAL = "REVISION_MANUAL";
    public static final Map<String, String> ETIQUETAS = Map.of(
            PROXIMO_EVENTO, "Próximo evento",
            EVENTO_PASADO, "Evento pasado",
            AVISO_ADMINISTRATIVO, "Aviso administrativo municipal",
            NOTICIA_GENERAL, "Noticia general",
            FUERA_DE_AREA, "Fuera del área geográfica",
            REVISION_MANUAL, "Requiere verificación manual");

    // Municipio del ámbito (los de la tabla municipio) con los nombres con los que suele aparecer en los textos.
    public record MunicipioConocido(Long id, String nombre, String slug) {}

    // Resultado: clasificación, motivo legible, sugerencias y avisos. municipioIncoherente indica que el municipio de la
    // fuente no debe asignarse al candidato sin revisión.
    public record Clasificacion(String codigo, String motivo, Long municipioSugeridoId, boolean municipioIncoherente,
                                String categoriaSugerida, LocalDate fechaDetectada, String fragmento, List<String> avisos) {}

    // Municipios conocidos fuera del ámbito que aparecen en publicaciones de la zona (lista corta y revisable; «Madrid» se
    // excluye porque casi todos los textos citan la «Comunidad de Madrid»).
    private static final List<String> FUERA_DEL_AMBITO = List.of(
            "Torrejón de Ardoz", "Alcalá de Henares", "Alcobendas", "San Sebastián de los Reyes", "Colmenar Viejo", "Tres Cantos", "Algete",
            "Talamanca de Jarama", "Valdetorres de Jarama", "Fuente el Saz de Jarama", "Guadalix de la Sierra", "Cabanillas de la Sierra",
            "Redueña", "Torremocha de Jarama", "Patones", "Uceda", "El Atazar", "Puentes Viejas", "Braojos", "Gargantilla del Lozoya",
            "Pinilla del Valle", "Alameda del Valle", "Montejo de la Sierra", "Horcajo de la Sierra", "La Acebeda", "Robregordo", "Somosierra",
            "Navalafuente", "Valdemanco", "Manzanares el Real", "Soto del Real", "Cercedilla", "Navacerrada", "Collado Villalba", "Guadarrama",
            "Getafe", "Leganés", "Móstoles", "Fuenlabrada", "Alcorcón", "Pozuelo de Alarcón", "Las Rozas", "Majadahonda", "Boadilla del Monte",
            "Rivas-Vaciamadrid", "Coslada", "San Fernando de Henares", "Arganda del Rey", "Aranjuez", "Valdemoro", "Segovia", "Guadalajara");

    // Nombres alternativos habituales de municipios del ámbito, por slug.
    private static final Map<String, List<String>> ALIAS = Map.of(
            "buitrago-del-lozoya", List.of("buitrago"),
            "miraflores-de-la-sierra", List.of("miraflores"),
            "lozoyuela", List.of("lozoyuela"),
            "san-agustin-del-guadalix", List.of("san agustin de guadalix"));

    // Palabras del titular que indican un trámite o aviso del ayuntamiento, no un evento.
    private static final List<String> ADMINISTRATIVO = List.of("pleno", "sesion plenaria", "licitacion", "contratacion", "convocatoria",
            "bolsa de empleo", "oferta de empleo", "proceso selectivo", "subvencion", "subvenciones", "ayudas", "padron", "bando", "edicto",
            "tasa", "tasas", "ibi", "impuesto", "presupuesto", "presupuestos", "ordenanza", "informacion publica", "expediente", "corte de agua",
            "cortes de agua", "corte de trafico", "cortes de trafico", "nevada", "nevadas", "alerta", "obras", "bocm", "boe", "resolucion",
            "admitidos", "plazo de presentacion", "tramite", "sede electronica", "aprovechamiento", "cierre", "empleo");

    // Palabras del titular que indican un evento o actividad.
    private static final List<String> EVENTO = List.of("concierto", "festival", "fiesta", "fiestas", "feria", "mercadillo", "mercado",
            "cabalgata", "belen", "teatro", "cine", "proyeccion", "exposicion", "muestra", "taller", "talleres", "cuentacuentos", "ruta",
            "senderista", "senderismo", "senda", "excursion", "carrera", "cross", "trail", "san silvestre", "torneo", "campeonato", "actuacion",
            "espectaculo", "baile", "verbena", "coro", "recital", "charla", "conferencia", "jornada", "jornadas", "visita guiada", "programacion",
            "pista de hielo", "campamento", "concurso", "zambomba", "musical", "danza", "romeria", "procesion");

    // Categoría sugerida (slug de categoria_evento) por palabras del titular. Solo se sugiere si coincide una única categoría.
    private static final Map<String, List<String>> CATEGORIAS = Map.ofEntries(
            Map.entry("musica", List.of("concierto", "coro", "recital", "orquesta", "banda de musica", "zambomba")),
            Map.entry("teatro-y-danza", List.of("teatro", "danza", "ballet", "musical")),
            Map.entry("cine", List.of("cine", "proyeccion", "pelicula", "cortometraje")),
            Map.entry("exposiciones", List.of("exposicion", "muestra de pintura", "muestra de fotografia")),
            Map.entry("infantil", List.of("cuentacuentos", "infantil", "ninos", "ninas", "familiar")),
            Map.entry("deporte", List.of("carrera", "cross", "trail", "san silvestre", "torneo", "campeonato", "gimnasia", "padel", "futbol",
                    "baloncesto", "balonmano", "duatlon", "triatlon", "pista de hielo")),
            Map.entry("naturaleza", List.of("ruta senderista", "senderismo", "senda", "marcha", "micologica", "micologicas")),
            Map.entry("gastronomia", List.of("gastronomica", "gastronomicas", "degustacion", "cata")),
            Map.entry("mercados-y-ferias", List.of("mercadillo", "mercado", "feria", "mercabrera")),
            Map.entry("talleres", List.of("taller", "talleres", "curso")),
            Map.entry("patrimonio", List.of("visita guiada", "visitas guiadas")),
            Map.entry("literatura-y-charlas", List.of("charla", "conferencia", "club de lectura", "presentacion del libro")),
            Map.entry("mayores", List.of("mayores")),
            Map.entry("juventud", List.of("juventud", "jovenes")),
            Map.entry("tradiciones", List.of("belen", "cabalgata", "reyes magos", "romeria", "procesion")),
            Map.entry("fiestas", List.of("fiestas patronales", "verbena", "fiesta")));

    private static final Map<String, Integer> MESES = Map.ofEntries(Map.entry("enero", 1), Map.entry("febrero", 2), Map.entry("marzo", 3),
            Map.entry("abril", 4), Map.entry("mayo", 5), Map.entry("junio", 6), Map.entry("julio", 7), Map.entry("agosto", 8),
            Map.entry("septiembre", 9), Map.entry("setiembre", 9), Map.entry("octubre", 10), Map.entry("noviembre", 11), Map.entry("diciembre", 12));
    // «12 de diciembre», «19 y 20 de diciembre de 2026», «del 2 al 7 de enero 2027». Se toma el primer día mencionado.
    private static final Pattern FECHA_TEXTO = Pattern.compile(
            "\\b(\\d{1,2})(?: (?:y|al|a) \\d{1,2})? de (enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre)(?: (?:de |del )?(\\d{4}))?\\b");

    private ClasificadorCandidatos() {}

    // Clasifica un candidato. municipioFuente es el de la fuente (null si es comarcal o regional) y hoy, la fecha de Madrid.
    public static Clasificacion clasificar(EventoExtraido e, MunicipioConocido municipioFuente, List<MunicipioConocido> ambito, LocalDate hoy) {
        String titulo = normalizar(e.titulo());
        String texto = titulo + " " + normalizar(e.descripcion()) + " " + normalizar(e.lugar()) + " " + normalizar(e.direccion());
        List<String> avisos = new ArrayList<>();
        String categoria = categoriaSugerida(titulo);

        // 1. Avisos administrativos: palabra de trámite en el titular y ninguna de evento.
        String palabraAdministrativa = primera(titulo, ADMINISTRATIVO);
        boolean pareceEvento = primera(titulo, EVENTO) != null;
        if (palabraAdministrativa != null && !pareceEvento) {
            return new Clasificacion(AVISO_ADMINISTRATIVO, "El titular contiene «" + palabraAdministrativa + "», propio de un trámite o aviso municipal",
                    null, false, null, null, null, avisos);
        }

        // 2. Geografía: municipios del ámbito mencionados y municipios conocidos fuera de él.
        List<MunicipioConocido> mencionados = new ArrayList<>();
        String sinAmbito = " " + texto + " ";
        for (MunicipioConocido m : ambito) {
            boolean citado = false;
            for (String nombre : nombres(m)) {
                if (contiene(sinAmbito, nombre)) { citado = true; sinAmbito = sinAmbito.replace(" " + nombre + " ", " # "); }
            }
            if (citado) mencionados.add(m);
        }
        String fuera = null;
        for (String nombre : FUERA_DEL_AMBITO) {
            if (contiene(sinAmbito, normalizar(nombre))) { fuera = nombre; break; }
        }
        if (fuera != null) {
            avisos.add("Menciona " + fuera + " (fuera del ámbito): comprueba dónde se celebra antes de asignar municipio");
            return new Clasificacion(FUERA_DE_AREA, "El texto menciona " + fuera + ", municipio fuera del ámbito de la agenda",
                    null, true, categoria, null, fuera, avisos);
        }
        Long sugerido = null;
        boolean incoherente = false;
        if (municipioFuente != null) {
            boolean citaPropio = mencionados.stream().anyMatch(m -> Objects.equals(m.id(), municipioFuente.id()));
            List<MunicipioConocido> otros = mencionados.stream().filter(m -> !Objects.equals(m.id(), municipioFuente.id())).toList();
            if (!otros.isEmpty() && !citaPropio) {
                incoherente = true;
                if (otros.size() == 1) sugerido = otros.get(0).id();
                avisos.add("La fuente es de " + municipioFuente.nombre() + " pero el texto menciona "
                        + String.join(", ", otros.stream().map(MunicipioConocido::nombre).toList()) + ": confirma el municipio");
            } else if (!otros.isEmpty()) {
                avisos.add("También menciona " + String.join(", ", otros.stream().map(MunicipioConocido::nombre).toList()));
            }
        } else if (mencionados.size() == 1) {
            sugerido = mencionados.get(0).id();
            avisos.add("Fuente comarcal: el texto menciona " + mencionados.get(0).nombre() + " (sugerencia, confírmalo)");
        } else {
            avisos.add(mencionados.isEmpty() ? "Fuente comarcal: no se identifica el municipio en el texto" : "Fuente comarcal: menciona varios municipios");
        }

        // 3. Fechas: la estructurada de la fuente es fiable; la detectada en el texto es solo una sugerencia.
        FechaDetectada detectada = e.fechaInicio() == null ? fechaEnTexto(titulo + " . " + normalizar(e.descripcion()), e.fechaPublicacion()) : null;
        if (e.fechaInicio() != null) {
            LocalDate ultimo = e.fechaFin() != null ? e.fechaFin() : e.fechaInicio();
            if (ultimo.isBefore(hoy)) return new Clasificacion(EVENTO_PASADO, "La fecha del evento en la fuente ya pasó", sugerido, incoherente, categoria, null, null, avisos);
            if (incoherente) return new Clasificacion(REVISION_MANUAL, "Fecha fiable, pero el municipio no coincide con el de la fuente", sugerido, true, categoria, null, null, avisos);
            return new Clasificacion(PROXIMO_EVENTO, "Fecha de evento estructurada en la fuente", sugerido, false, categoria, null, null, avisos);
        }
        avisos.add("Sin fecha de evento fiable" + (e.fechaPublicacion() != null ? " (la fecha de publicación del artículo no es la del evento)" : ""));
        if (detectada != null && detectada.fecha() != null) {
            avisos.add("Fecha mencionada en el texto: «" + detectada.fragmento() + "»" + (detectada.anioDeducido() ? " (año deducido de la fecha de publicación)" : "") + ": compruébala");
            if (detectada.fecha().isBefore(hoy)) {
                return new Clasificacion(EVENTO_PASADO, "La fecha mencionada en el texto ya pasó", sugerido, incoherente, categoria, detectada.fecha(), detectada.fragmento(), avisos);
            }
            return new Clasificacion(REVISION_MANUAL, "Fecha detectada en el texto, no estructurada: requiere comprobación", sugerido, incoherente, categoria,
                    detectada.fecha(), detectada.fragmento(), avisos);
        }
        if (detectada != null) avisos.add("Menciona «" + detectada.fragmento() + "» sin año ni fecha de publicación");
        if (pareceEvento) {
            return new Clasificacion(REVISION_MANUAL, "Parece una actividad, pero no tiene fecha de evento fiable", sugerido, incoherente, categoria, null,
                    detectada == null ? null : detectada.fragmento(), avisos);
        }
        return new Clasificacion(NOTICIA_GENERAL, "Sin fecha de evento ni palabras propias de una actividad", sugerido, incoherente, null, null, null, avisos);
    }

    record FechaDetectada(LocalDate fecha, String fragmento, boolean anioDeducido) {}

    // Primera fecha «d de mes [de aaaa]» del texto normalizado. Sin año explícito se deduce de la fecha de publicación (el
    // año de publicación, o el siguiente si el día queda más de 30 días antes); sin ninguna de las dos, la fecha queda null.
    static FechaDetectada fechaEnTexto(String textoNormalizado, Instant publicacion) {
        Matcher m = FECHA_TEXTO.matcher(textoNormalizado);
        if (!m.find()) return null;
        int dia = Integer.parseInt(m.group(1));
        int mes = MESES.get(m.group(2));
        try {
            if (m.group(3) != null) return new FechaDetectada(LocalDate.of(Integer.parseInt(m.group(3)), mes, dia), m.group(), false);
            if (publicacion == null) return new FechaDetectada(null, m.group(), false);
            LocalDate pub = LocalDate.ofInstant(publicacion, CalendarioEventos.MADRID);
            LocalDate fecha = LocalDate.of(pub.getYear(), mes, dia);
            if (fecha.isBefore(pub.minusDays(30))) fecha = fecha.plusYears(1);
            return new FechaDetectada(fecha, m.group(), true);
        } catch (DateTimeException | NumberFormatException imposible) {
            return null; // «31 de febrero» u otra fecha imposible: no se sugiere nada
        }
    }

    // Slug de la categoría sugerida si el titular coincide con una sola categoría; si no, null.
    static String categoriaSugerida(String tituloNormalizado) {
        List<String> coinciden = new ArrayList<>();
        for (var c : CATEGORIAS.entrySet()) if (primera(tituloNormalizado, c.getValue()) != null) coinciden.add(c.getKey());
        return coinciden.size() == 1 ? coinciden.get(0) : null;
    }

    private static List<String> nombres(MunicipioConocido m) {
        Set<String> n = new LinkedHashSet<>();
        n.add(normalizar(m.nombre()));
        n.add(normalizar(m.slug()));
        n.addAll(ALIAS.getOrDefault(m.slug(), List.of()));
        return n.stream().filter(s -> !s.isBlank()).sorted(Comparator.comparingInt(String::length).reversed()).toList();
    }

    private static String primera(String texto, List<String> palabras) {
        for (String p : palabras) if (contiene(texto, p)) return p;
        return null;
    }

    // Coincidencia de palabras completas sobre texto normalizado (con espacios en los extremos).
    private static boolean contiene(String texto, String palabras) {
        return (" " + texto + " ").contains(" " + palabras + " ");
    }

    // Minúsculas sin tildes; todo lo que no sea letra o número pasa a espacio simple.
    static String normalizar(String v) {
        if (v == null) return "";
        String s = Normalizer.normalize(v.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.replaceAll("[^a-z0-9]+", " ").strip();
    }
}
