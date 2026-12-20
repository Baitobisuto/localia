package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Municipio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MunicipioRepository extends JpaRepository<Municipio, Long> {
    // Obtiene únicamente los municipios publicados, ordenados por nombre.
    @Query("select m from Municipio m where m.activo = true order by m.orden, m.nombre")
    List<Municipio> obtenerActivos();

    // Municipios publicados de la guía local (ámbito GUIA): los de solo carreras (V29) no entran en la guía, la agenda ni los formularios.
    @Query("select m from Municipio m where m.activo = true and m.ambito = 'GUIA' order by m.orden, m.nombre")
    List<Municipio> obtenerActivosDeLaGuia();

    java.util.Optional<Municipio> findBySlug(String slug);
    boolean existsBySlug(String slug);
    List<Municipio> findAllByOrderByOrdenAscNombreAsc();
}
