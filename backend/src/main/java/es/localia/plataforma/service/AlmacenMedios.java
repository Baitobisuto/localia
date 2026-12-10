package es.localia.plataforma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.Optional;
import java.util.regex.Pattern;

// Almacén de fotos en un directorio persistente fuera del contenedor y del repositorio (MEDIA_DIR, volumen Docker).
// Solo acepta nombres generados por el sistema; cualquier otro nombre se rechaza antes de tocar el disco.
@Component
public class AlmacenMedios {
    public static final Pattern NOMBRE = Pattern.compile("^[a-f0-9]{32}-(640|1280)\\.webp$");
    private static final Logger log = LoggerFactory.getLogger(AlmacenMedios.class);
    private final Path directorio;
    private final String urlPublica;

    public AlmacenMedios(@Value("${localia.media.directorio}") String directorio, @Value("${localia.media.url-publica}") String urlPublica) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
        this.urlPublica = urlPublica.replaceAll("/+$", "");
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede crear el directorio de medios", e);
        }
    }

    // Escribe el fichero de forma atómica (temporal + renombrado) y nunca sobrescribe uno existente.
    public void guardar(String nombre, byte[] datos) {
        Path destino = resolver(nombre).orElseThrow(() -> new IllegalArgumentException("Nombre de fichero no permitido"));
        try {
            Path temporal = Files.createTempFile(directorio, ".subida-", ".tmp");
            Files.write(temporal, datos);
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            log.error("operacion=guardar_medio resultado=error excepcion={}", e.getClass().getSimpleName());
            throw new UncheckedIOException("No se ha podido guardar la imagen", e);
        }
    }

    // Lee un fichero existente por su nombre validado; vacío si no existe o el nombre no es válido.
    public Optional<byte[]> leer(String nombre) {
        return resolver(nombre).filter(Files::isRegularFile).map(ruta -> {
            try { return Files.readAllBytes(ruta); }
            catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    // URL pública de una variante (servida por GET /media/{nombre} solo si la foto está aprobada).
    public String urlPublica(String nombre) {
        return urlPublica + "/" + nombre;
    }

    // Resuelve el nombre dentro del directorio comprobando el patrón y que no escapa de él (path traversal).
    private Optional<Path> resolver(String nombre) {
        if (nombre == null || !NOMBRE.matcher(nombre).matches()) return Optional.empty();
        Path ruta = directorio.resolve(nombre).normalize();
        return ruta.getParent().equals(directorio) ? Optional.of(ruta) : Optional.empty();
    }
}
