package es.localia.plataforma.service;

import es.localia.plataforma.entity.CandidatoEvento;
import es.localia.plataforma.entity.CategoriaEvento;
import es.localia.plataforma.entity.EjecucionIngesta;
import es.localia.plataforma.entity.FuenteEvento;
import es.localia.plataforma.entity.Municipio;
import es.localia.plataforma.repository.*;
import es.localia.plataforma.service.ClasificadorCandidatos.Clasificacion;
import es.localia.plataforma.service.ClasificadorCandidatos.MunicipioConocido;
import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import es.localia.plataforma.service.ExtractorTexto.DatosTexto;
import es.localia.plataforma.service.IngestaService.Firma;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Regresión de los defectos reales detectados en producción tras dos ingestas (diciembre de 2026): eventos en curso
// clasificados como pasados, intervalos diciembre–enero, pubDate confundida con la fecha del evento, candidatos
// equivalentes duplicados, noticias antiguas y candidatos imposibles de completar. Salvo el titular del sorteo (citado en
// el encargo), los textos son FICTICIOS con la forma de los fragmentos reales de los feeds municipales.
class IngestaRegresionTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 11);
    private static final Instant PUB_DICIEMBRE = Instant.parse("2026-12-04T10:00:00Z");
    private static final MunicipioConocido SAN_AGUSTIN = new MunicipioConocido(3L, "San Agustín del Guadalix", "san-agustin-del-guadalix");
    private static final MunicipioConocido LOZOYUELA = new MunicipioConocido(9L, "Lozoyuela-Navas-Sieteiglesias", "lozoyuela");
    private static final List<MunicipioConocido> AMBITO = List.of(SAN_AGUSTIN, LOZOYUELA, new MunicipioConocido(1L, "El Molar", "el-molar"));

    private static EventoExtraido rss(String titulo, String texto, Instant pub) {
        return new EventoExtraido("guid-" + titulo.hashCode(), titulo, texto, null, null, null, null, null, null, null, null, null,
                "https://example.org/noticia/" + Math.abs(titulo.hashCode()), "PROGRAMADO", pub);
    }

    private static Clasificacion clasificar(EventoExtraido e) {
        return ClasificadorCandidatos.clasificar(e, SAN_AGUSTIN, AMBITO, HOY);
    }

    // --- Defecto 1: el sorteo del 5 de diciembre al 5 de enero se marcaba como EVENTO_PASADO el 11/12/2026 ---

    @Test
    void sorteoDelCincoDeDiciembreAlCincoDeEneroEstaEnCursoNoPasado() {
        Clasificacion r = clasificar(rss("VIII SORTEO NAVIDEÑO DE COMERCIO LOCAL DEL 5 DE DICIEMBRE AL 5 DE ENERO", null, PUB_DICIEMBRE));
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, r.codigo(), r.motivo());
        assertTrue(r.motivo().startsWith("En curso hasta el 2027-01-05"), r.motivo());
        assertEquals(LocalDate.of(2026, 12, 5), r.texto().intervalo().inicio());
        assertEquals(LocalDate.of(2027, 1, 5), r.texto().intervalo().fin());
        // Completado: el candidato llega con el intervalo completo y no se descarta como pasado.
        var k = IngestaService.completarDesdeTexto(rss("VIII SORTEO NAVIDEÑO DE COMERCIO LOCAL DEL 5 DE DICIEMBRE AL 5 DE ENERO", null, PUB_DICIEMBRE), r);
        assertTrue(k.fechasDelTexto());
        assertEquals(LocalDate.of(2026, 12, 5), k.evento().fechaInicio());
        assertEquals(LocalDate.of(2027, 1, 5), k.evento().fechaFin());
    }

    @Test
    void eventoEstructuradoEnCursoNoEsPasado() {
        EventoExtraido e = new EventoExtraido("1", "Belén viviente (ejemplo)", null, HOY.minusDays(6), null, HOY.plusDays(25), null, null, null,
                null, null, null, "https://example.org/b", "PROGRAMADO", null);
        Clasificacion r = clasificar(e);
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, r.codigo());
        assertTrue(r.motivo().startsWith("En curso"));
        // Un evento que terminó ayer sí es pasado.
        EventoExtraido terminado = new EventoExtraido("2", "Feria (ejemplo)", null, HOY.minusDays(6), null, HOY.minusDays(1), null, null, null,
                null, null, null, "https://example.org/f", "PROGRAMADO", null);
        assertEquals(ClasificadorCandidatos.EVENTO_PASADO, clasificar(terminado).codigo());
    }

    // --- Defecto 2: intervalos entre meses y años ---

    @Test
    void intervalosEntreDiciembreYEneroYOtrasFormas() {
        assertIntervalo("Pista de hielo del 30 de diciembre al 2 de enero", PUB_DICIEMBRE, "2026-12-30", "2027-01-02");
        assertIntervalo("Exposición desde el 20 de diciembre hasta el 6 de enero de 2027", null, "2026-12-20", "2027-01-06");
        assertIntervalo("Campamento del 28 de diciembre de 2026 al 3 de enero de 2027", null, "2026-12-28", "2027-01-03");
        assertIntervalo("Fechas: sábado 19 y domingo 20 de diciembre de 2026", null, "2026-12-19", "2026-12-20");
        assertIntervalo("Mercado los días 19, 20 y 21 de diciembre", PUB_DICIEMBRE, "2026-12-19", "2026-12-21");
        assertIntervalo("Del 28 al 30 de diciembre", PUB_DICIEMBRE, "2026-12-28", "2026-12-30");
        assertIntervalo("Exposición del 05/12/2026 al 05/01/2027", null, "2026-12-05", "2027-01-05");
        // Días sueltos no consecutivos: del primero al último (no caduca antes de tiempo), marcados como «días sueltos».
        assertIntervalo("Talleres los viernes 4 y 11 de diciembre de 2026", null, "2026-12-04", "2026-12-11");
        // Publicado en diciembre, «3 de enero» es del año siguiente.
        assertIntervalo("Cabalgata del 3 de enero", PUB_DICIEMBRE, "2027-01-03", null);
        // Una fecha anterior presentada como ya celebrada se ignora.
        assertIntervalo("Tras el éxito del pasado 3 de diciembre, vuelve el 19 de diciembre", PUB_DICIEMBRE, "2026-12-19", null);
    }

    private static void assertIntervalo(String texto, Instant pub, String inicio, String fin) {
        DatosTexto d = ExtractorTexto.analizar(null, texto, pub);
        assertNotNull(d.intervalo(), texto);
        assertEquals(LocalDate.parse(inicio), d.intervalo().inicio(), texto);
        assertEquals(fin == null ? null : LocalDate.parse(fin), d.intervalo().fin(), texto);
    }

    // --- Defecto 3: la fecha de publicación del RSS no es la fecha del evento ---

    @Test
    void laPubDateNuncaSeUsaComoFechaDelEvento() {
        EventoExtraido e = rss("Concierto de la banda municipal (ejemplo)", "La banda ofrecerá su concierto en la Casa de la Cultura.", PUB_DICIEMBRE);
        Clasificacion r = clasificar(e);
        var k = IngestaService.completarDesdeTexto(e, r);
        assertNull(k.evento().fechaInicio(), "sin fecha escrita no hay fecha, aunque exista pubDate");
        assertEquals(ClasificadorCandidatos.REVISION_MANUAL, r.codigo());
        assertEquals("Casa de la Cultura", k.evento().lugar());
        // Noticias de septiembre u octubre sin fechas futuras: no son actuales.
        assertEquals(ClasificadorCandidatos.EVENTO_PASADO, clasificar(rss("Fiesta de otoño (ejemplo)", null, Instant.parse("2026-09-20T10:00:00Z"))).codigo());
        assertEquals(ClasificadorCandidatos.NOTICIA_GENERAL, clasificar(rss("Nueva web municipal (ejemplo)", null, Instant.parse("2026-10-01T10:00:00Z"))).codigo());
        // Una noticia de octubre que anuncia un evento futuro sí es actual.
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, clasificar(rss("Concierto el 20 de diciembre (ejemplo)", null,
                Instant.parse("2026-10-01T10:00:00Z"))).codigo());
    }

    @Test
    void unPlazoVencidoNoTapaLaFechaFuturaDelEvento() {
        DatosTexto d = ExtractorTexto.analizar("Mercadillo de Navidad (ejemplo)",
                "El plazo de solicitud de casetas terminó el 15 de noviembre de 2026. El mercadillo será el 19 de diciembre de 2026.", null, HOY);
        assertEquals(LocalDate.of(2026, 12, 19), d.intervalo().inicio());
        // Programación con varias fechas: se toma la primera que aún no ha pasado.
        DatosTexto p = ExtractorTexto.analizar("Actividades de diciembre (ejemplo)",
                "Miércoles 3 de diciembre: taller. Sábado 13 de diciembre: cuentacuentos.", PUB_DICIEMBRE, HOY);
        assertEquals(LocalDate.of(2026, 12, 13), p.intervalo().inicio());
        // Si solo hay fechas pasadas, sigue siendo pasado (no se inventa otra).
        assertEquals(LocalDate.of(2026, 12, 3), ExtractorTexto.analizar(null, "Taller el 3 de diciembre", PUB_DICIEMBRE, HOY).intervalo().inicio());
    }

    @Test
    void lugarConElIconoDeUbicacion() {
        assertEquals("Casa de Cultura de Ejemplo", ExtractorTexto.analizar(null, "\uD83D\uDCCD Casa de Cultura de Ejemplo\n\uD83D\uDCC5 19 de diciembre de 2026", null).lugar());
        assertEquals("Sala de Exposiciones", ExtractorTexto.analizar(null, "\uD83D\uDCCD Lugar: Sala de Exposiciones.", null).lugar());
    }

    // --- Hallazgos de la revisión independiente (Reality Checker) ---

    @Test
    void elAnioDeducidoPuedeSerAnteriorALaPublicacion() {
        // Publicado el 3 de enero: el sorteo empezó en diciembre del año anterior (no en 2027-12).
        assertIntervalo("Sorteo del 5 de diciembre al 5 de enero", Instant.parse("2027-01-03T10:00:00Z"), "2026-12-05", "2027-01-05");
        // Crónica de octubre sobre agosto: agosto pasado (antes se convertía en un «próximo» de 2027).
        assertIntervalo("Las fiestas del 12 al 16 de agosto reunieron a cientos de vecinos", Instant.parse("2026-10-01T10:00:00Z"), "2026-08-12", "2026-08-16");
        assertIntervalo("La cabalgata del 5 de enero fue un éxito", Instant.parse("2027-02-10T10:00:00Z"), "2027-01-05", null);
        assertEquals(ClasificadorCandidatos.EVENTO_PASADO, clasificar(rss("Fiestas patronales (ejemplo)", "Las fiestas del 12 al 16 de agosto reunieron a cientos de vecinos.",
                Instant.parse("2026-10-01T10:00:00Z"))).codigo());
    }

    @Test
    void soloPlazosDeTramiteNoSonLaFechaDelEvento() {
        DatosTexto d = ExtractorTexto.analizar("San Silvestre 2026 (ejemplo)", "Abierto el plazo de inscripción hasta el 28 de diciembre.", PUB_DICIEMBRE, HOY);
        assertNull(d.intervalo());
        assertNotNull(d.fragmentoSinAnio(), "se conserva como evidencia");
    }

    @Test
    void listasDeDiasSueltosNoCaducanAntesDeTiempoYRangoConYHasta() {
        DatosTexto d = ExtractorTexto.analizar(null, "Patinaje los días 12, 13, 19 y 20 de diciembre de 2026", null, HOY);
        assertEquals(LocalDate.of(2026, 12, 12), d.intervalo().inicio());
        assertEquals(LocalDate.of(2026, 12, 20), d.intervalo().fin());
        assertTrue(d.recurrencia().startsWith("días sueltos"));
        // «representación» no es «presentación» (plazo): caso real de la agenda de Buitrago.
        assertIntervalo("Las fechas de representación serán los días 12, 13, 19 y 20 de diciembre de 2026", null, "2026-12-12", "2026-12-20");
        assertIntervalo("Concursos desde el 5 de diciembre y hasta el 6 de enero", PUB_DICIEMBRE, "2026-12-05", "2027-01-06");
    }

    @Test
    void nombresYReferenciasNoSonFechas() {
        assertNull(ExtractorTexto.analizar(null, "Concierto en la Plaza 2 de Mayo", PUB_DICIEMBRE).intervalo());
        assertNull(ExtractorTexto.analizar(null, "Versión 1.2.27 del programa", null).intervalo());
        assertNull(ExtractorTexto.analizar(null, "Según el Real Decreto 5/12/2026", null).intervalo());
        // La fecha del artículo en el cuerpo de la página no es la del evento.
        assertNull(ExtractorTexto.analizar(null, "Publicado el 11 de diciembre de 2026 por Redacción. Nuevo horario de la biblioteca.", null).intervalo());
        assertIntervalo("Mercado el 13-12-2026", null, "2026-12-13", null);
        // «segunda mano 12 de diciembre» no es «n.º 12» (palabra completa, caso real de El Molar).
        assertIntervalo("MERCADILLO SEGUNDA MANO 12 DE DICIEMBRE", PUB_DICIEMBRE, "2026-12-12", null);
        assertNull(ExtractorTexto.analizar(null, "Expediente n.º 12 de diciembre de 2026", null).intervalo());
    }

    @Test
    void mismaUrlOSinFechaNoFusionanEdicionesNiAprobados() {
        // Una agenda que repite la misma URL en todos sus eventos: fechas distintas → eventos distintos.
        assertFalse(IngestaService.equivalentes(IngestaService.firma(1L, "Cine infantil", HOY, null, 3L, 1L, "https://example.org/agenda", "PENDIENTE", 0),
                IngestaService.firma(2L, "Teatro", HOY.plusDays(7), null, 3L, 1L, "https://example.org/agenda", "PENDIENTE", 0)));
        // Un candidato nuevo sin fecha no se descarta como duplicado de una edición ya aprobada.
        Firma nuevo = IngestaService.firma(null, "Taller infantil", null, null, 3L, 1L, "https://example.org/t2", null, 20);
        assertFalse(IngestaService.equivalentes(nuevo, IngestaService.firma(5L, "Taller infantil", HOY.minusDays(20), null, 3L, 1L, "https://example.org/t1", "APROBADO", 80)));
        assertTrue(IngestaService.equivalentes(nuevo, IngestaService.firma(6L, "Taller infantil", null, null, 3L, 1L, "https://example.org/t3", "PENDIENTE", 15)));
    }

    @Test
    void elLugarSeCortaEnConjuncionesYNoSeAlarga() {
        assertEquals("parque", ExtractorTexto.lugar("Bailamos en el parque mientras el concierto sonaba"));
        assertEquals("Salón de Plenos del Ayuntamiento", ExtractorTexto.lugar("Será en el Salón de Plenos del Ayuntamiento Anuncio de Pleno ordinario"));
    }

    @Test
    void elReprocesoNoVuelveAMarcarLoQueUnAdministradorDejoPendiente() {
        FuenteEvento f = fuente(20L, "RSS");
        CandidatoEvento a = candidato(50L, "La Pastolera de Braojos", null, f, "PENDIENTE");
        CandidatoEvento b = candidato(51L, "La Pastolera de Braojos", null, f, "PENDIENTE");
        b.setRevisadoPor("admin-ejemplo");
        Montaje m = montaje();
        when(m.candidatos().pendientesDeIngesta(any())).thenReturn(List.of(a, b));
        assertEquals(0, m.servicio().reclasificarPendientes(500).duplicados());
        assertEquals("PENDIENTE", b.getEstado());
    }

    // --- Defecto 4: los datos ausentes no se inventan ---

    @Test
    void sinAnioNiPublicacionNoHayFechaYSinLugarNoHayLugar() {
        DatosTexto d = ExtractorTexto.analizar("Cabalgata de Reyes (ejemplo)", "Será el 5 de enero por las calles del pueblo.", null);
        assertNull(d.intervalo(), "sin año escrito ni fecha de publicación no se deduce el año");
        assertEquals("5 de enero", d.fragmentoSinAnio());
        assertNull(d.lugar());
        assertNull(d.horaInicio());
        assertNull(ExtractorTexto.analizar(null, "31 de febrero de 2027", null).intervalo(), "fecha imposible");
    }

    @Test
    void horasYLugaresConLasFormasDeLosFeeds() {
        DatosTexto a = ExtractorTexto.analizar("Encendido navideño (ejemplo)",
                "Miércoles 16 de diciembre, de 17:00 a 19:00 h. Lugar: Sala de Exposiciones de la Biblioteca.", PUB_DICIEMBRE);
        assertEquals(LocalTime.of(17, 0), a.horaInicio());
        assertEquals(LocalTime.of(19, 0), a.horaFin());
        assertEquals("Sala de Exposiciones de la Biblioteca", a.lugar());
        DatosTexto b = ExtractorTexto.analizar("Teatro (ejemplo)", "Será el sábado 12 de diciembre a partir de las 18:00 horas en la Plaza de la Constitución.", PUB_DICIEMBRE);
        assertEquals(LocalTime.of(18, 0), b.horaInicio());
        assertEquals("Plaza de la Constitución", b.lugar());
        assertEquals(LocalDate.of(2026, 12, 12), b.intervalo().inicio());
        assertNotNull(ExtractorTexto.analizar(null, "Ruta todos los sábados de diciembre", null).recurrencia());
    }

    // --- Defecto 5: candidatos prácticamente duplicados (p. ej. La Pastolera de Braojos, tres URL distintas) ---

    @Test
    void equivalentesSeDetectanYEdicionesDistintasNo() {
        Firma a = IngestaService.firma(1L, "La Pastolera de Braojos", null, null, null, 20L, "https://example.org/a", "PENDIENTE", 40);
        Firma b = IngestaService.firma(2L, "Llega La Pastolera, de Braojos", null, null, null, 20L, "https://example.org/b", "PENDIENTE", 40);
        Firma c = IngestaService.firma(3L, "Concierto: La Pastolera de Braojos", null, null, null, 20L, "https://example.org/c", "PENDIENTE", 40);
        assertTrue(IngestaService.equivalentes(a, b));
        assertTrue(IngestaService.equivalentes(a, c));
        // Ediciones distintas (VIII frente a IX, o 2026 frente a 2027) no se fusionan.
        assertFalse(IngestaService.equivalentes(IngestaService.firma(4L, "VIII Sorteo navideño", null, null, 3L, 1L, null, "PENDIENTE", 0),
                IngestaService.firma(5L, "IX Sorteo navideño", null, null, 3L, 1L, null, "PENDIENTE", 0)));
        assertFalse(IngestaService.equivalentes(IngestaService.firma(4L, "Feria del vino 2026", null, null, 3L, 1L, null, "PENDIENTE", 0),
                IngestaService.firma(5L, "Feria del vino 2027", null, null, 3L, 1L, null, "PENDIENTE", 0)));
        // Mismo título con fechas que no se solapan: dos ediciones del mismo evento.
        assertFalse(IngestaService.equivalentes(IngestaService.firma(6L, "Ruta micológica", HOY, null, 3L, 1L, null, "PENDIENTE", 0),
                IngestaService.firma(7L, "Ruta micológica", HOY.plusDays(7), null, 3L, 1L, null, "PENDIENTE", 0)));
        // Títulos genéricos de municipios y fuentes distintos no se fusionan.
        assertFalse(IngestaService.equivalentes(IngestaService.firma(8L, "Ruta senderista", null, null, 3L, 1L, null, "PENDIENTE", 0),
                IngestaService.firma(9L, "Ruta senderista", null, null, 9L, 2L, null, "PENDIENTE", 0)));
        // Misma URL canónica (con parámetros de campaña o «www.»): el mismo artículo.
        assertEquals(IngestaService.urlCanonica("https://www.example.org/n/1/?utm_source=x#a"), IngestaService.urlCanonica("https://example.org/n/1"));
    }

    // --- Reproceso de candidatos ya importados ---

    private static CandidatoEvento candidato(long id, String titulo, String descripcion, FuenteEvento fuente, String estado) {
        CandidatoEvento c = new CandidatoEvento();
        ReflectionTestUtils.setField(c, "id", id);
        c.setOrigen("INGESTA");
        c.setTitulo(titulo);
        c.setDescripcion(descripcion);
        c.setFuente(fuente);
        c.setEstado(estado);
        c.setEstadoEvento("PROGRAMADO");
        c.setUrlOriginal("https://example.org/n/" + id);
        c.setFechaPublicacionOrigen(PUB_DICIEMBRE);
        c.setEstrategiaExtraccion("RSS");
        return c;
    }

    private record Montaje(IngestaService servicio, CandidatoEventoRepository candidatos, EventoRepository eventos) {}

    private static Montaje montaje(Object[]... firmas) {
        CandidatoEventoRepository candidatos = mock(CandidatoEventoRepository.class);
        MunicipioRepository municipios = mock(MunicipioRepository.class);
        CategoriaEventoRepository categorias = mock(CategoriaEventoRepository.class);
        EventoRepository eventos = mock(EventoRepository.class);
        when(candidatos.firmasRecientes(any(), any())).thenReturn(Arrays.asList(firmas));
        when(candidatos.save(any())).thenAnswer(i -> i.getArgument(0));
        Clock reloj = Clock.fixed(HOY.atTime(9, 0).atZone(CalendarioEventos.MADRID).toInstant(), CalendarioEventos.MADRID);
        IngestaService s = new IngestaService(mock(FuenteEventoRepository.class), mock(EjecucionIngestaRepository.class), candidatos, eventos,
                municipios, categorias, null, null, mock(ClienteHttpSeguro.class), reloj, false);
        return new Montaje(s, candidatos, eventos);
    }

    private static FuenteEvento fuente(long id, String estrategia) {
        FuenteEvento f = new FuenteEvento();
        ReflectionTestUtils.setField(f, "id", id);
        f.setEstrategia(estrategia);
        f.setUrl("https://example.org/");
        return f;
    }

    @Test
    void reprocesarCompletaFechasYMarcaEquivalentesSinTocarLoRevisado() {
        FuenteEvento f = fuente(20L, "RSS");
        CandidatoEvento sorteo = candidato(10L, "VIII SORTEO NAVIDEÑO DE COMERCIO LOCAL DEL 5 DE DICIEMBRE AL 5 DE ENERO", null, f, "PENDIENTE");
        CandidatoEvento p1 = candidato(11L, "La Pastolera de Cercedilla", null, f, "PENDIENTE");
        CandidatoEvento p2 = candidato(12L, "Llega La Pastolera, de Cercedilla", "Actuación el 19 de diciembre a las 19:00 en la Plaza Mayor de Cercedilla.", f, "PENDIENTE");
        CandidatoEvento p3 = candidato(13L, "Concierto: La Pastolera de Cercedilla", null, f, "PENDIENTE");
        Montaje m = montaje(new Object[]{99L, "Feria aprobada (ejemplo)", HOY.plusDays(3), null, 3L, 20L, "https://example.org/n/99", "APROBADO", 90});
        when(m.candidatos().pendientesDeIngesta(any())).thenReturn(List.of(p3, p2, p1, sorteo));

        IngestaService.Reproceso r = m.servicio().reclasificarPendientes(500);

        assertEquals(4, r.reprocesados());
        assertEquals(2, r.duplicados(), "de las tres Pastoleras queda una");
        assertEquals(LocalDate.of(2026, 12, 5), sorteo.getFechaInicio());
        assertEquals(LocalDate.of(2027, 1, 5), sorteo.getFechaFin());
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, sorteo.getClasificacion());
        assertEquals("RSS+TEXTO", sorteo.getEstrategiaExtraccion());
        // Se conserva la más completa (la que tiene fecha, hora y lugar) y las otras quedan como DUPLICADO, sin borrarse.
        assertEquals("PENDIENTE", p2.getEstado());
        assertEquals(LocalDate.of(2026, 12, 19), p2.getFechaInicio());
        assertEquals(LocalTime.of(19, 0), p2.getHoraInicio());
        assertEquals("Plaza Mayor de Cercedilla", p2.getLugar());
        assertEquals(ClasificadorCandidatos.FUERA_DE_AREA, p2.getClasificacion(), "Cercedilla está fuera del ámbito");
        assertEquals("DUPLICADO", p1.getEstado());
        assertEquals("DUPLICADO", p3.getEstado());
        assertTrue(p1.getMotivoRevision().contains("#12"));
        verify(m.candidatos(), never()).delete(any());
        verify(m.candidatos(), never()).deleteById(any());
        verify(m.eventos()).automaticosEnOtros(); // solo busca eventos automáticos sin categoría; no hay ninguno
        verifyNoMoreInteractions(m.eventos());
        // Reprocesar otra vez no cambia nada (idempotente) ni acumula interpretaciones anteriores.
        when(m.candidatos().pendientesDeIngesta(any())).thenReturn(List.of(p2, sorteo));
        m.servicio().reclasificarPendientes(500);
        assertEquals(LocalDate.of(2027, 1, 5), sorteo.getFechaFin());
        assertEquals("RSS+TEXTO", sorteo.getEstrategiaExtraccion());
        assertEquals("PENDIENTE", p2.getEstado());
    }

    @Test
    void unElementoYaImportadoSeCompletaSiSiguePendienteYNoSiYaSeRevisó() {
        FuenteEvento f = fuente(20L, "RSS");
        f.setMunicipio(new Municipio("San Agustín del Guadalix", "san-agustin-del-guadalix"));
        ReflectionTestUtils.setField(f.getMunicipio(), "id", 3L);
        Montaje m = montaje();
        EjecucionIngesta ejecucion = new EjecucionIngesta();
        ejecucion.setIniciadaPor("credencial:ejemplo");
        CandidatoEvento previo = candidato(30L, "Mercado navideño (ejemplo)", null, f, "PENDIENTE");
        previo.setIdExterno("guid-1");
        when(m.candidatos().findByFuenteIdAndIdExterno(20L, "guid-1")).thenReturn(Optional.of(previo));
        var ctx = m.servicio().contextoClasificacion();
        EventoExtraido nuevo = new EventoExtraido("guid-1", "Mercado navideño (ejemplo)",
                "Mercado y actividades el 19 de diciembre desde las 11:00 h en la Plaza de la Constitución.", null, null, null, null, null, null,
                null, null, null, "https://example.org/n/30", "PROGRAMADO", PUB_DICIEMBRE);

        assertEquals(IngestaService.Resultado.DUPLICADO, m.servicio().registrar(f, ejecucion, nuevo, "n8n", true, ctx, true));
        assertEquals(LocalDate.of(2026, 12, 19), previo.getFechaInicio());
        assertEquals(LocalTime.of(11, 0), previo.getHoraInicio());
        assertEquals("Plaza de la Constitución", previo.getLugar());
        assertEquals("RSS+PAGINA+TEXTO+LUGAR", previo.getEstrategiaExtraccion());
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, previo.getClasificacion());
        assertFalse(m.servicio().puedePublicarseSolo(f, previo), "lo leído en texto libre nunca se publica solo");

        // Ya aprobado: no se toca.
        CandidatoEvento aprobado = candidato(31L, "Belén (ejemplo)", null, f, "APROBADO");
        aprobado.setIdExterno("guid-2");
        when(m.candidatos().findByFuenteIdAndIdExterno(20L, "guid-2")).thenReturn(Optional.of(aprobado));
        m.servicio().registrar(f, ejecucion, new EventoExtraido("guid-2", "Belén (ejemplo)", "El 20 de diciembre de 2026.", null, null, null, null,
                null, null, null, null, null, "https://example.org/n/31", "PROGRAMADO", PUB_DICIEMBRE), "n8n", true, ctx, false);
        assertNull(aprobado.getFechaInicio());
        verify(m.candidatos(), never()).save(aprobado);
    }

    private record Publicacion(IngestaService servicio, CandidatoEventoRepository candidatos, AdminEventoService adminEventos, FuenteEvento fuente) {}

    // Servicio con la política global activada y una fuente verificada, de confianza ALTA y con publicación automática.
    private static Publicacion montajePublicacion() {
        CandidatoEventoRepository candidatos = mock(CandidatoEventoRepository.class);
        CategoriaEventoRepository categorias = mock(CategoriaEventoRepository.class);
        AdminEventoService adminEventos = mock(AdminEventoService.class);
        when(candidatos.firmasRecientes(any(), any())).thenReturn(List.of());
        java.util.concurrent.atomic.AtomicLong secuencia = new java.util.concurrent.atomic.AtomicLong(1000);
        when(candidatos.save(any())).thenAnswer(i -> { // como la base de datos: cada candidato nuevo recibe su id
            CandidatoEvento c = i.getArgument(0);
            if (c.getId() == null) ReflectionTestUtils.setField(c, "id", secuencia.incrementAndGet());
            return c;
        });
        CategoriaEvento otros = mock(CategoriaEvento.class);
        when(otros.getId()).thenReturn(9L);
        when(categorias.findBySlug("otros")).thenReturn(Optional.of(otros));
        CategoriaEvento musica = mock(CategoriaEvento.class), mercados = mock(CategoriaEvento.class);
        when(musica.getId()).thenReturn(2L);
        when(musica.getSlug()).thenReturn("musica");
        when(mercados.getId()).thenReturn(10L);
        when(mercados.getSlug()).thenReturn("mercados-y-ferias");
        when(categorias.findAll()).thenReturn(List.of(otros, musica, mercados));
        when(adminEventos.crearPublicadoDesdeIngesta(any(), any())).thenReturn(500L);
        Clock reloj = Clock.fixed(HOY.atTime(9, 0).atZone(CalendarioEventos.MADRID).toInstant(), CalendarioEventos.MADRID);
        IngestaService s = new IngestaService(mock(FuenteEventoRepository.class), mock(EjecucionIngestaRepository.class), candidatos,
                mock(EventoRepository.class), mock(MunicipioRepository.class), categorias, adminEventos, null, mock(ClienteHttpSeguro.class), reloj, true);
        FuenteEvento f = fuente(20L, "RSS");
        f.setMunicipio(new Municipio("El Molar (ejemplo)", "el-molar"));
        ReflectionTestUtils.setField(f.getMunicipio(), "id", 1L);
        f.setActiva(true);
        f.setIngestaHabilitada(true);
        f.setVerificada(true);
        f.setConfianza("ALTA");
        f.setPublicacionAutomatica(true);
        return new Publicacion(s, candidatos, adminEventos, f);
    }

    private static EventoExtraido noticia(String id, String titulo, String texto) {
        return new EventoExtraido(id, titulo, texto, null, null, null, null, null, null, null, null, null, "https://example.org/" + id, "PROGRAMADO",
                HOY.minusDays(2).atStartOfDay(CalendarioEventos.MADRID).toInstant());
    }

    private static IngestaService.Resultado registrarConPublicacion(Publicacion p, EventoExtraido e) {
        EjecucionIngesta ejecucion = new EjecucionIngesta();
        ejecucion.setIniciadaPor("credencial:ejemplo");
        return p.servicio().registrar(p.fuente(), ejecucion, e, "credencial:ejemplo", true, p.servicio().contextoClasificacion(), false);
    }

    // Publicación automática de lo leído del texto (autorizada por el propietario el 2026-12-12): un evento con fechas
    // continuas, lugar con nombre propio y que empieza en los próximos 30 días se publica; el resto espera revisión.
    @Test
    void elTextoFiableDeUnaFuenteVerificadaSePublicaSolo() {
        Publicacion p = montajePublicacion();
        assertEquals(IngestaService.Resultado.PUBLICADO, registrarConPublicacion(p, noticia("b-1", "Belén Viviente (ejemplo)",
                "El pueblo celebrará los días 19 y 20 de diciembre su XVIII Belén Viviente en la Plaza de la Constitución, a las 18:00 horas.")));
        verify(p.adminEventos()).crearPublicadoDesdeIngesta(argThat(d -> HOY.withDayOfMonth(19).equals(d.fechaInicio())), eq("credencial:ejemplo"));
    }

    @Test
    void elTextoDudosoODeMasDe30DiasNoSePublicaSolo() {
        Publicacion p = montajePublicacion();
        assertEquals(IngestaService.Resultado.NUEVO, registrarConPublicacion(p, noticia("g-1", "Concierto de Navidad (ejemplo)",
                "Concierto el 19 de diciembre a las 18:00 en el parque.")), "lugar genérico");
        assertEquals(IngestaService.Resultado.NUEVO, registrarConPublicacion(p, noticia("g-2", "Carnaval (ejemplo)",
                "El carnaval será el 20 de febrero a las 18:00 en la Plaza Mayor.")), "a más de 30 días");
        assertEquals(IngestaService.Resultado.NUEVO, registrarConPublicacion(p, noticia("g-3", "Taller de cerámica (ejemplo)",
                "Taller los días 14, 21 y 28 de diciembre a las 18:00 en la Casa de la Cultura.")), "días sueltos");
        verify(p.adminEventos(), never()).crearPublicadoDesdeIngesta(any(), any());
    }

    // Un pendiente de ejecuciones anteriores que ahora llega con fecha y lugar fiables se publica una sola vez.
    @Test
    void unPendienteQueVuelveConDatosFiablesSePublicaUnaVez() {
        Publicacion p = montajePublicacion();
        CandidatoEvento previo = candidato(70L, "Belén Viviente (ejemplo)", null, p.fuente(), "PENDIENTE");
        previo.setIdExterno("b-2");
        previo.setEstrategiaExtraccion("RSS");
        when(p.candidatos().findByFuenteIdAndIdExterno(20L, "b-2")).thenReturn(Optional.of(previo));
        EventoExtraido e = noticia("b-2", "Belén Viviente (ejemplo)",
                "El pueblo celebrará los días 19 y 20 de diciembre su XVIII Belén Viviente en la Plaza de la Constitución, a las 18:00 horas.");

        assertEquals(IngestaService.Resultado.PUBLICADO, registrarConPublicacion(p, e));
        assertEquals("APROBADO", previo.getEstado());
        assertEquals(500L, previo.getEventoId());
        assertEquals(IngestaService.Resultado.DUPLICADO, registrarConPublicacion(p, e), "ya aprobado: no se publica otra vez");
        verify(p.adminEventos(), times(1)).crearPublicadoDesdeIngesta(any(), any());
    }

    // Revisión del Reality Checker (2026-12-12): un programa con varias actividades, las fechas del JSON-LD de la página con
    // el lugar leído del texto y un pendiente equivalente a otro ya aprobado no se publican solos.
    @Test
    void programasJsonLdYEquivalentesAprobadosNoSePublicanSolos() {
        Publicacion p = montajePublicacion();
        assertEquals(IngestaService.Resultado.NUEVO, registrarConPublicacion(p, noticia("v-1", "Programación de Navidad (ejemplo)",
                "Belén el 19 de diciembre a las 18:00 en la Plaza Mayor. La cabalgata será el 5 de enero.")), "programa con varias fechas");

        CandidatoEvento c = new CandidatoEvento();
        c.setEstrategiaExtraccion("RSS+PAGINA+LUGAR");
        c.setClasificacion(ClasificadorCandidatos.PROXIMO_EVENTO);
        c.setMunicipio(p.fuente().getMunicipio());
        c.setFechaInicio(HOY.plusDays(3));
        c.setLugar("Casa de la Cultura");
        c.setUrlOriginal("https://example.org/x");
        c.setEstadoEvento("PROGRAMADO");
        c.setCalidad(100);
        assertFalse(p.servicio().puedePublicarseSolo(p.fuente(), c, null), "fechas del JSON-LD aunque el lugar salga del texto");

        Publicacion q = montajePublicacion();
        CandidatoEvento previo = candidato(71L, "Pista de hielo (ejemplo)", null, q.fuente(), "PENDIENTE");
        previo.setIdExterno("h-1");
        previo.setEstrategiaExtraccion("RSS");
        when(q.candidatos().findByFuenteIdAndIdExterno(20L, "h-1")).thenReturn(Optional.of(previo));
        when(q.candidatos().firmasRecientes(any(), any())).thenReturn(List.<Object[]>of(new Object[]{72L, "Pista de hielo (ejemplo)",
                HOY.plusDays(8), HOY.plusDays(25), 1L, 21L, "https://example.org/otra", "APROBADO", 100}));
        assertEquals(IngestaService.Resultado.DUPLICADO, registrarConPublicacion(q, noticia("h-1", "Pista de hielo (ejemplo)",
                "La pista de hielo abrirá el 19 de diciembre a las 11:00 en la Plaza de la Constitución.")), "ya aprobado desde otra fuente");
        verify(q.adminEventos(), never()).crearPublicadoDesdeIngesta(any(), any());
    }

    @Test
    void lugarConNombrePropio() {
        assertTrue(IngestaService.lugarConNombrePropio("bodegas de El Charcón"));
        assertTrue(IngestaService.lugarConNombrePropio("Salón de Plenos del Ayuntamiento"));
        assertFalse(IngestaService.lugarConNombrePropio("parque"));
        assertFalse(IngestaService.lugarConNombrePropio("la plaza del pueblo"));
        assertFalse(IngestaService.lugarConNombrePropio(null));
    }

    // Regresión de IngestaIntegrationTest:72 (./mvnw verify en el homelab): al reenviar un lote, el candidato ya importado
    // trae su fuente como proxy perezoso (fuera de transacción); leer su municipio lanzaba LazyInitializationException.
    @Test
    void reenviarUnLoteNoLeeLaFuentePerezosaDelCandidato() {
        FuenteEvento f = fuente(20L, "RSS");
        f.setMunicipio(new Municipio("El Molar (ejemplo)", "el-molar"));
        ReflectionTestUtils.setField(f.getMunicipio(), "id", 1L);
        FuenteEvento perezosa = new FuenteEvento() {
            @Override public Municipio getMunicipio() { throw new org.hibernate.LazyInitializationException("proxy sin sesión"); }
            @Override public String getEstrategia() { throw new org.hibernate.LazyInitializationException("proxy sin sesión"); }
        };
        ReflectionTestUtils.setField(perezosa, "id", 20L);
        Montaje m = montaje();
        CandidatoEvento previo = candidato(60L, "Prueba ingesta (ejemplo)", null, perezosa, "PENDIENTE");
        previo.setIdExterno("p-1");
        previo.setEstrategiaExtraccion(null);
        previo.setFechaInicio(HOY.plusDays(10));
        when(m.candidatos().findByFuenteIdAndIdExterno(20L, "p-1")).thenReturn(Optional.of(previo));
        EjecucionIngesta ejecucion = new EjecucionIngesta();
        ejecucion.setIniciadaPor("credencial:ejemplo");
        EventoExtraido mismo = new EventoExtraido("p-1", "Prueba ingesta (ejemplo)", null, HOY.plusDays(10), LocalTime.of(18, 0), null, null, "Plaza",
                null, null, null, null, "https://example.org/p-1", "PROGRAMADO", null);

        assertEquals(IngestaService.Resultado.DUPLICADO,
                assertDoesNotThrow(() -> m.servicio().registrar(f, ejecucion, mismo, "credencial:ejemplo", false, m.servicio().contextoClasificacion(), false)));
        assertSame(f.getMunicipio(), previo.getMunicipio(), "el municipio sale de la fuente de la ejecución");
        assertEquals("PENDIENTE", previo.getEstado());
    }

    // Regresión de IngestaIntegrationTest:198: un fallo inesperado dejaba la ejecución EN_CURSO y la fuente respondía 409
    // («ya hay una ejecución en curso») durante 10 minutos. Ahora la ejecución se cierra como ERROR y el error se propaga.
    @Test
    void unFalloInesperadoCierraLaEjecucionComoErrorYNoBloqueaLaFuente() {
        FuenteEventoRepository fuentes = mock(FuenteEventoRepository.class);
        EjecucionIngestaRepository ejecuciones = mock(EjecucionIngestaRepository.class);
        CandidatoEventoRepository candidatos = mock(CandidatoEventoRepository.class);
        MunicipioRepository municipios = mock(MunicipioRepository.class);
        CategoriaEventoRepository categorias = mock(CategoriaEventoRepository.class);
        FuenteEvento f = fuente(20L, "RSS");
        f.setActiva(true);
        f.setIngestaHabilitada(true);
        when(fuentes.findConMunicipioById(20L)).thenReturn(Optional.of(f));
        List<EjecucionIngesta> guardadas = new ArrayList<>();
        when(ejecuciones.save(any())).thenAnswer(i -> { guardadas.add(i.getArgument(0)); return i.getArgument(0); });
        when(candidatos.firmasRecientes(any(), any())).thenReturn(List.of());
        IllegalStateException fallo = new IllegalStateException("fallo inesperado de ejemplo");
        when(candidatos.findByFuenteIdAndIdExterno(any(), any())).thenThrow(fallo);
        IngestaService s = new IngestaService(fuentes, ejecuciones, candidatos, mock(EventoRepository.class), municipios, categorias, null, null,
                mock(ClienteHttpSeguro.class), Clock.fixed(HOY.atTime(9, 0).atZone(CalendarioEventos.MADRID).toInstant(), CalendarioEventos.MADRID), false);
        var lote = new es.localia.plataforma.dto.IngestaDtos.LoteCandidatosDto(20L, List.of(new es.localia.plataforma.dto.IngestaDtos.CandidatoEntradaDto(
                "x-1", "Concierto (ejemplo)", null, HOY.plusDays(5), null, null, null, null, null, null, null, null, "https://example.org/x-1")));

        assertSame(fallo, assertThrows(IllegalStateException.class, () -> s.recibirLote(lote, "credencial:ejemplo")), "el error no se oculta");
        EjecucionIngesta ultima = guardadas.get(guardadas.size() - 1);
        assertEquals("ERROR", ultima.getEstado());
        assertNotNull(ultima.getFinalizadaEn());
        assertEquals(1, f.getErroresConsecutivos());
    }

    @Test
    void unaNoticiaAntiguaSinFechasSeDescartaYUnEquivalenteNoSeDuplica() {
        FuenteEvento f = fuente(20L, "RSS");
        Montaje m = montaje(new Object[]{40L, "La Pastolera de Braojos", null, null, null, 20L, "https://example.org/n/40", "PENDIENTE", 70});
        EjecucionIngesta ejecucion = new EjecucionIngesta();
        ejecucion.setIniciadaPor("admin:ejemplo");
        var ctx = m.servicio().contextoClasificacion();
        assertEquals(IngestaService.Resultado.DESCARTADO, m.servicio().registrar(f, ejecucion,
                rss("Fiesta de otoño (ejemplo)", "Gran fiesta en la Plaza.", Instant.parse("2026-09-20T10:00:00Z")), "admin:ejemplo", true, ctx, false));
        assertEquals(IngestaService.Resultado.DUPLICADO, m.servicio().registrar(f, ejecucion,
                rss("Concierto: La Pastolera de Braojos", null, PUB_DICIEMBRE), "admin:ejemplo", true, ctx, false));
        verify(m.candidatos(), never()).save(any());
    }

    // --- Extracción: RSS completo y página original ---

    @Test
    void rssUsaContentEncodedYQuitaColetillas() {
        String rss = "<?xml version=\"1.0\"?><rss xmlns:content=\"http://purl.org/rss/1.0/modules/content/\"><channel><item>"
                + "<title>Mercado (ejemplo)</title><link>https://example.org/m</link>"
                + "<description><![CDATA[Resumen corto [&#8230;] The post Mercado appeared first on Ejemplo.]]></description>"
                + "<content:encoded><![CDATA[<p>Mercado el 19 de diciembre a las 11:00 h en la Plaza Mayor.</p>]]></content:encoded>"
                + "<pubDate>Fri, 04 Dec 2026 10:00:00 +0000</pubDate></item></channel></rss>";
        EventoExtraido e = ExtractorEventos.rss(rss).get(0);
        assertEquals("Mercado el 19 de diciembre a las 11:00 h en la Plaza Mayor.", e.descripcion());
        assertNull(e.fechaInicio(), "el extractor RSS no fija fechas: lo hace el texto con evidencia");
        assertEquals("Resumen corto", ExtractorEventos.textoRss("Resumen corto [&#8230;] La entrada Mercado se publicó primero en Ejemplo.", null));
    }

    @Test
    void paginaOriginalAportaCuerpoYJsonLd() {
        String html = "<html><body><nav>Inicio Agenda</nav><article><h1>Sorteo</h1><div class=\"entry-content\"><p>Del 5 de diciembre al 5 de enero"
                + " en los comercios adheridos.</p></div></article><footer>Aviso legal</footer>"
                + "<script type=\"application/ld+json\">{\"@type\":\"Event\",\"name\":\"Sorteo\",\"startDate\":\"2026-12-05\",\"endDate\":\"2027-01-05\","
                + "\"location\":{\"name\":\"Comercios adheridos\"}}</script></body></html>";
        var p = ExtractorEventos.paginaArticulo(html);
        assertTrue(p.texto().contains("Del 5 de diciembre al 5 de enero"));
        assertFalse(p.texto().contains("Aviso legal"));
        assertFalse(p.texto().contains("Inicio Agenda"));
        EventoExtraido unido = IngestaService.conPagina(rss("Sorteo", null, PUB_DICIEMBRE), p);
        assertEquals(LocalDate.of(2026, 12, 5), unido.fechaInicio());
        assertEquals(LocalDate.of(2027, 1, 5), unido.fechaFin());
        assertEquals("Comercios adheridos", unido.lugar());
        assertEquals(PUB_DICIEMBRE, unido.fechaPublicacion());
    }

    @Test
    void paginaConCaracteresQueCambianDeLongitudNoRompeLaExtraccion() {
        // Revisión de seguridad: «İ».toLowerCase() ocupa dos caracteres y desalineaba los índices (StringIndexOutOfBounds).
        String html = "<p>" + "İ".repeat(500) + "</p><main><p>Concierto el 19 de diciembre de 2026 en la Plaza Mayor.</p></main>"
                + "<script type=\"application/ld+json\">{\"@type\":\"Event\",\"name\":\"X\",\"startDate\":\"2026-12-19\"}</script>";
        var p = assertDoesNotThrow(() -> ExtractorEventos.paginaArticulo(html));
        assertTrue(p.texto().startsWith("Concierto el 19 de diciembre"));
        assertEquals(1, p.eventos().size());
    }

    @Test
    void lasMarcasDeEvidenciaNoSeRecortanYLaPaginaNoSePublicaSola() {
        assertEquals("API_WORDPRESS_EVEN+TEXTO+LUGAR",
                IngestaService.estrategia("API_WORDPRESS_EVENTOS+PAGINA", new IngestaService.Completado(null, true, true)));
        CandidatoEvento c = new CandidatoEvento();
        c.setEstrategiaExtraccion("RSS+PAGINA");
        c.setClasificacion(ClasificadorCandidatos.PROXIMO_EVENTO);
        c.setMunicipio(new Municipio("Pueblo de ejemplo", "pueblo"));
        c.setFechaInicio(HOY.plusDays(3));
        c.setLugar("Plaza");
        c.setUrlOriginal("https://example.org/x");
        c.setEstadoEvento("PROGRAMADO");
        c.setCalidad(100);
        FuenteEvento f = fuente(20L, "RSS");
        f.setPublicacionAutomatica(true);
        f.setVerificada(true);
        f.setConfianza("ALTA");
        IngestaService activada = new IngestaService(null, null, null, null, null, null, null, null, null, Clock.systemUTC(), true);
        assertFalse(activada.puedePublicarseSolo(f, c), "el JSON-LD de la página podría ser de otro evento");
        c.setEstrategiaExtraccion("RSS");
        assertTrue(activada.puedePublicarseSolo(f, c), "control: con datos del propio feed sí cumpliría la política");
    }

    @Test
    void pruebasDeportivasEstructuradasTienenHorizonteDe365Dias() {
        java.time.Clock reloj = java.time.Clock.fixed(HOY.atStartOfDay(CalendarioEventos.MADRID).toInstant(), CalendarioEventos.MADRID);
        IngestaService activada = new IngestaService(null, null, null, null, null, null, null, null, null, reloj, true);
        CandidatoEvento c = new CandidatoEvento();
        c.setEstrategiaExtraccion("HTML");
        c.setClasificacion(ClasificadorCandidatos.PROXIMO_EVENTO);
        c.setMunicipio(new Municipio("Pueblo de ejemplo", "pueblo"));
        c.setFechaInicio(HOY.plusDays(200));
        c.setLugar("Polideportivo de ejemplo");
        c.setUrlOriginal("https://example.org/carrera");
        c.setEstadoEvento("PROGRAMADO");
        c.setCalidad(100);
        FuenteEvento f = fuente(21L, "HTML");
        f.setPublicacionAutomatica(true);
        f.setVerificada(true);
        f.setConfianza("ALTA");
        f.setGrupo("DEPORTES");
        assertTrue(activada.puedePublicarseSolo(f, c, null), "carrera confirmada en el calendario estructurado del organizador");
        c.setFechaInicio(HOY.plusDays(366));
        assertFalse(activada.puedePublicarseSolo(f, c, null), "más allá de 365 días no se publica sola");
        c.setFechaInicio(HOY.plusDays(200));
        f.setGrupo("EVENTOS");
        assertFalse(activada.puedePublicarseSolo(f, c, null), "el resto de fuentes conserva el horizonte de 30 días");
        f.setGrupo("DEPORTES");
        c.setEstrategiaExtraccion("RSS+TEXTO");
        assertFalse(activada.puedePublicarseSolo(f, c, null), "fechas leídas del texto: siempre 30 días");
    }

    @Test
    void jsonLdEventSinOfertasNiGratuidadNoSeDescarta() {
        // Defecto previo: el ternario boolean/Boolean lanzaba NullPointerException y el evento se perdía en silencio.
        List<EventoExtraido> e = ExtractorEventos.jsonLd("<script type=\"application/ld+json\">{\"@type\":\"Event\",\"name\":\"Taller (ejemplo)\","
                + "\"startDate\":\"2026-12-20T18:00:00+01:00\"}</script>");
        assertEquals(1, e.size());
        assertNull(e.get(0).gratuito(), "sin dato de precio no se inventa la gratuidad");
        assertEquals(LocalTime.of(18, 0), e.get(0).horaInicio());
    }

    @Test
    void lugarDelTextoParaEventosEstructuradosSinRecinto() {
        // API de The Events Calendar con «venue» vacío y el lugar escrito en la descripción.
        EventoExtraido e = new EventoExtraido("7", "Concierto de Navidad (ejemplo)", "En la Iglesia de la Purísima Concepción, con el coro local.",
                HOY.plusDays(5), LocalTime.of(19, 0), null, null, null, null, null, null, null, "https://example.org/e/7", "PROGRAMADO", null);
        var k = IngestaService.completarDesdeTexto(e, clasificar(e));
        assertFalse(k.fechasDelTexto());
        assertTrue(k.lugarDelTexto());
        assertEquals("Iglesia de la Purísima Concepción", k.evento().lugar());
        assertEquals(LocalTime.of(19, 0), k.evento().horaInicio());
    }

    // Cobertura de la agenda (autorizada por el propietario el 2026-12-12): un texto completo cuyo titular no nombra la
    // actividad se publica solo y con su categoría; un lugar que solo nombra el municipio sigue esperando revisión.
    @Test
    void laActividadDescritaEnElTextoSePublicaConSuCategoria() {
        Publicacion p = montajePublicacion();
        assertEquals(IngestaService.Resultado.PUBLICADO, registrarConPublicacion(p, noticia("n-1", "¡La Navidad llega al pueblo! (ejemplo)",
                "El próximo 19 de diciembre te esperamos en el Mercado Navideño de Artesanía en la Casa de Cultura Miguel Hernández. 12:00 h: inauguración.")));
        verify(p.adminEventos()).crearPublicadoDesdeIngesta(argThat(d -> d.categoriaId() == 10L && "Casa de Cultura Miguel Hernández".equals(d.lugar())),
                eq("credencial:ejemplo"));

        Publicacion q = montajePublicacion();
        assertEquals(IngestaService.Resultado.PUBLICADO, registrarConPublicacion(q, noticia("n-2", "Concierto de Navidad (ejemplo)",
                "Concierto el 19 de diciembre a las 20:00 en la Iglesia de San Andrés.")));
        verify(q.adminEventos()).crearPublicadoDesdeIngesta(argThat(d -> d.categoriaId() == 2L), any());

        // Un anuncio sin actividad en el titular que coincide en día y municipio con otro candidato espera revisión.
        Publicacion r = montajePublicacion();
        var mismaEjecucion = r.servicio().contextoClasificacion();
        EjecucionIngesta ejecucion = new EjecucionIngesta();
        assertEquals(IngestaService.Resultado.PUBLICADO, r.servicio().registrar(r.fuente(), ejecucion, noticia("c-1", "Mercado de Navidad (ejemplo)",
                "El domingo 20 de diciembre, de 10:00 a 18:00 h, mercado de artesanía en la Plaza Mayor de Ejemplo."), "credencial:ejemplo", true, mismaEjecucion, false));
        assertEquals(IngestaService.Resultado.NUEVO, r.servicio().registrar(r.fuente(), ejecucion, noticia("c-2", "Planes con vida en Navidad (ejemplo)",
                "Dos planes para el 20 de diciembre: carrera y mercado. 📅 20 de diciembre 🕙 Desde las 10:00 h 📍 Parking de Fonsana, Ejemplo"),
                "credencial:ejemplo", true, mismaEjecucion, false));
        verify(r.adminEventos(), times(1)).crearPublicadoDesdeIngesta(any(), any());
        assertEquals("Parking de Fonsana", ExtractorTexto.lugar("📍 Parking de Fonsana, "), "sin puntuación final");
    }

    @Test
    void unLugarQueSoloNombraElMunicipioNoSePublicaSolo() {
        Publicacion p = montajePublicacion();
        assertEquals(IngestaService.Resultado.NUEVO, registrarConPublicacion(p, noticia("m-1", "Carrera solidaria (ejemplo)",
                "📅 Domingo, 20 de diciembre. 🕛 Hora: 12:00 h. 📍 Lugar: El Molar (Madrid). Salida desde la plaza.")));
        verify(p.adminEventos(), never()).crearPublicadoDesdeIngesta(any(), any());
        Municipio m = new Municipio("Miraflores de la Sierra", "miraflores-de-la-sierra");
        assertTrue(IngestaService.soloMunicipio("Miraflores de la Sierra (Madrid)", m));
        assertTrue(IngestaService.soloMunicipio("Miraflores", m));
        assertFalse(IngestaService.soloMunicipio("Plaza de España de Miraflores", m));
    }

    // Recategoriza los eventos automáticos que quedaron en «Otros»; los editados por un administrador no se consultan.
    @Test
    void elReprocesoRecategorizaLosEventosAutomaticosEnOtros() {
        Montaje m = montaje();
        CategoriaEvento musica = mock(CategoriaEvento.class);
        when(musica.getId()).thenReturn(2L);
        when(musica.getSlug()).thenReturn("musica");
        CategoriaEventoRepository categorias = (CategoriaEventoRepository) ReflectionTestUtils.getField(m.servicio(), "categorias");
        when(categorias.findAll()).thenReturn(List.of(musica));
        when(categorias.findBySlug("musica")).thenReturn(Optional.of(musica));
        es.localia.plataforma.entity.Evento coro = mock(es.localia.plataforma.entity.Evento.class), otro = mock(es.localia.plataforma.entity.Evento.class);
        when(coro.getTitulo()).thenReturn("Coro de Navidad: voces de la sierra (ejemplo)");
        when(otro.getTitulo()).thenReturn("Electronic Play Ground (ejemplo)");
        when(m.eventos().automaticosEnOtros()).thenReturn(List.of(coro, otro));
        when(m.candidatos().pendientesDeIngesta(any())).thenReturn(List.of());

        assertEquals(1, m.servicio().reclasificarPendientes(500).recategorizados());
        verify(coro).setCategoria(musica);
        verify(otro, never()).setCategoria(any());
    }

    // Extracción: el lugar como sujeto de la frase y la ficha de una agenda iCagenda (fecha, hora pegada y lugar).
    @Test
    void lugarComoSujetoYFichaDeAgendaICagenda() {
        assertEquals("Plaza de Cotos de Monterrey", ExtractorTexto.lugar("El próximo 19 de diciembre, la Plaza de Cotos de Monterrey se llenará de tradiciones."));
        String html = "<header>91 000 00 00 Presencial de 10:00 a 13:00</header><main><div id=\"icagenda\" class=\"ic-event-view\">"
                + "<h2>Taller de Navidad (ejemplo)</h2><div>Cultura</div><div>miércoles, 16 de diciembre de 2026 17:00</div><div>Biblioteca</div>"
                + "<p>Inscripción presencial de 10:00 a 14:00 h.</p></div></main><footer>pie</footer>";
        var p = ExtractorEventos.paginaArticulo(html);
        assertTrue(p.texto().startsWith("Taller de Navidad"), p.texto());
        var d = ExtractorTexto.analizar("Taller de Navidad (ejemplo)", p.texto(), null, LocalDate.of(2026, 12, 11));
        assertEquals(LocalDate.of(2026, 12, 16), d.intervalo().inicio());
        assertEquals(LocalTime.of(17, 0), d.horaInicio());
        // La hora de publicación de la página no es la del evento.
        assertEquals(LocalTime.of(18, 0), ExtractorTexto.horas("Publicado: miércoles, 10 de diciembre de 2026 09:30. Concierto a las 18:00 en la Plaza Mayor.")[0]);
    }
}
