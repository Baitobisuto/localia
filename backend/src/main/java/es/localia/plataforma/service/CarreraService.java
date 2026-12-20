package es.localia.plataforma.service;

import es.localia.plataforma.dto.CarreraDtos.*;
import es.localia.plataforma.dto.MunicipioDto;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

// Lectura pública de la vertical de carreras: búsqueda con filtros geográficos, de fecha, disciplina y distancia, radio en
// línea recta, índice de la geografía oficial y fichas. Solo ediciones publicadas de municipios visibles: las que tienen capa
// de carrera revisada y los eventos deportivos que ClasificadorCarreras reconoce como carreras a pie (datos opcionales pendientes).
@Service
public class CarreraService {
    public static final List<String> DISCIPLINAS = List.of("ASFALTO", "TRAIL", "CROSS", "OBSTACULOS", "PISTA", "MIXTA");
    public static final List<String> TEMATICAS = List.of("nocturna", "solidaria", "infantil", "san-silvestre");
    public static final List<Integer> RADIOS_KM = List.of(10, 25, 50, 100, 200);
    // Tramos de distancia en metros (mínimo y máximo incluidos) sobre recorridos competitivos con distancia publicada.
    public static final Map<String, int[]> TRAMOS = new LinkedHashMap<>();
    static {
        TRAMOS.put("5k", new int[] {4500, 5500});
        TRAMOS.put("10k", new int[] {9500, 10500});
        TRAMOS.put("media-maraton", new int[] {20900, 21500});
        TRAMOS.put("maraton", new int[] {41900, 42500});
        TRAMOS.put("ultra", new int[] {42501, 400000});
        TRAMOS.put("hasta-10k", new int[] {0, 10500});
        TRAMOS.put("10-a-21k", new int[] {10000, 21500});
        TRAMOS.put("21-a-42k", new int[] {21000, 42500});
    }
    private static final List<String> TRAMOS_INDICE = List.of("5k", "10k", "media-maraton", "maraton", "ultra");

    // Filtros admitidos; los vacíos no restringen. Las fechas son de calendario en hora peninsular.
    public record Filtro(String comunidad, String provincia, String municipio, String nucleo, String serie, String disciplina,
                         String distancia, Integer kmMin, Integer kmMax, String tematica, String cuando, LocalDate desde, LocalDate hasta,
                         boolean inscripcionAbierta, String origen, Double lat, Double lon, Integer radio, String orden) {}

    record Punto(double latitud, double longitud, boolean aproximado) {}

    private final CarreraRepository carreras;
    private final RecorridoCarreraRepository recorridos;
    private final ProvinciaRepository provincias;
    private final MunicipioRepository municipios;
    private final NucleoPoblacionRepository nucleos;
    private final SerieCarreraRepository series;
    private final Clock reloj;

    public CarreraService(CarreraRepository carreras, RecorridoCarreraRepository recorridos, ProvinciaRepository provincias,
                          MunicipioRepository municipios, NucleoPoblacionRepository nucleos, SerieCarreraRepository series, Clock reloj) {
        this.carreras = carreras;
        this.recorridos = recorridos;
        this.provincias = provincias;
        this.municipios = municipios;
        this.nucleos = nucleos;
        this.series = series;
        this.reloj = reloj;
    }

    // Busca ediciones vigentes que cumplen los filtros. Con origen y radio, la geografía administrativa se sustituye por la
    // distancia en línea recta (cruza comunidades y provincias); las ediciones sin coordenadas se cuentan en sinUbicacion.
    @Transactional(readOnly = true)
    public ResultadoCarrerasDto buscar(Filtro f, int pagina, int tamano) {
        Instant ahora = reloj.instant();
        LocalDate hoy = LocalDate.ofInstant(ahora, CalendarioEventos.MADRID);
        LocalDate[] fechas = rangoFechas(f, ahora);
        OrigenDto origen = resolverOrigen(f);
        List<Carrera> vigentes = vigentes(ahora);
        Map<Long, List<RecorridoCarrera>> porEvento = recorridosDe(vigentes);
        List<CarreraDto> resultado = new ArrayList<>();
        int sinUbicacion = 0;
        for (Carrera c : vigentes) {
            List<RecorridoCarrera> rs = porEvento.getOrDefault(c.getEventoId(), List.of());
            if (!cumpleFiltros(c, rs, f, origen != null, fechas[0], fechas[1], hoy)) continue;
            Punto punto = ubicacion(c);
            Double km = null;
            if (punto == null) {
                sinUbicacion++;
                if (origen != null) continue;
            } else if (origen != null) {
                km = redondear(distanciaKm(origen.latitud(), origen.longitud(), punto.latitud(), punto.longitud()));
                if (km > origen.radioKm()) continue;
            }
            resultado.add(convertir(c, rs, km, punto, ahora, hoy));
        }
        if (origen != null && "distancia".equals(f.orden())) resultado.sort(Comparator.comparing(CarreraDto::distanciaKm));
        int desde = Math.min(pagina * tamano, resultado.size());
        int totalPaginas = (resultado.size() + tamano - 1) / tamano;
        return new ResultadoCarrerasDto(resultado.subList(desde, Math.min(desde + tamano, resultado.size())), pagina, tamano,
                resultado.size(), totalPaginas, sinUbicacion, origen);
    }

    // Ficha deportiva de una edición publicada, revisada o detectada (404 si el evento no es una carrera a pie).
    @Transactional(readOnly = true)
    public CarreraDto obtener(String municipio, String slug) {
        Carrera c = carreras.publicada(municipio, slug)
                .or(() -> carreras.deportivoSinCapa(municipio, slug).flatMap(CarreraService::detectada))
                .orElseThrow(() -> ErrorNegocio.noEncontrado("El evento no tiene datos de carrera"));
        Instant ahora = reloj.instant();
        return convertir(c, recorridosDe(List.of(c)).getOrDefault(c.getEventoId(), List.of()), null, ubicacion(c), ahora,
                LocalDate.ofInstant(ahora, CalendarioEventos.MADRID));
    }

    // Ediciones publicadas que contienen los recorridos pedidos (comparador de 2 o 3 recorridos).
    @Transactional(readOnly = true)
    public List<CarreraDto> paraComparar(List<Long> idsRecorrido) {
        Set<Long> eventos = recorridos.findByIdIn(idsRecorrido).stream().map(RecorridoCarrera::getEventoId).collect(Collectors.toSet());
        if (eventos.isEmpty()) return List.of();
        List<Carrera> lista = carreras.publicadasPorId(eventos);
        Map<Long, List<RecorridoCarrera>> porEvento = recorridosDe(lista);
        Instant ahora = reloj.instant();
        LocalDate hoy = LocalDate.ofInstant(ahora, CalendarioEventos.MADRID);
        return lista.stream().map(c -> convertir(c, porEvento.getOrDefault(c.getEventoId(), List.of()), null, ubicacion(c), ahora, hoy)).toList();
    }

    // Índice de la geografía oficial (19 comunidades y ciudades autónomas, 52 provincias y los municipios visibles) con el
    // número de próximas carreras de cada ámbito, series, disciplinas y tramos de distancia.
    @Transactional(readOnly = true)
    public IndiceCarrerasDto indice() {
        Instant ahora = reloj.instant();
        List<Carrera> vigentes = vigentes(ahora);
        Map<Long, List<RecorridoCarrera>> porEvento = recorridosDe(vigentes);
        Map<String, Long> porComunidad = new HashMap<>(), porProvincia = new HashMap<>(), porMunicipio = new HashMap<>(), porNucleo = new HashMap<>();
        Map<String, Long> porSerie = new HashMap<>(), porDisciplina = new LinkedHashMap<>(), porTramo = new LinkedHashMap<>();
        Map<String, Long> porTematica = new LinkedHashMap<>(), porMes = new TreeMap<>();
        TEMATICAS.forEach(t -> porTematica.put(t, 0L));
        DISCIPLINAS.forEach(d -> porDisciplina.put(d, 0L));
        TRAMOS_INDICE.forEach(t -> porTramo.put(t, 0L));
        Instant actualizado = null;
        for (Carrera c : vigentes) {
            Municipio m = c.getEvento().getMunicipio();
            porMunicipio.merge(m.getSlug(), 1L, Long::sum);
            if (m.getProvincia() != null) {
                porProvincia.merge(m.getProvincia().getSlug(), 1L, Long::sum);
                porComunidad.merge(m.getProvincia().getComunidad().getSlug(), 1L, Long::sum);
            }
            if (c.getNucleo() != null) porNucleo.merge(m.getSlug() + "/" + c.getNucleo().getSlug(), 1L, Long::sum);
            if (c.getSerie() != null) porSerie.merge(c.getSerie().getSlug(), 1L, Long::sum);
            if (c.getDisciplina() != null) porDisciplina.merge(c.getDisciplina(), 1L, Long::sum);
            tematicas(c).forEach(t -> porTematica.merge(t, 1L, Long::sum));
            porMes.merge(c.getEvento().getFechaInicio().toString().substring(0, 7), 1L, Long::sum);
            List<RecorridoCarrera> rs = porEvento.getOrDefault(c.getEventoId(), List.of());
            for (String tramo : TRAMOS_INDICE) if (enTramo(rs, TRAMOS.get(tramo)[0], TRAMOS.get(tramo)[1])) porTramo.merge(tramo, 1L, Long::sum);
            Instant a = actualizadoEn(c);
            if (actualizado == null || a.isAfter(actualizado)) actualizado = a;
        }
        Map<Long, List<NucleoPoblacion>> nucleosPorMunicipio = nucleos.todos().stream().collect(Collectors.groupingBy(n -> n.getMunicipio().getId()));
        Map<Integer, List<Municipio>> municipiosPorProvincia = municipios.obtenerActivos().stream().filter(m -> m.getProvincia() != null)
                .sorted(Comparator.comparing(Municipio::getNombre)).collect(Collectors.groupingBy(m -> m.getProvincia().getId()));
        Map<Integer, List<ProvinciaIndiceDto>> provinciasPorComunidad = new TreeMap<>();
        Map<Integer, ComunidadAutonoma> comunidades = new TreeMap<>();
        for (Provincia p : provincias.todas()) {
            List<MunicipioIndiceDto> ms = municipiosPorProvincia.getOrDefault(p.getId(), List.of()).stream().map(m -> new MunicipioIndiceDto(
                    m.getCodigoIne(), m.getNombre(), m.getSlug(), m.getLatitud(), m.getLongitud(), porMunicipio.getOrDefault(m.getSlug(), 0L),
                    nucleosPorMunicipio.getOrDefault(m.getId(), List.of()).stream()
                            .map(n -> new NucleoIndiceDto(n.getNombre(), n.getSlug(), porNucleo.getOrDefault(m.getSlug() + "/" + n.getSlug(), 0L))).toList()))
                    .toList();
            comunidades.put(p.getComunidad().getId(), p.getComunidad());
            provinciasPorComunidad.computeIfAbsent(p.getComunidad().getId(), k -> new ArrayList<>()).add(new ProvinciaIndiceDto(p.getCodigoIne(),
                    p.getNombre(), p.getSlug(), p.getZonaHoraria(), porProvincia.getOrDefault(p.getSlug(), 0L), ms));
        }
        List<ComunidadIndiceDto> listaComunidades = comunidades.values().stream().map(ca -> new ComunidadIndiceDto(ca.getCodigoIne(), ca.getNombre(),
                ca.getSlug(), porComunidad.getOrDefault(ca.getSlug(), 0L), provinciasPorComunidad.get(ca.getId()))).toList();
        List<SerieIndiceDto> listaSeries = series.findAllByOrderByNombreAsc().stream()
                .map(s -> new SerieIndiceDto(s.getNombre(), s.getSlug(), porSerie.getOrDefault(s.getSlug(), 0L))).toList();
        return new IndiceCarrerasDto(listaComunidades, listaSeries, porDisciplina, porTramo, vigentes.size(), actualizado, porTematica, porMes);
    }

    // Carrera publicada (revisada o detectada) de un evento, para los recordatorios; vacío si el evento no es una carrera.
    @Transactional(readOnly = true)
    public Optional<Carrera> carreraDeEvento(Long eventoId) {
        List<Carrera> revisada = carreras.publicadasPorId(List.of(eventoId));
        if (!revisada.isEmpty()) return Optional.of(revisada.get(0));
        return carreras.deportivoSinCapaPorId(eventoId).flatMap(CarreraService::detectada);
    }

    // Ediciones vigentes: las de capa revisada más las detectadas por título, en orden de fecha y hora.
    List<Carrera> vigentes(Instant ahora) {
        List<Carrera> todas = new ArrayList<>(carreras.vigentes(ahora));
        for (Evento e : carreras.deportivosSinCapa(ahora)) detectada(e).ifPresent(todas::add);
        todas.sort(Comparator.comparing((Carrera c) -> c.getEvento().getFechaInicio())
                .thenComparing(c -> c.getEvento().getHoraInicio(), Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(c -> c.getEvento().getId(), Comparator.nullsLast(Comparator.naturalOrder())));
        return todas;
    }

    // Capa en memoria (no se guarda) para un evento deportivo cuyo título describe una carrera a pie: solo temáticas y
    // disciplina expresas; sin recorridos, precios ni plazos. La fuente y la fecha de consulta son las del evento.
    static Optional<Carrera> detectada(Evento e) {
        return ClasificadorCarreras.detectar(e.getTitulo(), e.getResumen()).map(d -> {
            Carrera c = new Carrera(e);
            c.setDetectada(true);
            c.setDisciplina(d.disciplina());
            c.setNocturna(d.nocturna());
            c.setSolidaria(d.solidaria());
            c.setInfantil(d.infantil());
            c.setSanSilvestre(d.sanSilvestre());
            c.setFuenteUrl(e.getFuenteUrl());
            c.setFechaVerificacion(e.getFechaConsulta());
            return c;
        });
    }

    // Aplica los filtros que no dependen de la distancia al origen. Con búsqueda por radio se ignoran los filtros administrativos.
    static boolean cumpleFiltros(Carrera c, List<RecorridoCarrera> rs, Filtro f, boolean porRadio, LocalDate desde, LocalDate hasta, LocalDate hoy) {
        Evento e = c.getEvento();
        Municipio m = e.getMunicipio();
        if (!porRadio) {
            Provincia p = m.getProvincia();
            if (!vacio(f.comunidad()) && (p == null || !p.getComunidad().getSlug().equals(f.comunidad()))) return false;
            if (!vacio(f.provincia()) && (p == null || !p.getSlug().equals(f.provincia()))) return false;
            if (!vacio(f.municipio()) && !m.getSlug().equals(f.municipio())) return false;
            if (!vacio(f.nucleo()) && (c.getNucleo() == null || !c.getNucleo().getSlug().equals(f.nucleo()))) return false;
        }
        if (!vacio(f.serie()) && (c.getSerie() == null || !c.getSerie().getSlug().equals(f.serie()))) return false;
        if (!vacio(f.disciplina()) && !f.disciplina().equalsIgnoreCase(c.getDisciplina())) return false;
        if (!vacio(f.tematica()) && !tematicas(c).contains(f.tematica())) return false;
        LocalDate fin = e.getFechaFin() != null ? e.getFechaFin() : e.getFechaInicio();
        if (desde != null && fin.isBefore(desde)) return false;
        if (hasta != null && e.getFechaInicio().isAfter(hasta)) return false;
        if (f.inscripcionAbierta() && !"ABIERTA".equals(estadoInscripcion(c, hoy))) return false;
        if (!vacio(f.distancia())) {
            int[] tramo = TRAMOS.get(f.distancia());
            if (tramo == null || !enTramo(rs, tramo[0], tramo[1])) return false;
        }
        if (f.kmMin() != null || f.kmMax() != null) {
            int min = f.kmMin() == null ? 0 : f.kmMin() * 1000, max = f.kmMax() == null ? Integer.MAX_VALUE : f.kmMax() * 1000;
            if (!enTramo(rs, min, max)) return false;
        }
        return true;
    }

    // Algún recorrido competitivo con distancia publicada dentro del tramo. Las marchas y las distancias desconocidas no cuentan.
    static boolean enTramo(List<RecorridoCarrera> rs, int minimo, int maximo) {
        return rs.stream().anyMatch(r -> "CARRERA".equals(r.getModalidad()) && r.getDistanciaM() != null
                && r.getDistanciaM() >= minimo && r.getDistanciaM() <= maximo);
    }

    // Estado de inscripción mostrable: el registrado, salvo que el plazo publicado ya haya terminado (entonces CERRADA) o
    // que «próximamente» ya haya llegado a su fecha de apertura sin confirmación (entonces DESCONOCIDO, nunca ABIERTA).
    static String estadoInscripcion(Carrera c, LocalDate hoy) {
        String estado = c.getEstadoInscripcion();
        if ("ABIERTA".equals(estado) && c.getInscripcionCierra() != null && c.getInscripcionCierra().isBefore(hoy)) return "CERRADA";
        if ("PROXIMAMENTE".equals(estado) && c.getInscripcionAbre() != null && !c.getInscripcionAbre().isAfter(hoy)) return "DESCONOCIDO";
        return estado;
    }

    // Rango de fechas de inicio: preset (fin de semana, 7 o 30 días) o fechas explícitas; [desde, hasta] con null = abierto.
    static LocalDate[] rangoFechas(Filtro f, Instant ahora) {
        LocalDate hoy = LocalDate.ofInstant(ahora, CalendarioEventos.MADRID);
        if ("fin-de-semana".equals(f.cuando())) {
            CalendarioEventos.Rango r = CalendarioEventos.finDeSemana(ahora);
            return new LocalDate[] {LocalDate.ofInstant(r.desde(), CalendarioEventos.MADRID), r.hasta()};
        }
        if ("7-dias".equals(f.cuando())) return new LocalDate[] {hoy, hoy.plusDays(7)};
        if ("30-dias".equals(f.cuando())) return new LocalDate[] {hoy, hoy.plusDays(30)};
        if (f.desde() != null && f.hasta() != null && f.hasta().isBefore(f.desde())) throw ErrorNegocio.invalido("La fecha final es anterior a la inicial");
        return new LocalDate[] {f.desde(), f.hasta()};
    }

    // Origen de la búsqueda por radio: un municipio visible con coordenadas o un punto enviado por el usuario, redondeado a
    // dos decimales (~1 km) para no tratar posiciones precisas. Sin origen, la búsqueda es administrativa.
    OrigenDto resolverOrigen(Filtro f) {
        int radio = f.radio() == null ? 50 : f.radio();
        if (!RADIOS_KM.contains(radio)) throw ErrorNegocio.invalido("Radio no admitido");
        if (!vacio(f.origen())) {
            Municipio m = municipios.findBySlug(f.origen()).filter(Municipio::isActivo)
                    .orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el municipio de origen"));
            if (m.getLatitud() == null || m.getLongitud() == null) throw ErrorNegocio.invalido("El municipio de origen no tiene coordenadas");
            return new OrigenDto(m.getNombre(), m.getLatitud().doubleValue(), m.getLongitud().doubleValue(), radio);
        }
        if (f.lat() != null && f.lon() != null) {
            return new OrigenDto("Tu ubicación aproximada", Math.round(f.lat() * 100) / 100.0, Math.round(f.lon() * 100) / 100.0, radio);
        }
        return null;
    }

    // Posición usada para la distancia: la del evento si consta; si no, la del núcleo o la del municipio (aproximadas).
    static Punto ubicacion(Carrera c) {
        Evento e = c.getEvento();
        if (e.getLatitud() != null && e.getLongitud() != null) return new Punto(e.getLatitud().doubleValue(), e.getLongitud().doubleValue(), false);
        NucleoPoblacion n = c.getNucleo();
        if (n != null && n.getLatitud() != null && n.getLongitud() != null) return new Punto(n.getLatitud().doubleValue(), n.getLongitud().doubleValue(), true);
        Municipio m = e.getMunicipio();
        if (m.getLatitud() != null && m.getLongitud() != null) return new Punto(m.getLatitud().doubleValue(), m.getLongitud().doubleValue(), true);
        return null;
    }

    // Distancia en línea recta (haversine) en km; no es distancia por carretera.
    static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 12742 * Math.asin(Math.sqrt(h));
    }

    static List<String> tematicas(Carrera c) {
        List<String> t = new ArrayList<>();
        if (c.isNocturna()) t.add("nocturna");
        if (c.isSolidaria()) t.add("solidaria");
        if (c.isInfantil()) t.add("infantil");
        if (c.isSanSilvestre()) t.add("san-silvestre");
        return t;
    }

    Map<Long, List<RecorridoCarrera>> recorridosDe(List<Carrera> lista) {
        List<Long> ids = lista.stream().filter(c -> !c.isDetectada()).map(Carrera::getEventoId).toList();
        if (ids.isEmpty()) return Map.of();
        return recorridos.findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(RecorridoCarrera::getEventoId, LinkedHashMap::new, Collectors.toList()));
    }

    // Última modificación con contenido: la del evento o la de su capa de carrera (para lastmod del sitemap).
    static Instant actualizadoEn(Carrera c) {
        Instant e = c.getEvento().getUpdatedAt(), k = c.getUpdatedAt();
        if (k == null) return e;
        return e == null || k.isAfter(e) ? k : e;
    }

    // DTO público de una edición: datos del evento y de su capa, estado de inscripción mostrable y la imagen propia del evento
    // (la que un administrador subió con su crédito; el frontend solo la usa si está en el almacén de medios de ProxiMolar).
    static CarreraDto convertir(Carrera c, List<RecorridoCarrera> rs, Double km, Punto punto, Instant ahora, LocalDate hoy) {
        Evento e = c.getEvento();
        Municipio m = e.getMunicipio();
        Provincia p = m.getProvincia();
        SerieCarrera s = c.getSerie();
        return new CarreraDto(e.getId(), e.getTitulo(), e.getSlug(), e.getResumen(), new MunicipioDto(m.getId(), m.getNombre(), m.getSlug()),
                p == null ? null : new GeografiaDto(p.getCodigoIne(), p.getNombre(), p.getSlug()),
                p == null ? null : new GeografiaDto(p.getComunidad().getCodigoIne(), p.getComunidad().getNombre(), p.getComunidad().getSlug()),
                c.getNucleo() == null ? null : c.getNucleo().getNombre(), p == null ? "Europe/Madrid" : p.getZonaHoraria(),
                e.getFechaInicio(), e.getHoraInicio(), e.getFechaFin(), e.getLugar(), e.getEstadoEvento(), e.getFechaInicioAnterior(),
                e.getFinEfectivo().isBefore(ahora), c.getDisciplina(), tematicas(c), c.isFechaConfirmada(), estadoInscripcion(c, hoy),
                c.getInscripcionAbre(), c.getInscripcionCierra(), c.getInscripcionCierraHora(), c.getUrlInscripcion(), c.getUrlReglamento(),
                c.getUrlResultados(), c.getNota(), s == null ? null : new SerieDto(s.getNombre(), s.getSlug(), s.getUrlOficial()), c.getFuenteUrl(),
                c.getFechaVerificacion(), actualizadoEn(c), km, punto != null && punto.aproximado(),
                rs.stream().map(r -> new RecorridoDto(r.getId(), r.getNombre(), r.getModalidad(), r.getDistanciaM(), r.getDesnivelPositivoM(),
                        r.getHoraSalida(), r.getPrecioMin(), r.getPrecioMax(), r.getNotaPrecio(), r.getTerreno(), r.getUrlGpx(), r.getNota())).toList(),
                !c.isDetectada(), e.getImagenUrl(), e.getImagenCredito());
    }

    private static double redondear(double km) { return Math.round(km * 10) / 10.0; }

    private static boolean vacio(String s) { return s == null || s.isBlank(); }
}
