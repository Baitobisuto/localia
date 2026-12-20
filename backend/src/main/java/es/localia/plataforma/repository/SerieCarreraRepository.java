package es.localia.plataforma.repository;

import es.localia.plataforma.entity.SerieCarrera;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SerieCarreraRepository extends JpaRepository<SerieCarrera, Long> {
    Optional<SerieCarrera> findBySlug(String slug);
    List<SerieCarrera> findAllByOrderByNombreAsc();
}
