package es.localia.plataforma.controller;

import es.localia.plataforma.dto.GeografiaDtos.MunicipioOficialDto;
import es.localia.plataforma.service.GeografiaService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Autocompletado público de la geografía oficial (solo lectura).
@RestController
@RequestMapping("/api/geografia")
public class GeografiaController {
    private final GeografiaService servicio;

    public GeografiaController(GeografiaService servicio) { this.servicio = servicio; }

    @GetMapping("/municipios")
    public List<MunicipioOficialDto> municipios(@RequestParam(name = "q", defaultValue = "") String q,
                                                @RequestParam(name = "limite", defaultValue = "10") int limite) {
        return servicio.buscar(q.length() > 80 ? q.substring(0, 80) : q, limite);
    }
}
