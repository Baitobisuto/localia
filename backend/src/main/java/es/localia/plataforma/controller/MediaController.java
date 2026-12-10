package es.localia.plataforma.controller;

import es.localia.plataforma.service.AdminImagenService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;

@RestController
public class MediaController {
    private final AdminImagenService imagenes;

    public MediaController(AdminImagenService imagenes) { this.imagenes = imagenes; }

    // Sirve solo variantes de fotos aprobadas y publicadas; nombres aleatorios e inmutables permiten caché larga.
    @GetMapping(path = "/media/{nombre:[a-f0-9]{32}-(?:640|1280)\\.webp}")
    public ResponseEntity<byte[]> servir(@PathVariable String nombre) {
        return imagenes.leerPublica(nombre)
                .map(datos -> ResponseEntity.ok().contentType(MediaType.parseMediaType("image/webp"))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable()).body(datos))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
