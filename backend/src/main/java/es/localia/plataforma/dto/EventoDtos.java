package es.localia.plataforma.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Contratos públicos de la agenda. Solo eventos publicados con fuente; los campos sin dato van a null.
public final class EventoDtos {
    private EventoDtos() {}

    public record CategoriaEventoDto(Long id, String nombre, String slug) {}

    public record EventoResumenDto(Long id, String titulo, String slug, String resumen, MunicipioDto municipio, CategoriaEventoDto categoria,
                                   LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin, LocalTime horaFin, String lugar,
                                   Boolean gratuito, String precio, String estadoEvento, LocalDate fechaInicioAnterior,
                                   String imagenUrl, String imagenCredito, boolean destacado) {}

    public record EventoDetalleDto(Long id, String titulo, String slug, String resumen, String descripcion, MunicipioDto municipio,
                                   CategoriaEventoDto categoria, LocalDate fechaInicio, LocalTime horaInicio, LocalDate fechaFin,
                                   LocalTime horaFin, Instant finEfectivo, boolean terminado, String lugar, String direccion,
                                   BigDecimal latitud, BigDecimal longitud, Boolean gratuito, String precio, String organizador,
                                   String urlInformacion, String urlEntradas, String imagenUrl, String imagenCredito, String accesibilidad,
                                   String estadoEvento, LocalDate fechaInicioAnterior, String notaEstado, String fuenteNombre,
                                   String fuenteUrl, LocalDate fechaConsulta, Instant actualizadoEn) {}

    // Resumen de la agenda por municipio: próximos eventos publicados (para umbrales de indexación).
    public record AgendaMunicipioDto(String municipio, long proximos) {}
}
