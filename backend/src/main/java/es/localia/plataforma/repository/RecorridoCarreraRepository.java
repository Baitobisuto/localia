package es.localia.plataforma.repository;

import es.localia.plataforma.entity.RecorridoCarrera;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface RecorridoCarreraRepository extends JpaRepository<RecorridoCarrera, Long> {
    List<RecorridoCarrera> findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(Collection<Long> eventoIds);
    List<RecorridoCarrera> findByIdIn(Collection<Long> ids);
}
