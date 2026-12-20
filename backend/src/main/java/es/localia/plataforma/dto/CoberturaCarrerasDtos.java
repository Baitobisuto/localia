package es.localia.plataforma.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Informe de cobertura real de la vertical de carreras: lo que hay publicado, no una estimación del total de España.
public final class CoberturaCarrerasDtos {
    private CoberturaCarrerasDtos() {}

    public record ConteoDto(String clave, String nombre, long proximas, long revisadas, long conDistancia) {}

    public record FuenteSaludDto(Long id, String nombre, String url, String ambito, boolean activa, boolean ingestaHabilitada,
                                 Instant ultimaEjecucion, String ultimoResultado, int erroresConsecutivos, String estado) {}

    public record PendienteDto(Long eventoId, String titulo, String municipio, LocalDate fecha, String motivo) {}

    // proximas = revisadas + detectadas (por título, con datos de carrera pendientes). conDistancia: con al menos un
    // recorrido competitivo con distancia publicada. municipiosOficiales: 8.132 del INE; municipiosConCarreras: con alguna.
    public record InformeCoberturaDto(Instant generado, long proximas, long revisadas, long detectadas, long conDistancia,
                                      List<ConteoDto> porComunidad, List<ConteoDto> porProvincia, List<ConteoDto> porMunicipio,
                                      Map<String, Long> porDisciplina, Map<String, Long> porDistancia, long municipiosOficiales,
                                      long municipiosConCarreras, List<PendienteDto> revalidar, List<PendienteDto> posiblesDuplicados,
                                      List<FuenteSaludDto> fuentes, String advertencia) {}
}
