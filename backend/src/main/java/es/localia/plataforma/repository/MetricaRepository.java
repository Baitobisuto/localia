package es.localia.plataforma.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Acceso a metrica_diaria con SQL directo: la tabla solo contiene contadores agregados por día y dimensión.
@Repository
public class MetricaRepository {
    public record Fila(Long id, String nombre, long total) {}
    public record Puntuacion(double puntos, long senales) {}

    // Tipos que cuentan como interacción (intención de contacto o asistencia), con más peso que una vista.
    public static final String INTERACCIONES = "('CLIC_LLAMAR','CLIC_WHATSAPP','CLIC_COMO_LLEGAR','CLIC_WEB','CLIC_INSCRIPCION','CLIC_COMPARTIR')";

    // Intenciones de contacto con un negocio (no incluye compartir): miden la intención, no el contacto realizado.
    public static final String CONTACTOS = "('CLIC_LLAMAR','CLIC_WHATSAPP','CLIC_COMO_LLEGAR','CLIC_WEB')";

    // «Vistas» sin doble conteo: sin filtro de municipio, cada página vista cuenta una vez (VISTA_PAGINA, que el frontend
    // emite en toda ruta pública); con filtro de municipio solo hay vistas atribuidas (ficha, evento o guía municipal),
    // porque VISTA_PAGINA no lleva municipio. Dos parámetros: el municipio dos veces.
    static final String VISTAS_SIN_DOBLE_CONTEO = "((?::bigint IS NULL AND tipo = 'VISTA_PAGINA') OR (?::bigint IS NOT NULL AND tipo IN ('VISTA_COMERCIO','VISTA_EVENTO','VISTA_MUNICIPIO')))";

    private final JdbcTemplate jdbc;

    public MetricaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    // Suma 1 al contador del día; la restricción única NULLS NOT DISTINCT agrupa por todas las dimensiones.
    public void incrementar(LocalDate fecha, String tipo, Long comercioId, Long eventoId, Long municipioId, Long categoriaId, Long campanaId,
                            String origen, boolean prueba) {
        jdbc.update("""
                INSERT INTO metrica_diaria (fecha, tipo, comercio_id, evento_id, municipio_id, categoria_id, campana_id, origen, prueba, total)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
                ON CONFLICT ON CONSTRAINT uq_metrica_diaria DO UPDATE SET total = metrica_diaria.total + 1""",
                fecha, tipo, comercioId, eventoId, municipioId, categoriaId, campanaId, origen, prueba);
    }

    // Puntuación con decaimiento exponencial (vida media en días): la actividad antigua pierde peso y nadie domina para siempre.
    public Map<Long, Puntuacion> puntuar(String columna, LocalDate hoy, int ventanaDias, double vidaMedia, double pesoInteraccion) {
        if (!columna.equals("comercio_id") && !columna.equals("evento_id")) throw new IllegalArgumentException(columna);
        Map<Long, Puntuacion> r = new HashMap<>();
        jdbc.query("SELECT " + columna + " AS id, sum(total * (CASE WHEN tipo IN " + INTERACCIONES + " THEN ? ELSE 1 END)"
                + " * power(0.5, (? - fecha) / ?::float)) AS puntos, sum(total) AS senales FROM metrica_diaria"
                + " WHERE NOT prueba AND " + columna + " IS NOT NULL AND tipo <> 'IMPRESION_PROMOCION' AND campana_id IS NULL"
                + " AND fecha > ? AND fecha <= ? GROUP BY " + columna,
                rs -> { r.put(rs.getLong("id"), new Puntuacion(rs.getDouble("puntos"), rs.getLong("senales"))); },
                pesoInteraccion, hoy, vidaMedia, hoy.minusDays(ventanaDias), hoy);
        return r;
    }

    // Señales orgánicas por comercio en un intervalo (para la tendencia semanal).
    public Map<Long, Long> senalesComercio(LocalDate desdeExclusivo, LocalDate hasta) {
        Map<Long, Long> r = new HashMap<>();
        jdbc.query("""
                SELECT comercio_id, sum(total) AS t FROM metrica_diaria WHERE NOT prueba AND comercio_id IS NOT NULL AND campana_id IS NULL
                AND tipo <> 'IMPRESION_PROMOCION' AND fecha > ? AND fecha <= ? GROUP BY comercio_id""",
                rs -> { r.put(rs.getLong(1), rs.getLong(2)); }, desdeExclusivo, hasta);
        return r;
    }

    // Categorías más buscadas (solo el filtro de categoría; el texto buscado nunca se guarda).
    public List<Fila> categoriasBuscadas(LocalDate desde, LocalDate hasta, Long municipioId, boolean prueba) {
        return jdbc.query("""
                SELECT c.id, c.nombre, sum(m.total) AS t FROM metrica_diaria m JOIN categoria c ON c.id = m.categoria_id
                WHERE m.tipo = 'BUSQUEDA' AND m.fecha BETWEEN ? AND ? AND (?::bigint IS NULL OR m.municipio_id = ?) AND (? OR NOT m.prueba)
                GROUP BY c.id, c.nombre ORDER BY t DESC, c.nombre LIMIT 10""",
                (rs, i) -> new Fila(rs.getLong(1), rs.getString(2), rs.getLong(3)), desde, hasta, municipioId, municipioId, prueba);
    }

    // Totales por tipo en el intervalo.
    public Map<String, Long> totalesPorTipo(LocalDate desde, LocalDate hasta, Long municipioId, boolean prueba) {
        Map<String, Long> r = new java.util.TreeMap<>();
        jdbc.query("""
                SELECT tipo, sum(total) FROM metrica_diaria WHERE fecha BETWEEN ? AND ? AND (?::bigint IS NULL OR municipio_id = ?) AND (? OR NOT prueba)
                GROUP BY tipo""", rs -> { r.put(rs.getString(1), rs.getLong(2)); }, desde, hasta, municipioId, municipioId, prueba);
        return r;
    }

    // Serie diaria de vistas (sin doble conteo, ver VISTAS_SIN_DOBLE_CONTEO) e interacciones.
    public List<Map<String, Object>> serieDiaria(LocalDate desde, LocalDate hasta, Long municipioId, boolean prueba) {
        return jdbc.queryForList("SELECT fecha, sum(total) FILTER (WHERE " + VISTAS_SIN_DOBLE_CONTEO
                + ") AS vistas, sum(total) FILTER (WHERE tipo IN " + INTERACCIONES
                + ") AS interacciones FROM metrica_diaria WHERE fecha BETWEEN ? AND ? AND (?::bigint IS NULL OR municipio_id = ?) AND (? OR NOT prueba)"
                + " GROUP BY fecha ORDER BY fecha", municipioId, municipioId, desde, hasta, municipioId, municipioId, prueba);
    }

    // Negocios o eventos con más actividad: [id, nombre, vistas, interacciones].
    public List<Map<String, Object>> top(String objetivo, LocalDate desde, LocalDate hasta, Long municipioId, boolean prueba) {
        String tabla = objetivo.equals("comercio") ? "comercio" : "evento";
        String nombre = objetivo.equals("comercio") ? "o.nombre" : "o.titulo";
        return jdbc.queryForList("SELECT o.id, " + nombre + " AS nombre, sum(m.total) FILTER (WHERE m.tipo LIKE 'VISTA_%') AS vistas,"
                + " sum(m.total) FILTER (WHERE m.tipo IN " + INTERACCIONES + ") AS interacciones FROM metrica_diaria m JOIN " + tabla
                + " o ON o.id = m." + tabla + "_id WHERE m.fecha BETWEEN ? AND ? AND (?::bigint IS NULL OR m.municipio_id = ?) AND (? OR NOT m.prueba)"
                + " AND m.tipo <> 'IMPRESION_PROMOCION' GROUP BY o.id, " + nombre + " ORDER BY vistas DESC NULLS LAST, interacciones DESC NULLS LAST LIMIT 20",
                desde, hasta, municipioId, municipioId, prueba);
    }

    // Actividad por municipio (cualquier tipo atribuido a un municipio).
    public List<Fila> municipios(LocalDate desde, LocalDate hasta, boolean prueba) {
        return jdbc.query("""
                SELECT mu.id, mu.nombre, sum(m.total) FROM metrica_diaria m JOIN municipio mu ON mu.id = m.municipio_id
                WHERE m.fecha BETWEEN ? AND ? AND (? OR NOT m.prueba) AND m.tipo <> 'IMPRESION_PROMOCION' GROUP BY mu.id, mu.nombre ORDER BY 3 DESC""",
                (rs, i) -> new Fila(rs.getLong(1), rs.getString(2), rs.getLong(3)), desde, hasta, prueba);
    }

    // Llegadas por canal declarado (?o=), contando cada vista una sola vez (ver VISTAS_SIN_DOBLE_CONTEO).
    public Map<String, Long> origenes(LocalDate desde, LocalDate hasta, Long municipioId, boolean prueba) {
        Map<String, Long> r = new java.util.TreeMap<>();
        jdbc.query("SELECT origen, sum(total) FROM metrica_diaria WHERE " + VISTAS_SIN_DOBLE_CONTEO
                + " AND fecha BETWEEN ? AND ? AND (?::bigint IS NULL OR municipio_id = ?) AND (? OR NOT prueba) GROUP BY origen",
                rs -> { r.put(rs.getString(1), rs.getLong(2)); }, municipioId, municipioId, desde, hasta, municipioId, municipioId, prueba);
        return r;
    }

    // Totales de un negocio por tipo: [total, de ellos llegados desde una campaña]. Las impresiones de promoción no llevan
    // comercio_id, así que se atribuyen a través de las campañas del negocio.
    public Map<String, long[]> totalesComercio(long comercioId, LocalDate desde, LocalDate hasta, boolean prueba) {
        Map<String, long[]> r = new java.util.TreeMap<>();
        jdbc.query("""
                SELECT tipo, sum(total), coalesce(sum(total) FILTER (WHERE campana_id IS NOT NULL), 0) FROM metrica_diaria
                WHERE fecha BETWEEN ? AND ? AND (? OR NOT prueba)
                AND (comercio_id = ? OR (tipo = 'IMPRESION_PROMOCION' AND campana_id IN (SELECT id FROM campana_promocion WHERE comercio_id = ?)))
                GROUP BY tipo""", rs -> { r.put(rs.getString(1), new long[]{rs.getLong(2), rs.getLong(3)}); },
                desde, hasta, prueba, comercioId, comercioId);
        return r;
    }

    // Serie diaria de un negocio: fecha, vistas de ficha, intenciones de contacto y veces compartido (solo días con datos).
    public List<Map<String, Object>> serieComercio(long comercioId, LocalDate desde, LocalDate hasta, boolean prueba) {
        return jdbc.queryForList("SELECT fecha, sum(total) FILTER (WHERE tipo = 'VISTA_COMERCIO') AS vistas, sum(total) FILTER (WHERE tipo IN " + CONTACTOS
                + ") AS contactos, sum(total) FILTER (WHERE tipo = 'CLIC_COMPARTIR') AS compartidos FROM metrica_diaria"
                + " WHERE comercio_id = ? AND fecha BETWEEN ? AND ? AND (? OR NOT prueba) GROUP BY fecha ORDER BY fecha",
                comercioId, desde, hasta, prueba);
    }

    // Vistas de la ficha de un negocio por canal declarado (?o=).
    public Map<String, Long> canalesComercio(long comercioId, LocalDate desde, LocalDate hasta, boolean prueba) {
        Map<String, Long> r = new java.util.TreeMap<>();
        jdbc.query("""
                SELECT origen, sum(total) FROM metrica_diaria WHERE comercio_id = ? AND tipo = 'VISTA_COMERCIO' AND fecha BETWEEN ? AND ?
                AND (? OR NOT prueba) GROUP BY origen""", rs -> { r.put(rs.getString(1), rs.getLong(2)); }, comercioId, desde, hasta, prueba);
        return r;
    }

    // Resultados de cada campaña desde siempre (solo producción): campanaId → [impresiones, interacciones, vistas].
    public Map<Long, long[]> resultadosCampanas() {
        return resultadosCampanas(null, null);
    }

    // Resultados de cada campaña en un intervalo opcional (null = sin límite): campanaId → [impresiones, interacciones,
    // vistas]. «Interacciones» son solo pulsaciones (INTERACCIONES); las vistas de ficha o evento llegadas desde la campaña
    // se cuentan aparte, para no sumarlas como interacciones.
    public Map<Long, long[]> resultadosCampanas(LocalDate desde, LocalDate hasta) {
        Map<Long, long[]> r = new HashMap<>();
        jdbc.query("SELECT campana_id, coalesce(sum(total) FILTER (WHERE tipo = 'IMPRESION_PROMOCION'), 0),"
                + " coalesce(sum(total) FILTER (WHERE tipo IN " + INTERACCIONES + "), 0),"
                + " coalesce(sum(total) FILTER (WHERE tipo IN ('VISTA_COMERCIO','VISTA_EVENTO')), 0)"
                + " FROM metrica_diaria WHERE campana_id IS NOT NULL AND NOT prueba"
                + " AND (?::date IS NULL OR fecha >= ?) AND (?::date IS NULL OR fecha <= ?) GROUP BY campana_id",
                rs -> { r.put(rs.getLong(1), new long[]{rs.getLong(2), rs.getLong(3), rs.getLong(4)}); }, desde, desde, hasta, hasta);
        return r;
    }

    // Borra contadores más antiguos que la fecha indicada (retención).
    public int purgar(LocalDate antesDe) {
        return jdbc.update("DELETE FROM metrica_diaria WHERE fecha < ?", antesDe);
    }
}
