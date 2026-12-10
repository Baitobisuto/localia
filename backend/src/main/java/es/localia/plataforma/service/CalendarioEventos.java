package es.localia.plataforma.service;

import java.time.*;
import java.time.temporal.TemporalAdjusters;

// Reglas de tiempo de la agenda, todas en hora de Madrid: cuándo termina un evento y qué abarcan «hoy» y «fin de semana».
public final class CalendarioEventos {
    public static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    // Sin hora de fin conocida, un evento nocturno se considera vigente al menos estas horas tras su inicio.
    private static final Duration DURACION_MINIMA = Duration.ofHours(4);

    public record Rango(Instant desde, LocalDate hasta) {}

    private CalendarioEventos() {}

    // Instante en que el evento deja de ser «próximo». Sin datos de fin, se toma el final del día de inicio (o de fin).
    public static Instant finEfectivo(LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin) {
        LocalDate ultimoDia = fechaFin != null ? fechaFin : fechaInicio;
        if (horaFin != null) {
            LocalDateTime fin = ultimoDia.atTime(horaFin);
            // Mismo día y hora de fin anterior a la de inicio: termina de madrugada del día siguiente.
            if (fechaFin == null && horaInicio != null && !horaFin.isAfter(horaInicio)) fin = fin.plusDays(1);
            return fin.atZone(MADRID).toInstant();
        }
        Instant finDelDia = ultimoDia.plusDays(1).atStartOfDay(MADRID).toInstant();
        if (fechaFin == null && horaInicio != null) {
            Instant minimo = fechaInicio.atTime(horaInicio).atZone(MADRID).toInstant().plus(DURACION_MINIMA);
            return minimo.isAfter(finDelDia) ? minimo : finDelDia;
        }
        return finDelDia;
    }

    // Lo que sigue vigente desde ahora y empieza hoy como tarde.
    public static Rango hoy(Instant ahora) {
        return new Rango(ahora, LocalDate.ofInstant(ahora, MADRID));
    }

    // Del viernes al domingo de esta semana (o desde ahora si ya es fin de semana); de lunes a jueves, el próximo.
    public static Rango finDeSemana(Instant ahora) {
        LocalDate hoy = LocalDate.ofInstant(ahora, MADRID);
        LocalDate viernes = hoy.getDayOfWeek().getValue() >= DayOfWeek.FRIDAY.getValue()
                ? hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.FRIDAY)) : hoy.with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        Instant inicio = viernes.atStartOfDay(MADRID).toInstant();
        return new Rango(inicio.isAfter(ahora) ? inicio : ahora, viernes.plusDays(2));
    }

    // Todo lo que sigue vigente, sin límite de inicio.
    public static Rango proximos(Instant ahora) {
        return new Rango(ahora, LocalDate.of(9999, 12, 31));
    }
}
