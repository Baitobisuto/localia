package es.localia.plataforma.repository;

import es.localia.plataforma.entity.CandidatoEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.time.LocalDate;

public interface CandidatoEventoRepository extends JpaRepository<CandidatoEvento, Long> {
    boolean existsByHuella(String huella);

    boolean existsByFuenteIdAndIdExterno(Long fuenteId, String idExterno);

    // Bandeja de revisión: por estado y origen ("" = todos), los más próximos primero.
    @EntityGraph(attributePaths = {"fuente", "municipio"})
    @Query("""
            select c from CandidatoEvento c
            where (:estado = '' or c.estado = :estado) and (:origen = '' or c.origen = :origen)
            order by c.fechaInicio asc nulls last, c.id desc""")
    Page<CandidatoEvento> buscar(@Param("estado") String estado, @Param("origen") String origen, Pageable pageable);

    long countByEstado(String estado);

    long countByEstadoAndRecibidoEnBefore(String estado, Instant antes);

    // Marca como caducados los pendientes cuya fecha ya pasó.
    @Modifying
    @Query("update CandidatoEvento c set c.estado = 'CADUCADO' where c.estado = 'PENDIENTE' and coalesce(c.fechaFin, c.fechaInicio) < :hoy")
    int caducar(@Param("hoy") LocalDate hoy);

    // Anonimiza el contacto de propuestas públicas ya resueltas y antiguas. El email no puede quedar vacío (CHECK de V16):
    // se sustituye por una dirección del dominio reservado .invalid, que no pertenece a nadie.
    @Modifying
    @Query("""
        update CandidatoEvento c set c.contactoNombre = null, c.contactoEmail = 'anonimizado@proximolar.invalid'
        where c.origen = 'PUBLICO' and c.estado <> 'PENDIENTE' and c.recibidoEn < :limite
          and c.contactoEmail <> 'anonimizado@proximolar.invalid'""")
    int anonimizarContactos(@Param("limite") java.time.Instant limite);
}
