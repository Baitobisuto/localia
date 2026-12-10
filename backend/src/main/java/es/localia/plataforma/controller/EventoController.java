package es.localia.plataforma.controller;

import es.localia.plataforma.dto.EventoDtos.*;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.service.EventoService;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// API pública de solo lectura de la agenda.
@RestController
@RequestMapping("/api")
public class EventoController {
    private static final String SLUG = "[a-z0-9]+(?:-[a-z0-9]+)*";
    private static final String FILTRO_SLUG = "(?:[a-z0-9]+(?:-[a-z0-9]+)*)?";
    private final EventoService servicio;

    public EventoController(EventoService servicio) { this.servicio = servicio; }

    // Eventos vigentes por periodo (proximos, hoy, fin-de-semana, recientes) con filtros opcionales.
    @GetMapping("/eventos")
    public Pagina<EventoResumenDto> listar(@RequestParam(defaultValue = "proximos") @Pattern(regexp = "proximos|hoy|fin-de-semana|recientes") String periodo,
                                           @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = FILTRO_SLUG) String municipio,
                                           @RequestParam(defaultValue = "") @Size(max = 80) @Pattern(regexp = FILTRO_SLUG) String categoria,
                                           @RequestParam(defaultValue = "false") boolean gratis,
                                           @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int pagina,
                                           @RequestParam(defaultValue = "24") @Min(1) @Max(500) int tamano) {
        return servicio.listar(periodo, municipio, categoria, gratis, pagina, tamano);
    }

    @GetMapping("/eventos/categorias")
    public List<CategoriaEventoDto> categorias() { return servicio.categorias(); }

    @GetMapping("/eventos/resumen-municipios")
    public List<AgendaMunicipioDto> resumen() { return servicio.resumenPorMunicipio(); }

    @GetMapping("/municipios/{municipioSlug}/eventos/{eventoSlug}")
    public EventoDetalleDto obtener(@PathVariable @Size(max = 120) @Pattern(regexp = SLUG) String municipioSlug,
                                    @PathVariable @Size(max = 180) @Pattern(regexp = SLUG) String eventoSlug) {
        return servicio.obtener(municipioSlug, eventoSlug);
    }
}
