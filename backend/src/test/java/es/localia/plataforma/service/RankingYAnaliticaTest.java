package es.localia.plataforma.service;

import es.localia.plataforma.dto.*;
import es.localia.plataforma.dto.AnaliticaDtos;
import es.localia.plataforma.dto.AnaliticaDtos.DescubrirDto;
import es.localia.plataforma.repository.CampanaPromocionRepository;
import es.localia.plataforma.repository.CategoriaRepository;
import es.localia.plataforma.repository.MetricaRepository;
import es.localia.plataforma.repository.MetricaRepository.Puntuacion;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Ranking de descubrimiento y coherencia de la medición. Datos ficticios en memoria; sin base de datos.
class RankingYAnaliticaTest {
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2027-03-10T10:00:00Z"), ZoneOffset.UTC);
    private final ComercioService comercios = mock(ComercioService.class);
    private final EventoService eventos = mock(EventoService.class);
    private final MetricaRepository metricas = mock(MetricaRepository.class);
    private final CampanaPromocionRepository campanas = mock(CampanaPromocionRepository.class);
    private final DescubrimientoService servicio = new DescubrimientoService(comercios, eventos, metricas, campanas, mock(CategoriaRepository.class),
            RELOJ, 14, 7, 3, 30, 30, 0.25);

    private static ComercioResumenDto comercio(long id, boolean destacado, Instant alta) {
        return new ComercioResumenDto(id, "Negocio de prueba " + id, "negocio-" + id, new CategoriaDto(1L, "Categoría", "categoria", null),
                new MunicipioDto(1L, "Pueblo", "pueblo"), null, null, null, null, destacado, false, false, null, null, List.of(), alta);
    }

    private void preparar(List<ComercioResumenDto> lista, Map<Long, Puntuacion> puntos) {
        when(comercios.buscarComercios(anyString(), anyString(), anyString(), any(), any())).thenReturn(lista);
        when(metricas.puntuar(eq("comercio_id"), any(), anyInt(), anyDouble(), anyDouble())).thenReturn(puntos);
        when(metricas.puntuar(eq("evento_id"), any(), anyInt(), anyDouble(), anyDouble())).thenReturn(Map.of());
        when(metricas.senalesComercio(any(), any())).thenReturn(Map.of());
        when(metricas.categoriasBuscadas(any(), any(), any(), anyBoolean())).thenReturn(List.of());
        when(eventos.listar(anyString(), anyString(), anyString(), anyBoolean(), anyInt(), anyInt())).thenReturn(new Pagina<>(List.of(), 0, 100, 0, 0));
        when(campanas.vigentes(anyString(), any(), any(), anyString(), anyString())).thenReturn(List.of());
    }

    @Test
    void conPocosDatosUsaSeleccionEditorialYNoLaLlamaPopular() {
        Instant antiguo = Instant.parse("2026-01-01T00:00:00Z");
        preparar(List.of(comercio(1, false, antiguo), comercio(2, true, antiguo)), Map.of(1L, new Puntuacion(10, 10)));
        DescubrirDto d = servicio.descubrir("");
        assertEquals(DescubrimientoService.EDITORIAL, d.criterioComercios());
        assertEquals(List.of(2L), d.comercios().stream().map(ComercioResumenDto::id).toList());
        assertEquals(DescubrimientoService.CATALOGO, d.criterioCategorias());
        assertTrue(d.tendencia().isEmpty());
    }

    @Test
    void conDatosSuficientesOrdenaPorActividadRecienteYFavoreceLasAltasNuevas() {
        Instant antiguo = Instant.parse("2026-01-01T00:00:00Z"), nuevo = Instant.parse("2027-03-01T00:00:00Z");
        preparar(List.of(comercio(1, true, antiguo), comercio(2, false, antiguo), comercio(3, false, nuevo)),
                Map.of(1L, new Puntuacion(10, 12), 2L, new Puntuacion(20, 20), 3L, new Puntuacion(17, 8)));
        DescubrirDto d = servicio.descubrir("");
        assertEquals(DescubrimientoService.POPULARIDAD, d.criterioComercios());
        // 3 (17 × 1,25 = 21,25) supera a 2 (20) por ser alta reciente; 1 queda último aunque sea destacado editorial.
        assertEquals(List.of(3L, 2L, 1L), d.comercios().stream().map(ComercioResumenDto::id).toList());
        assertEquals(List.of(3L), d.recientes().stream().map(ComercioResumenDto::id).toList());
    }

    @Test
    void etiquetasDePromocionDistintasDeLaPopularidad() {
        assertEquals("Patrocinado", DescubrimientoService.etiqueta("PATROCINADO"));
        assertEquals("Promocionado", DescubrimientoService.etiqueta("PROMOCION"));
        assertEquals("Recomendado por ProxiMolar", DescubrimientoService.etiqueta("EDITORIAL"));
    }

    // Regresión del hallazgo M2: un mismo visitante no puede sumar más de una vez al día por tipo y objetivo.
    @Test
    void unVisitanteSumaComoMuchoUnaVezAlDiaPorObjetivo() {
        AnaliticaService analitica = new AnaliticaService(metricas, null, null, null, null, null, RELOJ, true, 25);
        LocalDate hoy = LocalDate.of(2027, 3, 10);
        assertTrue(analitica.admitir(hoy, "cliente:1.2.3.4|CLIC_LLAMAR|7", 1));
        assertFalse(analitica.admitir(hoy, "cliente:1.2.3.4|CLIC_LLAMAR|7", 1));
        assertTrue(analitica.admitir(hoy, "cliente:5.6.7.8|CLIC_LLAMAR|7", 1));
        assertTrue(analitica.admitir(hoy.plusDays(1), "cliente:1.2.3.4|CLIC_LLAMAR|7", 1));
        // Sin visitante verificado y con el token del frontend configurado, no se cuenta nada.
        analitica.registrar(new AnaliticaDtos.EventoMetricaDto("VISTA_PAGINA", null, null, null, null, null, null), false, null, true);
        verifyNoInteractions(metricas);
    }

    @Test
    void cadaTipoDeMedicionExigeSuObjetivo() {
        assertTrue(AnaliticaService.coherente("VISTA_COMERCIO", 1L, null, 1L, null));
        assertFalse(AnaliticaService.coherente("VISTA_COMERCIO", null, null, 1L, null));
        assertFalse(AnaliticaService.coherente("CLIC_INSCRIPCION", 1L, null, 1L, null));
        assertTrue(AnaliticaService.coherente("CLIC_INSCRIPCION", null, 4L, 1L, null));
        assertFalse(AnaliticaService.coherente("IMPRESION_PROMOCION", 1L, null, 1L, null));
        assertTrue(AnaliticaService.coherente("BUSQUEDA", null, null, 1L, null));
        assertFalse(AnaliticaService.coherente("VISTA_PAGINA", 1L, null, 1L, null));
    }

    // Informe de un negocio: el periodo anterior tiene la misma duración y termina el día antes; el interanual, mismas fechas un año antes.
    @Test
    void periodosDeComparacionDelInformeDeUnNegocio() {
        var d = java.time.LocalDate.parse("2026-12-01");
        var h = java.time.LocalDate.parse("2026-12-10");
        assertArrayEquals(new java.time.LocalDate[]{java.time.LocalDate.parse("2026-11-21"), java.time.LocalDate.parse("2026-11-30")}, AnaliticaService.periodoComparacion(d, h, "ANTERIOR"));
        assertArrayEquals(new java.time.LocalDate[]{java.time.LocalDate.parse("2025-12-01"), java.time.LocalDate.parse("2025-12-10")}, AnaliticaService.periodoComparacion(d, h, "ANIO_ANTERIOR"));
        assertNull(AnaliticaService.periodoComparacion(d, h, "NINGUNA"));
    }
}
