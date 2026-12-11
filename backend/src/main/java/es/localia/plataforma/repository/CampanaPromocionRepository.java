package es.localia.plataforma.repository;

import es.localia.plataforma.entity.CampanaPromocion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface CampanaPromocionRepository extends JpaRepository<CampanaPromocion, Long> {
    @EntityGraph(attributePaths = {"comercio", "evento", "municipio", "categoria"})
    List<CampanaPromocion> findAllByOrderByActivaDescFechaFinDescIdDesc();

    // Campañas vigentes de una ubicación: activas, dentro de fechas y con el objetivo publicado.
    @EntityGraph(attributePaths = {"comercio", "comercio.municipio", "comercio.categoria", "evento", "municipio", "categoria"})
    @Query("""
        select c from CampanaPromocion c
        left join c.comercio co
        left join c.evento ev
        left join c.municipio mu
        left join c.categoria ca
        left join co.municipio cm
        where c.activa = true and c.ubicacion = :ubicacion and :hoy between c.fechaInicio and c.fechaFin
          and (:municipio = '' or c.municipio is null or mu.slug = :municipio)
          and (:categoria = '' or c.categoria is null or ca.slug = :categoria)
          and (co is null or (co.activo = true and cm.activo = true))
          and (ev is null or (ev.estadoPublicacion = 'PUBLICADO' and ev.eliminadoEn is null and ev.finEfectivo > :ahora))
        order by c.prioridad desc, c.id asc
        """)
    List<CampanaPromocion> vigentes(@Param("ubicacion") String ubicacion, @Param("hoy") LocalDate hoy, @Param("ahora") java.time.Instant ahora,
                                    @Param("municipio") String municipio, @Param("categoria") String categoria);
}
