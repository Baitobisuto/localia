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
import es.localia.plataforma.entity.EjecucionIngesta;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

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
    private final AdministradorRepository administradores;
    private final CategoriaEventoRepository categorias;
    private final TransactionTemplate transaccion;

    // Límites de las operaciones masivas y del indicador de fuentes improductivas.
    static final int MAXIMO_MASIVO = 100;
    static final int MAXIMO_APROBACION_MASIVA = 25;
    static final int EJECUCIONES_RECIENTES = 5;
    static final int MINIMO_PARA_IMPRODUCTIVA = 3;
    static final int MAXIMO_RECLASIFICACION = 500;

    public AdminIngestaService(FuenteEventoRepository fuentes, EjecucionIngestaRepository ejecuciones, CandidatoEventoRepository candidatos,
                               MunicipioRepository municipios, IngestaService ingesta, AdminEventoService eventos, AuditoriaService auditoria, Clock reloj,
                               AdministradorRepository administradores, CategoriaEventoRepository categorias, PlatformTransactionManager transacciones) {
        this.fuentes = fuentes;
        this.ejecuciones = ejecuciones;
        this.candidatos = candidatos;
        this.municipios = municipios;
        this.ingesta = ingesta;
        this.eventos = eventos;
        this.auditoria = auditoria;
        this.reloj = reloj;
        this.administradores = administradores;
        this.categorias = categorias;
        this.transaccion = new TransactionTemplate(transacciones);
    }

    // Todas las fuentes (contrato original, sin paginar: son pocas), enriquecidas con estado de ingesta, salud y totales.
    @Transactional(readOnly = true)
    public List<FuenteAdminDto> listarFuentes() {
        return enriquecer(fuentes.findAllByOrderByNombreAsc());
    }

    // Listado paginado con búsqueda y filtros. Los totales de la página se calculan con 3 consultas agrupadas (sin N+1).
    @Transactional(readOnly = true)
    public Pagina<FuenteAdminDto> buscarFuentes(String texto, Long municipioId, String estrategia, String confianza, String verificada,
                                                String ingesta, String resultado, int pagina, int tamano) {
        var page = fuentes.buscar(patron(texto), municipioId == null ? -1 : municipioId, estrategia.matches("ICAL|API_WORDPRESS_EVENTOS|RSS|HTML|MANUAL") ? estrategia : "",
                confianza.matches("ALTA|MEDIA|BAJA") ? confianza : "", verificada.matches("true|false") ? verificada : "",
                ingesta.matches("true|false") ? ingesta : "", resultado.matches("OK|SIN_CANDIDATOS|ERROR|NUNCA") ? resultado : "",
                PageRequest.of(pagina, tamano));
        List<FuenteAdminDto> filas = enriquecer(page.getContent());
        return new Pagina<>(filas, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    // Ficha de una fuente con la primera página de su historial.
    @Transactional(readOnly = true)
    public FuenteDetalleDto detalleFuente(Long id, int tamano) {
        FuenteEvento f = fuentes.findConMunicipioById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la fuente"));
        return new FuenteDetalleDto(enriquecer(List.of(f)).get(0), ejecucionesDeFuente(id, 0, tamano));
    }

    // Historial paginado de ejecuciones de una fuente.
    @Transactional(readOnly = true)
    public Pagina<EjecucionDto> ejecucionesDeFuente(Long id, int pagina, int tamano) {
        FuenteEvento f = fuentes.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la fuente"));
        var page = ejecuciones.findByFuenteIdOrderByIniciadaEnDesc(id, PageRequest.of(pagina, tamano));
        Map<String, String> nombres = nombresAdministradores(page.getContent());
        return Pagina.de(page, e -> convertir(e, f.getNombre(), nombres));
    }

    // Registra una fuente nueva (sin ingesta hasta que se habilite expresamente si así se indica).
    @Transactional
    public FuenteAdminDto crearFuente(AdministradorAutenticado admin, FuenteEntradaDto d) {
        FuenteEvento f = new FuenteEvento();
        copiar(f, d);
        if (f.isIngestaHabilitada()) exigirHabilitable(f);
        f = fuentes.save(f);
        auditoria.registrar(admin, "CREAR_FUENTE_EVENTOS", "FUENTE_EVENTO", f.getId(), f.getNombre() + " " + f.getUrl());
        return enriquecer(List.of(f)).get(0);
    }

    // Edita una fuente. Habilitar la ingesta exige las mismas condiciones que la operación masiva (activa, no manual,
    // verificada y sin riesgo de seguridad anotado); habilitarla o permitir la publicación automática queda auditado.
    @Transactional
    public FuenteAdminDto actualizarFuente(AdministradorAutenticado admin, Long id, FuenteEntradaDto d) {
        FuenteEvento f = fuentes.findConMunicipioById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la fuente"));
        boolean ingestaAntes = f.isIngestaHabilitada(), publicacionAntes = f.isPublicacionAutomatica();
        copiar(f, d);
        if (!ingestaAntes && f.isIngestaHabilitada()) exigirHabilitable(f);
        auditoria.registrar(admin, "EDITAR_FUENTE_EVENTOS", "FUENTE_EVENTO", id, f.getNombre()
                + (ingestaAntes != f.isIngestaHabilitada() ? " · ingesta " + (f.isIngestaHabilitada() ? "habilitada" : "deshabilitada") : "")
                + (publicacionAntes != f.isPublicacionAutomatica() ? " · publicación automática " + (f.isPublicacionAutomatica() ? "permitida" : "retirada") : ""));
        return enriquecer(List.of(f)).get(0);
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

    private static void exigirHabilitable(FuenteEvento f) {
        String bloqueo = bloqueoHabilitacion(f);
        if (bloqueo != null) throw ErrorNegocio.invalido(bloqueo);
    }

    // Motivo por el que no se puede habilitar la ingesta de una fuente (null si se puede). Regla única para la edición
    // individual y la masiva: activa, estrategia automática con su URL, verificada y sin riesgo de seguridad anotado.
    static String bloqueoHabilitacion(FuenteEvento f) {
        if (!f.isActiva()) return "La fuente está inactiva";
        if ("MANUAL".equals(f.getEstrategia())) return "Fuente de revisión manual: no admite ingesta automática";
        if (!"HTML".equals(f.getEstrategia()) && f.getUrlFeed() == null) return "Falta la URL del feed o de la API";
        if (!f.isVerificada()) return "Fuente sin verificar: comprueba su acceso y condiciones antes de habilitarla";
        if (riesgoSeguridad(f)) return "Tiene un riesgo de seguridad anotado (spam, posible compromiso o TLS): resuélvelo y actualiza las restricciones antes de habilitarla";
        return null;
    }

    // Riesgo de seguridad anotado por el investigador: marca «RIESGO» en restricciones o menciones de compromiso o TLS.
    static boolean riesgoSeguridad(FuenteEvento f) {
        String r = Objects.toString(f.getRestricciones(), "");
        String todo = (r + " " + Objects.toString(f.getEvidencia(), "")).toLowerCase(Locale.ROOT);
        return r.contains("RIESGO") || todo.contains("comprometid") || todo.contains("certificado tls");
    }

    // Habilita o deshabilita la ingesta o cambia la frecuencia de una lista de fuentes. Cada fuente se valida con la regla
    // de la edición individual; las que no la cumplen se informan y no se cambian. Cada cambio queda auditado por fuente.
    @Transactional
    public ResultadoMasivoDto operacionMasivaFuentes(AdministradorAutenticado admin, OperacionMasivaFuentesDto d) {
        if ("CAMBIAR_FRECUENCIA".equals(d.accion()) && d.frecuencia() == null) throw ErrorNegocio.invalido("Indica la nueva frecuencia");
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(d.ids()));
        Map<Long, FuenteEvento> porId = new HashMap<>();
        fuentes.findByIdIn(ids).forEach(f -> porId.put(f.getId(), f));
        List<ResultadoElementoDto> resultados = new ArrayList<>();
        for (Long id : ids) {
            FuenteEvento f = porId.get(id);
            if (f == null) { resultados.add(new ResultadoElementoDto(id, false, "No existe", null)); continue; }
            String mensaje = switch (d.accion()) {
                case "HABILITAR_INGESTA" -> {
                    if (f.isIngestaHabilitada()) yield "Ya tenía la ingesta habilitada";
                    String bloqueo = bloqueoHabilitacion(f);
                    if (bloqueo != null) { resultados.add(new ResultadoElementoDto(id, false, bloqueo, null)); yield null; }
                    f.setIngestaHabilitada(true);
                    auditoria.registrar(admin, "EDITAR_FUENTE_EVENTOS", "FUENTE_EVENTO", id, f.getNombre() + " · ingesta habilitada (operación masiva)");
                    yield "Ingesta habilitada";
                }
                case "DESHABILITAR_INGESTA" -> {
                    if (!f.isIngestaHabilitada()) yield "Ya tenía la ingesta deshabilitada";
                    f.setIngestaHabilitada(false);
                    boolean publicacion = f.isPublicacionAutomatica();
                    f.setPublicacionAutomatica(false); // CHECK de V16: sin ingesta no puede haber publicación automática
                    auditoria.registrar(admin, "EDITAR_FUENTE_EVENTOS", "FUENTE_EVENTO", id, f.getNombre() + " · ingesta deshabilitada (operación masiva)"
                            + (publicacion ? " · publicación automática retirada" : ""));
                    yield "Ingesta deshabilitada";
                }
                default -> {
                    if (d.frecuencia().equals(f.getFrecuencia())) yield "Ya tenía esa frecuencia";
                    String antes = f.getFrecuencia();
                    f.setFrecuencia(d.frecuencia());
                    auditoria.registrar(admin, "EDITAR_FUENTE_EVENTOS", "FUENTE_EVENTO", id, f.getNombre() + " · frecuencia " + antes + " → " + d.frecuencia() + " (operación masiva)");
                    yield "Frecuencia cambiada";
                }
            };
            if (mensaje != null) resultados.add(new ResultadoElementoDto(id, true, mensaje, null));
        }
        return resumen(ids.size(), resultados);
    }

    // Ejecuta ahora una fuente desde el panel (misma ruta y protecciones que la ingesta programada).
    public ResultadoEjecucionDto ejecutarAhora(AdministradorAutenticado admin, Long id) {
        ResultadoEjecucionDto r = ingesta.ejecutar(id, "admin:" + admin.usuario());
        auditoria.registrar(admin, "EJECUTAR_INGESTA", "FUENTE_EVENTO", id, r.estado() + " · " + r.nuevos() + " candidatos nuevos");
        return r;
    }

    // Historial global de ejecuciones, opcionalmente de una fuente, con el origen en forma legible.
    @Transactional(readOnly = true)
    public Pagina<EjecucionDto> listarEjecuciones(Long fuenteId, int pagina, int tamano) {
        var page = ejecuciones.buscar(fuenteId == null ? -1 : fuenteId, PageRequest.of(pagina, tamano));
        Map<String, String> nombres = nombresAdministradores(page.getContent());
        return Pagina.de(page, e -> convertir(e, e.getFuente().getNombre(), nombres));
    }

    // Bandeja de candidatos con búsqueda y filtros (todos opcionales). Ver CandidatoEventoRepository.buscarAvanzado.
    @Transactional(readOnly = true)
    public Pagina<CandidatoDto> listarCandidatos(String estado, String origen, String texto, Long municipioId, Long fuenteId, LocalDate desde,
                                                 LocalDate hasta, int calidadMin, int calidadMax, String clasificacion, String falta, int pagina, int tamano) {
        String cls = clasificacion.equals("SIN_CLASIFICAR") || ClasificadorCandidatos.ETIQUETAS.containsKey(clasificacion) ? clasificacion : "";
        var page = candidatos.buscarAvanzado(ESTADOS.contains(estado) ? estado : "", origen.matches("INGESTA|PUBLICO") ? origen : "", patron(texto),
                municipioId == null ? -1 : municipioId, fuenteId == null ? -1 : fuenteId, desde != null, desde != null ? desde : LocalDate.EPOCH,
                hasta != null, hasta != null ? hasta : LocalDate.EPOCH, Math.max(0, calidadMin), Math.min(100, calidadMax), cls,
                falta.matches("FECHA|LUGAR|MUNICIPIO") ? falta : "", PageRequest.of(pagina, tamano));
        Referencias refs = referencias();
        return Pagina.de(page, c -> convertir(c, refs));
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
        return convertir(c, referencias());
    }

    // Rechaza a la vez varios candidatos PENDIENTES con un motivo común; los que no estén pendientes se informan. Los
    // candidatos se bloquean en orden de id (sin interbloqueos entre operaciones simultáneas) y el resultado sigue el
    // orden pedido.
    @Transactional
    public ResultadoMasivoDto rechazoMasivo(AdministradorAutenticado admin, RechazoMasivoDto d) {
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(d.ids()));
        Map<Long, CandidatoEvento> porId = new HashMap<>();
        for (Long id : new TreeSet<>(ids)) candidatos.bloquearPorId(id).ifPresent(c -> porId.put(c.getId(), c));
        List<ResultadoElementoDto> resultados = new ArrayList<>();
        for (Long id : ids) {
            CandidatoEvento c = porId.get(id);
            if (c == null) { resultados.add(new ResultadoElementoDto(id, false, "No existe", null)); continue; }
            if (!"PENDIENTE".equals(c.getEstado())) { resultados.add(new ResultadoElementoDto(id, false, "No está pendiente (estado " + c.getEstado() + ")", null)); continue; }
            c.setEstado("RECHAZADO");
            c.setMotivoRevision(d.motivo());
            c.setRevisadoEn(reloj.instant());
            c.setRevisadoPor(admin.usuario());
            auditoria.registrar(admin, "REVISAR_CANDIDATO", "CANDIDATO_EVENTO", id, "RECHAZADO (masivo): " + d.motivo());
            resultados.add(new ResultadoElementoDto(id, true, "Rechazado", null));
        }
        return resumen(ids.size(), resultados);
    }

    // Aprueba varios candidatos SOLO como borradores (nunca publica). Cada candidato se bloquea, se valida y se crea en su
    // propia transacción: los que fallan se informan con su motivo y no afectan a los demás, y una aprobación simultánea del
    // mismo candidato lo encuentra ya aprobado (sin borradores duplicados). Sin transacción externa a propósito.
    public ResultadoMasivoDto aprobacionMasiva(AdministradorAutenticado admin, AprobacionMasivaDto d) {
        if (!Boolean.TRUE.equals(d.confirmacion())) throw ErrorNegocio.invalido("Confirma la aprobación a borrador");
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(d.ids()));
        List<ResultadoElementoDto> resultados = new ArrayList<>();
        for (Long id : ids) {
            try {
                ResultadoElementoDto r = transaccion.execute(estado -> {
                    CandidatoEvento c = candidatos.bloquearPorId(id).orElse(null);
                    if (c == null) return new ResultadoElementoDto(id, false, "No existe", null);
                    String motivo = motivoNoAprobable(c, LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)));
                    Long categoria = c.getCategoriaSugeridaId() != null ? c.getCategoriaSugeridaId() : d.categoriaId();
                    if (motivo == null && categoria == null) motivo = "Sin categoría sugerida: indica una categoría o apruébalo individualmente";
                    if (motivo != null) return new ResultadoElementoDto(id, false, motivo, null);
                    EventoAdminDto evento = crearBorrador(admin, c, c.getMunicipio().getId(), categoria, c.getFechaInicio(), " (masivo)");
                    return new ResultadoElementoDto(id, true, "Borrador de evento #" + evento.id(), evento.id());
                });
                resultados.add(r);
            } catch (ErrorNegocio e) {
                resultados.add(new ResultadoElementoDto(id, false, e.getMessage(), null));
            }
        }
        return resumen(ids.size(), resultados);
    }

    // Motivo por el que un candidato no puede aprobarse en bloque (null si puede). La aprobación individual permite
    // corregir municipio y fecha; la masiva exige que el candidato ya los tenga y que el clasificador lo haya marcado como
    // «próximo evento». Los candidatos sin clasificar (anteriores a V18) no han pasado la validación geográfica: se rechazan.
    static String motivoNoAprobable(CandidatoEvento c, LocalDate hoy) {
        if (!"PENDIENTE".equals(c.getEstado())) return "No está pendiente (estado " + c.getEstado() + ")";
        if (c.getFechaInicio() == null) return "Sin fecha de evento: compruébala en el enlace original y apruébalo individualmente";
        if ((c.getFechaFin() != null ? c.getFechaFin() : c.getFechaInicio()).isBefore(hoy)) return "La fecha del evento ya pasó";
        if (c.getMunicipio() == null) return "Sin municipio confirmado: apruébalo individualmente";
        String cls = c.getClasificacion();
        if (cls == null) return "Sin clasificar: reclasifica los candidatos o apruébalo individualmente";
        if (!ClasificadorCandidatos.PROXIMO_EVENTO.equals(cls)) {
            return "Clasificado como «" + ClasificadorCandidatos.ETIQUETAS.get(cls) + "»: revísalo individualmente";
        }
        return null;
    }

    // Convierte el candidato en un evento BORRADOR para completarlo y publicarlo a mano (nunca se publica aquí).
    // fechaInicio opcional: la que el administrador ha comprobado en el enlace original (p. ej. candidatos de RSS).
    @Transactional
    public EventoAdminDto aprobar(AdministradorAutenticado admin, Long id, AprobacionCandidatoDto d) {
        CandidatoEvento c = buscar(id);
        if (!"PENDIENTE".equals(c.getEstado())) throw ErrorNegocio.conflicto("Solo se aprueban candidatos pendientes");
        LocalDate fecha = d.fechaInicio() != null ? d.fechaInicio() : c.getFechaInicio();
        if (fecha == null) throw ErrorNegocio.invalido("El candidato no tiene fecha: compruébala en el enlace original e indícala al aprobar");
        if (c.getFechaFin() != null && c.getFechaFin().isBefore(fecha)) throw ErrorNegocio.invalido("La fecha indicada es posterior a la fecha de fin del candidato");
        return crearBorrador(admin, c, d.municipioId(), d.categoriaId(), fecha, "");
    }

    // Crea el borrador a partir del candidato y lo marca como aprobado, con auditoría.
    private EventoAdminDto crearBorrador(AdministradorAutenticado admin, CandidatoEvento c, Long municipioId, Long categoriaId, LocalDate fecha, String nota) {
        EventoEntradaDto base = ingesta.entradaEvento(c, categoriaId, c.getFuente());
        EventoEntradaDto entrada = new EventoEntradaDto(municipioId, categoriaId, base.titulo(), null, null, null, fecha, base.horaInicio(),
                base.fechaFin(), base.horaFin(), base.lugar(), base.direccion(), null, null, base.gratuito(), base.precio(), base.organizador(),
                base.urlInformacion(), null, null, null, null, base.fuenteNombre(), base.fuenteUrl(), base.fechaConsulta(), false);
        EventoAdminDto evento = eventos.crear(admin, entrada, "PUBLICO".equals(c.getOrigen()) ? "SOLICITUD" : "INGESTA");
        c.setEstado("APROBADO");
        c.setEventoId(evento.id());
        c.setRevisadoEn(reloj.instant());
        c.setRevisadoPor(admin.usuario());
        candidatos.save(c);
        auditoria.registrar(admin, "APROBAR_CANDIDATO", "CANDIDATO_EVENTO", c.getId(), "Borrador de evento #" + evento.id() + nota);
        return evento;
    }

    // Reprocesa los candidatos de ingesta pendientes (con límite: extracción del texto, clasificación y duplicados), corrige la
    // categoría «Otros» de los eventos publicados automáticamente y lo audita.
    @Transactional
    public ReclasificacionDto reclasificar(AdministradorAutenticado admin) {
        var r = ingesta.reclasificarPendientes(MAXIMO_RECLASIFICACION);
        auditoria.registrar(admin, "RECLASIFICAR_CANDIDATOS", "CANDIDATO_EVENTO", null, r.reprocesados() + " candidatos pendientes reprocesados, "
                + r.conFecha() + " con fecha, " + r.duplicados() + " marcados como duplicados, " + r.recategorizados() + " eventos automáticos recategorizados");
        return new ReclasificacionDto(r.reprocesados(), r.conFecha(), r.duplicados(), r.recategorizados());
    }

    // Carga el candidato bloqueado hasta el final de la transacción (revisar y aprobar no deben solaparse sobre el mismo).
    private CandidatoEvento buscar(Long id) {
        return candidatos.bloquearPorId(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el candidato"));
    }

    private static ResultadoMasivoDto resumen(int solicitados, List<ResultadoElementoDto> resultados) {
        int ok = (int) resultados.stream().filter(ResultadoElementoDto::correcto).count();
        return new ResultadoMasivoDto(solicitados, ok, resultados.size() - ok, resultados);
    }

    // Patrón LIKE en minúsculas con los comodines del usuario escapados como texto ('' si no hay búsqueda).
    static String patron(String texto) {
        if (texto == null || texto.isBlank()) return "";
        String t = texto.strip().toLowerCase(Locale.ROOT);
        if (t.length() > 100) t = t.substring(0, 100);
        return "%" + t.replace("%", "").replace("_", "") + "%";
    }

    // Añade a cada fuente su estado de ingesta, salud y totales con tres consultas agrupadas para toda la lista.
    private List<FuenteAdminDto> enriquecer(List<FuenteEvento> lista) {
        if (lista.isEmpty()) return List.of();
        List<Long> ids = lista.stream().map(FuenteEvento::getId).toList();
        Map<Long, Object[]> totales = new HashMap<>();
        for (Object[] fila : ejecuciones.totalesPorFuente(ids)) totales.put(((Number) fila[0]).longValue(), fila);
        Map<Long, Map<String, Long>> porEstado = new HashMap<>();
        for (Object[] fila : candidatos.contarPorFuenteYEstado(ids)) {
            porEstado.computeIfAbsent(((Number) fila[0]).longValue(), k -> new HashMap<>()).put((String) fila[1], ((Number) fila[2]).longValue());
        }
        Map<Long, List<Object[]>> recientes = new HashMap<>();
        for (Object[] fila : ejecuciones.recientesPorFuente(ids, EJECUCIONES_RECIENTES)) {
            recientes.computeIfAbsent(((Number) fila[0]).longValue(), k -> new ArrayList<>()).add(fila);
        }
        return lista.stream().map(f -> convertir(f, totales.get(f.getId()), porEstado.getOrDefault(f.getId(), Map.of()),
                recientes.getOrDefault(f.getId(), List.of()))).toList();
    }

    private static FuenteAdminDto convertir(FuenteEvento f, Object[] t, Map<String, Long> estados, List<Object[]> recientes) {
        int sinCandidatos = 0;
        for (Object[] r : recientes) if (((Number) r[2]).intValue() == 0) sinCandidatos++;
        boolean improductiva = recientes.size() >= MINIMO_PARA_IMPRODUCTIVA && sinCandidatos == recientes.size();
        String ultimoDetalle = recientes.isEmpty() ? (f.getUltimaEjecucion() == null ? "NUNCA" : f.getUltimoResultado())
                : "ERROR".equals(recientes.get(0)[1]) ? "ERROR" : ((Number) recientes.get(0)[2]).intValue() == 0 ? "SIN_CANDIDATOS" : "OK";
        Long duracion = recientes.isEmpty() ? null : duracionMs(instante(recientes.get(0)[3]), instante(recientes.get(0)[4]));
        EstadisticasFuenteDto est = new EstadisticasFuenteDto(t == null ? 0 : num(t[1]), t == null ? 0 : num(t[2]), t == null ? 0 : num(t[3]),
                t == null ? 0 : num(t[4]), t == null ? 0 : num(t[5]), t == null ? 0 : num(t[6]), t == null ? 0 : num(t[7]),
                estados.getOrDefault("PENDIENTE", 0L), estados.getOrDefault("APROBADO", 0L), estados.getOrDefault("RECHAZADO", 0L),
                ultimoDetalle, duracion, sinCandidatos, recientes.size());
        String estadoIngesta = "MANUAL".equals(f.getEstrategia()) ? "SOLO_MANUAL" : !f.isActiva() ? "INACTIVA" : f.isIngestaHabilitada() ? "HABILITADA" : "DESHABILITADA";
        String salud = f.getErroresConsecutivos() > 0 ? "CON_ERRORES" : recientes.isEmpty() && f.getUltimaEjecucion() == null ? "SIN_EJECUTAR"
                : improductiva ? "IMPRODUCTIVA" : "CORRECTA";
        return new FuenteAdminDto(f.getId(), f.getNombre(), f.getMunicipio() == null ? null : f.getMunicipio().getId(),
                f.getMunicipio() == null ? null : f.getMunicipio().getNombre(), f.getTipo(), f.getGrupo(), f.getUrl(), f.getEstrategia(), f.getUrlFeed(),
                f.getFrecuencia(), f.getConfianza(), f.getRestricciones(), f.getEvidencia(), f.isVerificada(), f.getFechaRevision(), f.isActiva(),
                f.isIngestaHabilitada(), f.isPublicacionAutomatica(), f.getUltimaEjecucion(), f.getUltimoResultado(), f.getErroresConsecutivos(),
                ETIQUETAS_ESTRATEGIA.getOrDefault(f.getEstrategia(), f.getEstrategia()), estadoIngesta, ETIQUETAS_INGESTA.get(estadoIngesta),
                f.getRestricciones() != null && !f.getRestricciones().isBlank(), riesgoSeguridad(f), f.isIngestaHabilitada() ? null : bloqueoHabilitacion(f),
                salud, ETIQUETAS_SALUD.get(salud), improductiva, est);
    }

    static final Map<String, String> ETIQUETAS_ESTRATEGIA = Map.of("ICAL", "Calendario iCal", "API_WORDPRESS_EVENTOS", "API de eventos (WordPress)",
            "RSS", "RSS de noticias", "HTML", "Página web (JSON-LD Event)", "MANUAL", "Revisión manual");
    static final Map<String, String> ETIQUETAS_INGESTA = Map.of("HABILITADA", "Ingesta habilitada", "DESHABILITADA", "Ingesta deshabilitada",
            "INACTIVA", "Fuente inactiva", "SOLO_MANUAL", "Solo revisión manual");
    static final Map<String, String> ETIQUETAS_SALUD = Map.of("CON_ERRORES", "Con errores", "SIN_EJECUTAR", "Nunca ejecutada",
            "IMPRODUCTIVA", "Improductiva: sin candidatos nuevos en las últimas ejecuciones", "CORRECTA", "Correcta");

    private static long num(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    private static Instant instante(Object o) {
        if (o == null) return null;
        if (o instanceof Instant i) return i;
        if (o instanceof java.sql.Timestamp ts) return ts.toInstant();
        if (o instanceof java.time.OffsetDateTime odt) return odt.toInstant();
        return null;
    }

    private static Long duracionMs(Instant inicio, Instant fin) {
        return inicio == null || fin == null ? null : Duration.between(inicio, fin).toMillis();
    }

    // Nombres visibles de los administradores que iniciaron las ejecuciones de la página (una sola consulta).
    private Map<String, String> nombresAdministradores(List<EjecucionIngesta> lista) {
        Set<String> usuarios = new HashSet<>();
        for (EjecucionIngesta e : lista) if (e.getIniciadaPor() != null && e.getIniciadaPor().startsWith("admin:")) usuarios.add(e.getIniciadaPor().substring(6));
        Map<String, String> nombres = new HashMap<>();
        if (!usuarios.isEmpty()) administradores.findByUsuarioIn(usuarios).forEach(a -> nombres.put(a.getUsuario(), a.getNombreVisible()));
        return nombres;
    }

    // Presentación legible del origen de una ejecución, conservando el identificador técnico (nunca secretos).
    static String[] origen(String iniciadaPor, Map<String, String> nombres) {
        String v = Objects.toString(iniciadaPor, "");
        if (v.startsWith("credencial:")) return new String[]{"AUTOMATIZACION", "Automatización (n8n)"};
        if (v.startsWith("admin:")) {
            String usuario = v.substring(6);
            String nombre = nombres.get(usuario);
            return new String[]{"MANUAL", "Manual — " + (nombre != null && !nombre.isBlank() ? nombre : usuario)};
        }
        return new String[]{"OTRO", v.isEmpty() ? "Desconocido" : v};
    }

    private static EjecucionDto convertir(EjecucionIngesta e, String fuente, Map<String, String> nombres) {
        String[] o = origen(e.getIniciadaPor(), nombres);
        String detalle = "EN_CURSO".equals(e.getEstado()) ? "EN_CURSO" : "ERROR".equals(e.getEstado()) ? "ERROR" : e.getNuevos() == 0 ? "SIN_CANDIDATOS" : "OK";
        return new EjecucionDto(e.getId(), e.getFuente().getId(), fuente, e.getIniciadaPor(), e.getIniciadaEn(), e.getFinalizadaEn(), e.getEstado(),
                e.getRecibidos(), e.getNuevos(), e.getDuplicados(), e.getDescartados(), e.getPublicados(), e.getError(), o[0], o[1], e.getIniciadaPor(),
                duracionMs(e.getIniciadaEn(), e.getFinalizadaEn()), detalle);
    }

    // Nombres de municipios y categorías para mostrar las sugerencias (tablas pequeñas, una consulta cada una por petición).
    private record Referencias(Map<Long, String> municipios, Map<Long, String> categorias) {}

    private Referencias referencias() {
        Map<Long, String> m = new HashMap<>(), c = new HashMap<>();
        municipios.findAll().forEach(x -> m.put(x.getId(), x.getNombre()));
        categorias.findAll().forEach(x -> c.put(x.getId(), x.getNombre()));
        return new Referencias(m, c);
    }

    // Candidato como DTO del panel: datos, sugerencias, evidencia, lo que falta y el cambio que la fuente publique después.
    private static CandidatoDto convertir(CandidatoEvento c, Referencias refs) {
        List<String> faltan = new ArrayList<>();
        if (c.getFechaInicio() == null) faltan.add("FECHA");
        if (c.getHoraInicio() == null) faltan.add("HORA");
        if (c.getLugar() == null) faltan.add("LUGAR");
        if (c.getMunicipio() == null) faltan.add("MUNICIPIO");
        if (c.getUrlOriginal() == null) faltan.add("ENLACE");
        String cls = c.getClasificacion();
        var sugerencias = new SugerenciasCandidatoDto(cls, cls == null ? "Sin clasificar" : ClasificadorCandidatos.ETIQUETAS.get(cls), c.getMotivoClasificacion(),
                c.getMunicipioSugeridoId(), c.getMunicipioSugeridoId() == null ? null : refs.municipios().get(c.getMunicipioSugeridoId()),
                c.getCategoriaSugeridaId(), c.getCategoriaSugeridaId() == null ? null : refs.categorias().get(c.getCategoriaSugeridaId()), c.getFechaDetectada());
        var evidencia = new EvidenciaExtraccionDto(c.getUrlOriginal(), c.getFuente() == null ? null : c.getFuente().getUrl(),
                c.getEstrategiaExtraccion() != null ? c.getEstrategiaExtraccion() : "PUBLICO".equals(c.getOrigen()) ? "ENVIO_PUBLICO" : null,
                c.getFechaPublicacionOrigen(), c.getFragmentoEvidencia(), c.getEjecucion() == null ? null : c.getEjecucion().getId());
        return new CandidatoDto(c.getId(), c.getOrigen(), c.getFuente() == null ? null : c.getFuente().getId(), c.getFuente() == null ? null : c.getFuente().getNombre(),
                c.getTitulo(), c.getDescripcion(), c.getMunicipio() == null ? null : c.getMunicipio().getId(), c.getMunicipio() == null ? null : c.getMunicipio().getNombre(),
                c.getFechaInicio(), c.getHoraInicio(), c.getFechaFin(), c.getHoraFin(), c.getLugar(), c.getDireccion(), c.getGratuito(), c.getPrecio(),
                c.getOrganizador(), c.getUrlOriginal(), c.getEstadoEvento(), c.getCalidad(), c.getAvisos(), c.getEstado(), c.getMotivoRevision(),
                c.getEventoId(), c.getContactoNombre(), c.getContactoEmail(), c.getRecibidoEn(), c.getRevisadoEn(), c.getRevisadoPor(),
                sugerencias, evidencia, faltan, c.getCambioDetectado(), c.getCambioDetectadoEn());
    }
}
