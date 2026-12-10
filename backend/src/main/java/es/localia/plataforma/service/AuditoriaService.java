package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.AuditoriaAdministracion;
import es.localia.plataforma.repository.AuditoriaAdministracionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;

@Service
public class AuditoriaService {
    public record EntradaAuditoriaDto(Long id, String usuario, String accion, String entidad, Long entidadId, String detalle, Instant creadaEn) {}

    private final AuditoriaAdministracionRepository registros;
    private final Clock reloj;

    public AuditoriaService(AuditoriaAdministracionRepository registros, Clock reloj) {
        this.registros = registros;
        this.reloj = reloj;
    }

    // Registra una acción dentro de la transacción del cambio auditado: si el cambio se revierte, el registro también.
    @Transactional
    public void registrar(AdministradorAutenticado admin, String accion, String entidad, Long entidadId, String detalle) {
        registrarComo(admin.id(), admin.usuario(), accion, entidad, entidadId, detalle);
    }

    // Variante para acciones sin sesión (inicio de sesión, CLI). El detalle nunca debe contener secretos ni datos personales.
    @Transactional
    public void registrarComo(Long administradorId, String usuario, String accion, String entidad, Long entidadId, String detalle) {
        String recortado = detalle == null || detalle.length() <= 1000 ? detalle : detalle.substring(0, 997) + "…";
        registros.save(new AuditoriaAdministracion(administradorId, usuario, accion, entidad, entidadId, recortado, reloj.instant()));
    }

    // Lista el registro paginado, más reciente primero.
    @Transactional(readOnly = true)
    public Pagina<EntradaAuditoriaDto> listar(String entidad, Long entidadId, int pagina, int tamano) {
        return Pagina.de(registros.buscar(entidad == null ? "" : entidad, entidadId, PageRequest.of(pagina, tamano)),
                a -> new EntradaAuditoriaDto(a.getId(), a.getUsuario(), a.getAccion(), a.getEntidad(), a.getEntidadId(), a.getDetalle(), a.getCreadaEn()));
    }
}
