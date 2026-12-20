package es.localia.plataforma.controller.admin;

import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.service.AnalizadorGpx;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

// Análisis de un GPX oficial en el panel (no se guarda el fichero; el editor decide qué cifras publica).
@RestController
@RequestMapping("/api/admin/carreras/gpx")
public class AdminGpxController {

    @PostMapping("/analizar")
    public AnalizadorGpx.Analisis analizar(@RequestParam("gpx") MultipartFile gpx) throws IOException {
        if (gpx.getSize() > AnalizadorGpx.MAXIMO_BYTES) throw ErrorNegocio.invalido("El GPX supera 5 MB");
        return AnalizadorGpx.analizar(gpx.getBytes());
    }
}
