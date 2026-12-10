package es.localia.plataforma.repository;

import es.localia.plataforma.entity.SolicitudComercio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudComercioRepository extends JpaRepository<SolicitudComercio, Long> {
    // Bandeja de entrada filtrable por estado y motivo; «SIN_MOTIVO» agrupa las altas sin motivo indicado.
    @Query("""
        select s from SolicitudComercio s where (:estado = '' or s.estado = :estado)
        and (:motivo = '' or (:motivo = 'alta' and s.motivo is null) or s.motivo = :motivo)
        order by s.createdAt desc, s.id desc
        """)
    Page<SolicitudComercio> buscar(@Param("estado") String estado, @Param("motivo") String motivo, Pageable pagina);

    long countByEstado(String estado);

    // Reapunta las solicitudes de una ficha fusionada a la ficha que permanece.
    @org.springframework.data.jpa.repository.Modifying
    @Query("update SolicitudComercio s set s.comercioId = :destinoId where s.comercioId = :origenId")
    int reasignarComercio(@Param("origenId") Long origenId, @Param("destinoId") Long destinoId);
}
