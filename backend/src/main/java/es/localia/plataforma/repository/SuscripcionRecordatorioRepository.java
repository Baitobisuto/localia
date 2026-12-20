package es.localia.plataforma.repository;

import es.localia.plataforma.entity.SuscripcionRecordatorio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SuscripcionRecordatorioRepository extends JpaRepository<SuscripcionRecordatorio, Long> {
    Optional<SuscripcionRecordatorio> findByEventoIdAndEmailHuella(Long eventoId, String emailHuella);
    Optional<SuscripcionRecordatorio> findByTokenConfirmacion(String tokenConfirmacion);
    Optional<SuscripcionRecordatorio> findByTokenBaja(String tokenBaja);
    List<SuscripcionRecordatorio> findByEstadoOrderByIdAsc(String estado);

    // Borra las suscripciones nunca confirmadas cuyo enlace caducó (minimización de datos).
    @Modifying
    @Query("delete from SuscripcionRecordatorio s where s.estado = 'PENDIENTE' and s.caducaEn < :ahora")
    int borrarPendientesCaducadas(@Param("ahora") Instant ahora);
}
