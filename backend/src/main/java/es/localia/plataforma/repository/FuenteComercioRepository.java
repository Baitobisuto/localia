package es.localia.plataforma.repository;

import es.localia.plataforma.entity.FuenteComercio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FuenteComercioRepository extends JpaRepository<FuenteComercio, Long> {
    boolean existsByComercioIdAndUrl(Long comercioId, String url);
    long countByComercioId(Long comercioId);

    java.util.List<FuenteComercio> findByComercioIdOrderByFechaConsultaDescIdAsc(Long comercioId);
}
