package es.localia.plataforma.repository;

import es.localia.plataforma.entity.ImagenComercio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImagenComercioRepository extends JpaRepository<ImagenComercio, Long> {
    List<ImagenComercio> findByComercioIdOrderByOrdenAscIdAsc(Long comercioId);
}
