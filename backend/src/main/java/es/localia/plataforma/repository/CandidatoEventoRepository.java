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

    java.util.Optional<CandidatoEvento> findByFuenteIdAndIdExterno(Long fuenteId, String idExterno);

    // Cambios que la ingesta ha detectado en eventos ya aprobados: [eventoId, descripción].
    @Query("select c.eventoId, c.cambioDetectado from CandidatoEvento c where c.cambioDetectado is not null and c.eventoId is not null")
    java.util.List<Object[]> cambiosDetectados();

    // Datos mínimos de los candidatos de ingesta recientes (pendientes o aprobados) para detectar equivalentes: id, título,
    // fechas, municipio, fuente, URL, estado y calidad. LEFT JOIN explícitos: los candidatos sin municipio también cuentan.
    @Query("""
            select c.id, c.titulo, c.fechaInicio, c.fechaFin, m.id, f.id, c.urlOriginal, c.estado, c.calidad
            from CandidatoEvento c left join c.municipio m left join c.fuente f
            where c.origen = 'INGESTA' and c.estado in ('PENDIENTE', 'APROBADO') and c.recibidoEn > :desde
            order by c.id asc""")
    java.util.List<Object[]> firmasRecientes(@Param("desde") Instant desde, Pageable pageable);

    // Bandeja de revisión: por estado y origen ("" = todos), los más próximos primero.
    @EntityGraph(attributePaths = {"fuente", "municipio"})
    @Query("""
            select c from CandidatoEvento c
            where (:estado = '' or c.estado = :estado) and (:origen = '' or c.origen = :origen)
            order by c.fechaInicio asc nulls last, c.id desc""")
    Page<CandidatoEvento> buscar(@Param("estado") String estado, @Param("origen") String origen, Pageable pageable);

    // Bandeja ampliada: texto en título/lugar/organizador (patrón ya en minúsculas con %), municipio (-1 todos, 0 sin
    // municipio), fuente (-1 todas), rango de fechas de evento, calidad, clasificación ('' todas, SIN_CLASIFICAR = null) e
    // información que falta ('' / FECHA / LUGAR / MUNICIPIO). Fuente y municipio se cargan en la misma consulta (sin N+1).
    @EntityGraph(attributePaths = {"fuente", "municipio"})
    @Query(value = """
            select c from CandidatoEvento c left join c.municipio m left join c.fuente f
            where (:estado = '' or c.estado = :estado) and (:origen = '' or c.origen = :origen)
              and (:patron = '' or lower(c.titulo) like :patron or lower(coalesce(c.lugar, '')) like :patron
                   or lower(coalesce(c.organizador, '')) like :patron)
              and (:municipioId = -1 or (:municipioId = 0 and m.id is null) or m.id = :municipioId)
              and (:fuenteId = -1 or f.id = :fuenteId)
              and (:usarDesde = false or c.fechaInicio >= :desde) and (:usarHasta = false or c.fechaInicio <= :hasta)
              and c.calidad between :calidadMin and :calidadMax
              and (:clasificacion = '' or (:clasificacion = 'SIN_CLASIFICAR' and c.clasificacion is null) or c.clasificacion = :clasificacion)
              and (:falta = '' or (:falta = 'FECHA' and c.fechaInicio is null) or (:falta = 'LUGAR' and c.lugar is null)
                   or (:falta = 'MUNICIPIO' and m.id is null))
            order by c.fechaInicio asc nulls last, c.id desc""",
            countQuery = """
            select count(c) from CandidatoEvento c left join c.municipio m left join c.fuente f
            where (:estado = '' or c.estado = :estado) and (:origen = '' or c.origen = :origen)
              and (:patron = '' or lower(c.titulo) like :patron or lower(coalesce(c.lugar, '')) like :patron
                   or lower(coalesce(c.organizador, '')) like :patron)
              and (:municipioId = -1 or (:municipioId = 0 and m.id is null) or m.id = :municipioId)
              and (:fuenteId = -1 or f.id = :fuenteId)
              and (:usarDesde = false or c.fechaInicio >= :desde) and (:usarHasta = false or c.fechaInicio <= :hasta)
              and c.calidad between :calidadMin and :calidadMax
              and (:clasificacion = '' or (:clasificacion = 'SIN_CLASIFICAR' and c.clasificacion is null) or c.clasificacion = :clasificacion)
              and (:falta = '' or (:falta = 'FECHA' and c.fechaInicio is null) or (:falta = 'LUGAR' and c.lugar is null)
                   or (:falta = 'MUNICIPIO' and m.id is null))""")
    Page<CandidatoEvento> buscarAvanzado(@Param("estado") String estado, @Param("origen") String origen, @Param("patron") String patron,
                                         @Param("municipioId") long municipioId, @Param("fuenteId") long fuenteId,
                                         @Param("usarDesde") boolean usarDesde, @Param("desde") LocalDate desde,
                                         @Param("usarHasta") boolean usarHasta, @Param("hasta") LocalDate hasta,
                                         @Param("calidadMin") int calidadMin, @Param("calidadMax") int calidadMax,
                                         @Param("clasificacion") String clasificacion, @Param("falta") String falta, Pageable pageable);

    // Pendientes de ingesta para reclasificar, los más recientes primero (con límite).
    @EntityGraph(attributePaths = {"fuente", "fuente.municipio", "municipio"})
    @Query("select c from CandidatoEvento c where c.estado = 'PENDIENTE' and c.origen = 'INGESTA' order by c.id desc")
    java.util.List<CandidatoEvento> pendientesDeIngesta(Pageable pageable);

    // Recuento de candidatos por fuente y estado para una lista de fuentes (una sola consulta): [fuenteId, estado, total].
    @Query("select c.fuente.id, c.estado, count(c) from CandidatoEvento c where c.fuente.id in :ids group by c.fuente.id, c.estado")
    java.util.List<Object[]> contarPorFuenteYEstado(@Param("ids") java.util.Collection<Long> ids);

    // Candidato bloqueado para escritura hasta el final de la transacción (SELECT … FOR UPDATE): dos revisiones simultáneas
    // del mismo candidato (doble envío, dos pestañas o dos administradores) se ejecutan una detrás de otra y la segunda ve
    // el estado que dejó la primera, en lugar de crear dos borradores o pisar la decisión.
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CandidatoEvento c where c.id = :id")
    java.util.Optional<CandidatoEvento> bloquearPorId(@Param("id") Long id);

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
