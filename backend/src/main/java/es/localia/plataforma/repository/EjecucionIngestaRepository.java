package es.localia.plataforma.repository;

import es.localia.plataforma.entity.EjecucionIngesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface EjecucionIngestaRepository extends JpaRepository<EjecucionIngesta, Long> {
    @EntityGraph(attributePaths = "fuente")
    Page<EjecucionIngesta> findAllByOrderByIniciadaEnDesc(Pageable pageable);

    // Historial de una fuente, más reciente primero (usa ix_ejecucion_ingesta_fuente).
    Page<EjecucionIngesta> findByFuenteIdOrderByIniciadaEnDesc(Long fuenteId, Pageable pageable);

    // Historial global filtrado por fuente (-1 = todas), con la fuente cargada en la misma consulta.
    @EntityGraph(attributePaths = "fuente")
    @Query(value = "select e from EjecucionIngesta e where (:fuenteId = -1 or e.fuente.id = :fuenteId) order by e.iniciadaEn desc",
            countQuery = "select count(e) from EjecucionIngesta e where (:fuenteId = -1 or e.fuente.id = :fuenteId)")
    Page<EjecucionIngesta> buscar(@Param("fuenteId") long fuenteId, Pageable pageable);

    // Totales por fuente para una lista de fuentes (una consulta): [fuenteId, ejecuciones, recibidos, nuevos, duplicados,
    // descartados, publicados, errores].
    @Query("""
            select e.fuente.id, count(e), coalesce(sum(e.recibidos), 0), coalesce(sum(e.nuevos), 0), coalesce(sum(e.duplicados), 0),
                   coalesce(sum(e.descartados), 0), coalesce(sum(e.publicados), 0), sum(case when e.estado = 'ERROR' then 1 else 0 end)
            from EjecucionIngesta e where e.fuente.id in :ids group by e.fuente.id""")
    List<Object[]> totalesPorFuente(@Param("ids") Collection<Long> ids);

    // Últimas N ejecuciones terminadas de cada fuente de la lista (una consulta con ventana): [fuente_id, estado, nuevos,
    // iniciada_en, finalizada_en], ordenadas por fuente y de la más reciente a la más antigua.
    @Query(value = """
            select x.fuente_id, x.estado, x.nuevos, x.iniciada_en, x.finalizada_en from (
              select e.fuente_id, e.estado, e.nuevos, e.iniciada_en, e.finalizada_en,
                     row_number() over (partition by e.fuente_id order by e.iniciada_en desc, e.id desc) as n
              from ejecucion_ingesta e where e.fuente_id in (:ids) and e.estado <> 'EN_CURSO') x
            where x.n <= :limite order by x.fuente_id, x.iniciada_en desc""", nativeQuery = true)
    List<Object[]> recientesPorFuente(@Param("ids") Collection<Long> ids, @Param("limite") int limite);

    // Evita ejecuciones solapadas de la misma fuente.
    boolean existsByFuenteIdAndEstadoAndIniciadaEnAfter(Long fuenteId, String estado, Instant desde);
}
