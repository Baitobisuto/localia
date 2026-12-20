package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminCarreraDtos.CarreraEntradaDto;
import es.localia.plataforma.dto.AdminCarreraDtos.RecorridoEntradaDto;
import es.localia.plataforma.dto.CarreraDtos.CarreraDto;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Búsqueda de carreras sin base de datos: filtros, radio en línea recta entre provincias, ubicaciones desconocidas,
// tramos de distancia (sin marchas) y estado de inscripción honesto.
class CarreraServiceTest {
    private static final Instant AHORA = Instant.parse("2026-12-20T10:00:00Z");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 20);
    private static long secuencia = 1;

    private final ComunidadAutonoma madridCa = nueva(ComunidadAutonoma.class, 13, "13", "Comunidad de Madrid", "madrid");
    private final ComunidadAutonoma clm = nueva(ComunidadAutonoma.class, 8, "08", "Castilla-La Mancha", "castilla-la-mancha");
    private final Provincia madrid = provincia(28, madridCa, "Madrid", "madrid");
    private final Provincia guadalajara = provincia(19, clm, "Guadalajara", "guadalajara");
    private final Municipio elMolar = municipio("El Molar", "el-molar", madrid, "40.733", "-3.580");
    private final Municipio torrelaguna = municipio("Torrelaguna", "torrelaguna", madrid, "40.828", "-3.538");
    private final Municipio uceda = municipio("Uceda", "uceda", guadalajara, "40.841", "-3.461");
    private final Municipio lejano = municipio("Sigüenza", "siguenza", guadalajara, "41.068", "-2.643");
    private final Municipio sinCoordenadas = municipio("Pueblo sin coordenadas", "sin-coordenadas", madrid, null, null);

    @Test
    void tramosDeDistanciaSoloCuentanRecorridosCompetitivosConDistanciaPublicada() {
        List<RecorridoCarrera> rs = List.of(recorrido(1L, "Marcha 10 km", "MARCHA", 10000), recorrido(1L, "Fast Trail", "CARRERA", null),
                recorrido(1L, "Larga", "CARRERA", 25000));
        assertThat(CarreraService.enTramo(rs, 9500, 10500)).as("una marcha no es una carrera de 10K").isFalse();
        assertThat(CarreraService.enTramo(rs, 21000, 42500)).isTrue();
        assertThat(CarreraService.enTramo(List.of(recorrido(1L, "10K", "CARRERA", 10000)), 9500, 10500)).isTrue();
    }

    @Test
    void estadoDeInscripcionNoSeDaPorAbiertoSinConfirmacion() {
        Carrera abiertaCaducada = carrera(evento(elMolar, "A", HOY.plusDays(30)), "ASFALTO");
        abiertaCaducada.setEstadoInscripcion("ABIERTA");
        abiertaCaducada.setInscripcionCierra(HOY.minusDays(1));
        assertThat(CarreraService.estadoInscripcion(abiertaCaducada, HOY)).isEqualTo("CERRADA");

        Carrera proxima = carrera(evento(elMolar, "B", HOY.plusDays(30)), "ASFALTO");
        proxima.setEstadoInscripcion("PROXIMAMENTE");
        proxima.setInscripcionAbre(HOY);
        assertThat(CarreraService.estadoInscripcion(proxima, HOY)).as("llegada la fecha sin confirmar: desconocido").isEqualTo("DESCONOCIDO");

        Carrera desconocida = carrera(evento(elMolar, "C", HOY.plusDays(30)), "ASFALTO");
        assertThat(CarreraService.estadoInscripcion(desconocida, HOY)).isEqualTo("DESCONOCIDO");
    }

    @Test
    void elRadioCruzaProvinciasYLasCarrerasSinCoordenadasSeCuentanSinDescartarseEnSilencio() {
        Carrera enTorrelaguna = carrera(evento(torrelaguna, "Trail Torrelaguna", HOY.plusDays(40)), "TRAIL");
        Carrera enUceda = carrera(evento(uceda, "Carrera de Uceda", HOY.plusDays(50)), "ASFALTO");
        Carrera lejos = carrera(evento(lejano, "Carrera lejana", HOY.plusDays(60)), "ASFALTO");
        Carrera sinUbicacion = carrera(evento(sinCoordenadas, "Carrera sin ubicación", HOY.plusDays(70)), "ASFALTO");
        CarreraService servicio = servicio(List.of(enTorrelaguna, enUceda, lejos, sinUbicacion), List.of());

        var porRadio = servicio.buscar(filtro().origen("el-molar").radio(25).orden("distancia").crear(), 0, 24);
        assertThat(porRadio.elementos()).extracting(CarreraDto::titulo).containsExactly("Trail Torrelaguna", "Carrera de Uceda");
        assertThat(porRadio.elementos().get(1).provincia().slug()).as("cruza a Guadalajara").isEqualTo("guadalajara");
        assertThat(porRadio.elementos()).allMatch(CarreraDto::ubicacionAproximada);
        assertThat(porRadio.sinUbicacion()).isEqualTo(1);
        assertThat(porRadio.origen().radioKm()).isEqualTo(25);

        var porProvincia = servicio.buscar(filtro().provincia("madrid").crear(), 0, 24);
        assertThat(porProvincia.elementos()).extracting(CarreraDto::titulo).containsExactly("Trail Torrelaguna", "Carrera sin ubicación");
        assertThat(porProvincia.sinUbicacion()).isEqualTo(1);

        var porComunidad = servicio.buscar(filtro().comunidad("castilla-la-mancha").crear(), 0, 24);
        assertThat(porComunidad.total()).isEqualTo(2);
    }

    @Test
    void dosCarrerasDistintasDelMismoPuebloYDiaNoSeFusionanYLosRecorridosNoInflanElTotal() {
        Carrera infantil = carrera(evento(elMolar, "Carrera infantil", HOY.plusDays(10)), "ASFALTO");
        Carrera absoluta = carrera(evento(elMolar, "Carrera absoluta", HOY.plusDays(10)), "ASFALTO");
        List<RecorridoCarrera> rs = List.of(recorrido(absoluta.getEventoId(), "5K", "CARRERA", 5000),
                recorrido(absoluta.getEventoId(), "10K", "CARRERA", 10000), recorrido(infantil.getEventoId(), "1 km", "CARRERA", 1000));
        CarreraService servicio = servicio(List.of(infantil, absoluta), rs);

        var todas = servicio.buscar(filtro().crear(), 0, 24);
        assertThat(todas.total()).isEqualTo(2);
        assertThat(servicio.buscar(filtro().distancia("10k").crear(), 0, 24).elementos()).extracting(CarreraDto::titulo).containsExactly("Carrera absoluta");
        assertThat(servicio.buscar(filtro().kmMax(2).crear(), 0, 24).elementos()).extracting(CarreraDto::titulo).containsExactly("Carrera infantil");

        var pagina2 = servicio.buscar(filtro().crear(), 1, 1);
        assertThat(pagina2.elementos()).hasSize(1);
        assertThat(pagina2.totalPaginas()).isEqualTo(2);
        assertThat(servicio.buscar(filtro().crear(), 5, 1).elementos()).as("página fuera de rango: vacía, sin error").isEmpty();
    }

    @Test
    void filtrosDeFechaDisciplinaYTematica() {
        Carrera sanSilvestre = carrera(evento(elMolar, "San Silvestre", LocalDate.of(2026, 12, 31)), "ASFALTO");
        sanSilvestre.setSanSilvestre(true);
        Carrera trail = carrera(evento(torrelaguna, "Trail", LocalDate.of(2027, 1, 31)), "TRAIL");
        CarreraService servicio = servicio(List.of(sanSilvestre, trail), List.of());

        assertThat(servicio.buscar(filtro().cuando("30-dias").crear(), 0, 24).elementos()).extracting(CarreraDto::titulo).containsExactly("San Silvestre");
        assertThat(servicio.buscar(filtro().disciplina("trail").crear(), 0, 24).elementos()).extracting(CarreraDto::titulo).containsExactly("Trail");
        assertThat(servicio.buscar(filtro().tematica("san-silvestre").crear(), 0, 24).elementos().getFirst().tematicas()).containsExactly("san-silvestre");
        assertThatThrownBy(() -> servicio.buscar(filtro().desde(HOY.plusDays(5)).hasta(HOY).crear(), 0, 24)).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> servicio.buscar(filtro().origen("el-molar").radio(33).crear(), 0, 24)).isInstanceOf(ErrorNegocio.class);
    }

    @Test
    void laUbicacionDelUsuarioSeRedondeaYLaDistanciaEsEnLineaRecta() {
        CarreraService servicio = servicio(List.of(), List.of());
        var origen = servicio.resolverOrigen(filtro().lat(40.73412).lon(-3.58071).crear());
        assertThat(origen.latitud()).isEqualTo(40.73);
        assertThat(origen.longitud()).isEqualTo(-3.58);
        // Madrid (Puerta del Sol) – El Molar: unos 37 km en línea recta.
        assertThat(CarreraService.distanciaKm(40.4169, -3.7035, 40.733, -3.580)).isBetween(35.0, 39.0);
    }

    @Test
    void laEntradaDelPanelRechazaRecorridosDuplicadosYPreciosIncoherentes() {
        RecorridoEntradaDto corta = new RecorridoEntradaDto("Corta", 1, "CARRERA", 9000, 300, null, new BigDecimal("24"), new BigDecimal("32"), null, null, null, null);
        RecorridoEntradaDto duplicada = new RecorridoEntradaDto("corta", 2, "CARRERA", 9000, 300, null, null, null, null, null, null, null);
        RecorridoEntradaDto precio = new RecorridoEntradaDto("Larga", 2, "CARRERA", 25000, null, null, new BigDecimal("40"), new BigDecimal("30"), null, null, null, null);
        assertThatThrownBy(() -> AdminCarreraService.validar(entrada(List.of(corta, duplicada)))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> AdminCarreraService.validar(entrada(List.of(precio)))).isInstanceOf(ErrorNegocio.class);
        assertThatCode(() -> AdminCarreraService.validar(entrada(List.of(corta)))).doesNotThrowAnyException();
    }

    // ---- Datos de prueba ----

    @Test
    void elClasificadorReconoceCarrerasAPieSoloPorPalabrasExpresas() {
        var veterana = ClasificadorCarreras.detectar("¡SAN SILVESTRE DE LA JUVENTUD VETERANA!", null).orElseThrow();
        assertThat(veterana.sanSilvestre()).isTrue();
        assertThat(veterana.disciplina()).as("San Silvestre no basta para afirmar asfalto").isNull();
        var solidaria = ClasificadorCarreras.detectar("IV San Silvestre Solidaria de Pinilla del Valle", "Carrera y marcha solidaria").orElseThrow();
        assertThat(solidaria.solidaria()).isTrue();
        assertThat(ClasificadorCarreras.detectar("SAN SILVESTRE 2026", null)).isPresent();
        assertThat(ClasificadorCarreras.detectar("Iberika Trail Torrelaguna", null).orElseThrow().disciplina()).isEqualTo("TRAIL");
        assertThat(ClasificadorCarreras.detectar("Cross escolar de El Molar", null).orElseThrow().disciplina()).isEqualTo("CROSS");
        assertThat(ClasificadorCarreras.detectar("Carrera popular nocturna", null).orElseThrow().nocturna()).isTrue();
        assertThat(ClasificadorCarreras.detectar("Media Maratón de Alcobendas", null)).isPresent();
        for (String noEsCarrera : List.of("Torneo de pádel", "Carrera de sacos", "Carrera ciclista del Molar", "Maratón de spinning",
                "Ruta senderista al Pico", "Pista de hielo", "Campeonato de mus", "Triatlón de Buitrago", "Marcha BTT", "Gimnasia rítmica")) {
            assertThat(ClasificadorCarreras.detectar(noEsCarrera, null)).as(noEsCarrera).isEmpty();
        }
    }

    @Test
    void unaCarreraSinDistanciaPublicadaNoSeExcluyeDeLasBusquedasGeneralesNiGeograficas() {
        Evento sanSilvestre = evento(torrelaguna, "San Silvestre de Torrelaguna", HOY.plusDays(11));
        Evento padel = evento(torrelaguna, "Torneo de pádel", HOY.plusDays(12));
        Carrera trail = carrera(evento(elMolar, "Trail El Molar", HOY.plusDays(40)), "TRAIL");
        List<RecorridoCarrera> rs = List.of(recorrido(trail.getEventoId(), "10K", "CARRERA", 10000));
        CarreraService servicio = servicio(List.of(trail), rs, List.of(sanSilvestre, padel));

        var general = servicio.buscar(filtro().crear(), 0, 24);
        assertThat(general.elementos()).extracting(CarreraDto::titulo).containsExactly("San Silvestre de Torrelaguna", "Trail El Molar");
        CarreraDto ss = general.elementos().get(0);
        assertThat(ss.datosRevisados()).isFalse();
        assertThat(ss.recorridos()).as("nunca se inventan recorridos").isEmpty();
        assertThat(ss.disciplina()).isNull();
        assertThat(ss.tematicas()).containsExactly("san-silvestre");
        assertThat(general.elementos().get(1).datosRevisados()).isTrue();

        assertThat(servicio.buscar(filtro().provincia("madrid").crear(), 0, 24).total()).isEqualTo(2);
        assertThat(servicio.buscar(filtro().comunidad("madrid").crear(), 0, 24).total()).isEqualTo(2);
        assertThat(servicio.buscar(filtro().origen("el-molar").radio(25).crear(), 0, 24).elementos())
                .extracting(CarreraDto::titulo).contains("San Silvestre de Torrelaguna");
        assertThat(servicio.buscar(filtro().tematica("san-silvestre").crear(), 0, 24).elementos())
                .extracting(CarreraDto::titulo).containsExactly("San Silvestre de Torrelaguna");

        assertThat(servicio.buscar(filtro().distancia("10k").crear(), 0, 24).elementos()).as("distancia desconocida: fuera de un tramo concreto")
                .extracting(CarreraDto::titulo).containsExactly("Trail El Molar");
        assertThat(servicio.buscar(filtro().kmMax(12).crear(), 0, 24).elementos()).extracting(CarreraDto::titulo).containsExactly("Trail El Molar");
        assertThat(servicio.buscar(filtro().disciplina("TRAIL").crear(), 0, 24).elementos()).as("tipo desconocido: no se afirma trail")
                .extracting(CarreraDto::titulo).containsExactly("Trail El Molar");
    }

    private CarreraService servicio(List<Carrera> vigentes, List<RecorridoCarrera> recorridos) {
        return servicio(vigentes, recorridos, List.of());
    }

    private CarreraService servicio(List<Carrera> vigentes, List<RecorridoCarrera> recorridos, List<Evento> deportivosSinCapa) {
        CarreraRepository carreras = mock(CarreraRepository.class);
        when(carreras.vigentes(any())).thenReturn(vigentes);
        when(carreras.deportivosSinCapa(any())).thenReturn(deportivosSinCapa);
        RecorridoCarreraRepository rs = mock(RecorridoCarreraRepository.class);
        when(rs.findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(any())).thenReturn(recorridos);
        MunicipioRepository municipios = mock(MunicipioRepository.class);
        when(municipios.findBySlug("el-molar")).thenReturn(java.util.Optional.of(elMolar));
        return new CarreraService(carreras, rs, mock(ProvinciaRepository.class), municipios, mock(NucleoPoblacionRepository.class),
                mock(SerieCarreraRepository.class), Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    private static CarreraEntradaDto entrada(List<RecorridoEntradaDto> recorridos) {
        return new CarreraEntradaDto("TRAIL", null, null, false, false, false, false, true, "DESCONOCIDO", null, null, null, null, null, null, null,
                "https://example.org/reglamento", LocalDate.of(2026, 12, 17), recorridos);
    }

    private static Evento evento(Municipio m, String titulo, LocalDate fecha) {
        Evento e = new Evento(m, null, titulo, titulo.toLowerCase().replaceAll("[^a-z0-9]+", "-"), fecha, "MANUAL");
        ReflectionTestUtils.setField(e, "id", secuencia++);
        e.setFinEfectivo(CalendarioEventos.finEfectivo(fecha, null, null, null));
        ReflectionTestUtils.setField(e, "estadoEvento", "PROGRAMADO");
        return e;
    }

    private static Carrera carrera(Evento e, String disciplina) {
        Carrera c = new Carrera(e);
        ReflectionTestUtils.setField(c, "eventoId", e.getId());
        c.setDisciplina(disciplina);
        return c;
    }

    private static RecorridoCarrera recorrido(Long eventoId, String nombre, String modalidad, Integer metros) {
        RecorridoCarrera r = new RecorridoCarrera(eventoId, nombre);
        r.setModalidad(modalidad);
        r.setDistanciaM(metros);
        ReflectionTestUtils.setField(r, "id", secuencia++);
        return r;
    }

    private static Municipio municipio(String nombre, String slug, Provincia p, String lat, String lon) {
        Municipio m = new Municipio(nombre, slug);
        m.setActivo(true);
        ReflectionTestUtils.setField(m, "id", secuencia++);
        ReflectionTestUtils.setField(m, "provincia", p);
        if (lat != null) {
            ReflectionTestUtils.setField(m, "latitud", new BigDecimal(lat));
            ReflectionTestUtils.setField(m, "longitud", new BigDecimal(lon));
        }
        return m;
    }

    private static Provincia provincia(int id, ComunidadAutonoma ca, String nombre, String slug) {
        Provincia p = nueva(Provincia.class, id, String.format("%02d", id), nombre, slug);
        ReflectionTestUtils.setField(p, "comunidad", ca);
        ReflectionTestUtils.setField(p, "zonaHoraria", "Europe/Madrid");
        return p;
    }

    private static <T> T nueva(Class<T> tipo, int id, String codigo, String nombre, String slug) {
        try {
            Constructor<T> c = tipo.getDeclaredConstructor();
            c.setAccessible(true);
            T t = c.newInstance();
            ReflectionTestUtils.setField(t, "id", id);
            ReflectionTestUtils.setField(t, "codigoIne", codigo);
            ReflectionTestUtils.setField(t, "nombre", nombre);
            ReflectionTestUtils.setField(t, "slug", slug);
            return t;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ConstructorFiltro filtro() { return new ConstructorFiltro(); }

    // Construye filtros de prueba sin repetir los 19 parámetros.
    private static final class ConstructorFiltro {
        String comunidad = "", provincia = "", origen = "", distancia = "", disciplina = "", tematica = "", cuando = "", orden = "fecha";
        Integer kmMax, radio;
        Double lat, lon;
        LocalDate desde, hasta;
        ConstructorFiltro comunidad(String v) { comunidad = v; return this; }
        ConstructorFiltro provincia(String v) { provincia = v; return this; }
        ConstructorFiltro origen(String v) { origen = v; return this; }
        ConstructorFiltro radio(int v) { radio = v; return this; }
        ConstructorFiltro orden(String v) { orden = v; return this; }
        ConstructorFiltro distancia(String v) { distancia = v; return this; }
        ConstructorFiltro disciplina(String v) { disciplina = v; return this; }
        ConstructorFiltro tematica(String v) { tematica = v; return this; }
        ConstructorFiltro cuando(String v) { cuando = v; return this; }
        ConstructorFiltro kmMax(int v) { kmMax = v; return this; }
        ConstructorFiltro lat(double v) { lat = v; return this; }
        ConstructorFiltro lon(double v) { lon = v; return this; }
        ConstructorFiltro desde(LocalDate v) { desde = v; return this; }
        ConstructorFiltro hasta(LocalDate v) { hasta = v; return this; }
        CarreraService.Filtro crear() {
            return new CarreraService.Filtro(comunidad, provincia, "", "", "", disciplina, distancia, null, kmMax, tematica, cuando, desde, hasta,
                    false, origen, lat, lon, radio, orden);
        }
    }
}
