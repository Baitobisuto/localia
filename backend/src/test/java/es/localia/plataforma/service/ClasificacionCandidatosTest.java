package es.localia.plataforma.service;

import es.localia.plataforma.dto.EventoDtos.CategoriaEventoDto;
import es.localia.plataforma.dto.EventoDtos.EventoResumenDto;
import es.localia.plataforma.dto.MunicipioDto;
import es.localia.plataforma.entity.CandidatoEvento;
import es.localia.plataforma.entity.FuenteEvento;
import es.localia.plataforma.entity.Municipio;
import es.localia.plataforma.service.ClasificadorCandidatos.Clasificacion;
import es.localia.plataforma.service.ClasificadorCandidatos.MunicipioConocido;
import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Clasificación determinista de candidatos, presentación del origen de las ejecuciones, reglas de habilitación y de
// aprobación masiva e informe de fin de semana. Todos los textos, títulos y URL son FICTICIOS (datos de ejemplo).
class ClasificacionCandidatosTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 10);
    private static final MunicipioConocido BUSTARVIEJO = new MunicipioConocido(8L, "Bustarviejo", "bustarviejo");
    private static final MunicipioConocido EL_MOLAR = new MunicipioConocido(1L, "El Molar", "el-molar");
    private static final MunicipioConocido LA_CABRERA = new MunicipioConocido(7L, "La Cabrera", "la-cabrera");
    private static final List<MunicipioConocido> AMBITO = List.of(EL_MOLAR, LA_CABRERA, BUSTARVIEJO,
            new MunicipioConocido(11L, "Buitrago del Lozoya", "buitrago-del-lozoya"));

    private static EventoExtraido evento(String titulo, String descripcion, LocalDate fecha, Instant publicacion) {
        return new EventoExtraido("x", titulo, descripcion, fecha, null, null, null, null, null, null, null, null,
                "https://example.org/ejemplo", "PROGRAMADO", publicacion);
    }

    @Test
    void pruebasDeportivasSeClasificanComoDeporteYMataelpinoEsElBoalo() {
        // Agregador regional (sin municipio de fuente): títulos FICTICIOS con disciplinas de la cobertura deportiva.
        MunicipioConocido elBoalo = new MunicipioConocido(52L, "El Boalo", "el-boalo");
        List<MunicipioConocido> ambito = List.of(EL_MOLAR, LA_CABRERA, elBoalo);
        for (String titulo : List.of("Marcha BTT de ejemplo", "Duatlón cross de ejemplo", "Media maratón de ejemplo",
                "Carrera de orientación de ejemplo", "Ruta cicloturista de ejemplo")) {
            Clasificacion r = ClasificadorCandidatos.clasificar(evento(titulo, null, HOY.plusDays(40), null), null, ambito, HOY);
            assertEquals("deporte", r.categoriaSugerida(), titulo);
            assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, r.codigo(), titulo);
        }
        Clasificacion trail = ClasificadorCandidatos.clasificar(evento("Trail de ejemplo en Mataelpino", null, HOY.plusDays(90), null), null, ambito, HOY);
        assertEquals(52L, trail.municipioSugeridoId(), "Mataelpino es un núcleo de El Boalo");
        assertEquals("deporte", trail.categoriaSugerida());
        assertEquals("naturaleza", ClasificadorCandidatos.clasificar(evento("Marcha senderista de ejemplo", null, HOY.plusDays(5), null),
                null, ambito, HOY).categoriaSugerida(), "una marcha senderista sigue siendo senderismo");
    }

    @Test
    void excursionFueraDelAmbitoDesdeUnaFuenteMunicipalSeMarcaYNoSeAsignaElMunicipio() {
        // Caso real anonimizado: la agenda de Bustarviejo publicó una excursión a Torrejón de Ardoz (datos ficticios).
        Clasificacion r = ClasificadorCandidatos.clasificar(evento("Excursión a Torrejón de Ardoz (ejemplo)", "Salida en autobús desde la plaza.",
                HOY.plusDays(20), null), BUSTARVIEJO, AMBITO, HOY);
        assertEquals(ClasificadorCandidatos.FUERA_DE_AREA, r.codigo());
        assertTrue(r.municipioIncoherente(), "no debe asignarse Bustarviejo en silencio");
        assertNull(r.municipioSugeridoId());
        assertTrue(r.avisos().stream().anyMatch(a -> a.contains("Torrejón de Ardoz")));
    }

    @Test
    void laFechaDePublicacionRssNoEsLaFechaDelEvento() {
        // RSS: publicado el 3 de diciembre, sin fecha en el texto → sin fecha detectada y revisión manual.
        Instant pub = Instant.parse("2026-12-03T09:00:00Z");
        Clasificacion sinFecha = ClasificadorCandidatos.clasificar(evento("Concierto de Navidad de la banda (ejemplo)", null, null, pub),
                EL_MOLAR, AMBITO, HOY);
        assertEquals(ClasificadorCandidatos.REVISION_MANUAL, sinFecha.codigo());
        assertNull(sinFecha.fechaDetectada(), "la pubDate nunca se usa como fecha del evento");
        assertTrue(sinFecha.avisos().stream().anyMatch(a -> a.contains("fecha de publicación del artículo no es la del evento")));
        assertEquals("musica", sinFecha.categoriaSugerida());

        // Con «19 de diciembre» en el texto: fecha detectada como sugerencia (año deducido de la publicación).
        Clasificacion conFecha = ClasificadorCandidatos.clasificar(evento("Mercadillo navideño el 19 de diciembre (ejemplo)", null, null, pub),
                EL_MOLAR, AMBITO, HOY);
        assertEquals(LocalDate.of(2026, 12, 19), conFecha.fechaDetectada());
        // Desde la corrección de la ingesta: una fecha escrita en el texto (con su evidencia) basta para «próximo o en curso».
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, conFecha.codigo());
        assertEquals("mercados-y-ferias", conFecha.categoriaSugerida());

        // «3 de enero» publicado en diciembre → enero del año siguiente.
        assertEquals(LocalDate.of(2027, 1, 3), ClasificadorCandidatos.fechaEnTexto("cabalgata del 3 de enero", pub).fecha());
        // Sin año ni fecha de publicación: no se inventa el año.
        assertNull(ClasificadorCandidatos.fechaEnTexto("cabalgata del 3 de enero", null).fecha());
        assertNotNull(ExtractorEventos.fechaRss("Thu, 03 Dec 2026 09:00:00 +0000"));
        assertNull(ExtractorEventos.fechaRss("no es una fecha"));
    }

    @Test
    void rssReadsPubDateAsEvidenceOnly() {
        String rss = "<?xml version=\"1.0\"?><rss><channel><item><title>Taller de ejemplo</title><link>https://example.org/t</link>"
                + "<pubDate>Thu, 03 Dec 2026 09:00:00 +0000</pubDate></item></channel></rss>";
        EventoExtraido e = ExtractorEventos.rss(rss).get(0);
        assertNull(e.fechaInicio());
        assertEquals(Instant.parse("2026-12-03T09:00:00Z"), e.fechaPublicacion());
    }

    @Test
    void avisosAdministrativosNoticiasYEventosPasados() {
        assertEquals(ClasificadorCandidatos.AVISO_ADMINISTRATIVO, ClasificadorCandidatos.clasificar(
                evento("Convocatoria de pleno ordinario (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        assertEquals(ClasificadorCandidatos.AVISO_ADMINISTRATIVO, ClasificadorCandidatos.clasificar(
                evento("Aviso por nevadas en el municipio (ejemplo)", null, null, null), LA_CABRERA, AMBITO, HOY).codigo());
        // Servicios itinerantes con fecha, hora y lugar (agenda de Manzanares El Real) tampoco son planes.
        assertEquals(ClasificadorCandidatos.AVISO_ADMINISTRATIVO, ClasificadorCandidatos.clasificar(
                evento("Renovación del DNI y pasaporte (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        assertEquals(ClasificadorCandidatos.AVISO_ADMINISTRATIVO, ClasificadorCandidatos.clasificar(
                evento("Ofibús de Caixabank (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        // Una actividad con palabra administrativa sigue siendo actividad (concurso, fiesta…).
        assertNotEquals(ClasificadorCandidatos.AVISO_ADMINISTRATIVO, ClasificadorCandidatos.clasificar(
                evento("Fiesta de Año Nuevo: cortes de tráfico (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        assertEquals(ClasificadorCandidatos.NOTICIA_GENERAL, ClasificadorCandidatos.clasificar(
                evento("El Ayuntamiento renueva su página web (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        assertEquals(ClasificadorCandidatos.EVENTO_PASADO, ClasificadorCandidatos.clasificar(
                evento("Ruta senderista del 2 de noviembre de 2026 (ejemplo)", null, null, null), EL_MOLAR, AMBITO, HOY).codigo());
        Clasificacion proximo = ClasificadorCandidatos.clasificar(evento("Cuentacuentos en la biblioteca (ejemplo)", null, HOY.plusDays(3), null),
                EL_MOLAR, AMBITO, HOY);
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, proximo.codigo());
        assertEquals("infantil", proximo.categoriaSugerida());
        assertFalse(proximo.municipioIncoherente());
    }

    @Test
    void otroMunicipioDelAmbitoSeSugiereSinAsignarlo() {
        Clasificacion r = ClasificadorCandidatos.clasificar(evento("Concierto en La Cabrera (ejemplo)", null, HOY.plusDays(5), null),
                EL_MOLAR, AMBITO, HOY);
        assertEquals(ClasificadorCandidatos.REVISION_MANUAL, r.codigo());
        assertTrue(r.municipioIncoherente());
        assertEquals(7L, r.municipioSugeridoId());
        // Fuente regional: el único municipio citado se sugiere (alias «Buitrago»).
        Clasificacion regional = ClasificadorCandidatos.clasificar(evento("Senda guiada en Buitrago (ejemplo)", null, HOY.plusDays(5), null),
                null, AMBITO, HOY);
        assertEquals(11L, regional.municipioSugeridoId());
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, regional.codigo());
        // «Madrid» (Comunidad de Madrid) no cuenta como municipio fuera del ámbito.
        assertEquals(ClasificadorCandidatos.PROXIMO_EVENTO, ClasificadorCandidatos.clasificar(evento("Teatro (ejemplo)",
                "Con el apoyo de la Comunidad de Madrid", HOY.plusDays(5), null), EL_MOLAR, AMBITO, HOY).codigo());
    }

    @Test
    void categoriaPorPrioridadYPorElTexto() {
        assertEquals("musica", ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar("Concierto y taller de ejemplo"), ""), "prioridad");
        assertEquals("deporte", ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar("San Silvestre de ejemplo"), ""));
        assertEquals("patrimonio", ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar("Visita teatralizada (ejemplo)"), ""));
        assertEquals("mercados-y-ferias", ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar("¡La Navidad llega al pueblo!"),
                ClasificadorCandidatos.normalizar("El 19 de diciembre te esperamos en el Mercado Navideño de Artesanía.")), "por el texto");
        assertNull(ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar("Aviso de ejemplo"), ""));
    }

    @Test
    void origenLegibleSinSecretos() {
        String[] auto = AdminIngestaService.origen("credencial:Proximolar_n8n_Ingesta", Map.of());
        assertArrayEquals(new String[]{"AUTOMATIZACION", "Automatización (n8n)"}, auto);
        assertArrayEquals(new String[]{"MANUAL", "Manual — Persona de ejemplo"}, AdminIngestaService.origen("admin:ejemplo", Map.of("ejemplo", "Persona de ejemplo")));
        assertArrayEquals(new String[]{"MANUAL", "Manual — otro"}, AdminIngestaService.origen("admin:otro", Map.of()));
    }

    @Test
    void habilitacionExigeFuenteVerificadaSinRiesgo() {
        FuenteEvento f = new FuenteEvento();
        f.setActiva(true);
        f.setEstrategia("RSS");
        f.setUrlFeed("https://example.org/feed/");
        f.setVerificada(true);
        assertNull(AdminIngestaService.bloqueoHabilitacion(f));
        f.setRestricciones("RIESGO: spam inyectado en la portada (ejemplo)");
        assertNotNull(AdminIngestaService.bloqueoHabilitacion(f));
        f.setRestricciones(null);
        f.setEvidencia("El certificado TLS no corresponde al dominio (ejemplo)");
        assertNotNull(AdminIngestaService.bloqueoHabilitacion(f));
        f.setEvidencia(null);
        f.setVerificada(false);
        assertNotNull(AdminIngestaService.bloqueoHabilitacion(f));
        f.setVerificada(true);
        f.setEstrategia("MANUAL");
        assertNotNull(AdminIngestaService.bloqueoHabilitacion(f));
    }

    @Test
    void aprobacionMasivaSoloConDatosCompletosYSinDudas() {
        CandidatoEvento c = new CandidatoEvento();
        c.setEstado("PENDIENTE");
        assertTrue(AdminIngestaService.motivoNoAprobable(c, HOY).startsWith("Sin fecha"));
        c.setFechaInicio(HOY.plusDays(2));
        assertTrue(AdminIngestaService.motivoNoAprobable(c, HOY).startsWith("Sin municipio"));
        c.setMunicipio(new Municipio("Pueblo de ejemplo", "pueblo-de-ejemplo"));
        // Sin clasificar (candidato anterior a V18): no ha pasado la validación geográfica y no se aprueba en bloque.
        assertTrue(AdminIngestaService.motivoNoAprobable(c, HOY).startsWith("Sin clasificar"));
        c.setClasificacion(ClasificadorCandidatos.AVISO_ADMINISTRATIVO);
        assertNotNull(AdminIngestaService.motivoNoAprobable(c, HOY));
        c.setClasificacion(ClasificadorCandidatos.PROXIMO_EVENTO);
        assertNull(AdminIngestaService.motivoNoAprobable(c, HOY));
        c.setEstado("RECHAZADO");
        assertNotNull(AdminIngestaService.motivoNoAprobable(c, HOY));
    }

    private static EventoResumenDto resumen(String titulo, String estado) {
        return new EventoResumenDto(1L, titulo, "ejemplo", null, new MunicipioDto(1L, "Pueblo de ejemplo", "pueblo"),
                new CategoriaEventoDto(1L, "Otros", "otros"), HOY.plusDays(2), null, null, null, null, null, null, estado, null, null, null, false);
    }

    @Test
    void resumenDeFinDeSemanaMarcaAplazadosYAvisaSiNoQuedaNingunPlan() {
        String soloCancelados = IngestaService.textoFinDeSemana(List.of(resumen("Concierto cancelado (ejemplo)", "CANCELADO")));
        assertTrue(soloCancelados.contains("No hay eventos publicados para este fin de semana."));
        assertFalse(soloCancelados.contains("Concierto cancelado"));
        String conAplazado = IngestaService.textoFinDeSemana(List.of(resumen("Teatro (ejemplo)", "PROGRAMADO"), resumen("Feria (ejemplo)", "APLAZADO")));
        assertTrue(conAplazado.contains("• Teatro (ejemplo)"));
        assertFalse(conAplazado.contains("• Feria (ejemplo)"));
        assertTrue(conAplazado.contains("Aplazados (no se celebran en la fecha prevista): Feria (ejemplo)"));
    }
}
