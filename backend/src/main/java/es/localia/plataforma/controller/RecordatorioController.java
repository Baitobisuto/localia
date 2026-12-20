package es.localia.plataforma.controller;

import es.localia.plataforma.dto.RecordatorioDtos.*;
import es.localia.plataforma.service.RecordatorioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Recordatorios de carreras: envío público de suscripción (con límite de peticiones) y confirmación o baja por token.
@RestController
@RequestMapping("/api/recordatorios")
public class RecordatorioController {
    private final RecordatorioService servicio;

    public RecordatorioController(RecordatorioService servicio) { this.servicio = servicio; }

    @PostMapping
    public ResponseEntity<Void> suscribir(@Valid @RequestBody SuscripcionEntradaDto d) {
        servicio.suscribir(d.eventoId(), d.email(), d.tipos());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/confirmar")
    public EstadoSuscripcionDto confirmar(@Valid @RequestBody TokenDto d) { return servicio.confirmar(d.token()); }

    @PostMapping("/baja")
    public EstadoSuscripcionDto baja(@Valid @RequestBody TokenDto d) { return servicio.baja(d.token()); }
}
