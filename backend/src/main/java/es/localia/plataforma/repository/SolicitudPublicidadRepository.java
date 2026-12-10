package es.localia.plataforma.repository;

import es.localia.plataforma.entity.SolicitudPublicidad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudPublicidadRepository extends JpaRepository<SolicitudPublicidad, Long> {
    // Bandeja de propuestas publicitarias filtrable por estado.
    @Query("select s from SolicitudPublicidad s where (:estado = '' or s.estado = :estado) order by s.createdAt desc, s.id desc")
    Page<SolicitudPublicidad> buscar(@Param("estado") String estado, Pageable pagina);

    long countByEstado(String estado);
}
