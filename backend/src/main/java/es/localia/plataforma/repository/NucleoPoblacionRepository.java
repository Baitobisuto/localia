package es.localia.plataforma.repository;

import es.localia.plataforma.entity.NucleoPoblacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface NucleoPoblacionRepository extends JpaRepository<NucleoPoblacion, Long> {
    @Query("select n from NucleoPoblacion n join fetch n.municipio order by n.nombre")
    List<NucleoPoblacion> todos();

    Optional<NucleoPoblacion> findByMunicipioIdAndSlug(Long municipioId, String slug);
}
