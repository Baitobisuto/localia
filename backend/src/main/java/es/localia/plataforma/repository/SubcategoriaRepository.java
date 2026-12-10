package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Subcategoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubcategoriaRepository extends JpaRepository<Subcategoria, Long> {
    List<Subcategoria> findByCategoriaIdOrderByOrdenAscNombreAsc(Long categoriaId);
    Optional<Subcategoria> findByCategoriaIdAndNombre(Long categoriaId, String nombre);
    long countByCategoriaId(Long categoriaId);
}
