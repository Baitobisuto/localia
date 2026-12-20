package es.localia.plataforma.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

// Contratos públicos de la vertical de carreras. Los campos sin dato van a null; nada se deduce de ediciones anteriores.
public final class CarreraDtos {
    private CarreraDtos() {}

    public record GeografiaDto(String codigoIne, String nombre, String slug) {}

    public record SerieDto(String nombre, String slug, String urlOficial) {}

    public record RecorridoDto(Long id, String nombre, String modalidad, Integer distanciaM, Integer desnivelPositivoM, LocalTime horaSalida,
                               BigDecimal precioMin, BigDecimal precioMax, String notaPrecio, String terreno, String urlGpx, String nota) {}

    // Edición de una carrera con su capa deportiva. datosRevisados: false si se ha detectado por el título y aún no tiene
    // capa revisada (tipo, distancias y precios sin publicar: se muestran como pendientes). distanciaKm: en línea recta desde el origen de la búsqueda (si lo hay);
    // ubicacionAproximada: la posición usada es el centro del municipio, no la salida.
    public record CarreraDto(Long eventoId, String titulo, String slug, String resumen, MunicipioDto municipio, GeografiaDto provincia,
                             GeografiaDto comunidad, String nucleo, String zonaHoraria, LocalDate fechaInicio, LocalTime horaInicio,
                             LocalDate fechaFin, String lugar, String estadoEvento, LocalDate fechaInicioAnterior, boolean terminado,
                             String disciplina, List<String> tematicas, boolean fechaConfirmada, String estadoInscripcion,
                             LocalDate inscripcionAbre, LocalDate inscripcionCierra, LocalTime inscripcionCierraHora, String urlInscripcion,
                             String urlReglamento, String urlResultados, String nota, SerieDto serie, String fuenteUrl,
                             LocalDate fechaVerificacion, Instant actualizadoEn, Double distanciaKm, boolean ubicacionAproximada,
                             List<RecorridoDto> recorridos, boolean datosRevisados, String imagenUrl, String imagenCredito) {}

    public record OrigenDto(String nombre, double latitud, double longitud, int radioKm) {}

    // sinUbicacion: ediciones que cumplen los demás filtros pero no tienen coordenadas (ni propias ni del municipio); en una
    // búsqueda por radio no se pueden incluir y se informa de cuántas son en lugar de descartarlas en silencio.
    public record ResultadoCarrerasDto(List<CarreraDto> elementos, int pagina, int tamano, long total, int totalPaginas, int sinUbicacion,
                                       OrigenDto origen) {}

    public record NucleoIndiceDto(String nombre, String slug, long proximas) {}

    public record MunicipioIndiceDto(String codigoIne, String nombre, String slug, BigDecimal latitud, BigDecimal longitud, long proximas,
                                     List<NucleoIndiceDto> nucleos) {}

    public record ProvinciaIndiceDto(String codigoIne, String nombre, String slug, String zonaHoraria, long proximas,
                                     List<MunicipioIndiceDto> municipios) {}

    public record ComunidadIndiceDto(String codigoIne, String nombre, String slug, long proximas, List<ProvinciaIndiceDto> provincias) {}

    public record SerieIndiceDto(String nombre, String slug, long proximas) {}

    // Índice para el buscador y las landings: toda la geografía oficial, con el número de próximas carreras por ámbito.
    // tematicas: próximas por temática (nocturna, solidaria, infantil, san-silvestre); meses: por mes de inicio («2027-01»).
    public record IndiceCarrerasDto(List<ComunidadIndiceDto> comunidades, List<SerieIndiceDto> series, Map<String, Long> disciplinas,
                                    Map<String, Long> distancias, long proximas, Instant actualizadoEn, Map<String, Long> tematicas,
                                    Map<String, Long> meses) {}
}
