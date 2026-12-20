package es.localia.plataforma.repository;

import es.localia.plataforma.entity.EnvioRecordatorio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EnvioRecordatorioRepository extends JpaRepository<EnvioRecordatorio, Long> {
    Optional<EnvioRecordatorio> findByClave(String clave);
    List<EnvioRecordatorio> findBySuscripcionIdOrderByIdAsc(Long suscripcionId);
}
