package es.localia.plataforma.service;

import es.localia.plataforma.exception.ErrorNegocio;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

// Analiza un GPX oficial (track o, si no hay, ruta) sin guardarlo: distancia geodésica entre puntos y desnivel con media
// móvil de 5 puntos y umbral de 5 m (reduce el ruido del GPS). Lector XML sin DTD ni entidades externas y con límites
// de tamaño y de puntos. Si faltan altitudes en más del 20 % de los puntos no calcula desnivel: nunca lo inventa.
public final class AnalizadorGpx {
    public static final int MAXIMO_BYTES = 5 * 1024 * 1024;
    public static final int MAXIMO_PUNTOS = 200_000;
    static final int VENTANA = 5;
    static final double UMBRAL_M = 5;
    private static final double RADIO_TIERRA_M = 6_371_008.8;
    public static final String METODO = "Calculado del GPX: distancia geodésica entre puntos consecutivos; desnivel con media móvil de "
            + VENTANA + " puntos y umbral de " + (int) UMBRAL_M + " m. Puede diferir de la cifra oficial: publica la de la organización si existe.";

    public record Analisis(int puntos, int distanciaM, Integer desnivelPositivoM, Integer desnivelNegativoM, Integer altitudMinM,
                           Integer altitudMaxM, boolean circular, String nombre, String metodo) {}

    private record Punto(double lat, double lon, Double ele) {}

    private AnalizadorGpx() {}

    // Lee y analiza el GPX; responde 400 con un mensaje claro si no es un GPX válido o supera los límites.
    public static Analisis analizar(byte[] gpx) {
        if (gpx == null || gpx.length == 0) throw ErrorNegocio.invalido("El fichero GPX está vacío");
        if (gpx.length > MAXIMO_BYTES) throw ErrorNegocio.invalido("El GPX supera 5 MB");
        List<Punto> track = new ArrayList<>(), ruta = new ArrayList<>();
        String nombre = null;
        try {
            XMLInputFactory f = XMLInputFactory.newFactory();
            f.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            f.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, false);
            XMLStreamReader r = f.createXMLStreamReader(new ByteArrayInputStream(gpx));
            boolean esGpx = false;
            List<Punto> destino = null;
            double lat = 0, lon = 0;
            Double ele = null;
            String elemento = null;
            while (r.hasNext()) {
                int tipo = r.next();
                if (tipo == XMLStreamConstants.DTD) throw ErrorNegocio.invalido("El GPX no puede incluir DTD");
                if (tipo == XMLStreamConstants.START_ELEMENT) {
                    elemento = r.getLocalName();
                    if ("gpx".equals(elemento)) esGpx = true;
                    if ("trkpt".equals(elemento) || "rtept".equals(elemento)) {
                        destino = "trkpt".equals(elemento) ? track : ruta;
                        lat = coordenada(r.getAttributeValue(null, "lat"), 90);
                        lon = coordenada(r.getAttributeValue(null, "lon"), 180);
                        ele = null;
                    }
                    if ("ele".equals(elemento) && destino != null) {
                        try { ele = Double.parseDouble(r.getElementText().trim()); } catch (NumberFormatException ex) { ele = null; }
                        if (ele != null && (ele.isNaN() || ele < -500 || ele > 9000)) ele = null;
                    } else if ("name".equals(elemento) && nombre == null && destino == null) {
                        String t = r.getElementText().trim();
                        nombre = t.isEmpty() ? null : t.substring(0, Math.min(120, t.length()));
                    }
                } else if (tipo == XMLStreamConstants.END_ELEMENT && destino != null
                        && ("trkpt".equals(r.getLocalName()) || "rtept".equals(r.getLocalName()))) {
                    destino.add(new Punto(lat, lon, ele));
                    if (track.size() + ruta.size() > MAXIMO_PUNTOS) throw ErrorNegocio.invalido("El GPX tiene más de 200.000 puntos");
                    destino = null;
                }
            }
            if (!esGpx) throw ErrorNegocio.invalido("El fichero no es un GPX");
        } catch (XMLStreamException ex) {
            throw ErrorNegocio.invalido("El GPX no es un XML válido");
        }
        List<Punto> puntos = track.isEmpty() ? ruta : track;
        if (puntos.size() < 2) throw ErrorNegocio.invalido("El GPX no tiene un recorrido (al menos 2 puntos de track o ruta)");
        double distancia = 0;
        for (int i = 1; i < puntos.size(); i++) distancia += haversine(puntos.get(i - 1), puntos.get(i));
        boolean circular = haversine(puntos.get(0), puntos.get(puntos.size() - 1)) < 200;
        long conAltitud = puntos.stream().filter(p -> p.ele() != null).count();
        if (conAltitud < puntos.size() * 0.8) {
            return new Analisis(puntos.size(), (int) Math.round(distancia), null, null, null, null, circular, nombre, METODO);
        }
        double[] alt = puntos.stream().filter(p -> p.ele() != null).mapToDouble(Punto::ele).toArray();
        double[] suave = mediaMovil(alt, VENTANA);
        double subida = 0, bajada = 0, referencia = suave[0], min = alt[0], max = alt[0];
        for (double a : alt) { min = Math.min(min, a); max = Math.max(max, a); }
        for (double a : suave) {
            if (a - referencia >= UMBRAL_M) { subida += a - referencia; referencia = a; }
            else if (referencia - a >= UMBRAL_M) { bajada += referencia - a; referencia = a; }
        }
        return new Analisis(puntos.size(), (int) Math.round(distancia), (int) Math.round(subida), (int) Math.round(bajada),
                (int) Math.round(min), (int) Math.round(max), circular, nombre, METODO);
    }

    private static double coordenada(String valor, double limite) {
        try {
            double v = Double.parseDouble(valor);
            if (Double.isNaN(v) || Math.abs(v) > limite) throw ErrorNegocio.invalido("Coordenada fuera de rango en el GPX");
            return v;
        } catch (NumberFormatException | NullPointerException ex) {
            throw ErrorNegocio.invalido("Punto del GPX sin lat/lon válidos");
        }
    }

    static double haversine(Punto a, Punto b) {
        double dLat = Math.toRadians(b.lat() - a.lat()), dLon = Math.toRadians(b.lon() - a.lon());
        double h = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat())) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    // Media móvil centrada (en los extremos, con los puntos disponibles).
    static double[] mediaMovil(double[] v, int ventana) {
        double[] r = new double[v.length];
        int m = ventana / 2;
        for (int i = 0; i < v.length; i++) {
            int a = Math.max(0, i - m), b = Math.min(v.length - 1, i + m);
            double s = 0;
            for (int j = a; j <= b; j++) s += v[j];
            r[i] = s / (b - a + 1);
        }
        return r;
    }
}
