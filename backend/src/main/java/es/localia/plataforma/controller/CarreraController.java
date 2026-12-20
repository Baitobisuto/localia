package es.localia.plataforma.controller;

import es.localia.plataforma.dto.CarreraDtos.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.service.CarreraService;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

// API pública de solo lectura de la vertical de carreras.
@RestController
@RequestMapping("/api")
public class CarreraController {
    private static final String SLUG = "[a-z0-9]+(?:-[a-z0-9]+)*";
    private static final String FILTRO_SLUG = "(?:[a-z0-9]+(?:-[a-z0-9]+)*)?";
    private final CarreraService servicio;

    public CarreraController(CarreraService servicio) { this.servicio = servicio; }

    // Próximas ediciones con filtros opcionales; origen (municipio) o lat/lon activan la búsqueda por radio en línea recta.
    @GetMapping("/carreras")
    public ResultadoCarrerasDto buscar(@RequestParam(defaultValue = "") @Size(max = 80) @Pattern(regexp = FILTRO_SLUG) String comunidad,
                                       @RequestParam(defaultValue = "") @Size(max = 80) @Pattern(regexp = FILTRO_SLUG) String provincia,
                                       @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = FILTRO_SLUG) String municipio,
                                       @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = FILTRO_SLUG) String nucleo,
                                       @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = FILTRO_SLUG) String serie,
                                       @RequestParam(defaultValue = "") @Pattern(regexp = "|asfalto|trail|cross|obstaculos|pista|mixta") String disciplina,
                                       @RequestParam(defaultValue = "") @Pattern(regexp = "|5k|10k|media-maraton|maraton|ultra|hasta-10k|10-a-21k|21-a-42k") String distancia,
                                       @RequestParam(required = false) @Min(0) @Max(400) Integer kmMin,
                                       @RequestParam(required = false) @Min(0) @Max(400) Integer kmMax,
                                       @RequestParam(defaultValue = "") @Pattern(regexp = "|nocturna|solidaria|infantil|san-silvestre") String tematica,
                                       @RequestParam(defaultValue = "") @Pattern(regexp = "|fin-de-semana|7-dias|30-dias") String cuando,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                       @RequestParam(defaultValue = "false") boolean inscripcionAbierta,
                                       @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = FILTRO_SLUG) String origen,
                                       @RequestParam(required = false) @DecimalMin("27") @DecimalMax("44") Double lat,
                                       @RequestParam(required = false) @DecimalMin("-19") @DecimalMax("5") Double lon,
                                       @RequestParam(required = false) Integer radio,
                                       @RequestParam(defaultValue = "fecha") @Pattern(regexp = "fecha|distancia") String orden,
                                       @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int pagina,
                                       @RequestParam(defaultValue = "24") @Min(1) @Max(100) int tamano) {
        if ((lat == null) != (lon == null)) throw ErrorNegocio.invalido("Indica latitud y longitud juntas");
        if (kmMin != null && kmMax != null && kmMax < kmMin) throw ErrorNegocio.invalido("La distancia máxima es menor que la mínima");
        var filtro = new CarreraService.Filtro(comunidad, provincia, municipio, nucleo, serie, disciplina, distancia, kmMin, kmMax, tematica,
                cuando, desde, hasta, inscripcionAbierta, origen, lat, lon, radio, orden);
        return servicio.buscar(filtro, pagina, tamano);
    }

    // Geografía oficial con el número de próximas carreras por ámbito, series, disciplinas y tramos de distancia.
    @GetMapping("/carreras/indice")
    public IndiceCarrerasDto indice() { return servicio.indice(); }

    // Datos de 2 o 3 recorridos para el comparador (ids separados por comas).
    @GetMapping("/carreras/comparar")
    public List<CarreraDto> comparar(@RequestParam @Pattern(regexp = "[0-9]{1,12}(,[0-9]{1,12}){0,2}") String recorridos) {
        return servicio.paraComparar(Arrays.stream(recorridos.split(",")).map(Long::valueOf).distinct().toList());
    }

    // Capa deportiva de la ficha de un evento (404 si no es una carrera).
    @GetMapping("/municipios/{municipioSlug}/eventos/{eventoSlug}/carrera")
    public CarreraDto obtener(@PathVariable @Size(max = 120) @Pattern(regexp = SLUG) String municipioSlug,
                              @PathVariable @Size(max = 180) @Pattern(regexp = SLUG) String eventoSlug) {
        return servicio.obtener(municipioSlug, eventoSlug);
    }
}
