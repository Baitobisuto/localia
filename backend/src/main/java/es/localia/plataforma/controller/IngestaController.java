package es.localia.plataforma.controller;

import es.localia.plataforma.config.AutorizacionApiFilter;
import es.localia.plataforma.dto.CredencialAutenticada;
import es.localia.plataforma.dto.IngestaDtos.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.service.IngestaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// API de ingesta para n8n. AutorizacionApiFilter exige una credencial de ingesta válida; aquí se comprueba el ámbito
// de cada operación. Nunca acepta sesiones de administrador ni permite leer datos personales.
@RestController
@RequestMapping("/api/ingesta")
public class IngestaController {
    private static final String CREDENCIAL = AutorizacionApiFilter.ATRIBUTO_CREDENCIAL;
    private final IngestaService servicio;

    public IngestaController(IngestaService servicio) { this.servicio = servicio; }

    // Rechaza la operación si la credencial no tiene el ámbito necesario.
    private static void exigir(CredencialAutenticada c, String ambito) {
        if (!c.ambitos().contains(ambito)) throw new ErrorNegocio(HttpStatus.FORBIDDEN, "AMBITO_INSUFICIENTE", "La credencial no tiene el ámbito " + ambito);
    }

    @GetMapping("/fuentes")
    public List<FuenteIngestaDto> fuentes(@RequestAttribute(CREDENCIAL) CredencialAutenticada c) {
        exigir(c, "EJECUTAR");
        return servicio.fuentesProgramables();
    }

    // Descarga y procesa una fuente registrada con ingesta habilitada.
    @PostMapping("/ejecuciones")
    public ResultadoEjecucionDto ejecutar(@RequestAttribute(CREDENCIAL) CredencialAutenticada c, @Valid @RequestBody EjecucionSolicitadaDto d) {
        exigir(c, "EJECUTAR");
        return servicio.ejecutar(d.fuenteId(), "credencial:" + c.nombre());
    }

    // Recibe candidatos ya estructurados por n8n para una fuente.
    @PostMapping("/candidatos")
    public ResultadoEjecucionDto candidatos(@RequestAttribute(CREDENCIAL) CredencialAutenticada c, @Valid @RequestBody LoteCandidatosDto lote) {
        exigir(c, "CANDIDATOS");
        return servicio.recibirLote(lote, "credencial:" + c.nombre());
    }

    @GetMapping("/informes/fin-de-semana")
    public InformeFinDeSemanaDto finDeSemana(@RequestAttribute(CREDENCIAL) CredencialAutenticada c) {
        exigir(c, "LEER_INFORMES");
        return servicio.informeFinDeSemana();
    }

    @GetMapping("/informes/calidad")
    public InformeCalidadDto calidad(@RequestAttribute(CREDENCIAL) CredencialAutenticada c) {
        exigir(c, "LEER_INFORMES");
        return servicio.informeCalidad();
    }
}
