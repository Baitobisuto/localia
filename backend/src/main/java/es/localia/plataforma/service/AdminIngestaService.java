package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminEventoDtos.EventoAdminDto;
import es.localia.plataforma.dto.AdminEventoDtos.EventoEntradaDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.IngestaDtos.*;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.CandidatoEvento;
import es.localia.plataforma.entity.FuenteEvento;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.List;
import java.util.Set;

// Gestión del registro de fuentes, del historial de ejecuciones y de la bandeja de candidatos desde el panel.
@Service
public class AdminIngestaService {
    private static final Set<String> ESTADOS = Set.of("PENDIENTE", "APROBADO", "RECHAZADO", "DUPLICADO", "CADUCADO");
    private final FuenteEventoRepository fuentes;
    private final EjecucionIngestaRepository ejecuciones;
    private final CandidatoEventoRepository candidatos;
    private final MunicipioRepository municipios;
    private final IngestaService ingesta;
    private final AdminEventoService eventos;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminIngestaService(FuenteEventoRepository fuentes, EjecucionIngestaRepository ejecuciones, CandidatoEventoRepository candidatos,
                               MunicipioRepository municipios, IngestaService ingesta, AdminEventoService eventos, AuditoriaService auditoria, Clock reloj) {
        this.fuentes = fuentes;
        this.ejecuciones = ejecuciones;
        this.candidatos = candidatos;
        this.municipios = municipios;
        this.ingesta = ingesta;
        this.eventos = eventos;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<FuenteAdminDto> listarFuentes() {
        return fuentes.findAllByOrderByNombreAsc().stream().map(AdminIngestaService::convertir).toList();
    }

    // Registra una fuente nueva (sin ingesta hasta que se habilite expresamente si así se indica).
    @Transactional
    public FuenteAdminDto crearFuente(AdministradorAutenticado admin, FuenteEntradaDto d) {
        FuenteEvento f = new FuenteEvento();
        copiar(f, d);
        f = fuentes.save(f);
        auditoria.registrar(admin, "CREAR_FUENTE_EVENTOS", "FUENTE_EVENTO", f.getId(), f.getNombre() + " " + f.getUrl());
        return convertir(f);
    }

    // Edita una fuente. Habilitar la ingesta o la publicación automática queda auditado de forma explícita.
    @Transactional
    public FuenteAdminDto actualizarFuente(AdministradorAutenticado admin, Long id, FuenteEntradaDto d) {
        FuenteEvento f = fuentes.findConMunicipioById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la fuente"));
        boolean ingestaAntes = f.isIngestaHabilitada(), publicacionAntes = f.isPublicacionAutomatica();
        copiar(f, d);
        auditoria.registrar(admin, "EDITAR_FUENTE_EVENTOS", "FUENTE_EVENTO", id, f.getNombre()
                + (ingestaAntes != f.isIngestaHabilitada() ? " · ingesta " + (f.isIngestaHabilitada() ? "habilitada" : "deshabilitada") : "")
                + (publicacionAntes != f.isPublicacionAutomatica() ? " · publicación automática " + (f.isPublicacionAutomatica() ? "permitida" : "retirada") : ""));
        return convertir(f);
    }

    // Copia y valida las reglas de coherencia (las mismas que las restricciones de la base de datos).
    private void copiar(FuenteEvento f, FuenteEntradaDto d) {
        if (!d.estrategia().matches("MANUAL|HTML") && d.urlFeed() == null) throw ErrorNegocio.invalido("Esta estrategia necesita la URL del feed o la API");
        if (d.ingestaHabilitada() && (!d.activa() || d.estrategia().equals("MANUAL"))) throw ErrorNegocio.invalido("Solo una fuente activa y no manual puede tener ingesta");
        if (d.publicacionAutomatica() && !(d.ingestaHabilitada() && d.verificada() && d.confianza().equals("ALTA"))) {
            throw ErrorNegocio.invalido("La publicación automática exige ingesta habilitada, fuente verificada y confianza alta");
        }
        f.setMunicipio(d.municipioId() == null ? null : municipios.findById(d.municipioId()).orElseThrow(() -> ErrorNegocio.invalido("El municipio no existe")));
        f.setNombre(d.nombre());
        f.setTipo(d.tipo());
        f.setGrupo(d.grupo());
        f.setUrl(d.url());
        f.setEstrategia(d.estrategia());
        f.setUrlFeed(d.urlFeed());
        f.setFrecuencia(d.frecuencia());
        f.setConfianza(d.confianza());
        f.setRestricciones(d.restricciones());
        f.setEvidencia(d.evidencia());
        f.setVerificada(d.verificada());
        f.setFechaRevision(d.fechaRevision());
        f.setActiva(d.activa());
        f.setIngestaHabilitada(d.ingestaHabilitada());
        f.setPublicacionAutomatica(d.publicacionAutomatica());
    }

    // Ejecuta ahora una fuente desde el panel (misma ruta y protecciones que la ingesta programada).
    public ResultadoEjecucionDto ejecutarAhora(AdministradorAutenticado admin, Long id) {
        ResultadoEjecucionDto r = ingesta.ejecutar(id, "admin:" + admin.usuario());
        auditoria.registrar(admin, "EJECUTAR_INGESTA", "FUENTE_EVENTO", id, r.estado() + " · " + r.nuevos() + " nuevos");
        return r;
    }

    @Transactional(readOnly = true)
    public Pagina<EjecucionDto> listarEjecuciones(int pagina, int tamano) {
        return Pagina.de(ejecuciones.findAllByOrderByIniciadaEnDesc(PageRequest.of(pagina, tamano)), e -> new EjecucionDto(e.getId(), e.getFuente().getId(),
                e.getFuente().getNombre(), e.getIniciadaPor(), e.getIniciadaEn(), e.getFinalizadaEn(), e.getEstado(), e.getRecibidos(), e.getNuevos(),
                e.getDuplicados(), e.getDescartados(), e.getPublicados(), e.getError()));
    }

    @Transactional(readOnly = true)
    public Pagina<CandidatoDto> listarCandidatos(String estado, String origen, int pagina, int tamano) {
        return Pagina.de(candidatos.buscar(ESTADOS.contains(estado) ? estado : "", origen.matches("INGESTA|PUBLICO") ? origen : "",
                PageRequest.of(pagina, tamano)), AdminIngestaService::convertir);
    }

    // Rechaza, marca como duplicado o devuelve a pendiente un candidato.
    @Transactional
    public CandidatoDto revisar(AdministradorAutenticado admin, Long id, RevisionCandidatoDto d) {
        CandidatoEvento c = buscar(id);
        if ("APROBADO".equals(c.getEstado())) throw ErrorNegocio.conflicto("El candidato ya se convirtió en evento");
        c.setEstado(d.estado());
        c.setMotivoRevision(d.motivo());
        if ("DUPLICADO".equals(d.estado())) c.setEventoId(d.eventoId());
        c.setRevisadoEn(reloj.instant());
        c.setRevisadoPor(admin.usuario());
        auditoria.registrar(admin, "REVISAR_CANDIDATO", "CANDIDATO_EVENTO", id, d.estado() + (d.motivo() == null ? "" : ": " + d.motivo()));
        return convertir(c);
    }

    // Convierte el candidato en un evento BORRADOR para completarlo y publicarlo a mano (nunca se publica aquí).
    @Transactional
    public EventoAdminDto aprobar(AdministradorAutenticado admin, Long id, AprobacionCandidatoDto d) {
        CandidatoEvento c = buscar(id);
        if (!"PENDIENTE".equals(c.getEstado())) throw ErrorNegocio.conflicto("Solo se aprueban candidatos pendientes");
        if (c.getFechaInicio() == null) throw ErrorNegocio.invalido("El candidato no tiene fecha: créalo a mano desde la agenda tras comprobar el enlace original");
        EventoEntradaDto base = ingesta.entradaEvento(c, d.categoriaId(), c.getFuente());
        EventoEntradaDto entrada = new EventoEntradaDto(d.municipioId(), d.categoriaId(), base.titulo(), null, null, null, base.fechaInicio(), base.horaInicio(),
                base.fechaFin(), base.horaFin(), base.lugar(), base.direccion(), null, null, base.gratuito(), base.precio(), base.organizador(),
                base.urlInformacion(), null, null, null, null, base.fuenteNombre(), base.fuenteUrl(), base.fechaConsulta(), false);
        EventoAdminDto evento = eventos.crear(admin, entrada, "PUBLICO".equals(c.getOrigen()) ? "SOLICITUD" : "INGESTA");
        c.setEstado("APROBADO");
        c.setEventoId(evento.id());
        c.setRevisadoEn(reloj.instant());
        c.setRevisadoPor(admin.usuario());
        auditoria.registrar(admin, "APROBAR_CANDIDATO", "CANDIDATO_EVENTO", id, "Borrador de evento #" + evento.id());
        return evento;
    }

    private CandidatoEvento buscar(Long id) {
        return candidatos.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el candidato"));
    }

    private static FuenteAdminDto convertir(FuenteEvento f) {
        return new FuenteAdminDto(f.getId(), f.getNombre(), f.getMunicipio() == null ? null : f.getMunicipio().getId(),
                f.getMunicipio() == null ? null : f.getMunicipio().getNombre(), f.getTipo(), f.getGrupo(), f.getUrl(), f.getEstrategia(), f.getUrlFeed(),
                f.getFrecuencia(), f.getConfianza(), f.getRestricciones(), f.getEvidencia(), f.isVerificada(), f.getFechaRevision(), f.isActiva(),
                f.isIngestaHabilitada(), f.isPublicacionAutomatica(), f.getUltimaEjecucion(), f.getUltimoResultado(), f.getErroresConsecutivos());
    }

    private static CandidatoDto convertir(CandidatoEvento c) {
        return new CandidatoDto(c.getId(), c.getOrigen(), c.getFuente() == null ? null : c.getFuente().getId(), c.getFuente() == null ? null : c.getFuente().getNombre(),
                c.getTitulo(), c.getDescripcion(), c.getMunicipio() == null ? null : c.getMunicipio().getId(), c.getMunicipio() == null ? null : c.getMunicipio().getNombre(),
                c.getFechaInicio(), c.getHoraInicio(), c.getFechaFin(), c.getHoraFin(), c.getLugar(), c.getDireccion(), c.getGratuito(), c.getPrecio(),
                c.getOrganizador(), c.getUrlOriginal(), c.getEstadoEvento(), c.getCalidad(), c.getAvisos(), c.getEstado(), c.getMotivoRevision(),
                c.getEventoId(), c.getContactoNombre(), c.getContactoEmail(), c.getRecibidoEn(), c.getRevisadoEn(), c.getRevisadoPor());
    }
}
