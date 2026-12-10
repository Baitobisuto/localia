package es.localia.plataforma.repository;

import es.localia.plataforma.entity.RedireccionComercio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RedireccionComercioRepository extends JpaRepository<RedireccionComercio, Long> {
    @EntityGraph(attributePaths = {"comercio", "comercio.municipio"})
    Optional<RedireccionComercio> findByMunicipioSlugAndSlugAntiguo(String municipioSlug, String slugAntiguo);

    Optional<RedireccionComercio> findByMunicipioIdAndSlugAntiguo(Long municipioId, String slugAntiguo);

    @EntityGraph(attributePaths = "municipio")
    List<RedireccionComercio> findByComercioIdOrderByCreadaEnDesc(Long comercioId);

    // Reapunta las redirecciones de una ficha fusionada a la ficha que la absorbe.
    @Modifying
    @Query("update RedireccionComercio r set r.comercio.id = :destinoId where r.comercio.id = :origenId")
    int reapuntar(@Param("origenId") Long origenId, @Param("destinoId") Long destinoId);
}
