package es.localia.plataforma.repository;

import es.localia.plataforma.entity.HorarioComercio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HorarioComercioRepository extends JpaRepository<HorarioComercio, Long> {
    // Elimina el horario semanal de un negocio antes de sustituirlo completo.
    @Modifying
    @Query("delete from HorarioComercio h where h.comercio.id = :comercioId")
    int borrarDeComercio(@Param("comercioId") Long comercioId);

    java.util.List<HorarioComercio> findByComercioIdOrderByDiaSemanaAscHoraAperturaAsc(Long comercioId);
}
