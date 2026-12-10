package es.localia.plataforma.controller;

import es.localia.plataforma.config.LimiteSolicitudesFilter;
import es.localia.plataforma.dto.AnaliticaDtos.*;
import es.localia.plataforma.service.AnaliticaService;
import es.localia.plataforma.service.DescubrimientoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Medición agregada (único POST público además de las solicitudes) y secciones públicas de descubrimiento.
@RestController
@RequestMapping("/api")
public class AnaliticaController {
    private final AnaliticaService analitica;
    private final DescubrimientoService descubrimiento;

    public AnaliticaController(AnaliticaService analitica, DescubrimientoService descubrimiento) {
        this.analitica = analitica;
        this.descubrimiento = descubrimiento;
    }

    // Suma un evento a los contadores diarios. Responde siempre 204 para no revelar qué se ha contado.
    @PostMapping("/analitica/eventos")
    public ResponseEntity<Void> registrar(@Valid @RequestBody EventoMetricaDto datos, @RequestHeader(value = "X-Trafico-Prueba", required = false) String prueba,
                                          @RequestAttribute(value = LimiteSolicitudesFilter.ATRIBUTO_CLIENTE, required = false) String cliente,
                                          @RequestAttribute(value = LimiteSolicitudesFilter.ATRIBUTO_TOKEN_CONFIGURADO, required = false) Boolean tokenConfigurado) {
        analitica.registrar(datos, "1".equals(prueba), cliente, Boolean.TRUE.equals(tokenConfigurado));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/descubrir")
    public DescubrirDto descubrir(@RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String municipio) {
        return descubrimiento.descubrir(municipio);
    }

    @GetMapping("/promociones")
    public List<PromocionDto> promociones(@RequestParam @Pattern(regexp = "INICIO|MUNICIPIO|CATEGORIA|AGENDA") String ubicacion,
                                          @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String municipio,
                                          @RequestParam(defaultValue = "") @Size(max = 120) @Pattern(regexp = "|[a-z0-9]+(?:-[a-z0-9]+)*") String categoria) {
        return descubrimiento.promociones(ubicacion, municipio, categoria);
    }
}
