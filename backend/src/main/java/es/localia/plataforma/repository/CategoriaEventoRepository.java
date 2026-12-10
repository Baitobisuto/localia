package es.localia.plataforma.repository;

import es.localia.plataforma.entity.CategoriaEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoriaEventoRepository extends JpaRepository<CategoriaEvento, Long> {
    List<CategoriaEvento> findAllByOrderByOrdenAscNombreAsc();

    List<CategoriaEvento> findByActivoTrueOrderByOrdenAscNombreAsc();

    Optional<CategoriaEvento> findBySlug(String slug);
}
