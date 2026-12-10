package es.localia.plataforma.repository;

import es.localia.plataforma.entity.SesionAdministrador;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface SesionAdministradorRepository extends JpaRepository<SesionAdministrador, Long> {
    @EntityGraph(attributePaths = "administrador")
    Optional<SesionAdministrador> findByHashToken(String hashToken);

    // Cierra una sesión concreta (logout).
    @Modifying
    @Query("delete from SesionAdministrador s where s.hashToken = :hash")
    int borrarPorHash(@Param("hash") String hash);

    // Cierra las demás sesiones de un administrador tras cambiar la contraseña.
    @Modifying
    @Query("delete from SesionAdministrador s where s.administrador.id = :administradorId and s.hashToken <> :conservar")
    int borrarOtras(@Param("administradorId") Long administradorId, @Param("conservar") String conservar);

    // Elimina sesiones caducadas por tiempo absoluto o por inactividad.
    @Modifying
    @Query("delete from SesionAdministrador s where s.expiraEn < :ahora or s.ultimaActividad < :limiteInactividad")
    int borrarCaducadas(@Param("ahora") Instant ahora, @Param("limiteInactividad") Instant limiteInactividad);
}
