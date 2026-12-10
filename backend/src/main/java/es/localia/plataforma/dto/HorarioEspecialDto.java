package es.localia.plataforma.dto;

import java.time.LocalDate;
import java.time.LocalTime;

// Horario especial o cierre temporal publicado en la ficha.
public record HorarioEspecialDto(LocalDate fechaInicio, LocalDate fechaFin, boolean cerrado, LocalTime horaApertura, LocalTime horaCierre, String motivo) {}
