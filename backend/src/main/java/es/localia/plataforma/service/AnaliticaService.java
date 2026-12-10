package es.localia.plataforma.service;

import es.localia.plataforma.dto.AnaliticaDtos.*;
import es.localia.plataforma.entity.Comercio;
import es.localia.plataforma.entity.Evento;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Analítica agregada: cada evento suma 1 a un contador diario por dimensión. No guarda IP, agente de usuario, ruta, texto
// buscado ni identificadores de visitante. Los eventos incoherentes se ignoran en silencio (no dan pistas a quien abusa).
@Service
public class AnaliticaService {
    private static final Logger log = LoggerFactory.getLogger(AnaliticaService.class);
    private static final Set<String> DE_COMERCIO = Set.of("VISTA_COMERCIO", "CLIC_LLAMAR", "CLIC_WHATSAPP", "CLIC_COMO_LLEGAR", "CLIC_WEB");
    private static final Set<String> DE_EVENTO = Set.of("VISTA_EVENTO", "CLIC_INSCRIPCION");

    private final MetricaRepository metricas;
    private final ComercioRepository comercios;
    private final EventoRepository eventos;
    private final MunicipioRepository municipios;
    private final CategoriaRepository categorias;
    private final CampanaPromocionRepository campanas;
    private final Clock reloj;
    private final boolean produccion;
    private final int retencionMeses;
    // Huellas del día (visitante + tipo + objetivo) solo en memoria, con sal aleatoria diaria: limitan cuánto puede sumar un
    // mismo visitante sin guardar nunca su IP. Se vacían al cambiar de día.
    private final java.util.concurrent.ConcurrentHashMap<String, Integer> vistosHoy = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile LocalDate diaHuellas;
    private volatile String salDiaria;
    static final int MAXIMO_HUELLAS = 100_000;
    static final int MAXIMO_VISTAS_PAGINA = 50;

    public AnaliticaService(MetricaRepository metricas, ComercioRepository comercios, EventoRepository eventos, MunicipioRepository municipios,
                            CategoriaRepository categorias, CampanaPromocionRepository campanas, Clock reloj,
                            @Value("${localia.analitica.produccion:false}") boolean produccion,
                            @Value("${localia.analitica.retencion-meses:25}") int retencionMeses) {
        this.metricas = metricas;
        this.comercios = comercios;
        this.eventos = eventos;
        this.municipios = municipios;
        this.categorias = categorias;
        this.campanas = campanas;
        this.reloj = reloj;
        this.produccion = produccion;
        this.retencionMeses = retencionMeses;
    }

    // Registra un evento de medición. Fuera de producción, o si el frontend lo marca como prueba, se guarda separado (prueba = true).
    // Con el token del frontend configurado, solo cuenta lo que llega por el frontend con el visitante identificado; cada
    // visitante suma como mucho una vez al día por tipo y objetivo (50 vistas de página), para que no se pueda inflar el ranking.
    @Transactional
    public void registrar(EventoMetricaDto d, boolean marcadoPrueba, String cliente, boolean exigirCliente) {
        if (exigirCliente && cliente == null) return;
        Long comercioId = null, eventoId = null, municipioId = null, categoriaId = null, campanaId = null;
        if (d.comercioId() != null) {
            Comercio c = comercios.findById(d.comercioId()).filter(Comercio::isActivo).orElse(null);
            if (c == null) return;
            comercioId = c.getId();
            municipioId = c.getMunicipio().getId();
            categoriaId = c.getCategoria().getId();
        } else if (d.eventoId() != null) {
            Evento e = eventos.findById(d.eventoId()).filter(ev -> "PUBLICADO".equals(ev.getEstadoPublicacion())).orElse(null);
            if (e == null) return;
            eventoId = e.getId();
            municipioId = e.getMunicipio().getId();
        } else {
            if (d.municipio() != null) {
                municipioId = municipios.findBySlug(d.municipio()).map(m -> m.getId()).orElse(null);
                if (municipioId == null) return;
            }
            if (d.categoria() != null) {
                categoriaId = categorias.findBySlug(d.categoria()).map(c -> c.getId()).orElse(null);
                if (categoriaId == null) return;
            }
        }
        if (d.campanaId() != null) {
            campanaId = campanas.existsById(d.campanaId()) ? d.campanaId() : null;
            if (campanaId == null) return;
        }
        if (!coherente(d.tipo(), comercioId, eventoId, municipioId, campanaId)) return;
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        if (cliente != null && !admitir(hoy, cliente + "|" + d.tipo() + "|" + comercioId + "|" + eventoId + "|" + municipioId + "|" + categoriaId + "|" + campanaId,
                "VISTA_PAGINA".equals(d.tipo()) ? MAXIMO_VISTAS_PAGINA : 1)) return;
        metricas.incrementar(LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)), d.tipo(), comercioId, eventoId, municipioId, categoriaId,
                campanaId, d.origen() == null ? "directo" : d.origen(), marcadoPrueba || !produccion);
    }

    // Cuenta la clave del día y devuelve si aún está dentro de su máximo. Con la memoria llena no se cuenta nada nuevo.
    boolean admitir(LocalDate hoy, String clave, int maximo) {
        if (!hoy.equals(diaHuellas)) {
            synchronized (this) {
                if (!hoy.equals(diaHuellas)) {
                    vistosHoy.clear();
                    salDiaria = TokenSeguro.generar();
                    diaHuellas = hoy;
                }
            }
        }
        String huella = TokenSeguro.huella(salDiaria + "|" + clave).substring(0, 32);
        if (!vistosHoy.containsKey(huella) && vistosHoy.size() >= MAXIMO_HUELLAS) return false;
        return vistosHoy.merge(huella, 1, Integer::sum) <= maximo;
    }

    // Cada tipo exige su objetivo: una vista de ficha sin ficha o una impresión sin campaña no se cuentan.
    static boolean coherente(String tipo, Long comercioId, Long eventoId, Long municipioId, Long campanaId) {
        if (DE_COMERCIO.contains(tipo)) return comercioId != null;
        if (DE_EVENTO.contains(tipo)) return eventoId != null;
        return switch (tipo) {
            case "VISTA_MUNICIPIO" -> municipioId != null && comercioId == null && eventoId == null;
            case "IMPRESION_PROMOCION" -> campanaId != null;
            case "CLIC_COMPARTIR" -> comercioId != null || eventoId != null;
            default -> comercioId == null && eventoId == null; // VISTA_PAGINA y BUSQUEDA
        };
    }

    // Días como máximo de un informe, contando ambos extremos (un año bisiesto completo).
    static final int MAXIMO_DIAS_INFORME = 366;

    // Informe del panel para un intervalo (máximo 366 días, contando ambos extremos) y, opcionalmente, un municipio.
    @Transactional(readOnly = true)
    public InformeAnaliticaDto informe(LocalDate desde, LocalDate hasta, Long municipioId, boolean incluirPrueba) {
        if (hasta.isBefore(desde) || ChronoUnit.DAYS.between(desde, hasta) + 1 > MAXIMO_DIAS_INFORME) throw ErrorNegocio.invalido("Intervalo de fechas no válido (máximo un año)");
        List<DiaInformeDto> dias = metricas.serieDiaria(desde, hasta, municipioId, incluirPrueba).stream()
                .map(f -> new DiaInformeDto(((Date) f.get("fecha")).toLocalDate(), numero(f.get("vistas")), numero(f.get("interacciones")))).toList();
        return new InformeAnaliticaDto(desde, hasta, municipioId, incluirPrueba, metricas.totalesPorTipo(desde, hasta, municipioId, incluirPrueba), dias,
                filas(metricas.top("comercio", desde, hasta, municipioId, incluirPrueba)), filas(metricas.top("evento", desde, hasta, municipioId, incluirPrueba)),
                metricas.categoriasBuscadas(desde, hasta, municipioId, incluirPrueba).stream().map(f -> new TotalDto(f.id(), f.nombre(), f.total())).toList(),
                metricas.municipios(desde, hasta, incluirPrueba).stream().map(f -> new TotalDto(f.id(), f.nombre(), f.total())).toList(),
                metricas.origenes(desde, hasta, municipioId, incluirPrueba));
    }

    // Orden fijo de las métricas del informe de un negocio: vista, intenciones de contacto, compartir e impresiones de promoción.
    static final List<String> METRICAS_COMERCIO = List.of("VISTA_COMERCIO", "CLIC_LLAMAR", "CLIC_WHATSAPP", "CLIC_COMO_LLEGAR", "CLIC_WEB",
            "CLIC_COMPARTIR", "IMPRESION_PROMOCION");

    // Informe individual de un negocio (máximo un año) con comparación opcional con el periodo anterior de igual duración
    // («ANTERIOR») o con las mismas fechas del año anterior («ANIO_ANTERIOR»). Los días sin datos se devuelven a cero.
    @Transactional(readOnly = true)
    public InformeComercioDto informeComercio(long comercioId, LocalDate desde, LocalDate hasta, String comparacion, boolean incluirPrueba) {
        if (hasta.isBefore(desde) || ChronoUnit.DAYS.between(desde, hasta) + 1 > MAXIMO_DIAS_INFORME) throw ErrorNegocio.invalido("Intervalo de fechas no válido (máximo un año)");
        Comercio c = comercios.findById(comercioId).orElseThrow(() -> ErrorNegocio.noEncontrado("Negocio no encontrado"));
        LocalDate[] previo = periodoComparacion(desde, hasta, comparacion);
        Map<String, long[]> actual = metricas.totalesComercio(comercioId, desde, hasta, incluirPrueba);
        Map<String, long[]> anterior = previo == null ? Map.of() : metricas.totalesComercio(comercioId, previo[0], previo[1], incluirPrueba);
        List<MetricaComercioDto> lista = METRICAS_COMERCIO.stream().map(t -> {
            long[] a = actual.getOrDefault(t, new long[2]);
            return new MetricaComercioDto(t, a[0], a[1], previo == null ? null : anterior.getOrDefault(t, new long[2])[0]);
        }).toList();
        Map<LocalDate, DiaComercioDto> conDatos = new java.util.HashMap<>();
        for (Map<String, Object> f : metricas.serieComercio(comercioId, desde, hasta, incluirPrueba)) {
            LocalDate fecha = ((Date) f.get("fecha")).toLocalDate();
            conDatos.put(fecha, new DiaComercioDto(fecha, numero(f.get("vistas")), numero(f.get("contactos")), numero(f.get("compartidos"))));
        }
        List<DiaComercioDto> dias = desde.datesUntil(hasta.plusDays(1)).map(d -> conDatos.getOrDefault(d, new DiaComercioDto(d, 0, 0, 0))).toList();
        return new InformeComercioDto(c.getId(), c.getNombre(), c.getSlug(), c.getMunicipio().getNombre(), c.getMunicipio().getSlug(),
                c.getCategoria().getNombre(), c.isActivo(), desde, hasta, previo == null ? "NINGUNA" : comparacion,
                previo == null ? null : previo[0], previo == null ? null : previo[1], incluirPrueba, lista, dias,
                metricas.canalesComercio(comercioId, desde, hasta, incluirPrueba),
                previo == null ? Map.of() : metricas.canalesComercio(comercioId, previo[0], previo[1], incluirPrueba));
    }

    // Periodo con el que se compara: el inmediatamente anterior de igual duración o las mismas fechas un año antes; null si no se compara.
    static LocalDate[] periodoComparacion(LocalDate desde, LocalDate hasta, String comparacion) {
        return switch (comparacion) {
            case "ANTERIOR" -> {
                long dias = ChronoUnit.DAYS.between(desde, hasta) + 1;
                yield new LocalDate[]{desde.minusDays(dias), desde.minusDays(1)};
            }
            case "ANIO_ANTERIOR" -> new LocalDate[]{desde.minusYears(1), hasta.minusYears(1)};
            default -> null;
        };
    }

    private static List<FilaInformeDto> filas(List<Map<String, Object>> filas) {
        return filas.stream().map(f -> new FilaInformeDto(((Number) f.get("id")).longValue(), (String) f.get("nombre"), numero(f.get("vistas")),
                numero(f.get("interacciones")))).toList();
    }

    private static long numero(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    // Retención: cada noche se borran los contadores con más antigüedad que la configurada (25 meses por defecto).
    @Scheduled(cron = "0 40 3 * * *", zone = "Europe/Madrid")
    public void purgar() {
        int n = metricas.purgar(LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)).minusMonths(retencionMeses));
        if (n > 0) log.info("operacion=purgar_metricas filas={}", n);
    }
}
