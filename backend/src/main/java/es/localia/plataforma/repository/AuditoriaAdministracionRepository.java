package es.localia.plataforma.repository;

import es.localia.plataforma.entity.AuditoriaAdministracion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditoriaAdministracionRepository extends JpaRepository<AuditoriaAdministracion, Long> {
    // Lista el registro más reciente primero, filtrable por entidad.
    @Query("""
        select a from AuditoriaAdministracion a
        where (:entidad = '' or a.entidad = :entidad) and (:entidadId is null or a.entidadId = :entidadId)
        order by a.creadaEn desc, a.id desc
        """)
    Page<AuditoriaAdministracion> buscar(@Param("entidad") String entidad, @Param("entidadId") Long entidadId, Pageable pagina);
}
