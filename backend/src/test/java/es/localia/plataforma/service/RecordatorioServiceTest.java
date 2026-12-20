package es.localia.plataforma.service;

import es.localia.plataforma.entity.*;
import es.localia.plataforma.repository.EnvioRecordatorioRepository;
import es.localia.plataforma.repository.SuscripcionRecordatorioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.lang.reflect.Constructor;
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

// Recordatorios con entrega simulada: cuándo toca cada aviso, zona de Canarias, cambios confirmados, idempotencia,
// reintentos acotados, confirmación, baja y que el proveedor real no arranca sin autorización.
class RecordatorioServiceTest {
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private final Provincia madrid = provincia("Madrid", "Europe/Madrid");
    private final Provincia palmas = provincia("Las Palmas", "Atlantic/Canary");

    @Test
    void avisosDeLaCarreraSieteDiasYVeinticuatroHorasAntesYNuncaTardeNiTrasLaSalida() {
        Carrera c = carrera(madrid, LocalDate.of(2027, 2, 27), LocalTime.of(10, 0));
        SuscripcionRecordatorio s = suscripcion("CARRERA_7D,CARRERA_24H");
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 2, 20, 9, 59, 0, 0, MADRID))).isEmpty();
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 2, 20, 10, 0, 0, 0, MADRID))).containsExactly("CARRERA_7D");
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 2, 20, 23, 0, 0, 0, MADRID))).as("más de 12 h tarde: se omite").isEmpty();
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 2, 26, 10, 30, 0, 0, MADRID))).containsExactly("CARRERA_24H");
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 2, 27, 10, 1, 0, 0, MADRID))).isEmpty();
    }

    @Test
    void enCanariasElAvisoSeCalculaConSuHoraYSinHoraPublicadaALasNueve() {
        Carrera c = carrera(palmas, LocalDate.of(2027, 3, 14), LocalTime.of(9, 0));
        SuscripcionRecordatorio s = suscripcion("CARRERA_24H");
        Instant objetivo = ZonedDateTime.of(2027, 3, 13, 9, 0, 0, 0, ZoneId.of("Atlantic/Canary")).toInstant();
        assertThat(RecordatorioService.avisosDebidos(s, c, objetivo.minusSeconds(1), "f", "b")).isEmpty();
        assertThat(RecordatorioService.avisosDebidos(s, c, objetivo, "f", "b")).hasSize(1);
        Carrera sinHora = carrera(madrid, LocalDate.of(2027, 3, 14), null);
        assertThat(tipos(s, sinHora, ZonedDateTime.of(2027, 3, 13, 9, 0, 0, 0, MADRID))).containsExactly("CARRERA_24H");
    }

    @Test
    void inscripcionSoloConDatosRevisadosYPublicados() {
        Carrera c = carrera(madrid, LocalDate.of(2027, 6, 1), LocalTime.of(9, 0));
        c.setInscripcionAbre(LocalDate.of(2027, 3, 1));
        c.setInscripcionCierra(LocalDate.of(2027, 5, 20));
        c.setInscripcionCierraHora(LocalTime.of(23, 59));
        SuscripcionRecordatorio s = suscripcion("APERTURA,CIERRE_48H");
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 3, 1, 9, 5, 0, 0, MADRID))).containsExactly("APERTURA");
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 5, 18, 23, 59, 0, 0, MADRID))).containsExactly("CIERRE_48H");
        c.setInscripcionCierraHora(null);
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 5, 18, 23, 59, 0, 0, MADRID))).as("sin hora de cierre publicada no hay aviso de 48 h").isEmpty();
        c.setDetectada(true);
        assertThat(tipos(s, c, ZonedDateTime.of(2027, 3, 1, 9, 5, 0, 0, MADRID))).as("carrera detectada: sin datos de inscripción revisados").isEmpty();
    }

    @Test
    void cambiosConfirmadosYCancelacion() {
        Carrera c = carrera(madrid, LocalDate.of(2027, 3, 6), LocalTime.of(10, 0));
        SuscripcionRecordatorio s = suscripcion("CAMBIO,CARRERA_7D");
        s.setFechaReferencia(LocalDate.of(2027, 2, 27));
        s.setEstadoReferencia("PROGRAMADO");
        var avisos = RecordatorioService.avisosDebidos(s, c, ZonedDateTime.of(2027, 2, 10, 12, 0, 0, 0, MADRID).toInstant(), "f", "b");
        assertThat(avisos).extracting(RecordatorioService.Aviso::tipo).containsExactly("CAMBIO");
        assertThat(avisos.get(0).texto()).contains("2027-03-06");
        ReflectionTestUtils.setField(c.getEvento(), "estadoEvento", "CANCELADO");
        avisos = RecordatorioService.avisosDebidos(s, c, ZonedDateTime.of(2027, 2, 27, 10, 0, 0, 0, MADRID).toInstant(), "f", "b");
        assertThat(avisos).extracting(RecordatorioService.Aviso::tipo).containsExactly("CAMBIO");
        assertThat(avisos.get(0).texto()).contains("cancelado");
    }

    @Test
    void procesarEsIdempotenteYReintentaComoMaximoTresVeces() {
        Instant ahora = ZonedDateTime.of(2027, 2, 20, 10, 5, 0, 0, MADRID).toInstant();
        Carrera c = carrera(madrid, LocalDate.of(2027, 2, 27), LocalTime.of(10, 0));
        SuscripcionRecordatorio s = suscripcion("CARRERA_7D");
        s.setEmail("corredora@example.com");
        Map<String, EnvioRecordatorio> historial = new HashMap<>();
        SuscripcionRecordatorioRepository suscripciones = mock(SuscripcionRecordatorioRepository.class);
        when(suscripciones.findByEstadoOrderByIdAsc("CONFIRMADA")).thenReturn(List.of(s));
        EnvioRecordatorioRepository envios = mock(EnvioRecordatorioRepository.class);
        when(envios.findByClave(anyString())).thenAnswer(i -> Optional.ofNullable(historial.get(i.<String>getArgument(0))));
        when(envios.save(any())).thenAnswer(i -> { EnvioRecordatorio e = i.getArgument(0); historial.put(e.getClave(), e); return e; });
        CarreraService carreras = mock(CarreraService.class);
        when(carreras.carreraDeEvento(any())).thenReturn(Optional.of(c));
        EntregaRecordatorios entrega = new EntregaRecordatorios("SIMULADO", false, false, "", mock(ResendClient.class));
        RecordatorioService servicio = new RecordatorioService(suscripciones, envios, carreras, entrega, Clock.fixed(ahora, ZoneOffset.UTC), "https://proximolar.es", "secreto-de-prueba", false);

        assertThat(servicio.procesar()).isEqualTo(1);
        assertThat(servicio.procesar()).as("misma clave: no se repite").isZero();
        assertThat(entrega.simulados()).hasSize(1);
        assertThat(entrega.simulados().get(0).texto()).contains("/carreras/recordatorios/baja?token=" + servicio.tokenBaja(s.getId()));
        assertThat(historial.values()).extracting(EnvioRecordatorio::getEstado).containsExactly("SIMULADO");

        // Un proveedor que falla: 3 intentos como máximo y después se deja en ERROR.
        EntregaRecordatorios fallida = mock(EntregaRecordatorios.class);
        when(fallida.modo()).thenReturn("SIMULADO");
        when(fallida.entregar(any())).thenThrow(new IllegalStateException("caído"));
        historial.clear();
        RecordatorioService conFallos = new RecordatorioService(suscripciones, envios, carreras, fallida, Clock.fixed(ahora, ZoneOffset.UTC), "https://proximolar.es", "s", false);
        for (int i = 0; i < 5; i++) conFallos.procesar();
        verify(fallida, times(3)).entregar(any());
        assertThat(historial.values()).extracting(EnvioRecordatorio::getIntentos).containsExactly(3);
    }

    @Test
    void suscripcionConfirmacionYBajaConEntregaSimulada() {
        Instant ahora = ZonedDateTime.of(2027, 1, 10, 12, 0, 0, 0, MADRID).toInstant();
        Carrera c = carrera(madrid, LocalDate.of(2027, 2, 27), LocalTime.of(10, 0));
        Map<String, SuscripcionRecordatorio> porHuella = new HashMap<>();
        SuscripcionRecordatorioRepository suscripciones = mock(SuscripcionRecordatorioRepository.class);
        when(suscripciones.findByEventoIdAndEmailHuella(any(), anyString())).thenAnswer(i -> Optional.ofNullable(porHuella.get(i.<String>getArgument(1))));
        when(suscripciones.saveAndFlush(any())).thenAnswer(i -> { SuscripcionRecordatorio x = i.getArgument(0);
            if (x.getId() == null) ReflectionTestUtils.setField(x, "id", 77L); porHuella.put(x.getEmailHuella(), x); return x; });
        when(suscripciones.findByTokenConfirmacion(anyString())).thenAnswer(i -> porHuella.values().stream().filter(x -> i.getArgument(0).equals(x.getTokenConfirmacion())).findFirst());
        when(suscripciones.findByTokenBaja(anyString())).thenAnswer(i -> porHuella.values().stream().filter(x -> i.getArgument(0).equals(x.getTokenBaja())).findFirst());
        CarreraService carreras = mock(CarreraService.class);
        when(carreras.carreraDeEvento(any())).thenReturn(Optional.of(c));
        EntregaRecordatorios entrega = new EntregaRecordatorios("SIMULADO", false, false, "", mock(ResendClient.class));
        RecordatorioService servicio = new RecordatorioService(suscripciones, mock(EnvioRecordatorioRepository.class), carreras, entrega,
                Clock.fixed(ahora, ZoneOffset.UTC), "https://proximolar.es", "secreto", false);

        servicio.suscribir(1L, "  Corredora@Example.com ", List.of("CARRERA_24H", "CARRERA_7D"));
        servicio.suscribir(1L, "corredora@example.com", List.of("CARRERA_7D"));
        assertThat(entrega.simulados()).as("no se reenvía la confirmación antes de 10 minutos").hasSize(1);
        SuscripcionRecordatorio s = porHuella.values().iterator().next();
        assertThat(s.getEmail()).isEqualTo("corredora@example.com");
        assertThat(s.getTokenConfirmacion()).as("solo la huella").hasSize(64);
        String token = entrega.simulados().get(0).texto().replaceAll("(?s).*token=([A-Za-z0-9_-]+).*", "$1");
        assertThat(servicio.confirmar(token).estado()).isEqualTo("CONFIRMADA");
        assertThat(s.getFechaReferencia()).isEqualTo(LocalDate.of(2027, 2, 27));
        assertThatThrownBy(() -> servicio.confirmar(token)).as("el enlace se usa una vez").isNotNull();
        assertThat(servicio.baja(servicio.tokenBaja(77L)).estado()).isEqualTo("BAJA");
        assertThat(s.getEmail()).as("al darse de baja se borra el email").isNull();
        assertThat(servicio.baja(servicio.tokenBaja(77L)).estado()).isEqualTo("BAJA");
    }

    @Test
    void elProveedorRealNoArrancaSinAutorizacionExpresa() {
        ResendClient resend = mock(ResendClient.class);
        assertThatThrownBy(() -> new EntregaRecordatorios("RESEND", false, true, "avisos@proximolar.es", resend)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new EntregaRecordatorios("RESEND", true, false, "avisos@proximolar.es", resend)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new EntregaRecordatorios("OTRO", false, false, "", resend)).isInstanceOf(IllegalStateException.class);
        new EntregaRecordatorios("SIMULADO", false, false, "", resend).entregar(new EntregaRecordatorios.Mensaje(1L, "CARRERA_7D", "x@example.com", "a", "b"));
        verifyNoInteractions(resend);
    }

    private static List<String> tipos(SuscripcionRecordatorio s, Carrera c, ZonedDateTime ahora) {
        return RecordatorioService.avisosDebidos(s, c, ahora.toInstant(), "f", "b").stream().map(RecordatorioService.Aviso::tipo).toList();
    }

    private static SuscripcionRecordatorio suscripcion(String tipos) {
        SuscripcionRecordatorio s = new SuscripcionRecordatorio(1L, "h");
        ReflectionTestUtils.setField(s, "id", 9L);
        s.setTipos(tipos);
        s.setEstado("CONFIRMADA");
        return s;
    }

    private static Carrera carrera(Provincia p, LocalDate fecha, LocalTime hora) {
        Municipio m = new Municipio("Pueblo", "pueblo");
        ReflectionTestUtils.setField(m, "provincia", p);
        Evento e = new Evento(m, null, "Carrera de prueba", "carrera-de-prueba", fecha, "MANUAL");
        ReflectionTestUtils.setField(e, "id", 1L);
        ReflectionTestUtils.setField(e, "horaInicio", hora);
        ReflectionTestUtils.setField(e, "estadoEvento", "PROGRAMADO");
        e.setFinEfectivo(ZonedDateTime.of(fecha, LocalTime.of(23, 59), ZoneId.of(p.getZonaHoraria())).toInstant());
        return new Carrera(e);
    }

    private static Provincia provincia(String nombre, String zona) {
        try {
            Constructor<Provincia> k = Provincia.class.getDeclaredConstructor();
            k.setAccessible(true);
            Provincia p = k.newInstance();
            ReflectionTestUtils.setField(p, "nombre", nombre);
            ReflectionTestUtils.setField(p, "zonaHoraria", zona);
            return p;
        } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
    }
}
