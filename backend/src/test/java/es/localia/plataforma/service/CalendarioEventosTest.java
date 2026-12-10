package es.localia.plataforma.service;

import es.localia.plataforma.exception.ErrorNegocio;
import org.junit.jupiter.api.Test;
import java.time.*;

import static org.junit.jupiter.api.Assertions.*;

// Reglas de tiempo de la agenda en hora de Madrid, incluido el cambio de horario.
class CalendarioEventosTest {
    private static Instant madrid(String fechaHora) {
        return LocalDateTime.parse(fechaHora).atZone(CalendarioEventos.MADRID).toInstant();
    }

    @Test
    void finEfectivoSegunLosDatosConocidos() {
        LocalDate d = LocalDate.of(2027, 1, 16);
        assertEquals(madrid("2027-01-17T00:00"), CalendarioEventos.finEfectivo(d, null, null, null));
        assertEquals(madrid("2027-01-16T20:00"), CalendarioEventos.finEfectivo(d, LocalTime.of(18, 0), null, LocalTime.of(20, 0)));
        // Termina de madrugada del día siguiente.
        assertEquals(madrid("2027-01-17T03:00"), CalendarioEventos.finEfectivo(d, LocalTime.of(23, 0), null, LocalTime.of(3, 0)));
        // Sin hora de fin, un inicio nocturno sigue vigente cuatro horas.
        assertEquals(madrid("2027-01-17T02:30"), CalendarioEventos.finEfectivo(d, LocalTime.of(22, 30), null, null));
        assertEquals(madrid("2027-01-21T00:00"), CalendarioEventos.finEfectivo(d, LocalTime.of(10, 0), d.plusDays(4), null));
        // Último domingo de marzo: el final del día se calcula con el desfase de verano.
        assertEquals(madrid("2027-03-29T00:00"), CalendarioEventos.finEfectivo(LocalDate.of(2027, 3, 28), null, null, null));
    }

    @Test
    void finDeSemanaDesdeEntreSemanaYDuranteElFinDeSemana() {
        var miercoles = CalendarioEventos.finDeSemana(madrid("2027-01-13T10:00"));
        assertEquals(madrid("2027-01-15T00:00"), miercoles.desde());
        assertEquals(LocalDate.of(2027, 1, 17), miercoles.hasta());
        var sabado = CalendarioEventos.finDeSemana(madrid("2027-01-16T12:00"));
        assertEquals(madrid("2027-01-16T12:00"), sabado.desde());
        assertEquals(LocalDate.of(2027, 1, 17), sabado.hasta());
        var hoy = CalendarioEventos.hoy(madrid("2027-01-13T23:30"));
        assertEquals(LocalDate.of(2027, 1, 13), hoy.hasta());
    }

    @Test
    void slugIncluyeElAnioUnaSolaVez() {
        assertEquals("fiestas-patronales-2027", AdminEventoService.slugConAnio("Fiestas patronales", LocalDate.of(2027, 9, 8)));
        assertEquals("feria-2027-de-artesania", AdminEventoService.slugConAnio("Feria 2027 de artesanía", LocalDate.of(2027, 5, 1)));
    }

    @Test
    void validaFechasIncoherentes() {
        LocalDate d = LocalDate.of(2027, 1, 16);
        assertThrows(ErrorNegocio.class, () -> AdminEventoService.validarFechas(d, null, d.minusDays(1), null));
        assertThrows(ErrorNegocio.class, () -> AdminEventoService.validarFechas(d, null, null, LocalTime.NOON));
        assertThrows(ErrorNegocio.class, () -> AdminEventoService.validarFechas(d, LocalTime.of(18, 0), d, LocalTime.of(17, 0)));
        assertThrows(ErrorNegocio.class, () -> AdminEventoService.validarFechas(d, null, d.plusDays(400), null));
        assertDoesNotThrow(() -> AdminEventoService.validarFechas(d, LocalTime.of(23, 0), null, LocalTime.of(3, 0)));
    }
}
