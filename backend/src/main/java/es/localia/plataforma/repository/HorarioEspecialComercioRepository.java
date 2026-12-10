package es.localia.plataforma.repository;

import es.localia.plataforma.entity.HorarioEspecialComercio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface HorarioEspecialComercioRepository extends JpaRepository<HorarioEspecialComercio, Long> {
    List<HorarioEspecialComercio> findByComercioIdOrderByFechaInicioAsc(Long comercioId);

    // Horarios especiales que siguen vigentes o empiezan antes del límite (para la ficha pública).
    @Query("select h from HorarioEspecialComercio h where h.comercio.id = :comercioId and h.fechaFin >= :desde and h.fechaInicio <= :hasta order by h.fechaInicio")
    List<HorarioEspecialComercio> obtenerVigentes(@Param("comercioId") Long comercioId, @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Modifying
    @Query("delete from HorarioEspecialComercio h where h.comercio.id = :comercioId")
    int borrarDeComercio(@Param("comercioId") Long comercioId);
}
