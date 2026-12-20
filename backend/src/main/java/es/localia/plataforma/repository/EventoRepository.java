package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Evento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    // Eventos publicados de municipios visibles de la guía (no los de solo carreras) que siguen vigentes en «desde» y empiezan
    // como tarde en «hasta». Los filtros vacíos ("" o false) no restringen.
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
            select e from Evento e join e.municipio m join e.categoria c
            where e.estadoPublicacion = 'PUBLICADO' and m.activo = true and m.ambito = 'GUIA'
              and e.finEfectivo >= :desde and e.fechaInicio <= :hasta
              and (:municipio = '' or m.slug = :municipio)
              and (:categoria = '' or c.slug = :categoria)
              and (:soloGratis = false or e.gratuito = true)
            order by e.fechaInicio asc, e.horaInicio asc nulls first, e.id asc""")
    Page<Evento> buscarPublicados(@Param("desde") Instant desde, @Param("hasta") LocalDate hasta, @Param("municipio") String municipio,
                                  @Param("categoria") String categoria, @Param("soloGratis") boolean soloGratis, Pageable pageable);

    // Ficha pública: publicada y de un municipio visible, aunque ya haya terminado (la web lo indica).
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
            select e from Evento e join e.municipio m
            where e.estadoPublicacion = 'PUBLICADO' and m.activo = true and m.slug = :municipio and e.slug = :slug""")
    Optional<Evento> buscarPublicado(@Param("municipio") String municipio, @Param("slug") String slug);

    // Listado del panel con búsqueda por título y filtros de municipio y estado.
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
            select e from Evento e join e.municipio m
            where (:buscar = '' or lower(e.titulo) like lower(concat('%', :buscar, '%')) or e.slug like concat('%', lower(:buscar), '%'))
              and (:municipioId = 0 or m.id = :municipioId)
              and (case
                    when :estado = 'PAPELERA' then (case when e.eliminadoEn is not null then true else false end)
                    when e.eliminadoEn is not null then false
                    when :estado = 'PROXIMOS' then (case when e.finEfectivo >= :ahora then true else false end)
                    when :estado = 'PASADOS' then (case when e.finEfectivo < :ahora then true else false end)
                    when :estado = 'BORRADORES' then (case when e.estadoPublicacion = 'BORRADOR' then true else false end)
                    when :estado = 'PUBLICADOS' then (case when e.estadoPublicacion = 'PUBLICADO' then true else false end)
                    else true end) = true""")
    Page<Evento> buscarAdmin(@Param("buscar") String buscar, @Param("municipioId") long municipioId, @Param("estado") String estado,
                             @Param("ahora") Instant ahora, Pageable pageable);

    boolean existsByMunicipioIdAndSlug(Long municipioId, String slug);

    // Eventos de un municipio en una fecha (detección de candidatos ya publicados como evento).
    List<Evento> findByMunicipioIdAndFechaInicio(Long municipioId, LocalDate fechaInicio);

    boolean existsByMunicipioIdAndSlugAndIdNot(Long municipioId, String slug, Long id);

    // Próximos eventos publicados por municipio de la guía (umbral de indexación de /{municipio}/agenda).
    @Query("""
            select e.municipio.slug, count(e) from Evento e
            where e.estadoPublicacion = 'PUBLICADO' and e.municipio.activo = true and e.municipio.ambito = 'GUIA' and e.finEfectivo >= :ahora
            group by e.municipio.slug""")
    List<Object[]> contarProximosPorMunicipio(@Param("ahora") Instant ahora);

    // Eventos publicados por la ingesta automática que siguen en «Otros» y que ningún administrador ha editado.
    @Query("""
            select e from Evento e where e.categoria.slug = 'otros' and e.eliminadoEn is null and e.creadoPor like 'credencial:%'
              and (e.actualizadoPor is null or e.actualizadoPor like 'credencial:%')""")
    List<Evento> automaticosEnOtros();
}
