package es.localia.plataforma.repository;

import es.localia.plataforma.entity.FuenteEvento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FuenteEventoRepository extends JpaRepository<FuenteEvento, Long> {
    @EntityGraph(attributePaths = "municipio")
    List<FuenteEvento> findAllByOrderByNombreAsc();

    // Fuentes que la ingesta programada puede consultar.
    @EntityGraph(attributePaths = "municipio")
    List<FuenteEvento> findByActivaTrueAndIngestaHabilitadaTrueOrderByIdAsc();

    long countByIngestaHabilitadaTrue();

    @EntityGraph(attributePaths = "municipio")
    java.util.Optional<FuenteEvento> findConMunicipioById(Long id);
}
