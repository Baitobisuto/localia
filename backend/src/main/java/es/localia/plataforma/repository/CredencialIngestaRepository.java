package es.localia.plataforma.repository;

import es.localia.plataforma.entity.CredencialIngesta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CredencialIngestaRepository extends JpaRepository<CredencialIngesta, Long> {
    Optional<CredencialIngesta> findByHashToken(String hashToken);
    boolean existsByNombre(String nombre);
    List<CredencialIngesta> findAllByOrderByCreadaEnDesc();
}
