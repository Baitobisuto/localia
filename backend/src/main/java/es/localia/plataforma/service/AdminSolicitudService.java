package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.SolicitudComercio;
import es.localia.plataforma.entity.SolicitudPublicidad;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.SolicitudComercioRepository;
import es.localia.plataforma.repository.SolicitudPublicidadRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

// Bandeja de moderación de solicitudes públicas. Los datos de contacto solo se muestran en el panel autenticado.
@Service
public class AdminSolicitudService {
    public static final Set<String> ESTADOS = Set.of("PENDIENTE", "EN_REVISION", "APROBADA", "RECHAZADA", "ARCHIVADA");
    public static final Set<String> MOTIVOS = Set.of("alta", "correccion", "fotos", "propiedad", "horario", "menu");

    public record SolicitudComercioDto(Long id, String motivo, String fichaSlug, String nombreNegocio, String personaContacto, String email,
                                       String telefono, String whatsapp, String categoria, String direccion, String descripcion, String web,
                                       String instagram, String observaciones, String estado, String notaInterna, Instant revisadaEn,
                                       String revisadaPor, Long comercioId, Instant creadaEn) {}
    public record SolicitudPublicidadDto(Long id, String nombreNegocio, String personaContacto, String email, String telefono,
                                         String tipoInteres, String mensaje, String estado, String notaInterna, Instant revisadaEn,
                                         String revisadaPor, Instant creadaEn) {}

    private final SolicitudComercioRepository comercio;
    private final SolicitudPublicidadRepository publicidad;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminSolicitudService(SolicitudComercioRepository comercio, SolicitudPublicidadRepository publicidad, AuditoriaService auditoria, Clock reloj) {
        this.comercio = comercio;
        this.publicidad = publicidad;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Lista las solicitudes de negocios filtradas por estado y motivo, más recientes primero.
    @Transactional(readOnly = true)
    public Pagina<SolicitudComercioDto> listarComercio(String estado, String motivo, int pagina, int tamano) {
        return Pagina.de(comercio.buscar(ESTADOS.contains(estado) ? estado : "", MOTIVOS.contains(motivo) ? motivo : "", PageRequest.of(pagina, tamano)),
                AdminSolicitudService::convertir);
    }

    // Lista las propuestas publicitarias filtradas por estado.
    @Transactional(readOnly = true)
    public Pagina<SolicitudPublicidadDto> listarPublicidad(String estado, int pagina, int tamano) {
        return Pagina.de(publicidad.buscar(ESTADOS.contains(estado) ? estado : "", PageRequest.of(pagina, tamano)), AdminSolicitudService::convertir);
    }

    @Transactional(readOnly = true)
    public SolicitudComercioDto obtenerComercio(Long id) {
        return convertir(buscarComercio(id));
    }

    // Cambia el estado de una solicitud de negocio y guarda la nota interna.
    @Transactional
    public SolicitudComercioDto revisarComercio(AdministradorAutenticado admin, Long id, String estado, String nota) {
        validarEstado(estado);
        SolicitudComercio s = buscarComercio(id);
        s.setEstado(estado);
        s.setNotaInterna(nota);
        s.setRevisadaEn(reloj.instant());
        s.setRevisadaPor(admin.usuario());
        auditoria.registrar(admin, "REVISAR_SOLICITUD", "SOLICITUD_COMERCIO", id, estado);
        return convertir(s);
    }

    // Cambia el estado de una propuesta publicitaria. No crea anuncios ni cobros.
    @Transactional
    public SolicitudPublicidadDto revisarPublicidad(AdministradorAutenticado admin, Long id, String estado, String nota) {
        validarEstado(estado);
        SolicitudPublicidad s = publicidad.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la solicitud"));
        s.setEstado(estado);
        s.setNotaInterna(nota);
        s.setRevisadaEn(reloj.instant());
        s.setRevisadaPor(admin.usuario());
        auditoria.registrar(admin, "REVISAR_SOLICITUD", "SOLICITUD_PUBLICIDAD", id, estado);
        return convertir(s);
    }

    // Marca como aprobada la solicitud aplicada al crear o editar una ficha, en la misma transacción que el cambio.
    @Transactional
    public void vincularAprobada(AdministradorAutenticado admin, Long solicitudId, Long comercioId) {
        SolicitudComercio s = buscarComercio(solicitudId);
        s.setEstado("APROBADA");
        s.setComercioId(comercioId);
        s.setRevisadaEn(reloj.instant());
        s.setRevisadaPor(admin.usuario());
        auditoria.registrar(admin, "APLICAR_SOLICITUD", "SOLICITUD_COMERCIO", solicitudId, "Ficha #" + comercioId);
    }

    // Tras fusionar fichas, las solicitudes apuntan a la ficha que permanece.
    @Transactional
    public void reasignarComercio(Long origenId, Long destinoId) {
        comercio.reasignarComercio(origenId, destinoId);
    }

    // Recuento de pendientes por bandeja para la portada del panel.
    @Transactional(readOnly = true)
    public Map<String, Long> contarPendientes() {
        return Map.of("comercio", comercio.countByEstado("PENDIENTE"), "publicidad", publicidad.countByEstado("PENDIENTE"));
    }

    private static void validarEstado(String estado) {
        if (!ESTADOS.contains(estado)) throw ErrorNegocio.invalido("Estado no válido");
    }

    private SolicitudComercio buscarComercio(Long id) {
        return comercio.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la solicitud"));
    }

    private static SolicitudComercioDto convertir(SolicitudComercio s) {
        return new SolicitudComercioDto(s.getId(), s.getMotivo(), s.getFichaSlug(), s.getNombreNegocio(), s.getPersonaContacto(), s.getEmail(),
                s.getTelefono(), s.getWhatsapp(), s.getCategoria(), s.getDireccion(), s.getDescripcion(), s.getWeb(), s.getInstagram(),
                s.getObservaciones(), s.getEstado(), s.getNotaInterna(), s.getRevisadaEn(), s.getRevisadaPor(), s.getComercioId(), s.getCreatedAt());
    }

    private static SolicitudPublicidadDto convertir(SolicitudPublicidad s) {
        return new SolicitudPublicidadDto(s.getId(), s.getNombreNegocio(), s.getPersonaContacto(), s.getEmail(), s.getTelefono(), s.getTipoInteres(),
                s.getMensaje(), s.getEstado(), s.getNotaInterna(), s.getRevisadaEn(), s.getRevisadaPor(), s.getCreatedAt());
    }
}
