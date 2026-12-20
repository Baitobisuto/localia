package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.repository.*;
import es.localia.plataforma.service.ClasificadorCandidatos.MunicipioConocido;
import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Automatización de la vertical de carreras: ingesta incremental, cambios detectados en eventos ya aprobados, clasificación
// de las fuentes de carreras de toda España (sin tocar la de la agenda) y activación de municipios solo de carreras.
class IngestaCarrerasAutomaticaTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 20);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(9, 0).atZone(CalendarioEventos.MADRID).toInstant(), CalendarioEventos.MADRID);

    private static EventoExtraido evento(String id, String titulo, LocalDate inicio, String estado) {
        return new EventoExtraido(id, titulo, null, inicio, null, null, null, null, null, null, null, null, null, estado, null);
    }

    private static IngestaService servicio(CandidatoEventoRepository candidatos, EventoRepository eventos, Clock reloj) {
        return new IngestaService(mock(FuenteEventoRepository.class), mock(EjecucionIngestaRepository.class), candidatos, eventos,
                mock(MunicipioRepository.class), mock(CategoriaEventoRepository.class), null, null, mock(ClienteHttpSeguro.class), reloj, false);
    }

    @Test
    void huellaDeContenidoEstableEnLaSemanaYDistintaSiCambiaLaFuenteOLaSemana() {
        IngestaService s = servicio(null, null, RELOJ);
        List<EventoExtraido> a = List.of(evento("1", "Cross popular (ejemplo)", HOY.plusDays(30), "PROGRAMADO"));
        List<EventoExtraido> b = List.of(evento("1", "Cross popular (ejemplo)", HOY.plusDays(31), "PROGRAMADO"));
        assertThat(s.huellaContenido(a)).hasSize(64).isEqualTo(s.huellaContenido(List.copyOf(a)));
        assertThat(s.huellaContenido(a)).isNotEqualTo(s.huellaContenido(b));
        IngestaService semanaSiguiente = servicio(null, null, Clock.offset(RELOJ, Duration.ofDays(7)));
        assertThat(semanaSiguiente.huellaContenido(a)).as("reproceso completo al menos semanal").isNotEqualTo(s.huellaContenido(a));
    }

    @Test
    void soloSeOmiteLaEjecucionProgramadaDeUnaFuenteSinCambiosYCorrecta() {
        FuenteEvento f = new FuenteEvento();
        f.setHuellaContenido("a".repeat(64));
        f.setUltimoResultado("OK");
        assertThat(IngestaService.sinCambios(f, "a".repeat(64), "credencial:n8n")).isTrue();
        assertThat(IngestaService.sinCambios(f, "b".repeat(64), "credencial:n8n")).isFalse();
        assertThat(IngestaService.sinCambios(f, "a".repeat(64), "admin:editor")).as("la ejecución manual siempre procesa").isFalse();
        f.setUltimoResultado("ERROR");
        assertThat(IngestaService.sinCambios(f, "a".repeat(64), "credencial:n8n")).isFalse();
    }

    @Test
    void describeCambiosDeFechaYCancelacionSoloConDatosEstructurados() {
        LocalDate publicada = HOY.plusDays(40);
        assertThat(IngestaService.describirCambio(publicada, "PROGRAMADO", evento("1", "X", publicada, "PROGRAMADO"))).isNull();
        assertThat(IngestaService.describirCambio(publicada, "PROGRAMADO", evento("1", "X", null, "PROGRAMADO"))).as("sin fecha no hay cambio").isNull();
        assertThat(IngestaService.describirCambio(publicada, "PROGRAMADO", evento("1", "X", publicada.plusDays(7), "PROGRAMADO")))
                .isEqualTo("La fuente publica el " + publicada.plusDays(7) + " (en ProxiMolar: " + publicada + ")");
        assertThat(IngestaService.describirCambio(publicada, "PROGRAMADO", evento("1", "X", publicada, "CANCELADO")))
                .isEqualTo("La fuente lo marca como cancelado");
        assertThat(IngestaService.describirCambio(publicada, "CANCELADO", evento("1", "X", publicada, "CANCELADO"))).as("ya confirmado").isNull();
        assertThat(IngestaService.describirCambio(publicada, "PROGRAMADO", evento("1", "X", publicada.plusDays(3), "APLAZADO")))
                .startsWith("La fuente lo marca como aplazado · La fuente publica el ");
    }

    @Test
    void anotaElCambioDeUnCandidatoAprobadoSinTocarElEventoYLoRetiraCuandoCoincide() {
        CandidatoEventoRepository candidatos = mock(CandidatoEventoRepository.class);
        EventoRepository eventos = mock(EventoRepository.class);
        Evento publicado = mock(Evento.class);
        when(publicado.getEstadoPublicacion()).thenReturn("PUBLICADO");
        when(publicado.getEstadoEvento()).thenReturn("PROGRAMADO");
        when(publicado.getFechaInicio()).thenReturn(HOY.plusDays(40));
        when(eventos.findById(7L)).thenReturn(Optional.of(publicado));
        IngestaService s = servicio(candidatos, eventos, RELOJ);
        CandidatoEvento c = mock(CandidatoEvento.class, CALLS_REAL_METHODS);
        ReflectionTestUtils.setField(c, "estado", "APROBADO");
        ReflectionTestUtils.setField(c, "eventoId", 7L);

        s.detectarCambio(c, evento("ext-1", "Media maratón (ejemplo)", HOY.plusDays(47), "PROGRAMADO"));
        assertThat(c.getCambioDetectado()).contains("La fuente publica el " + HOY.plusDays(47));
        assertThat(c.getCambioDetectadoEn()).isEqualTo(RELOJ.instant());
        s.detectarCambio(c, evento("ext-1", "Media maratón (ejemplo)", HOY.plusDays(47), "PROGRAMADO"));
        verify(candidatos, times(1)).save(c); // el mismo cambio no se vuelve a escribir
        verify(publicado, never()).setFechaInicio(any());
        verify(publicado, never()).setEstadoEvento(any());

        s.detectarCambio(c, evento("ext-1", "Media maratón (ejemplo)", HOY.plusDays(40), "PROGRAMADO"));
        assertThat(c.getCambioDetectado()).isNull();
        assertThat(c.getCambioDetectadoEn()).isNull();
    }

    @Test
    void unPendienteNoSeComparaConNingunEvento() {
        EventoRepository eventos = mock(EventoRepository.class);
        CandidatoEvento c = mock(CandidatoEvento.class, CALLS_REAL_METHODS);
        ReflectionTestUtils.setField(c, "estado", "PENDIENTE");
        servicio(mock(CandidatoEventoRepository.class), eventos, RELOJ).detectarCambio(c, evento("1", "X", HOY.plusDays(9), "CANCELADO"));
        verifyNoInteractions(eventos);
        assertThat(c.getCambioDetectado()).isNull();
    }

    @Test
    void lasFuentesDeCarrerasNoMarcanFueraDeAreaYLasDeLaAgendaSiguenIgual() {
        EventoExtraido e = new EventoExtraido("1", "Carrera popular de Alcobendas (ejemplo)", "Salida en Alcobendas.", HOY.plusDays(30), null, null, null,
                null, null, null, null, null, null, "PROGRAMADO", null);
        List<MunicipioConocido> guia = List.of(new MunicipioConocido(1L, "El Molar", "el-molar"));
        assertThat(ClasificadorCandidatos.clasificar(e, null, guia, HOY).codigo()).isEqualTo(ClasificadorCandidatos.FUERA_DE_AREA);
        assertThat(ClasificadorCandidatos.clasificar(e, null, guia, HOY, false).codigo()).isEqualTo(ClasificadorCandidatos.PROXIMO_EVENTO);
    }

    @Test
    void contextoSeparaLosMunicipiosSoloDeCarrerasYSoloLosUsanLasFuentesDeCarreras() {
        MunicipioRepository municipios = mock(MunicipioRepository.class);
        Municipio molar = new Municipio("El Molar", "el-molar");
        ReflectionTestUtils.setField(molar, "id", 1L);
        ReflectionTestUtils.setField(molar, "ambito", "GUIA");
        Municipio getafe = new Municipio("Getafe", "getafe");
        ReflectionTestUtils.setField(getafe, "id", 2L);
        ReflectionTestUtils.setField(getafe, "ambito", "CARRERAS");
        when(municipios.findAll()).thenReturn(List.of(molar, getafe));
        CandidatoEventoRepository candidatos = mock(CandidatoEventoRepository.class);
        when(candidatos.firmasRecientes(any(), any())).thenReturn(List.of());
        IngestaService s = new IngestaService(mock(FuenteEventoRepository.class), mock(EjecucionIngestaRepository.class), candidatos,
                mock(EventoRepository.class), municipios, mock(CategoriaEventoRepository.class), null, null, mock(ClienteHttpSeguro.class), RELOJ, false);
        var contexto = s.contextoClasificacion();
        assertThat(contexto.ambito()).extracting(MunicipioConocido::slug).containsExactly("el-molar");
        assertThat(contexto.soloCarreras()).extracting(MunicipioConocido::slug).containsExactly("getafe");

        EventoExtraido e = evento("1", "Media maratón de Getafe (ejemplo)", HOY.plusDays(30), "PROGRAMADO");
        FuenteEvento agenda = new FuenteEvento();
        FuenteEvento carreras = new FuenteEvento();
        ReflectionTestUtils.setField(carreras, "vertical", "CARRERAS");
        assertThat(s.clasificar(e, agenda, contexto).municipioSugeridoId()).as("la agenda no ve los municipios solo de carreras").isNull();
        assertThat(s.clasificar(e, agenda, contexto).codigo()).isEqualTo(ClasificadorCandidatos.FUERA_DE_AREA);
        assertThat(s.clasificar(e, carreras, contexto).municipioSugeridoId()).isEqualTo(2L);
    }

    @Test
    void publicarActivaUnMunicipioSoloDeCarrerasPeroNuncaUnoDeLaGuia() {
        EventoRepository eventos = mock(EventoRepository.class);
        AuditoriaService auditoria = mock(AuditoriaService.class);
        AdminEventoService s = new AdminEventoService(eventos, mock(MunicipioRepository.class), mock(CategoriaEventoRepository.class), auditoria, RELOJ);
        AdministradorAutenticado admin = new AdministradorAutenticado(1L, "editor", "Editor", false, "h");
        for (String ambito : List.of("CARRERAS", "GUIA")) {
            Municipio m = new Municipio("Getafe", "getafe");
            ReflectionTestUtils.setField(m, "id", 2L);
            ReflectionTestUtils.setField(m, "ambito", ambito);
            Evento e = mock(Evento.class);
            when(e.getMunicipio()).thenReturn(m);
            when(e.getFuenteUrl()).thenReturn("https://example.org/");
            when(e.getFechaConsulta()).thenReturn(HOY);
            when(e.getFinEfectivo()).thenReturn(RELOJ.instant().plus(Duration.ofDays(30)));
            when(e.getCategoria()).thenReturn(mock(CategoriaEvento.class));
            when(eventos.findById(5L)).thenReturn(Optional.of(e));
            try { s.publicar(admin, 5L); } catch (RuntimeException conversionConMocks) { /* solo interesa el efecto sobre el municipio */ }
            assertThat(m.isActivo()).as(ambito).isEqualTo("CARRERAS".equals(ambito));
        }
        verify(auditoria, times(1)).registrarComo(eq(1L), eq("editor"), eq("ACTIVAR_MUNICIPIO_CARRERAS"), eq("MUNICIPIO"), eq(2L), any());
    }
}
