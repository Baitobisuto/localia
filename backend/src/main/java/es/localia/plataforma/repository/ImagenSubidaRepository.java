package es.localia.plataforma.repository;

import es.localia.plataforma.entity.ImagenSubida;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ImagenSubidaRepository extends JpaRepository<ImagenSubida, Long> {
    List<ImagenSubida> findByComercioIdAndEstadoOrderByCreadaEnAsc(Long comercioId, String estado);
    Optional<ImagenSubida> findByFichero(String fichero);
    Optional<ImagenSubida> findByImagenComercioId(Long imagenComercioId);
    long countByEstado(String estado);
}
