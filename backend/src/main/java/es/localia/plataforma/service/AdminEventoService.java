package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminEventoDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.EventoDtos.CategoriaEventoDto;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.CategoriaEvento;
import es.localia.plataforma.entity.Evento;
import es.localia.plataforma.entity.Municipio;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.CategoriaEventoRepository;
import es.localia.plataforma.repository.EventoRepository;
import es.localia.plataforma.repository.MunicipioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

// Gestión de la agenda en el panel: borradores, publicación con fuente, cancelaciones, reprogramaciones, duplicado y papelera.
@Service
public class AdminEventoService {
    private static final Set<String> ESTADOS_LISTADO = Set.of("TODOS", "PROXIMOS", "PASADOS", "BORRADORES", "PUBLICADOS", "PAPELERA");
    private final EventoRepository eventos;
    private final MunicipioRepository municipios;
    private final CategoriaEventoRepository categorias;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminEventoService(EventoRepository eventos, MunicipioRepository municipios, CategoriaEventoRepository categorias,
                              AuditoriaService auditoria, Clock reloj) {
        this.eventos = eventos;
        this.municipios = municipios;
        this.categorias = categorias;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Listado del panel ordenado por fecha de inicio (los próximos primero).
    @Transactional(readOnly = true)
    public Pagina<EventoFilaDto> listar(String buscar, Long municipioId, String estado, int pagina, int tamano) {
        String filtro = ESTADOS_LISTADO.contains(estado) ? estado : "TODOS";
        var orden = org.springframework.data.domain.Sort.by(filtro.equals("PASADOS") ? org.springframework.data.domain.Sort.Direction.DESC
                : org.springframework.data.domain.Sort.Direction.ASC, "fechaInicio").and(org.springframework.data.domain.Sort.by("id"));
        var resultado = eventos.buscarAdmin(buscar == null ? "" : buscar.strip(), municipioId == null ? 0 : municipioId, filtro, reloj.instant(),
                PageRequest.of(pagina, tamano, orden));
        return Pagina.de(resultado, e -> new EventoFilaDto(e.getId(), e.getTitulo(), e.getSlug(), e.getMunicipio().getNombre(), e.getMunicipio().getSlug(),
                e.getCategoria().getNombre(), e.getFechaInicio(), e.getHoraInicio(), e.getEstadoPublicacion(), e.getEstadoEvento(),
                e.getFinEfectivo().isBefore(reloj.instant()), e.getFuenteUrl() != null, e.getOrigen(), e.getEliminadoEn()));
    }

    @Transactional(readOnly = true)
    public EventoAdminDto obtener(Long id) { return convertir(buscar(id)); }

    // Todas las categorías (también inactivas) para los formularios del panel.
    @Transactional(readOnly = true)
    public List<CategoriaEventoDto> categorias() {
        return categorias.findAllByOrderByOrdenAscNombreAsc().stream().map(c -> new CategoriaEventoDto(c.getId(), c.getNombre(), c.getSlug())).toList();
    }

    // Crea un evento como borrador; se publica después de forma explícita.
    @Transactional
    public EventoAdminDto crear(AdministradorAutenticado admin, EventoEntradaDto d) {
        return crear(admin, d, "MANUAL");
    }

    // Crea un borrador indicando su origen (MANUAL, INGESTA o SOLICITUD).
    @Transactional
    public EventoAdminDto crear(AdministradorAutenticado admin, EventoEntradaDto d, String origen) {
        Municipio municipio = buscarMunicipio(d.municipioId());
        String slug = slugDisponible(municipio, d.slug() != null ? d.slug() : slugConAnio(d.titulo(), d.fechaInicio()), null);
        Evento e = new Evento(municipio, buscarCategoria(d.categoriaId()), d.titulo(), slug, d.fechaInicio(), origen);
        copiar(e, d);
        e.setCreadoPor(admin.usuario());
        e = eventos.save(e);
        auditoria.registrar(admin, "CREAR_EVENTO", "EVENTO", e.getId(), e.getTitulo() + " (" + origen + ")");
        return convertir(e);
    }

    // Publicación automática desde la ingesta (solo si la política global y la fuente lo permiten). Queda auditada a nombre
    // de la credencial que ejecutó la ingesta y conserva origen INGESTA para poder revisarla después.
    @Transactional
    public Long crearPublicadoDesdeIngesta(EventoEntradaDto d, String credencial) {
        Municipio municipio = buscarMunicipio(d.municipioId());
        Evento e = new Evento(municipio, buscarCategoria(d.categoriaId()), d.titulo(), slugDisponible(municipio, slugConAnio(d.titulo(), d.fechaInicio()), null),
                d.fechaInicio(), "INGESTA");
        copiar(e, d);
        exigirFuente(e);
        e.setCreadoPor(credencial);
        e.setEstadoPublicacion("PUBLICADO");
        e.setPublicadoEn(reloj.instant());
        e = eventos.save(e);
        auditoria.registrarComo(null, credencial, "PUBLICAR_EVENTO_AUTOMATICO", "EVENTO", e.getId(), e.getTitulo());
        activarSiSoloCarreras(municipio, null, credencial);
        return e.getId();
    }

    // Un municipio solo de carreras (ámbito CARRERAS) no tiene guía ni agenda propias: al publicar su primer evento se activa,
    // para que la carrera aparezca sola en /carreras, sus landings y el sitemap. Queda auditado. Los municipios de la guía
    // nunca se activan aquí (su activación cambia la guía y se decide a mano).
    private void activarSiSoloCarreras(Municipio m, Long administradorId, String usuario) {
        if (m.isActivo() || m.esDeLaGuia()) return;
        m.setActivo(true);
        auditoria.registrarComo(administradorId, usuario, "ACTIVAR_MUNICIPIO_CARRERAS", "MUNICIPIO", m.getId(), m.getNombre());
    }

    // Actualiza los datos; si el evento está publicado, se vuelven a exigir fuente y fecha de consulta.
    @Transactional
    public EventoAdminDto actualizar(AdministradorAutenticado admin, Long id, EventoEntradaDto d) {
        Evento e = buscarActivo(id);
        Municipio municipio = buscarMunicipio(d.municipioId());
        String slug = d.slug() != null ? d.slug() : e.getSlug();
        if (!municipio.getId().equals(e.getMunicipio().getId()) || !slug.equals(e.getSlug())) {
            if ("PUBLICADO".equals(e.getEstadoPublicacion())) throw ErrorNegocio.conflicto("Despublica el evento antes de cambiar su URL (municipio o slug)");
            e.setSlug(slugDisponible(municipio, slug, id));
            e.setMunicipio(municipio);
        }
        e.setCategoria(buscarCategoria(d.categoriaId()));
        e.setTitulo(d.titulo());
        e.setFechaInicio(d.fechaInicio());
        copiar(e, d);
        if ("PUBLICADO".equals(e.getEstadoPublicacion())) exigirFuente(e);
        auditoria.registrar(admin, "EDITAR_EVENTO", "EVENTO", id, e.getTitulo());
        return convertir(e);
    }

    // Copia los campos editables, valida fechas y recalcula el fin efectivo.
    private void copiar(Evento e, EventoEntradaDto d) {
        validarFechas(d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin());
        if ((d.latitud() == null) != (d.longitud() == null)) throw ErrorNegocio.invalido("Indica latitud y longitud juntas, o ninguna");
        if (d.imagenUrl() != null && d.imagenCredito() == null) throw ErrorNegocio.invalido("Una imagen necesita su crédito y derechos de uso");
        e.setResumen(d.resumen());
        e.setDescripcion(d.descripcion());
        e.setHoraInicio(d.horaInicio());
        e.setFechaFin(d.fechaFin());
        e.setHoraFin(d.horaFin());
        e.setFinEfectivo(CalendarioEventos.finEfectivo(d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin()));
        e.setLugar(d.lugar());
        e.setDireccion(d.direccion());
        e.setLatitud(d.latitud());
        e.setLongitud(d.longitud());
        e.setGratuito(d.gratuito());
        e.setPrecio(Boolean.TRUE.equals(d.gratuito()) ? null : d.precio());
        e.setOrganizador(d.organizador());
        e.setUrlInformacion(d.urlInformacion());
        e.setUrlEntradas(d.urlEntradas());
        e.setImagenUrl(d.imagenUrl());
        e.setImagenCredito(d.imagenUrl() == null ? null : d.imagenCredito());
        e.setAccesibilidad(d.accesibilidad());
        e.setFuenteNombre(d.fuenteNombre());
        e.setFuenteUrl(d.fuenteUrl());
        e.setFechaConsulta(d.fechaConsulta());
        e.setDestacado(d.destacado());
    }

    // Fechas coherentes: fin no anterior al inicio, hora de fin solo con hora de inicio y duración máxima de un año.
    static void validarFechas(LocalDate fechaInicio, java.time.LocalTime horaInicio, LocalDate fechaFin, java.time.LocalTime horaFin) {
        if (fechaFin != null && fechaFin.isBefore(fechaInicio)) throw ErrorNegocio.invalido("La fecha de fin es anterior a la de inicio");
        if (fechaFin != null && fechaFin.isAfter(fechaInicio.plusDays(366))) throw ErrorNegocio.invalido("Un evento no puede durar más de un año");
        if (horaFin != null && horaInicio == null) throw ErrorNegocio.invalido("Indica la hora de inicio si conoces la de fin");
        if (fechaFin != null && fechaFin.equals(fechaInicio) && horaFin != null && !horaFin.isAfter(horaInicio)) {
            throw ErrorNegocio.invalido("La hora de fin debe ser posterior a la de inicio");
        }
    }

    // Publica un borrador: exige fuente y fecha de consulta, y que el evento no haya terminado.
    @Transactional
    public EventoAdminDto publicar(AdministradorAutenticado admin, Long id) {
        Evento e = buscarActivo(id);
        exigirFuente(e);
        if (e.getFinEfectivo().isBefore(reloj.instant())) throw ErrorNegocio.conflicto("El evento ya ha terminado: no se publica");
        e.setEstadoPublicacion("PUBLICADO");
        e.setPublicadoEn(reloj.instant());
        e.setActualizadoPor(admin.usuario());
        auditoria.registrar(admin, "PUBLICAR_EVENTO", "EVENTO", id, e.getTitulo());
        activarSiSoloCarreras(e.getMunicipio(), admin.id(), admin.usuario());
        return convertir(e);
    }

    // Retira un evento de la web (vuelve a borrador) o lo archiva.
    @Transactional
    public EventoAdminDto despublicar(AdministradorAutenticado admin, Long id, boolean archivar) {
        Evento e = buscar(id);
        e.setEstadoPublicacion(archivar ? "ARCHIVADO" : "BORRADOR");
        e.setActualizadoPor(admin.usuario());
        auditoria.registrar(admin, archivar ? "ARCHIVAR_EVENTO" : "DESPUBLICAR_EVENTO", "EVENTO", id, e.getTitulo());
        return convertir(e);
    }

    // Cambia el estado del evento. Cancelado o aplazado sigue publicado con su aviso; reprogramado guarda la fecha anterior.
    @Transactional
    public EventoAdminDto cambiarEstado(AdministradorAutenticado admin, Long id, CambioEstadoDto d) {
        Evento e = buscarActivo(id);
        if ("REPROGRAMADO".equals(d.estado())) {
            if (d.fechaInicio() == null) throw ErrorNegocio.invalido("Indica la nueva fecha de inicio");
            if (d.fechaInicio().equals(e.getFechaInicio()) && java.util.Objects.equals(d.horaInicio(), e.getHoraInicio())) {
                throw ErrorNegocio.invalido("La nueva fecha coincide con la actual");
            }
            validarFechas(d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin());
            e.setFechaInicioAnterior(e.getFechaInicio());
            e.setFechaInicio(d.fechaInicio());
            e.setHoraInicio(d.horaInicio());
            e.setFechaFin(d.fechaFin());
            e.setHoraFin(d.horaFin());
            e.setFinEfectivo(CalendarioEventos.finEfectivo(d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin()));
        } else if ("PROGRAMADO".equals(d.estado())) {
            e.setFechaInicioAnterior(null);
        }
        e.setEstadoEvento(d.estado());
        e.setNotaEstado(d.nota());
        e.setActualizadoPor(admin.usuario());
        auditoria.registrar(admin, "ESTADO_EVENTO", "EVENTO", id, d.estado() + (d.nota() == null ? "" : ": " + d.nota()));
        return convertir(e);
    }

    // Copia como borrador (útil para ediciones anuales); la fecha se cambia antes de publicar.
    @Transactional
    public EventoAdminDto duplicar(AdministradorAutenticado admin, Long id) {
        Evento o = buscar(id);
        String base = o.getSlug().length() > 170 ? o.getSlug().substring(0, 170).replaceAll("-+$", "") : o.getSlug();
        Evento c = new Evento(o.getMunicipio(), o.getCategoria(), o.getTitulo(), slugDisponible(o.getMunicipio(), base + "-copia", null), o.getFechaInicio(), "MANUAL");
        c.setResumen(o.getResumen());
        c.setDescripcion(o.getDescripcion());
        c.setHoraInicio(o.getHoraInicio());
        c.setFechaFin(o.getFechaFin());
        c.setHoraFin(o.getHoraFin());
        c.setFinEfectivo(o.getFinEfectivo());
        c.setLugar(o.getLugar());
        c.setDireccion(o.getDireccion());
        c.setLatitud(o.getLatitud());
        c.setLongitud(o.getLongitud());
        c.setGratuito(o.getGratuito());
        c.setPrecio(o.getPrecio());
        c.setOrganizador(o.getOrganizador());
        c.setUrlInformacion(o.getUrlInformacion());
        c.setUrlEntradas(o.getUrlEntradas());
        c.setAccesibilidad(o.getAccesibilidad());
        c.setCreadoPor(admin.usuario());
        c = eventos.save(c);
        auditoria.registrar(admin, "DUPLICAR_EVENTO", "EVENTO", c.getId(), "Copia de #" + id);
        return convertir(c);
    }

    // Papelera: deja de publicarse y se conserva.
    @Transactional
    public void eliminar(AdministradorAutenticado admin, Long id) {
        Evento e = buscar(id);
        if (e.getEliminadoEn() != null) return;
        if ("PUBLICADO".equals(e.getEstadoPublicacion())) e.setEstadoPublicacion("BORRADOR");
        e.setEliminadoEn(reloj.instant());
        auditoria.registrar(admin, "PAPELERA_EVENTO", "EVENTO", id, e.getTitulo());
    }

    // Recupera de la papelera como borrador.
    @Transactional
    public EventoAdminDto restaurar(AdministradorAutenticado admin, Long id) {
        Evento e = buscar(id);
        e.setEliminadoEn(null);
        auditoria.registrar(admin, "RESTAURAR_EVENTO", "EVENTO", id, e.getTitulo());
        return convertir(e);
    }

    private static void exigirFuente(Evento e) {
        if (e.getFuenteUrl() == null || e.getFechaConsulta() == null) {
            throw ErrorNegocio.invalido("Para publicar indica la URL de la fuente y la fecha en que la consultaste");
        }
    }

    // Slug con el año del evento (p. ej. «fiestas-patronales-2027») salvo que el título ya lo incluya.
    static String slugConAnio(String titulo, LocalDate fecha) {
        String base = Slugs.generar(titulo, 170);
        String anio = String.valueOf(fecha.getYear());
        return base.matches(".*(^|-)" + anio + "(-|$).*") ? base : base + "-" + anio;
    }

    private String slugDisponible(Municipio municipio, String propuesto, Long propioId) {
        String base = Slugs.esValido(propuesto, 180) ? propuesto : Slugs.generar(propuesto, 175);
        if (base.isEmpty()) throw ErrorNegocio.invalido("No se ha podido generar un slug a partir del título");
        String candidato = base;
        for (int n = 2; propioId == null ? eventos.existsByMunicipioIdAndSlug(municipio.getId(), candidato)
                : eventos.existsByMunicipioIdAndSlugAndIdNot(municipio.getId(), candidato, propioId); n++) {
            if (n > 50) throw ErrorNegocio.conflicto("No hay un slug libre; indica uno manualmente");
            candidato = (base.length() > 175 ? base.substring(0, 175) : base) + "-" + n;
        }
        return candidato;
    }

    private Evento buscar(Long id) {
        return eventos.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el evento"));
    }

    private Evento buscarActivo(Long id) {
        Evento e = buscar(id);
        if (e.getEliminadoEn() != null) throw ErrorNegocio.conflicto("Restaura el evento de la papelera antes de modificarlo");
        return e;
    }

    private Municipio buscarMunicipio(Long id) {
        return municipios.findById(id).orElseThrow(() -> ErrorNegocio.invalido("El municipio indicado no existe"));
    }

    private CategoriaEvento buscarCategoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> ErrorNegocio.invalido("La categoría indicada no existe"));
    }

    private EventoAdminDto convertir(Evento e) {
        return new EventoAdminDto(e.getId(), new ReferenciaDto(e.getMunicipio().getId(), e.getMunicipio().getNombre(), e.getMunicipio().getSlug()),
                new ReferenciaDto(e.getCategoria().getId(), e.getCategoria().getNombre(), e.getCategoria().getSlug()), e.getTitulo(), e.getSlug(),
                e.getResumen(), e.getDescripcion(), e.getFechaInicio(), e.getHoraInicio(), e.getFechaFin(), e.getHoraFin(), e.getFinEfectivo(),
                e.getFinEfectivo().isBefore(reloj.instant()), e.getLugar(), e.getDireccion(), e.getLatitud(), e.getLongitud(), e.getGratuito(),
                e.getPrecio(), e.getOrganizador(), e.getUrlInformacion(), e.getUrlEntradas(), e.getImagenUrl(), e.getImagenCredito(),
                e.getAccesibilidad(), e.getEstadoPublicacion(), e.getEstadoEvento(), e.getFechaInicioAnterior(), e.getNotaEstado(),
                e.getFuenteNombre(), e.getFuenteUrl(), e.getFechaConsulta(), e.getOrigen(), e.isDestacado(), e.getEliminadoEn(),
                e.getCreadoPor(), e.getActualizadoPor(), e.getPublicadoEn(), e.getCreatedAt(), e.getUpdatedAt(),
                "/" + e.getMunicipio().getSlug() + "/agenda/" + e.getSlug());
    }
}
