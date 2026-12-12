package es.localia.plataforma.service;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Extracción determinista de fechas, horas, lugar y recurrencia escritos en el texto de una noticia o de la página de un
// evento (sin IA ni servicios externos). Solo devuelve lo que el texto dice literalmente, con el fragmento como evidencia.
// El año solo se completa con la fecha de publicación del artículo; sin ella y sin año escrito, la fecha queda null.
public final class ExtractorTexto {
    // Intervalo detectado. fin es null si el texto da un único día. anioDeducido: el año sale de la fecha de publicación.
    // diasSueltos: días no consecutivos («5, 12 y 19 de diciembre»): del primero al último, pero no todos los días.
    public record Intervalo(LocalDate inicio, LocalDate fin, String fragmento, boolean anioDeducido, boolean diasSueltos) {
        public LocalDate ultimoDia() { return fin != null ? fin : inicio; }
    }

    // Todo lo detectado en un texto. Cualquier campo puede ser null. fragmentoSinAnio: fecha mencionada que no se puede usar
    // como fecha del evento (sin año ni fecha de publicación, o solo plazos de un trámite).
    // variasFechas: el texto del que sale la fecha cita además otras fechas de actividades distintas aún por llegar (p. ej. un
    // programa de Navidad): la elegida puede no ser la del evento y no se publica sin revisión.
    public record DatosTexto(Intervalo intervalo, String fragmentoSinAnio, LocalTime horaInicio, LocalTime horaFin, String lugar,
                             String recurrencia, boolean variasFechas) {}

    private static final String MES = "(enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre)";
    private static final String SEMANA = "(?:(?:lunes|martes|miercoles|jueves|viernes|sabado|domingo),?\\s+(?:dia\\s+)?)?";
    private static final String DIA = "(\\d{1,2})(?:º|o\\b)?";
    private static final String ANIO = "(?:,?\\s*(?:de|del)?\\s*(\\d{4}))?";
    private static final Map<String, Integer> MESES = Map.ofEntries(Map.entry("enero", 1), Map.entry("febrero", 2), Map.entry("marzo", 3),
            Map.entry("abril", 4), Map.entry("mayo", 5), Map.entry("junio", 6), Map.entry("julio", 7), Map.entry("agosto", 8),
            Map.entry("septiembre", 9), Map.entry("setiembre", 9), Map.entry("octubre", 10), Map.entry("noviembre", 11), Map.entry("diciembre", 12));

    // «del 5 de diciembre al 5 de enero», «desde el 28 de noviembre de 2026 hasta el 6 de enero de 2027», «del 2 al 7 de enero».
    private static final Pattern RANGO = Pattern.compile("\\b(?:del?|desde el|desde)\\s+" + SEMANA + DIA + "(?:\\s+de\\s+" + MES + ANIO + ")?"
            + "\\s+(?:y\\s+)?(?:al|a|hasta el|hasta)\\s+" + SEMANA + DIA + "\\s+de\\s+" + MES + ANIO);
    // «19, 20 y 21 de diciembre», «5 y 6 de diciembre de 2026».
    // También con día de la semana: «sábado 19 y domingo 20 de diciembre de 2026».
    private static final Pattern LISTA = Pattern.compile("\\b((?:\\d{1,2},\\s*" + SEMANA + ")*\\d{1,2})\\s+(?:y|e)\\s+" + SEMANA + "(\\d{1,2})\\s+de\\s+" + MES + ANIO);
    // «sábado 13 de diciembre», «13 de diciembre de 2026».
    private static final Pattern UNICA = Pattern.compile("\\b" + SEMANA + DIA + "\\s+de\\s+" + MES + ANIO);
    // «del 05/12/2026 al 05/01/2027», «13/12/2026», «13/12/26», «13-12-2026». Con punto o guion se exige el año de 4 cifras
    // («1.2.27» puede ser cualquier cosa) y el mismo separador en toda la fecha.
    private static final Pattern NUMERICA = Pattern.compile("\\b(\\d{1,2})([/.-])(\\d{1,2})\\2(\\d{4}|\\d{2})\\b"
            + "(?:\\s+(?:al|a|hasta el)\\s+(\\d{1,2})([/.-])(\\d{1,2})\\6(\\d{4}|\\d{2})\\b)?");
    // Números que parecen fechas pero forman parte de un nombre o una referencia («Plaza 2 de Mayo», «Real Decreto 5/12/2026»).
    private static final Pattern NO_ES_FECHA = Pattern.compile("(?:\\b(?:calle|plaza|pza\\.?|avenida|avda\\.?|paseo|colegio|ceip|instituto|ies|barrio"
            + "|decreto|ley|orden|resolucion|boe|bocm|expediente|numero|num\\.?)|\\bc/|\\bn\\.?\\s?º)\\s*(?:del?\\s+)?$");
    // Fechas de trámites (plazos, solicitudes, inscripciones, venta de entradas): no son la fecha del evento si hay otra.
    private static final Pattern TRAMITE = Pattern.compile("\\b(?:plazo|solicitud|solicitudes|inscripcion|inscripciones|presentacion|venta de entradas|matricula|reserva)\\b[^.]{0,60}$");
    // Fechas que el texto presenta como ya celebradas («el pasado 3 de diciembre», «se celebró el…») o que son la fecha del
    // propio artículo en el cuerpo de la página («Publicado el 11 de diciembre de 2026»).
    private static final Pattern PASADO = Pattern.compile("(?:pasado|pasada|celebrad[oa]s?|celebro|tuvo lugar|fue|publicad[oa]|actualizad[oa])\\s+(?:el\\s+|dia\\s+|los\\s+dias\\s+)?$");

    // «a las 18:00», «18.30 h», «a las 19 horas», «de 10:00 a 14:00 h».
    private static final Pattern HORA_RANGO = Pattern.compile("\\b(?:de|desde las|entre las)\\s+(?:las\\s+)?(\\d{1,2})(?:[:.](\\d{2}))?\\s*(?:h\\.?|horas|hrs\\.?)?\\s+"
            + "(?:a|hasta|y)\\s+(?:las\\s+)?(\\d{1,2})(?:[:.](\\d{2}))?\\s*(?:h\\b|horas|hrs)");
    private static final Pattern HORA_CONTEXTO = Pattern.compile("\\b(?:a las|a partir de las|desde las|hora:|horario:|hora de inicio:)\\s*(\\d{1,2})(?:[:.](\\d{2}))?(?!\\d)");
    private static final Pattern HORA_SUFIJO = Pattern.compile("\\b(\\d{1,2})[:.](\\d{2})\\s*(?:h\\b|horas|hrs)");
    // Hora pegada a una fecha completa, como en las fichas de agenda: «miércoles, 16 de diciembre de 2026 17:00».
    private static final Pattern FECHA_DE_PUBLICACION = Pattern.compile("publicad|actualizad|modificad|creado|escrito");
    private static final Pattern HORA_TRAS_FECHA = Pattern.compile("\\bde (?:19|20)\\d{2},?\\s+(\\d{1,2}):(\\d{2})(?!\\d)");

    // «Lugar: Casa de la Cultura», «📍 Casa de Cultura», «en la Plaza de la Constitución», «en el Centro Cultural Pablo Neruda».
    private static final Pattern LUGAR_ETIQUETA = Pattern.compile("(?iu)(?:\\b(?:lugar|ubicaci[oó]n|d[oó]nde)\\s*:|\\x{1F4CD})\\s*([^\\n.;|\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]{3,120})");
    private static final String TIPOS_LUGAR = "(?:[Pp]laza|[Pp]arque|[Cc]asa de (?:la )?[Cc]ultura"
            + "|[Cc]entro (?:[Cc]ultural|[Cc]ívico|[Cc]ivico|de [Mm]ayores|[Jj]uvenil|[Pp]olivalente|[Ss]ocial)|[Aa]uditorio|[Tt]eatro|[Pp]olideportivo|[Pp]abell[oó]n"
            + "|[Bb]iblioteca|[Ii]glesia|[Ee]rmita|[Ss]al[oó]n de (?:[Aa]ctos|[Pp]lenos)|[Cc]asa de (?:la )?[Jj]uventud|[Cc]entro de [Ll]ectura|[Cc]oworking|[Cc]arpa|[Ss]ala [A-ZÁÉÍÓÚ]|[Cc]olegio|CEIP|IES|[Ee]scuela de|[Cc]ampo de [Ff][uú]tbol"
            + "|[Ff]ront[oó]n|[Rr]ecinto [Ff]erial|[Ee]xplanada|[Mm]useo|[Cc]ine)";
    private static final Pattern LUGAR_TIPO = Pattern.compile("(?u)\\b(?:[Ee]n|[Dd]esde)\\s+(?:el\\s+|la\\s+|los\\s+|las\\s+)?(" + TIPOS_LUGAR
            + "\\b[^\\n.,;:()!?¡¿]{0,80})");
    // El lugar como sujeto: «la Plaza de Cotos de Monterrey se llenará de…», «el Polideportivo Municipal acogerá…».
    private static final Pattern LUGAR_SUJETO = Pattern.compile("(?u)\\b(?:[Ee]l|[Ll]a)\\s+(" + TIPOS_LUGAR + "\\b[^\\n.,;:()!?¡¿]{0,80}?)\\s+"
            + "(?:se (?:llenar[aá]|convertir[aá]|transformar[aá]|vestir[aá])|acoger[aá]|ser[aá] (?:el )?escenario)(?!\\p{L})");
    private static final Pattern LUGAR_CORTE = Pattern.compile("(?iu)\\s+(?:a las|a partir de|desde las|el (?:pr[oó]ximo|d[ií]a|lunes|martes|mi[eé]rcoles|jueves|viernes|s[aá]bado|domingo)"
            + "|los d[ií]as|del? \\d|y|e|donde|que|con|para|organizad|durante|hasta|mientras|anuncio|tras|cuando|se)\\b.*$");
    private static final int MAXIMO_PALABRAS_LUGAR = 8;

    // «todos los sábados», «cada domingo», «los martes y jueves».
    private static final Pattern RECURRENCIA = Pattern.compile("\\b(?:todos los|todas las|cada)\\s+(lunes|martes|miercoles|jueves|viernes|sabados?|domingos?|fines de semana|dias|semanas|meses)\\b"
            + "|\\blos\\s+(lunes|martes|miercoles|jueves|viernes|sabados|domingos)(?:\\s*(?:,|y)\\s*(?:lunes|martes|miercoles|jueves|viernes|sabados|domingos))+\\b");

    private ExtractorTexto() {}

    // Analiza el titular y el texto sin fecha de referencia (elige la primera fecha válida).
    public static DatosTexto analizar(String titulo, String texto, Instant publicacion) {
        return analizar(titulo, texto, publicacion, null);
    }

    // Analiza el titular y el texto. Las fechas del titular tienen prioridad. En el texto se ignoran las que se presentan
    // como ya celebradas y, si hay alternativas, las de trámites (plazos, inscripciones) y las ya pasadas respecto a hoy
    // (p. ej. «inscripciones hasta el 20 de noviembre; el mercado será el 19 de diciembre»). publicacion (pubDate o fecha
    // del artículo) solo sirve para completar un año no escrito.
    public static DatosTexto analizar(String titulo, String texto, Instant publicacion, LocalDate hoy) {
        LocalDate pub = publicacion == null ? null : LocalDate.ofInstant(publicacion, CalendarioEventos.MADRID);
        String t = suave(titulo);
        String d = suave(texto);
        Detectada det = mejorFecha(t, pub, hoy);
        String origen = t;
        if (det == null) {
            det = mejorFecha(d, pub, hoy);
            origen = d;
        }
        boolean varias = det != null && det.intervalo() != null && otrasFechas(origen, pub, hoy, det.intervalo());
        LocalTime[] horas = horas(t + " . " + d);
        String lugar = lugar(titulo);
        if (lugar == null) lugar = lugar(texto);
        Matcher r = RECURRENCIA.matcher(t + " . " + d);
        String recurrencia = r.find() ? r.group() : null;
        if (recurrencia == null && det != null && det.intervalo() != null && det.intervalo().diasSueltos()) recurrencia = "días sueltos: " + det.fragmento();
        return new DatosTexto(det == null ? null : det.intervalo(), det == null || det.intervalo() != null ? null : det.fragmento(),
                horas[0], horas[1], lugar, recurrencia, varias);
    }

    // ¿Hay en el texto otra fecha de actividad (no de trámite, no terminada) distinta de la elegida?
    private static boolean otrasFechas(String s, LocalDate pub, LocalDate hoy, Intervalo elegida) {
        for (Detectada x : fechas(s, pub)) {
            if (x.intervalo() == null || TRAMITE.matcher(s.substring(Math.max(0, x.posicion() - 70), x.posicion())).find()) continue;
            if (hoy != null && x.intervalo().ultimoDia().isBefore(hoy)) continue;
            if (!x.intervalo().inicio().equals(elegida.inicio()) || !Objects.equals(x.intervalo().fin(), elegida.fin())) return true;
        }
        return false;
    }

    // Detección con fragmento: intervalo null si falta el año y no hay fecha de publicación (no se inventa).
    private record Detectada(Intervalo intervalo, String fragmento, int posicion, int longitud) {}

    // Fecha preferida: la primera que no es de un trámite y no ha terminado; si no hay, la primera que no es de un trámite.
    // Si solo hay fechas de trámites, ninguna es la del evento: se devuelve solo el fragmento (intervalo null).
    private static Detectada mejorFecha(String s, LocalDate pub, LocalDate hoy) {
        List<Detectada> todas = fechas(s, pub);
        if (todas.isEmpty()) return null;
        List<Detectada> evento = todas.stream().filter(x -> !TRAMITE.matcher(s.substring(Math.max(0, x.posicion() - 70), x.posicion())).find()).toList();
        if (hoy != null) {
            for (Detectada x : evento) if (x.intervalo() != null && !x.intervalo().ultimoDia().isBefore(hoy)) return x;
        }
        if (evento.isEmpty()) return new Detectada(null, todas.get(0).fragmento(), todas.get(0).posicion(), todas.get(0).longitud());
        return evento.get(0);
    }

    // Fechas del texto en orden, sin las presentadas como ya celebradas ni las contenidas en un rango ya detectado (a igual
    // posición gana la coincidencia más larga: un rango sobre su primer día).
    private static List<Detectada> fechas(String s, LocalDate pub) {
        if (s.isEmpty()) return List.of();
        List<Detectada> todas = new ArrayList<>();
        Matcher m = RANGO.matcher(s);
        while (m.find()) añadir(todas, s, m, rango(m, pub));
        m = LISTA.matcher(s);
        while (m.find()) añadir(todas, s, m, lista(m, pub));
        m = UNICA.matcher(s);
        while (m.find()) añadir(todas, s, m, unica(m, pub));
        m = NUMERICA.matcher(s);
        while (m.find()) añadir(todas, s, m, numerica(m));
        todas.sort(Comparator.comparingInt(Detectada::posicion).thenComparing(Comparator.comparingInt(Detectada::longitud).reversed()));
        int cubiertoHasta = -1;
        List<Detectada> validas = new ArrayList<>();
        for (Detectada x : todas) {
            if (x.posicion() < cubiertoHasta) continue; // fecha dentro de un rango ya considerado (p. ej. «5 de enero» de «del 5 de diciembre al 5 de enero»)
            cubiertoHasta = x.posicion() + x.longitud();
            String antes = s.substring(Math.max(0, x.posicion() - 25), x.posicion());
            if (PASADO.matcher(antes).find() || NO_ES_FECHA.matcher(antes).find()) continue;
            validas.add(x);
        }
        return validas;
    }

    // Añade la coincidencia si es una fecha válida; [-1] marca «sin año deducible» (se conserva el fragmento).
    private static void añadir(List<Detectada> lista, String s, Matcher m, Object resultado) {
        if (resultado == null) return;
        Intervalo i = resultado instanceof Intervalo iv ? iv : null;
        lista.add(new Detectada(i, recortar(m.group().strip(), 120), m.start(), m.end() - m.start()));
    }

    private static final Object SIN_ANIO = new Object();

    // Rango «del D [de MES [AAAA]] al D de MES [AAAA]». Sin año, se deduce del día FINAL (el más cercano a la publicación)
    // y el inicio cae en el mismo año o en el anterior si su mes es posterior (diciembre → enero).
    private static Object rango(Matcher m, LocalDate pub) {
        int d1 = entero(m.group(1)), d2 = entero(m.group(4));
        int mes2 = MESES.get(m.group(5));
        int mes1 = m.group(2) != null ? MESES.get(m.group(2)) : mes2;
        Integer a1 = m.group(3) != null ? entero(m.group(3)) : null, a2 = m.group(6) != null ? entero(m.group(6)) : null;
        boolean deducido = false;
        if (a1 == null && a2 == null) {
            if (pub == null) return SIN_ANIO;
            a2 = anioCercano(mes2, d2, pub);
            if (a2 == null) return null;
            deducido = true;
        }
        if (a1 == null) a1 = mes1 > mes2 ? a2 - 1 : a2;
        if (a2 == null) a2 = mes2 < mes1 ? a1 + 1 : a1;
        return intervalo(a1, mes1, d1, a2, mes2, d2, m.group(), deducido);
    }

    // Lista «D, D y D de MES [AAAA]»: del primer día al último; si no son consecutivos se marca como días sueltos.
    private static Object lista(Matcher m, LocalDate pub) {
        String[] dias = m.group(1).replaceAll("[^0-9,]", "").split(",");
        int primero = entero(dias[0].strip()), ultimo = entero(m.group(2));
        int mes = MESES.get(m.group(3));
        Integer anio = m.group(4) != null ? entero(m.group(4)) : null;
        boolean deducido = false;
        if (anio == null) {
            if (pub == null) return SIN_ANIO;
            anio = anioCercano(mes, primero, pub);
            if (anio == null) return null;
            deducido = true;
        }
        // Días no consecutivos («12, 13, 19 y 20 de diciembre»): el intervalo llega al último día para no caducar antes de
        // tiempo, y se marca como días sueltos (aviso para el revisor).
        boolean consecutivos = ultimo - primero == dias.length;
        Intervalo i = intervalo(anio, mes, primero, anio, mes, ultimo, m.group(), deducido);
        return i == null || consecutivos ? i : new Intervalo(i.inicio(), i.fin(), i.fragmento(), i.anioDeducido(), true);
    }

    // Fecha única «[día de la semana] D de MES [AAAA]».
    private static Object unica(Matcher m, LocalDate pub) {
        int dia = entero(m.group(1));
        int mes = MESES.get(m.group(2));
        Integer anio = m.group(3) != null ? entero(m.group(3)) : null;
        boolean deducido = false;
        if (anio == null) {
            if (pub == null) return SIN_ANIO;
            anio = anioCercano(mes, dia, pub);
            if (anio == null) return null;
            deducido = true;
        }
        return intervalo(anio, mes, dia, anio, mes, dia, m.group(), deducido);
    }

    // Fecha numérica día/mes/año (o un rango de dos). Con punto o guion y año de dos cifras no se acepta.
    private static Object numerica(Matcher m) {
        if (!m.group(2).equals("/") && m.group(4).length() == 2) return null;
        int a1 = anioCompleto(m.group(4));
        boolean conFin = m.group(5) != null && (m.group(6).equals("/") || m.group(8).length() == 4);
        if (!conFin) return intervalo(a1, entero(m.group(3)), entero(m.group(1)), a1, entero(m.group(3)), entero(m.group(1)), m.group(), false);
        return intervalo(a1, entero(m.group(3)), entero(m.group(1)), anioCompleto(m.group(8)), entero(m.group(7)), entero(m.group(5)), m.group(), false);
    }

    // Intervalo validado: fechas reales, fin no anterior al inicio y como máximo un año de duración. Si el fin no es
    // coherente se conserva solo el inicio.
    private static Intervalo intervalo(int a1, int m1, int d1, int a2, int m2, int d2, String fragmento, boolean deducido) {
        LocalDate inicio;
        try { inicio = LocalDate.of(a1, m1, d1); } catch (DateTimeException imposible) { return null; }
        LocalDate fin = null;
        try {
            LocalDate f = LocalDate.of(a2, m2, d2);
            if (f.isAfter(inicio) && ChronoUnit.DAYS.between(inicio, f) <= 366) fin = f;
        } catch (DateTimeException imposible) { /* fin imposible: solo el inicio */ }
        return new Intervalo(inicio, fin, recortar(fragmento.strip(), 120), deducido, false);
    }

    // Año de una fecha sin año: el que deja la fecha más cerca de la publicación, hacia delante o hacia atrás (un artículo
    // de diciembre que anuncia «3 de enero» → enero siguiente; una crónica de octubre sobre «12 de agosto» → agosto pasado).
    // Fecha imposible (p. ej. 29 de febrero en ningún año cercano) → null.
    private static Integer anioCercano(int mes, int dia, LocalDate pub) {
        Integer mejor = null;
        long distancia = Long.MAX_VALUE;
        for (int anio = pub.getYear() - 1; anio <= pub.getYear() + 1; anio++) {
            try {
                long d = Math.abs(ChronoUnit.DAYS.between(pub, LocalDate.of(anio, mes, dia)));
                if (d < distancia) { distancia = d; mejor = anio; }
            } catch (DateTimeException imposible) { /* ese año no tiene ese día */ }
        }
        return mejor;
    }

    // Hora de inicio (primero la pegada a una fecha completa, como en las fichas de agenda, salvo la de publicación o
    // actualización de la página) y, si el texto da un intervalo, de fin. Horas imposibles se ignoran.
    static LocalTime[] horas(String s) {
        Matcher f = HORA_TRAS_FECHA.matcher(s);
        while (f.find()) {
            String antes = s.substring(Math.max(0, f.start() - 60), f.start()).toLowerCase(Locale.ROOT);
            if (FECHA_DE_PUBLICACION.matcher(antes).find()) continue;
            LocalTime h = hora(f.group(1), f.group(2));
            if (h != null) return new LocalTime[]{h, null};
        }
        Matcher r = HORA_RANGO.matcher(s);
        if (r.find()) {
            LocalTime a = hora(r.group(1), r.group(2)), b = hora(r.group(3), r.group(4));
            if (a != null) return new LocalTime[]{a, b != null && b.isAfter(a) ? b : null};
        }
        for (Pattern p : List.of(HORA_CONTEXTO, HORA_SUFIJO)) {
            Matcher m = p.matcher(s);
            while (m.find()) {
                LocalTime h = hora(m.group(1), m.group(2));
                if (h != null) return new LocalTime[]{h, null};
            }
        }
        return new LocalTime[]{null, null};
    }

    // Hora válida (0–23, 0–59) o null.
    private static LocalTime hora(String h, String min) {
        int hh = entero(h), mm = min == null ? 0 : entero(min);
        return hh <= 23 && mm <= 59 ? LocalTime.of(hh, mm) : null;
    }

    // Lugar escrito en el texto original (conserva mayúsculas y tildes): etiquetado («Lugar:», 📍), introducido por «en»
    // o «desde», o como sujeto de la frase («la Plaza Mayor se llenará…»). Se corta antes de horas, fechas, conjunciones o
    // subordinadas y como máximo a 8 palabras.
    static String lugar(String texto) {
        if (texto == null || texto.isBlank()) return null;
        String s = texto.length() > 6000 ? texto.substring(0, 6000) : texto;
        Matcher m = LUGAR_ETIQUETA.matcher(s);
        String bruto = m.find() ? m.group(1) : null;
        if (bruto == null) {
            m = LUGAR_TIPO.matcher(s);
            bruto = m.find() ? m.group(1) : null;
        }
        if (bruto == null) {
            m = LUGAR_SUJETO.matcher(s);
            bruto = m.find() ? m.group(1) : null;
        }
        if (bruto == null) return null;
        String l = LUGAR_CORTE.matcher(bruto.strip().replaceFirst("(?iu)^(?:lugar|ubicaci[oó]n|d[oó]nde)\\s*:\\s*", "")).replaceAll("").replaceAll("\\s+", " ").strip();
        String[] palabras = l.split(" ");
        if (palabras.length > MAXIMO_PALABRAS_LUGAR) l = String.join(" ", Arrays.copyOf(palabras, MAXIMO_PALABRAS_LUGAR));
        l = l.replaceAll("(?iu)\\s+(?:de|del|la|el|en|y|a)$", "").replaceAll("[\\s,;:·–-]+$", "").strip();
        return l.length() < 4 ? null : recortar(l, 120);
    }

    // Minúsculas sin tildes, con la puntuación (barras, dos puntos) conservada y espacios simples.
    static String suave(String v) {
        if (v == null) return "";
        String s = Normalizer.normalize(v.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.replaceAll("\\s+", " ").strip();
    }

    private static int entero(String v) { return Integer.parseInt(v); }

    private static int anioCompleto(String v) { return v.length() == 2 ? 2000 + entero(v) : entero(v); }

    private static String recortar(String v, int maximo) {
        return v == null || v.length() <= maximo ? v : v.substring(0, maximo - 1).strip() + "…";
    }
}
