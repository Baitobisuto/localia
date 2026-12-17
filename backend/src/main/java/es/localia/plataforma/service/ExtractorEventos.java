package es.localia.plataforma.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Convierte el contenido descargado de una fuente en eventos estructurados. Todo el texto es dato no fiable: se limpia
// (sin HTML, sin caracteres de control ni de dirección), se recorta y nunca se interpreta como instrucciones.
// Si un dato no aparece en la fuente, queda en null: el extractor no deduce fechas, horas ni precios.
public final class ExtractorEventos {
    // fechaPublicacion es la fecha del artículo en el origen (p. ej. pubDate de RSS): es evidencia, nunca la fecha del evento.
    public record EventoExtraido(String idExterno, String titulo, String descripcion, LocalDate fechaInicio, LocalTime horaInicio,
                                 LocalDate fechaFin, LocalTime horaFin, String lugar, String direccion, Boolean gratuito, String precio,
                                 String organizador, String url, String estadoEvento, Instant fechaPublicacion) {
        public EventoExtraido(String idExterno, String titulo, String descripcion, LocalDate fechaInicio, LocalTime horaInicio,
                              LocalDate fechaFin, LocalTime horaFin, String lugar, String direccion, Boolean gratuito, String precio,
                              String organizador, String url, String estadoEvento) {
            this(idExterno, titulo, descripcion, fechaInicio, horaInicio, fechaFin, horaFin, lugar, direccion, gratuito, precio, organizador, url,
                    estadoEvento, null);
        }
    }

    public static final int MAXIMO_EVENTOS = 200;
    private static final ZoneId MADRID = CalendarioEventos.MADRID;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern ENTIDAD_NUMERICA = Pattern.compile("&#(x?)([0-9a-fA-F]{1,6});");
    private static final Pattern TIPO_JSON_LD = Pattern.compile("type\\s*=\\s*[\"']?application/ld\\+json", Pattern.CASE_INSENSITIVE);

    private ExtractorEventos() {}

    // Elige el extractor según la estrategia de la fuente.
    public static List<EventoExtraido> extraer(String estrategia, String contenido) {
        return switch (estrategia) {
            case "ICAL" -> ical(contenido);
            case "API_WORDPRESS_EVENTOS" -> wordpressEventos(contenido);
            case "RSS" -> rss(contenido);
            case "HTML" -> jsonLd(contenido);
            default -> List.of();
        };
    }

    // iCalendar (RFC 5545): VEVENT con DTSTART/DTEND en fecha, hora local con TZID, UTC o flotante (Madrid).
    static List<EventoExtraido> ical(String texto) {
        String desplegado = texto.replace("\r\n", "\n").replaceAll("\n[ \t]", "");
        List<EventoExtraido> eventos = new ArrayList<>();
        Map<String, String[]> props = null;
        for (String linea : desplegado.split("\n")) {
            if (linea.equals("BEGIN:VEVENT")) { props = new HashMap<>(); continue; }
            if (linea.equals("END:VEVENT") && props != null) {
                EventoExtraido e = eventoIcal(props);
                if (e != null) eventos.add(e);
                props = null;
                if (eventos.size() >= MAXIMO_EVENTOS) break;
                continue;
            }
            if (props == null) continue;
            int dosPuntos = indiceValor(linea);
            if (dosPuntos < 0) continue;
            String cabecera = linea.substring(0, dosPuntos);
            String nombre = cabecera.split(";")[0].toUpperCase(Locale.ROOT);
            props.putIfAbsent(nombre, new String[]{cabecera, linea.substring(dosPuntos + 1)});
        }
        return eventos;
    }

    // Posición de los dos puntos que separan parámetros y valor, ignorando los que van entre comillas.
    private static int indiceValor(String linea) {
        boolean comillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"') comillas = !comillas;
            else if (c == ':' && !comillas) return i;
        }
        return -1;
    }

    private static EventoExtraido eventoIcal(Map<String, String[]> p) {
        String titulo = limpiar(textoIcal(valor(p, "SUMMARY")), 200);
        LocalDateTime[] inicio = fechaIcal(p.get("DTSTART"));
        if (titulo == null || inicio == null) return null;
        LocalDateTime[] fin = fechaIcal(p.get("DTEND"));
        boolean diaCompleto = p.get("DTSTART")[0].toUpperCase(Locale.ROOT).contains("VALUE=DATE") || valor(p, "DTSTART").strip().length() == 8;
        LocalDate fechaFin = null;
        LocalTime horaFin = null;
        if (fin != null) {
            LocalDate f = fin[0].toLocalDate();
            if (diaCompleto) f = f.minusDays(1); // DTEND de día completo es exclusivo
            if (f.isAfter(inicio[0].toLocalDate())) fechaFin = f;
            if (!diaCompleto) horaFin = fin[0].toLocalTime();
        }
        String estado = "CANCELLED".equalsIgnoreCase(Objects.toString(valor(p, "STATUS"), "").strip()) ? "CANCELADO" : "PROGRAMADO";
        String lugar = limpiar(textoIcal(valor(p, "LOCATION")), 300);
        return new EventoExtraido(limpiar(valor(p, "UID"), 300), titulo, limpiar(textoIcal(valor(p, "DESCRIPTION")), 5000), inicio[0].toLocalDate(),
                diaCompleto ? null : inicio[0].toLocalTime(), fechaFin, horaFin, recortar(lugar, 200), null, null, null, null,
                urlSegura(valor(p, "URL")), estado);
    }

    private static String valor(Map<String, String[]> p, String nombre) {
        String[] v = p.get(nombre);
        return v == null ? null : v[1];
    }

    // Fecha de iCal convertida a hora local de Madrid. Devuelve null si no se puede interpretar.
    private static LocalDateTime[] fechaIcal(String[] prop) {
        if (prop == null) return null;
        String v = prop[1].strip();
        try {
            if (v.length() == 8) return new LocalDateTime[]{LocalDate.parse(v, DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay()};
            LocalDateTime local = LocalDateTime.parse(v.replace("Z", ""), DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"));
            if (v.endsWith("Z")) return new LocalDateTime[]{local.atZone(ZoneOffset.UTC).withZoneSameInstant(MADRID).toLocalDateTime()};
            Matcher tz = Pattern.compile("TZID=\"?([^;:\"]+)").matcher(prop[0]);
            if (tz.find()) {
                try { return new LocalDateTime[]{local.atZone(ZoneId.of(tz.group(1))).withZoneSameInstant(MADRID).toLocalDateTime()}; }
                catch (DateTimeException ignorado) { /* zona desconocida: se asume Madrid */ }
            }
            return new LocalDateTime[]{local};
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static String textoIcal(String v) {
        return v == null ? null : v.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\");
    }

    // API REST de The Events Calendar (WordPress): /wp-json/tribe/events/v1/events, fechas en hora local del sitio. Algunos
    // sitios anteponen una marca BOM UTF-8 al JSON (Manzanares El Real): se ignora.
    static List<EventoExtraido> wordpressEventos(String texto) {
        List<EventoExtraido> eventos = new ArrayList<>();
        try {
            JsonNode raiz = JSON.readTree(texto != null && texto.startsWith("\uFEFF") ? texto.substring(1) : texto);
            for (JsonNode e : raiz.path("events")) {
                if (eventos.size() >= MAXIMO_EVENTOS) break;
                String titulo = limpiar(e.path("title").asText(null), 200);
                LocalDateTime inicio = fechaWordpress(e.path("start_date").asText(null));
                if (titulo == null || inicio == null) continue;
                LocalDateTime fin = fechaWordpress(e.path("end_date").asText(null));
                boolean diaCompleto = e.path("all_day").asBoolean(false);
                JsonNode venue = e.path("venue");
                String coste = limpiar(e.path("cost").asText(null), 120);
                String organizador = e.path("organizer").isArray() && !e.path("organizer").isEmpty() ? limpiar(e.path("organizer").get(0).path("organizer").asText(null), 200) : null;
                eventos.add(new EventoExtraido(e.hasNonNull("id") ? e.get("id").asText() : null, titulo, limpiar(e.path("description").asText(null), 5000),
                        inicio.toLocalDate(), diaCompleto ? null : inicio.toLocalTime(),
                        fin != null && fin.toLocalDate().isAfter(inicio.toLocalDate()) ? fin.toLocalDate() : null,
                        fin != null && !diaCompleto && fin.isAfter(inicio) ? fin.toLocalTime() : null,
                        venue.isObject() ? limpiar(venue.path("venue").asText(null), 200) : null,
                        venue.isObject() ? limpiar(String.join(", ", textos(venue.path("address").asText(null), venue.path("city").asText(null))), 300) : null,
                        esGratis(coste), esGratis(coste) == Boolean.TRUE ? null : coste, organizador, urlSegura(e.path("url").asText(null)),
                        "canceled".equalsIgnoreCase(e.path("status").asText("")) ? "CANCELADO" : "PROGRAMADO"));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Respuesta JSON de eventos no válida");
        }
        return eventos;
    }

    private static LocalDateTime fechaWordpress(String v) {
        if (v == null || v.isBlank()) return null;
        try { return LocalDateTime.parse(v.strip(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); }
        catch (DateTimeException e) { return null; }
    }

    // RSS 2.0: titular, enlace y texto de cada noticia (el más completo entre description y content:encoded, sin las
    // coletillas automáticas de WordPress). Sin fecha de evento: la de publicación (pubDate) se guarda solo como evidencia
    // del artículo y nunca se usa como fecha del evento; las fechas escritas en el texto las detecta ExtractorTexto.
    static List<EventoExtraido> rss(String texto) {
        List<EventoExtraido> eventos = new ArrayList<>();
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setFeature("http://xml.org/sax/features/external-general-entities", false);
            f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            Document doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)));
            NodeList items = doc.getElementsByTagName("item");
            for (int i = 0; i < items.getLength() && eventos.size() < 50; i++) {
                Element item = (Element) items.item(i);
                String titulo = limpiar(hijo(item, "title"), 200);
                String enlace = urlSegura(hijo(item, "link"));
                if (titulo == null || enlace == null) continue;
                String guid = hijo(item, "guid");
                eventos.add(new EventoExtraido(limpiar(guid != null ? guid : enlace, 300), titulo, textoRss(hijo(item, "description"), hijo(item, "content:encoded")),
                        null, null, null, null, null, null, null, null, null, enlace, "PROGRAMADO", fechaRss(hijo(item, "pubDate"))));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Feed RSS no válido");
        }
        return eventos;
    }

    private static final Pattern COLETILLA_WORDPRESS = Pattern.compile("(?is)(?:the post\\s.{0,400}?\\sappeared first on\\s.{0,200}$"
            + "|la entrada\\s.{0,400}?\\sse public[oó] primero en\\s.{0,200}$|\\[(?:…|\\.\\.\\.|&#8230;|&hellip;)\\]|leer m[aá]s\\s*$)");

    // Texto de un item RSS: el más largo entre description y content:encoded, limpio y sin coletillas ni «[…]».
    static String textoRss(String descripcion, String contenido) {
        String d = sinColetillas(limpiar(descripcion, 5000)), c = sinColetillas(limpiar(contenido, 5000));
        if (d == null) return c;
        if (c == null) return d;
        return c.length() >= d.length() ? c : d;
    }

    // Quita las coletillas automáticas («The post… appeared first», «[…]», «Leer más»); lo que queda corto → null.
    private static String sinColetillas(String v) {
        if (v == null) return null;
        String t = COLETILLA_WORDPRESS.matcher(v).replaceAll("").strip();
        return t.length() < 3 ? null : t;
    }

    // Lo útil de la página original de una noticia: eventos schema.org (JSON-LD) y el texto del cuerpo del artículo.
    public record PaginaArticulo(List<EventoExtraido> eventos, String texto) {}

    // Lee la página original de un artículo. El cuerpo se busca por marcas habituales (articleBody, entry-content,
    // Elementor theme-post-content, entry, ficha de iCagenda, article, main) hasta el pie o los comentarios; sin marca no se devuelve texto (evita menús y pies de página).
    public static PaginaArticulo paginaArticulo(String html) {
        if (html == null || html.isBlank()) return new PaginaArticulo(List.of(), null);
        String min = minusculas(html);
        int inicio = -1;
        for (String marca : List.of("itemprop=\"articlebody\"", "class=\"entry-content", "class=\"post-content", "theme-post-content",
                "class=\"item-page", "class=\"entry ", "class=\"entry\"", "id=\"icagenda\"", "<article", "<main")) {
            inicio = min.indexOf(marca);
            if (inicio >= 0) break;
        }
        String texto = null;
        if (inicio >= 0) {
            int fin = Math.min(html.length(), inicio + 40_000);
            for (String corte : List.of("<footer", "id=\"comments\"", "class=\"sharedaddy", "class=\"related", "</article", "</main")) {
                int i = min.indexOf(corte, inicio + 20);
                if (i > 0 && i < fin) fin = i;
            }
            texto = sinColetillas(limpiar(html.substring(min.indexOf('>', inicio) + 1 > 0 ? Math.min(min.indexOf('>', inicio) + 1, fin) : inicio, fin), 5000));
        }
        return new PaginaArticulo(jsonLd(html), texto);
    }

    // pubDate de RSS (RFC 1123). Vacía o mal formada → null.
    static Instant fechaRss(String v) {
        if (v == null || v.isBlank()) return null;
        try { return ZonedDateTime.parse(v.strip(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant(); }
        catch (DateTimeException e) { return null; }
    }

    private static String hijo(Element e, String nombre) {
        NodeList l = e.getElementsByTagName(nombre);
        return l.getLength() == 0 ? null : l.item(0).getTextContent();
    }

    // Datos estructurados schema.org/Event incrustados como JSON-LD en una página HTML: en la raíz, en @graph o dentro de una
    // ItemList (itemListElement[].item, como los calendarios de GoTrail con SportsEvent).
    static List<EventoExtraido> jsonLd(String html) {
        List<EventoExtraido> eventos = new ArrayList<>();
        for (String bloque : bloquesJsonLd(html)) {
            if (eventos.size() >= MAXIMO_EVENTOS) break;
            try {
                Deque<JsonNode> pendientes = new ArrayDeque<>(List.of(JSON.readTree(bloque)));
                int visitados = 0;
                while (!pendientes.isEmpty() && visitados++ < 2000) {
                    JsonNode n = pendientes.pop();
                    if (n.isArray()) { n.forEach(pendientes::add); continue; }
                    if (!n.isObject()) continue;
                    if (n.has("@graph")) pendientes.add(n.get("@graph"));
                    if (n.has("itemListElement")) pendientes.add(n.get("itemListElement"));
                    if (n.path("item").isObject()) pendientes.add(n.get("item"));
                    if (esEvento(n.path("@type"))) {
                        EventoExtraido e = eventoJsonLd(n);
                        if (e != null) eventos.add(e);
                    }
                }
            } catch (Exception ignorado) { /* bloque JSON-LD mal formado: se ignora */ }
        }
        return eventos;
    }

    // Contenido de los <script type="application/ld+json"> con búsquedas indexOf (lineal; sin expresiones regulares que
    // puedan disparar retroceso cuadrático con HTML hostil).
    static List<String> bloquesJsonLd(String html) {
        List<String> bloques = new ArrayList<>();
        String minusculas = minusculas(html);
        int desde = 0;
        while (bloques.size() < 50) {
            int inicio = minusculas.indexOf("<script", desde);
            if (inicio < 0) break;
            int finEtiqueta = minusculas.indexOf('>', inicio);
            if (finEtiqueta < 0) break;
            int cierre = minusculas.indexOf("</script", finEtiqueta);
            if (cierre < 0) break;
            String etiqueta = html.substring(inicio, Math.min(finEtiqueta, inicio + 300));
            if (TIPO_JSON_LD.matcher(etiqueta).find()) bloques.add(html.substring(finEtiqueta + 1, cierre));
            desde = cierre + 8;
        }
        return bloques;
    }

    private static boolean esEvento(JsonNode tipo) {
        if (tipo.isArray()) { for (JsonNode t : tipo) if (esEvento(t)) return true; return false; }
        String t = tipo.asText("");
        return t.endsWith("Event") && !t.contains(" ");
    }

    private static EventoExtraido eventoJsonLd(JsonNode n) {
        String titulo = limpiar(n.path("name").asText(null), 200);
        OffsetOLocal inicio = fechaIso(n.path("startDate").asText(null));
        if (titulo == null || inicio == null) return null;
        OffsetOLocal fin = fechaIso(n.path("endDate").asText(null));
        JsonNode lugarNodo = n.path("location").isArray() ? n.path("location").path(0) : n.path("location");
        String lugar = lugarNodo.isTextual() ? limpiar(lugarNodo.asText(), 200) : limpiar(lugarNodo.path("name").asText(null), 200);
        JsonNode dir = lugarNodo.path("address");
        String direccion = dir.isTextual() ? limpiar(dir.asText(), 300)
                : limpiar(String.join(", ", textos(dir.path("streetAddress").asText(null), dir.path("addressLocality").asText(null))), 300);
        JsonNode oferta = n.path("offers").isArray() ? n.path("offers").path(0) : n.path("offers");
        // Boolean.valueOf: con un boolean primitivo el ternario desempaquetaba el null y la excepción descartaba el evento.
        Boolean gratis = n.path("isAccessibleForFree").isBoolean() ? Boolean.valueOf(n.path("isAccessibleForFree").asBoolean())
                : oferta.has("price") && oferta.path("price").asText("").matches("0+([.,]0+)?") ? Boolean.TRUE : null;
        String precio = !Boolean.TRUE.equals(gratis) && oferta.has("price") ? limpiar(oferta.path("price").asText() + " " + oferta.path("priceCurrency").asText(""), 120) : null;
        String estado = n.path("eventStatus").asText("");
        JsonNode org = n.path("organizer").isArray() ? n.path("organizer").path(0) : n.path("organizer");
        return new EventoExtraido(limpiar(n.path("@id").asText(null), 300), titulo, limpiar(n.path("description").asText(null), 5000),
                inicio.fecha(), inicio.hora(), fin != null && fin.fecha().isAfter(inicio.fecha()) ? fin.fecha() : null,
                fin != null && inicio.hora() != null ? fin.hora() : null, lugar, direccion, gratis, precio,
                org.isTextual() ? limpiar(org.asText(), 200) : limpiar(org.path("name").asText(null), 200), urlSegura(n.path("url").asText(null)),
                estado.endsWith("EventCancelled") ? "CANCELADO" : estado.endsWith("EventPostponed") ? "APLAZADO" : estado.endsWith("EventRescheduled") ? "REPROGRAMADO" : "PROGRAMADO");
    }

    private record OffsetOLocal(LocalDate fecha, LocalTime hora) {}

    // Fecha ISO 8601 de schema.org (solo fecha, local o con desfase) convertida a Madrid.
    private static OffsetOLocal fechaIso(String v) {
        if (v == null || v.isBlank()) return null;
        String s = v.strip();
        try {
            if (s.length() == 10) return new OffsetOLocal(LocalDate.parse(s), null);
            if (s.endsWith("Z") || s.matches(".*[+-]\\d{2}:?\\d{2}$")) {
                LocalDateTime l = OffsetDateTime.parse(s.replaceAll("([+-]\\d{2})(\\d{2})$", "$1:$2")).atZoneSameInstant(MADRID).toLocalDateTime();
                return new OffsetOLocal(l.toLocalDate(), l.toLocalTime());
            }
            LocalDateTime l = LocalDateTime.parse(s);
            return new OffsetOLocal(l.toLocalDate(), l.toLocalTime());
        } catch (DateTimeException e) {
            return null;
        }
    }

    // «gratis», «gratuito», «free», «entrada libre» o 0 → TRUE; cualquier otro texto → FALSE; vacío → null (no consta).
    static Boolean esGratis(String coste) {
        if (coste == null || coste.isBlank()) return null;
        String c = coste.toLowerCase(Locale.ROOT);
        if (c.matches(".*\\b(gratis|gratuit[oa]|free|entrada libre)\\b.*") || c.matches("0+([.,]0+)?\\s*€?")) return Boolean.TRUE;
        return Boolean.FALSE;
    }

    private static List<String> textos(String... valores) {
        return Arrays.stream(valores).filter(v -> v != null && !v.isBlank()).toList();
    }

    // Solo URL http(s) absolutas, sin espacios ni credenciales.
    static String urlSegura(String valor) {
        if (valor == null) return null;
        String v = valor.strip();
        if (v.length() > 2000 || !v.matches("https?://[^\\s<>\"'@]+")) return null;
        return v;
    }

    // Texto plano seguro: quita HTML y entidades, caracteres de control y de reordenación bidireccional, y recorta.
    public static String limpiar(String valor, int maximo) {
        if (valor == null) return null;
        // Se recorta antes de procesar y las etiquetas se quitan con un recorrido lineal (sin regex con retroceso).
        String t = sinEtiquetas(valor.length() > maximo * 4 + 1000 ? valor.substring(0, maximo * 4 + 1000) : valor)
                .replace("\r\n", "\n").replace('\r', '\n');
        t = t.replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#039;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">");
        Matcher m = ENTIDAD_NUMERICA.matcher(t);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            int cp = Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16);
            m.appendReplacement(sb, Character.isValidCodePoint(cp) ? Matcher.quoteReplacement(new String(Character.toChars(cp))) : "");
        }
        m.appendTail(sb);
        t = sb.toString().replace("&amp;", "&");
        t = t.replaceAll("[\\p{Cc}\\p{Cf}&&[^\\n]]", " ").replaceAll("[ \\t\\x0B\\f]+", " ").replaceAll("\\s*\\n\\s*", "\n").strip();
        t = t.replaceAll("[<>]", "");
        return t.isEmpty() ? null : recortar(t, maximo);
    }

    // Minúsculas carácter a carácter: conserva la longitud (String.toLowerCase convierte «İ» en dos caracteres y desalinea
    // los índices que luego se usan sobre el texto original).
    static String minusculas(String v) {
        char[] c = v.toCharArray();
        for (int i = 0; i < c.length; i++) c[i] = Character.toLowerCase(c[i]);
        return new String(c);
    }

    // Quita etiquetas HTML y el contenido de <script> y <style> en una sola pasada.
    static String sinEtiquetas(String v) {
        StringBuilder sb = new StringBuilder(v.length());
        String minusculas = minusculas(v);
        int i = 0;
        while (i < v.length()) {
            char c = v.charAt(i);
            if (c != '<') { sb.append(c); i++; continue; }
            int fin = v.indexOf('>', i);
            if (fin < 0) break; // etiqueta sin cerrar: se descarta el resto
            String bloque = minusculas.startsWith("<script", i) ? "</script" : minusculas.startsWith("<style", i) ? "</style" : null;
            if (bloque != null) {
                int cierre = minusculas.indexOf(bloque, fin);
                fin = cierre < 0 ? v.length() - 1 : Math.max(fin, minusculas.indexOf('>', cierre) < 0 ? v.length() - 1 : minusculas.indexOf('>', cierre));
            }
            sb.append(' ');
            i = fin + 1;
        }
        return sb.toString();
    }

    private static String recortar(String t, int maximo) {
        if (t == null || t.length() <= maximo) return t;
        return t.substring(0, Math.max(0, maximo - 1)).strip() + "…";
    }
}
