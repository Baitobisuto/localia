package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Carrera;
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
}
