package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Carrera;
import es.localia.plataforma.entity.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CarreraRepository extends JpaRepository<Carrera, Long> {
    // Ediciones publicadas de municipios visibles que siguen vigentes en «desde», con su geografía, serie y núcleo.
    @Query("""
            select c from Carrera c join fetch c.evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad
              left join fetch c.serie left join fetch c.nucleo
            where e.estadoPublicacion = 'PUBLICADO' and m.activo = true and e.finEfectivo >= :desde
            order by e.fechaInicio asc, e.horaInicio asc nulls first, e.id asc""")
    List<Carrera> vigentes(@Param("desde") Instant desde);

    // Capa de carrera de una ficha publicada (también terminada: la ficha sigue accesible).
    @Query("""
            select c from Carrera c join fetch c.evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad
              left join fetch c.serie left join fetch c.nucleo
            where e.estadoPublicacion = 'PUBLICADO' and m.activo = true and m.slug = :municipio and e.slug = :slug""")
    Optional<Carrera> publicada(@Param("municipio") String municipio, @Param("slug") String slug);

    // Ediciones publicadas por id de evento (comparador).
    @Query("""
            select c from Carrera c join fetch c.evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad
              left join fetch c.serie left join fetch c.nucleo
            where e.estadoPublicacion = 'PUBLICADO' and m.activo = true and c.eventoId in :ids""")
    List<Carrera> publicadasPorId(@Param("ids") Collection<Long> ids);

    // Eventos deportivos publicados y vigentes sin capa de carrera ni exclusión editorial: se clasifican por título.
    @Query("""
            select e from Evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad join e.categoria cat
            where cat.slug = 'deporte' and e.estadoPublicacion = 'PUBLICADO' and m.activo = true and e.finEfectivo >= :desde
              and not exists (select 1 from Carrera c where c.eventoId = e.id)
              and not exists (select 1 from ExclusionCarrera x where x.eventoId = e.id)
            order by e.fechaInicio asc, e.horaInicio asc nulls first, e.id asc""")
    List<Evento> deportivosSinCapa(@Param("desde") Instant desde);

    // Ficha deportiva publicada sin capa ni exclusión (también terminada), para mostrarla como carrera detectada.
    @Query("""
            select e from Evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad join e.categoria cat
            where cat.slug = 'deporte' and e.estadoPublicacion = 'PUBLICADO' and m.activo = true and m.slug = :municipio and e.slug = :slug
              and not exists (select 1 from Carrera c where c.eventoId = e.id)
              and not exists (select 1 from ExclusionCarrera x where x.eventoId = e.id)""")
    Optional<Evento> deportivoSinCapa(@Param("municipio") String municipio, @Param("slug") String slug);

    // Evento deportivo publicado sin capa ni exclusión por id (recordatorios de carreras detectadas).
    @Query("""
            select e from Evento e join fetch e.municipio m left join fetch m.provincia p left join fetch p.comunidad join e.categoria cat
            where cat.slug = 'deporte' and e.estadoPublicacion = 'PUBLICADO' and m.activo = true and e.id = :id
              and not exists (select 1 from Carrera c where c.eventoId = e.id)
              and not exists (select 1 from ExclusionCarrera x where x.eventoId = e.id)""")
    Optional<Evento> deportivoSinCapaPorId(@Param("id") Long id);
}
