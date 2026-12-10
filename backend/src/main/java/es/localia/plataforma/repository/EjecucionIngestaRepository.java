package es.localia.plataforma.repository;

import es.localia.plataforma.entity.EjecucionIngesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

public interface EjecucionIngestaRepository extends JpaRepository<EjecucionIngesta, Long> {
    @EntityGraph(attributePaths = "fuente")
    Page<EjecucionIngesta> findAllByOrderByIniciadaEnDesc(Pageable pageable);

    // Evita ejecuciones solapadas de la misma fuente.
    boolean existsByFuenteIdAndEstadoAndIniciadaEnAfter(Long fuenteId, String estado, Instant desde);
}
