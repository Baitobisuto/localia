package es.localia.plataforma.repository;

import es.localia.plataforma.entity.FuenteEvento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FuenteEventoRepository extends JpaRepository<FuenteEvento, Long> {
    @EntityGraph(attributePaths = "municipio")
    List<FuenteEvento> findAllByOrderByNombreAsc();

    // Fuentes de la vertical de carreras (federaciones, circuitos, organizadores) para el informe de salud y cobertura.
    @org.springframework.data.jpa.repository.Query("select f from FuenteEvento f where f.vertical = 'CARRERAS' order by f.nombre")
    List<FuenteEvento> deCarreras();

    // Fuentes que la ingesta programada puede consultar.
    @EntityGraph(attributePaths = "municipio")
    List<FuenteEvento> findByActivaTrueAndIngestaHabilitadaTrueOrderByIdAsc();

    // Búsqueda paginada del panel. Texto en nombre/URL (patrón en minúsculas con %, '' = sin filtro), municipio (-1 todos,
    // 0 comarcales o regionales), estrategia y confianza ('' = todas), verificada e ingesta ('' / 'true' / 'false') y último
    // resultado ('' / OK / SIN_CANDIDATOS / ERROR / NUNCA). SIN_CANDIDATOS = la última ejecución terminada fue OK con 0 nuevos.
    @EntityGraph(attributePaths = "municipio")
    @Query(value = """
            select f from FuenteEvento f left join f.municipio m
            where (:patron = '' or lower(f.nombre) like :patron or lower(f.url) like :patron)
              and (:municipioId = -1 or (:municipioId = 0 and m.id is null) or m.id = :municipioId)
              and (:estrategia = '' or f.estrategia = :estrategia) and (:confianza = '' or f.confianza = :confianza)
              and (:verificada = '' or (:verificada = 'true' and f.verificada = true) or (:verificada = 'false' and f.verificada = false))
              and (:ingesta = '' or (:ingesta = 'true' and f.ingestaHabilitada = true) or (:ingesta = 'false' and f.ingestaHabilitada = false))
              and (:resultado = '' or (:resultado = 'NUNCA' and f.ultimaEjecucion is null)
                   or (:resultado = 'ERROR' and f.ultimoResultado = 'ERROR')
                   or (:resultado in ('OK', 'SIN_CANDIDATOS') and f.ultimoResultado = 'OK' and exists (
                        select e.id from EjecucionIngesta e where e.fuente = f and e.estado = 'OK'
                          and (case when e.nuevos = 0 then 'SIN_CANDIDATOS' else 'OK' end) = :resultado
                          and e.id = (select max(e2.id) from EjecucionIngesta e2 where e2.fuente = f and e2.estado <> 'EN_CURSO'))))
            order by f.nombre asc""",
            countQuery = """
            select count(f) from FuenteEvento f left join f.municipio m
            where (:patron = '' or lower(f.nombre) like :patron or lower(f.url) like :patron)
              and (:municipioId = -1 or (:municipioId = 0 and m.id is null) or m.id = :municipioId)
              and (:estrategia = '' or f.estrategia = :estrategia) and (:confianza = '' or f.confianza = :confianza)
              and (:verificada = '' or (:verificada = 'true' and f.verificada = true) or (:verificada = 'false' and f.verificada = false))
              and (:ingesta = '' or (:ingesta = 'true' and f.ingestaHabilitada = true) or (:ingesta = 'false' and f.ingestaHabilitada = false))
              and (:resultado = '' or (:resultado = 'NUNCA' and f.ultimaEjecucion is null)
                   or (:resultado = 'ERROR' and f.ultimoResultado = 'ERROR')
                   or (:resultado in ('OK', 'SIN_CANDIDATOS') and f.ultimoResultado = 'OK' and exists (
                        select e.id from EjecucionIngesta e where e.fuente = f and e.estado = 'OK'
                          and (case when e.nuevos = 0 then 'SIN_CANDIDATOS' else 'OK' end) = :resultado
                          and e.id = (select max(e2.id) from EjecucionIngesta e2 where e2.fuente = f and e2.estado <> 'EN_CURSO'))))""")
    org.springframework.data.domain.Page<FuenteEvento> buscar(@Param("patron") String patron, @Param("municipioId") long municipioId,
                                                              @Param("estrategia") String estrategia, @Param("confianza") String confianza,
                                                              @Param("verificada") String verificada, @Param("ingesta") String ingesta,
                                                              @Param("resultado") String resultado, org.springframework.data.domain.Pageable pageable);

    // Fuentes de una lista de ids (operaciones masivas), con municipio.
    @EntityGraph(attributePaths = "municipio")
    List<FuenteEvento> findByIdIn(java.util.Collection<Long> ids);

    @EntityGraph(attributePaths = "municipio")
    java.util.Optional<FuenteEvento> findConMunicipioById(Long id);
}
