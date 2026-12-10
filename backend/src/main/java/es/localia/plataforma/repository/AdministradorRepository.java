package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Administrador;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {
    Optional<Administrador> findByUsuario(String usuario);

    // Administradores de una lista de usuarios (para mostrar su nombre en el historial sin una consulta por fila).
    java.util.List<Administrador> findByUsuarioIn(java.util.Collection<String> usuarios);
}
