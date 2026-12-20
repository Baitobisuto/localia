package es.localia.plataforma.repository;

import es.localia.plataforma.entity.MunicipioIne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MunicipioIneRepository extends JpaRepository<MunicipioIne, String> {
    // Municipios oficiales cuyo texto de búsqueda (normalizado) contiene el término, con provincia y comunidad.
    @Query("""
            select m from MunicipioIne m join fetch m.provincia p join fetch p.comunidad
            where m.busqueda like concat('%', :termino, '%') order by length(m.nombre), m.nombre""")
    List<MunicipioIne> buscar(@Param("termino") String termino, org.springframework.data.domain.Pageable pagina);

    // Municipios oficiales de una provincia o de todas las de una comunidad (resolución de lugares de fuentes supramunicipales).
    @Query("""
            select m from MunicipioIne m join fetch m.provincia p join fetch p.comunidad c
            where p.id = :provincia or c.id = :comunidad""")
    List<MunicipioIne> deTerritorio(@Param("provincia") Integer provincia, @Param("comunidad") Integer comunidad);

    // Enlaza un municipio dado de alta con su código INE y su provincia (columnas no editables desde la entidad) y lo deja en
    // el ámbito de carreras (V29): el alta guiada sirve para publicar carreras, no abre la guía ni la agenda de ese municipio.
    @Modifying
    @Query(value = "update municipio set codigo_ine = :codigo, provincia_id = :provincia, ambito = 'CARRERAS' where id = :id", nativeQuery = true)
    int enlazarMunicipio(@Param("id") Long id, @Param("codigo") String codigo, @Param("provincia") Integer provincia);
}
