package es.localia.plataforma.service;

import es.localia.plataforma.dto.AnaliticaDtos.*;
import es.localia.plataforma.dto.ComercioResumenDto;
import es.localia.plataforma.dto.EventoDtos.EventoResumenDto;
import es.localia.plataforma.entity.CampanaPromocion;
import es.localia.plataforma.repository.CampanaPromocionRepository;
import es.localia.plataforma.repository.CategoriaRepository;
import es.localia.plataforma.repository.MetricaRepository;
import es.localia.plataforma.repository.MetricaRepository.Puntuacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

// Secciones públicas de descubrimiento. Distingue siempre tres criterios: popularidad (actividad orgánica reciente),
// selección editorial (cuando no hay datos suficientes) y promociones (siempre etiquetadas, nunca como «populares»).
@Service
public class DescubrimientoService {
    public static final String POPULARIDAD = "POPULARIDAD", EDITORIAL = "EDITORIAL", PROXIMOS = "PROXIMOS", BUSQUEDAS = "BUSQUEDAS", CATALOGO = "CATALOGO";
    private static final int MAXIMO = 6;

    private final ComercioService comercios;
    private final EventoService eventos;
    private final MetricaRepository metricas;
    private final CampanaPromocionRepository campanas;
    private final CategoriaRepository categorias;
    private final Clock reloj;
    private final int ventanaDias;
    private final double vidaMedia;
    private final double pesoInteraccion;
    private final int minimoSenales;
    private final int diasNovedad;
    private final double bonusNovedad;

    public DescubrimientoService(ComercioService comercios, EventoService eventos, MetricaRepository metricas, CampanaPromocionRepository campanas,
                                 CategoriaRepository categorias, Clock reloj,
                                 @Value("${localia.ranking.ventana-dias:14}") int ventanaDias,
                                 @Value("${localia.ranking.vida-media-dias:7}") double vidaMedia,
                                 @Value("${localia.ranking.peso-interaccion:3}") double pesoInteraccion,
                                 @Value("${localia.ranking.minimo-senales:30}") int minimoSenales,
                                 @Value("${localia.ranking.dias-novedad:30}") int diasNovedad,
                                 @Value("${localia.ranking.bonus-novedad:0.25}") double bonusNovedad) {
        this.comercios = comercios;
        this.eventos = eventos;
        this.metricas = metricas;
        this.campanas = campanas;
        this.categorias = categorias;
        this.reloj = reloj;
        this.ventanaDias = ventanaDias;
        this.vidaMedia = vidaMedia;
        this.pesoInteraccion = pesoInteraccion;
        this.minimoSenales = minimoSenales;
        this.diasNovedad = diasNovedad;
        this.bonusNovedad = bonusNovedad;
    }

    // Construye todas las secciones para la portada o para un municipio. Lo promocionado se excluye de las listas orgánicas.
    @Transactional(readOnly = true)
    public DescubrirDto descubrir(String municipio) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        List<PromocionDto> promociones = promociones(municipio.isEmpty() ? "INICIO" : "MUNICIPIO", municipio, "");
        Set<Long> promocionados = promociones.stream().filter(p -> p.comercio() != null).map(p -> p.comercio().id()).collect(Collectors.toSet());
        List<ComercioResumenDto> todos = comercios.buscarComercios("", "", municipio, null, null).stream()
                .filter(c -> !c.demo() && !promocionados.contains(c.id())).toList();

        Map<Long, Puntuacion> puntos = metricas.puntuar("comercio_id", hoy, ventanaDias, vidaMedia, pesoInteraccion);
        long senales = todos.stream().mapToLong(c -> puntos.containsKey(c.id()) ? puntos.get(c.id()).senales() : 0).sum();
        List<ComercioResumenDto> lista;
        String criterio;
        if (senales >= minimoSenales) {
            Instant limiteNovedad = reloj.instant().minus(Duration.ofDays(diasNovedad));
            lista = todos.stream().filter(c -> puntos.containsKey(c.id()))
                    .sorted(Comparator.comparingDouble((ComercioResumenDto c) -> -puntuacion(puntos.get(c.id()), c.fechaAlta(), limiteNovedad))
                            .thenComparing(ComercioResumenDto::nombre)).limit(MAXIMO).toList();
            criterio = POPULARIDAD;
        } else {
            lista = todos.stream().filter(ComercioResumenDto::destacado).limit(MAXIMO).toList();
            criterio = EDITORIAL;
        }

        List<ComercioResumenDto> tendencia = tendencia(todos, hoy);
        Instant hace60 = reloj.instant().minus(Duration.ofDays(60));
        List<ComercioResumenDto> recientes = todos.stream().filter(c -> c.fechaAlta() != null && c.fechaAlta().isAfter(hace60))
                .sorted(Comparator.comparing(ComercioResumenDto::fechaAlta).reversed().thenComparing(ComercioResumenDto::nombre)).limit(MAXIMO).toList();

        Long municipioId = todos.isEmpty() || municipio.isEmpty() ? null : todos.get(0).municipio().id();
        List<MetricaRepository.Fila> buscadas = metricas.categoriasBuscadas(hoy.minusDays(30), hoy, municipioId, false);
        List<CategoriaDestacadaDto> cats;
        String criterioCats;
        if (buscadas.stream().mapToLong(MetricaRepository.Fila::total).sum() >= minimoSenales) {
            Map<Long, String> slugs = categorias.findAllById(buscadas.stream().map(MetricaRepository.Fila::id).toList()).stream()
                    .collect(Collectors.toMap(c -> c.getId(), c -> c.getSlug()));
            cats = buscadas.stream().limit(MAXIMO).map(f -> new CategoriaDestacadaDto(f.nombre(), slugs.get(f.id()))).toList();
            criterioCats = BUSQUEDAS;
        } else {
            cats = todos.stream().collect(Collectors.groupingBy(c -> c.categoria().slug(), Collectors.toList())).values().stream()
                    .sorted(Comparator.comparingInt((List<ComercioResumenDto> l) -> -l.size()).thenComparing(l -> l.get(0).categoria().nombre()))
                    .limit(MAXIMO).map(l -> new CategoriaDestacadaDto(l.get(0).categoria().nombre(), l.get(0).categoria().slug())).toList();
            criterioCats = CATALOGO;
        }

        Set<Long> eventosPromocionados = promociones.stream().filter(p -> p.evento() != null).map(p -> p.evento().id()).collect(Collectors.toSet());
        List<EventoResumenDto> proximos = eventos.listar("proximos", municipio, "", false, 0, 100).elementos().stream()
                .filter(e -> !eventosPromocionados.contains(e.id())).toList();
        Map<Long, Puntuacion> puntosEventos = metricas.puntuar("evento_id", hoy, ventanaDias, vidaMedia, pesoInteraccion);
        long senalesEventos = proximos.stream().mapToLong(e -> puntosEventos.containsKey(e.id()) ? puntosEventos.get(e.id()).senales() : 0).sum();
        List<EventoResumenDto> listaEventos;
        String criterioEventos;
        if (senalesEventos >= minimoSenales) {
            listaEventos = proximos.stream().filter(e -> puntosEventos.containsKey(e.id()))
                    .sorted(Comparator.comparingDouble((EventoResumenDto e) -> -puntosEventos.get(e.id()).puntos())).limit(MAXIMO).toList();
            criterioEventos = POPULARIDAD;
        } else {
            listaEventos = proximos.stream().limit(MAXIMO).toList();
            criterioEventos = PROXIMOS;
        }
        List<EventoResumenDto> finDeSemana = eventos.listar("fin-de-semana", municipio, "", false, 0, 50).elementos().stream()
                .filter(e -> !eventosPromocionados.contains(e.id()))
                .sorted(Comparator.comparing((EventoResumenDto e) -> !e.destacado())
                        .thenComparingDouble(e -> puntosEventos.containsKey(e.id()) ? -puntosEventos.get(e.id()).puntos() : 0))
                .limit(MAXIMO).toList();
        return new DescubrirDto(lista, criterio, tendencia, cats, criterioCats, recientes, listaEventos, criterioEventos, finDeSemana, promociones);
    }

    // Puntos con decaimiento y una ventaja moderada para altas recientes, para que lo nuevo pueda aparecer.
    double puntuacion(Puntuacion p, Instant fechaAlta, Instant limiteNovedad) {
        return p.puntos() * (fechaAlta != null && fechaAlta.isAfter(limiteNovedad) ? 1 + bonusNovedad : 1);
    }

    // «Tendencia esta semana»: mayor crecimiento de los últimos 7 días frente a los 7 anteriores, con un mínimo de actividad.
    private List<ComercioResumenDto> tendencia(List<ComercioResumenDto> todos, LocalDate hoy) {
        Map<Long, Long> actual = metricas.senalesComercio(hoy.minusDays(7), hoy);
        if (actual.values().stream().mapToLong(Long::longValue).sum() < minimoSenales) return List.of();
        Map<Long, Long> anterior = metricas.senalesComercio(hoy.minusDays(14), hoy.minusDays(7));
        return todos.stream().filter(c -> actual.getOrDefault(c.id(), 0L) >= 5)
                .filter(c -> actual.get(c.id()) > anterior.getOrDefault(c.id(), 0L))
                .sorted(Comparator.comparingLong((ComercioResumenDto c) -> -(actual.get(c.id()) - anterior.getOrDefault(c.id(), 0L))))
                .limit(MAXIMO).toList();
    }

    // Promociones vigentes de una ubicación, con etiqueta visible según su tipo.
    @Transactional(readOnly = true)
    public List<PromocionDto> promociones(String ubicacion, String municipio, String categoria) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        return campanas.vigentes(ubicacion, hoy, reloj.instant(), municipio, categoria).stream().limit(3).map(this::convertir).toList();
    }

    private PromocionDto convertir(CampanaPromocion c) {
        return new PromocionDto(c.getId(), c.getTipo(), etiqueta(c.getTipo()), c.getComercio() == null ? null : comercios.convertirResumen(c.getComercio()),
                c.getEvento() == null ? null : EventoService.convertirResumen(c.getEvento()));
    }

    // Texto obligatorio junto a cada posición promocionada.
    static String etiqueta(String tipo) {
        return switch (tipo) {
            case "PATROCINADO" -> "Patrocinado";
            case "PROMOCION" -> "Promocionado";
            default -> "Recomendado por ProxiMolar";
        };
    }
}
