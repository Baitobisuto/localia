package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Provincia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ProvinciaRepository extends JpaRepository<Provincia, Integer> {
    // Las 52 provincias con su comunidad, por orden de código INE.
    @Query("select p from Provincia p join fetch p.comunidad order by p.id")
    List<Provincia> todas();
}
