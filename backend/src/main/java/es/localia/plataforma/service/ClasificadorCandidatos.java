package es.localia.plataforma.service;

import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

// Clasificación determinista y explicable de los candidatos de la ingesta (sin servicios externos ni IA): próximo o en
// curso, evento pasado, aviso administrativo, noticia general, fuera del área o revisión manual. Todo lo que produce es una
// SUGERENCIA para el revisor: no inventa fechas ni municipios y nunca sustituye a los datos extraídos de la fuente.
public final class ClasificadorCandidatos {
    public static final String PROXIMO_EVENTO = "PROXIMO_EVENTO";
    public static final String EVENTO_PASADO = "EVENTO_PASADO";
    public static final String AVISO_ADMINISTRATIVO = "AVISO_ADMINISTRATIVO";
    public static final String NOTICIA_GENERAL = "NOTICIA_GENERAL";
    public static final String FUERA_DE_AREA = "FUERA_DE_AREA";
    public static final String REVISION_MANUAL = "REVISION_MANUAL";
    public static final Map<String, String> ETIQUETAS = Map.of(
            PROXIMO_EVENTO, "Próximo o en curso",
            EVENTO_PASADO, "Evento pasado",
            AVISO_ADMINISTRATIVO, "Aviso administrativo municipal",
            NOTICIA_GENERAL, "Noticia general",
            FUERA_DE_AREA, "Fuera del área geográfica",
            REVISION_MANUAL, "Requiere verificación manual");

    // Municipio del ámbito (los de la tabla municipio) con los nombres con los que suele aparecer en los textos.
    public record MunicipioConocido(Long id, String nombre, String slug) {}

    // Resultado: clasificación, motivo legible, sugerencias y avisos. municipioIncoherente indica que el municipio de la
    // fuente no debe asignarse al candidato sin revisión. texto: fechas, horas y lugar escritos en el texto (o null).
    public record Clasificacion(String codigo, String motivo, Long municipioSugeridoId, boolean municipioIncoherente,
                                String categoriaSugerida, LocalDate fechaDetectada, String fragmento, List<String> avisos,
                                ExtractorTexto.DatosTexto texto) {}

    // Días de antigüedad de la publicación a partir de los cuales una noticia sin fechas futuras deja de ser actual.
    public static final int DIAS_NOTICIA_ANTIGUA = 60;

    // Municipios conocidos fuera del ámbito que aparecen en publicaciones de la zona (lista corta y revisable; «Madrid» se
    // excluye porque casi todos los textos citan la «Comunidad de Madrid»). Los del ámbito salen de la tabla municipio (toda
    // la Sierra Norte y sus vecinos desde V20) y no deben figurar aquí.
    private static final List<String> FUERA_DEL_AMBITO = List.of(
            "Torrejón de Ardoz", "Alcalá de Henares", "Alcobendas", "San Sebastián de los Reyes", "Colmenar Viejo", "Tres Cantos", "Algete",
            "Fuente el Saz de Jarama", "Uceda", "Cercedilla", "Navacerrada", "Collado Villalba", "Guadarrama", "Getafe", "Leganés", "Móstoles",
            "Fuenlabrada", "Alcorcón", "Pozuelo de Alarcón", "Las Rozas", "Majadahonda", "Boadilla del Monte", "Rivas-Vaciamadrid", "Coslada",
            "San Fernando de Henares", "Arganda del Rey", "Aranjuez", "Valdemoro", "Segovia", "Guadalajara");

    // Nombres alternativos habituales de municipios del ámbito (núcleos y nombres cortos), por slug.
    private static final Map<String, List<String>> ALIAS = Map.ofEntries(
            Map.entry("buitrago-del-lozoya", List.of("buitrago")),
            Map.entry("miraflores-de-la-sierra", List.of("miraflores")),
            Map.entry("lozoyuela", List.of("lozoyuela", "sieteiglesias", "navas de buitrago")),
            Map.entry("san-agustin-del-guadalix", List.of("san agustin de guadalix")),
            Map.entry("gargantilla-del-lozoya-y-pinilla-de-buitrago", List.of("gargantilla del lozoya", "pinilla de buitrago")),
            Map.entry("horcajo-de-la-sierra-aoslos", List.of("horcajo de la sierra", "aoslos")),
            Map.entry("pinuecar-gandullas", List.of("pinuecar", "gandullas")),
            Map.entry("navarredonda-y-san-mames", List.of("navarredonda")),
            Map.entry("el-boalo", List.of("mataelpino", "cerceda")),
            Map.entry("puentes-viejas", List.of("paredes de buitrago", "serrada de la fuente", "mangiron", "cinco villas")));

    // Palabras del titular que indican un trámite o aviso del ayuntamiento, no un evento.
    private static final List<String> ADMINISTRATIVO = List.of("pleno", "sesion plenaria", "licitacion", "contratacion", "convocatoria",
            "bolsa de empleo", "oferta de empleo", "proceso selectivo", "subvencion", "subvenciones", "ayudas", "padron", "bando", "edicto",
            "tasa", "tasas", "ibi", "impuesto", "presupuesto", "presupuestos", "ordenanza", "informacion publica", "expediente", "corte de agua",
            "cortes de agua", "corte de trafico", "cortes de trafico", "nevada", "nevadas", "alerta", "obras", "bocm", "boe", "resolucion",
            "admitidos", "plazo de presentacion", "tramite", "sede electronica", "aprovechamiento", "cierre", "empleo",
            // servicios itinerantes y trámites de la agenda municipal que no son planes (vistos en Manzanares, Canencia y Navarredonda)
            "dni", "pasaporte", "oficina movil", "ofibus", "consejo vecinal", "suertes de lena");

    // Palabras del titular que indican un evento o actividad.
    private static final List<String> EVENTO = List.of("concierto", "festival", "fiesta", "fiestas", "feria", "mercadillo", "mercado",
            "cabalgata", "belen", "teatro", "cine", "proyeccion", "exposicion", "muestra", "taller", "talleres", "cuentacuentos", "ruta",
            "senderista", "senderismo", "senda", "excursion", "carrera", "cross", "trail", "san silvestre", "torneo", "campeonato", "actuacion",
            "espectaculo", "baile", "verbena", "coro", "recital", "charla", "conferencia", "jornada", "jornadas", "visita guiada", "programacion",
            "pista de hielo", "campamento", "concurso", "zambomba", "musical", "danza", "romeria", "procesion", "sorteo", "yincana", "gymkana",
            "pasacalles", "titeres", "magia", "certamen", "encendido", "carnaval", "halloween", "gala", "exhibicion", "belen viviente",
            // pruebas deportivas (carreras, ciclismo, triatlón, orientación, marchas organizadas)
            "maraton", "media maraton", "duatlon", "triatlon", "mtb", "btt", "gravel", "ciclismo", "cicloturista", "marcha senderista",
            "carrera de orientacion", "prueba de orientacion", "trofeo", "kilometro vertical");

    // Categoría sugerida (slug de categoria_evento) por palabras, en orden de prioridad: si coinciden varias, gana la más
    // específica (una «visita teatralizada» es patrimonio; un «concierto infantil», música).
    private static final List<Map.Entry<String, List<String>>> CATEGORIAS = List.of(
            Map.entry("cine", List.of("cine", "proyeccion", "pelicula", "cortometraje", "documental")),
            Map.entry("exposiciones", List.of("exposicion", "muestra de pintura", "muestra de fotografia")),
            Map.entry("patrimonio", List.of("visita guiada", "visitas guiadas", "visita teatralizada", "visitas teatralizadas")),
            Map.entry("musica", List.of("concierto", "conciertos", "coro", "coral", "recital", "orquesta", "banda de musica", "big band", "zambomba",
                    "villancicos", "gramola", "dj", "musica en directo")),
            Map.entry("teatro-y-danza", List.of("teatro", "danza", "ballet", "musical", "titeres", "marionetas")),
            Map.entry("literatura-y-charlas", List.of("charla", "conferencia", "club de lectura", "presentacion del libro", "presentacion de libro")),
            Map.entry("talleres", List.of("taller", "talleres", "curso")),
            Map.entry("deporte", List.of("carrera", "cross", "trail", "san silvestre", "torneo", "campeonato", "gimnasia", "padel", "futbol",
                    "baloncesto", "balonmano", "duatlon", "triatlon", "pista de hielo", "petanca", "rally", "maraton", "media maraton", "running",
                    "mtb", "btt", "gravel", "ciclismo", "ciclista", "cicloturista", "carrera de orientacion", "prueba de orientacion",
                    "kilometro vertical", "duatlon cross", "acuatlon")),
            Map.entry("naturaleza", List.of("ruta senderista", "senderismo", "senda", "marcha", "micologica", "micologicas")),
            Map.entry("mercados-y-ferias", List.of("mercadillo", "mercado", "mercados", "feria", "mercabrera")),
            Map.entry("gastronomia", List.of("gastronomica", "gastronomicas", "degustacion", "cata", "chocolatada", "caldo")),
            Map.entry("tradiciones", List.of("belen", "cabalgata", "reyes magos", "romeria", "procesion", "pastorela", "pastolera")),
            Map.entry("infantil", List.of("cuentacuentos", "infantil", "infantiles", "ninos", "ninas", "familiar", "familias", "papa noel")),
            Map.entry("mayores", List.of("mayores")),
            Map.entry("juventud", List.of("juventud", "jovenes", "juvenil")),
            Map.entry("fiestas", List.of("fiestas patronales", "verbena", "fiesta", "baile", "nochevieja", "campanadas")));

    // Palabras del texto que describen una actividad aunque el titular no lo diga («¡La Navidad llega a Lozoyuela!»).
    private static final List<String> ACTIVIDAD_EN_TEXTO = List.of("concierto", "mercado", "mercadillo", "exhibicion", "espectaculo", "taller",
            "cuentacuentos", "proyeccion", "exposicion", "representacion", "actuacion", "chocolatada", "certamen", "carrera", "torneo",
            "senda", "teatro", "titeres", "pasacalles", "cabalgata", "belen"); // sin «visita» ni «ruta»: también son servicios (autobús, oficina móvil)

    private ClasificadorCandidatos() {}

    // Clasifica un candidato. municipioFuente es el de la fuente (null si es comarcal o regional) y hoy, la fecha de Madrid.
    public static Clasificacion clasificar(EventoExtraido e, MunicipioConocido municipioFuente, List<MunicipioConocido> ambito, LocalDate hoy) {
        return clasificar(e, municipioFuente, ambito, hoy, true);
    }

    // Igual, pero con areaAgenda=false (fuentes de carreras de toda España) no se marca FUERA_DE_AREA por citar un municipio
    // de fuera del norte de Madrid: para esas fuentes no es un error de ámbito.
    public static Clasificacion clasificar(EventoExtraido e, MunicipioConocido municipioFuente, List<MunicipioConocido> ambito, LocalDate hoy,
                                           boolean areaAgenda) {
        String titulo = normalizar(e.titulo());
        String texto = titulo + " " + normalizar(e.descripcion()) + " " + normalizar(e.lugar()) + " " + normalizar(e.direccion());
        List<String> avisos = new ArrayList<>();
        String categoria = categoriaSugerida(titulo, normalizar(e.descripcion()));
        ExtractorTexto.DatosTexto dt = ExtractorTexto.analizar(e.titulo(), e.descripcion(), e.fechaPublicacion(), hoy);

        // 1. Avisos administrativos: palabra de trámite en el titular y ninguna de evento.
        String palabraAdministrativa = primera(titulo, ADMINISTRATIVO);
        boolean pareceEvento = primera(titulo, EVENTO) != null;
        if (palabraAdministrativa != null && !pareceEvento) {
            return new Clasificacion(AVISO_ADMINISTRATIVO, "El titular contiene «" + palabraAdministrativa + "», propio de un trámite o aviso municipal",
                    null, false, null, null, null, avisos, dt);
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
        for (String nombre : areaAgenda ? FUERA_DEL_AMBITO : List.<String>of()) {
            if (contiene(sinAmbito, normalizar(nombre))) { fuera = nombre; break; }
        }
        if (fuera != null) {
            avisos.add("Menciona " + fuera + " (fuera del ámbito): comprueba dónde se celebra antes de asignar municipio");
            return new Clasificacion(FUERA_DE_AREA, "El texto menciona " + fuera + ", municipio fuera del ámbito de la agenda",
                    null, true, categoria, null, fuera, avisos, dt);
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

        // 3. Fechas: la estructurada de la fuente es la referencia; si no hay, la escrita en el texto (con su fragmento como
        // evidencia). Un evento que ya empezó pero no ha terminado está EN CURSO: nunca es pasado.
        if (dt.recurrencia() != null) avisos.add("Actividad recurrente («" + dt.recurrencia() + "»): revisa las fechas de cada sesión");
        if (e.fechaInicio() != null) {
            LocalDate ultimo = e.fechaFin() != null ? e.fechaFin() : e.fechaInicio();
            if (ultimo.isBefore(hoy)) return new Clasificacion(EVENTO_PASADO, "La fecha del evento en la fuente ya pasó", sugerido, incoherente, categoria, null, null, avisos, dt);
            if (incoherente) return new Clasificacion(REVISION_MANUAL, "Fecha fiable, pero el municipio no coincide con el de la fuente", sugerido, true, categoria, null, null, avisos, dt);
            String motivo = e.fechaInicio().isAfter(hoy) ? "Fecha de evento estructurada en la fuente" : "En curso hasta el " + ultimo + " (fecha estructurada en la fuente)";
            return new Clasificacion(PROXIMO_EVENTO, motivo, sugerido, false, categoria, null, null, avisos, dt);
        }
        avisos.add("Sin fecha estructurada" + (e.fechaPublicacion() != null ? " (la fecha de publicación del artículo no es la del evento)" : ""));
        ExtractorTexto.Intervalo iv = dt.intervalo();
        if (iv != null) {
            avisos.add("Fechas tomadas del texto: «" + iv.fragmento() + "»" + (iv.anioDeducido() ? " (año deducido de la fecha de publicación)" : "") + ": compruébalas");
            if (iv.ultimoDia().isBefore(hoy)) {
                return new Clasificacion(EVENTO_PASADO, "Las fechas escritas en el texto ya pasaron", sugerido, incoherente, categoria, iv.inicio(), iv.fragmento(), avisos, dt);
            }
            if (incoherente) {
                return new Clasificacion(REVISION_MANUAL, "Fecha en el texto, pero el municipio no coincide con el de la fuente", sugerido, true, categoria, iv.inicio(), iv.fragmento(), avisos, dt);
            }
            boolean actividadEnTexto = !pareceEvento && actividadDescritaEnTexto(normalizar(e.descripcion()), dt);
            if (!pareceEvento && !actividadEnTexto) {
                return new Clasificacion(REVISION_MANUAL, "Fecha en el texto, pero el titular no parece una actividad", sugerido, false, categoria, iv.inicio(), iv.fragmento(), avisos, dt);
            }
            if (actividadEnTexto) avisos.add("El titular no nombra la actividad: se reconoce por el texto (una fecha, hora y lugar concreto)");
            String motivo = iv.inicio().isAfter(hoy) ? "Fecha del evento escrita en el texto de la fuente"
                    : "En curso hasta el " + iv.ultimoDia() + " (fechas escritas en el texto de la fuente)";
            return new Clasificacion(PROXIMO_EVENTO, motivo, sugerido, false, categoria, iv.inicio(), iv.fragmento(), avisos, dt);
        }
        if (dt.fragmentoSinAnio() != null) avisos.add("Menciona «" + dt.fragmentoSinAnio() + "», pero no se toma como fecha del evento (sin año ni fecha de publicación, o es un plazo)");
        if (e.fechaPublicacion() != null) {
            LocalDate publicado = LocalDate.ofInstant(e.fechaPublicacion(), CalendarioEventos.MADRID);
            if (publicado.isBefore(hoy.minusDays(DIAS_NOTICIA_ANTIGUA))) {
                String motivo = "Publicado el " + publicado + " (hace más de " + DIAS_NOTICIA_ANTIGUA + " días) y sin fechas futuras en el texto";
                return new Clasificacion(pareceEvento ? EVENTO_PASADO : NOTICIA_GENERAL, motivo, sugerido, incoherente, pareceEvento ? categoria : null, null, null, avisos, dt);
            }
        }
        if (pareceEvento) {
            return new Clasificacion(REVISION_MANUAL, "Parece una actividad, pero no tiene fecha de evento fiable", sugerido, incoherente, categoria, null,
                    dt.fragmentoSinAnio(), avisos, dt);
        }
        return new Clasificacion(NOTICIA_GENERAL, "Sin fecha de evento ni palabras propias de una actividad", sugerido, incoherente, null, null, null, avisos, dt);
    }

    record FechaDetectada(LocalDate fecha, String fragmento, boolean anioDeducido) {}

    // Primera fecha (o intervalo) escrita en el texto normalizado, con el año completado como en ExtractorTexto.
    static FechaDetectada fechaEnTexto(String texto, Instant publicacion) {
        ExtractorTexto.DatosTexto d = ExtractorTexto.analizar(null, texto, publicacion);
        if (d.intervalo() != null) return new FechaDetectada(d.intervalo().inicio(), d.intervalo().fragmento(), d.intervalo().anioDeducido());
        return d.fragmentoSinAnio() == null ? null : new FechaDetectada(null, d.fragmentoSinAnio(), false);
    }

    // Slug de la categoría sugerida: la de mayor prioridad que aparezca en el titular y, si el titular no indica ninguna, la
    // de la primera actividad nombrada al comienzo del texto (sus primeras 60 palabras). Textos normalizados; null si nada coincide.
    static String categoriaSugerida(String tituloNormalizado, String textoNormalizado) {
        String porTitulo = primeraCategoria(tituloNormalizado);
        if (porTitulo != null || textoNormalizado == null || textoNormalizado.isBlank()) return porTitulo;
        String[] palabras = textoNormalizado.split(" ");
        String inicio = " " + String.join(" ", Arrays.copyOf(palabras, Math.min(palabras.length, 60))) + " ";
        String mejor = null;
        int posicion = Integer.MAX_VALUE;
        for (var c : CATEGORIAS) {
            for (String p : c.getValue()) {
                int i = inicio.indexOf(" " + p + " ");
                if (i >= 0 && i < posicion) { posicion = i; mejor = c.getKey(); }
            }
        }
        return mejor;
    }

    private static String primeraCategoria(String texto) {
        for (var c : CATEGORIAS) if (primera(texto, c.getValue()) != null) return c.getKey();
        return null;
    }

    // El titular nombra una actividad (concierto, mercado, taller…).
    static boolean tituloNombraActividad(String titulo) {
        return primera(normalizar(titulo), EVENTO) != null;
    }

    // Un texto describe una sola actividad concreta si da un día o un intervalo continuo (sin días sueltos, recurrencias ni
    // otras fechas), una hora, un lugar con nombre propio y alguna palabra de actividad.
    static boolean actividadDescritaEnTexto(String textoNormalizado, ExtractorTexto.DatosTexto dt) {
        return dt.intervalo() != null && !dt.intervalo().diasSueltos() && dt.recurrencia() == null && !dt.variasFechas()
                && dt.horaInicio() != null && IngestaService.lugarConNombrePropio(dt.lugar()) && primera(textoNormalizado, ACTIVIDAD_EN_TEXTO) != null;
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
