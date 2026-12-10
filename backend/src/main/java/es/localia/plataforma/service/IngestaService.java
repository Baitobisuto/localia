package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminEventoDtos.EventoEntradaDto;
import es.localia.plataforma.dto.EventoDtos.EventoResumenDto;
import es.localia.plataforma.dto.IngestaDtos.*;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import es.localia.plataforma.service.ClasificadorCandidatos.Clasificacion;
import es.localia.plataforma.service.ClasificadorCandidatos.MunicipioConocido;
import es.localia.plataforma.service.ExtractorEventos.EventoExtraido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.time.*;
import java.util.*;

// Ingesta de eventos: descarga segura de una fuente registrada, extracción, deduplicación determinista y registro de
// candidatos para revisión humana. La publicación automática está desactivada por defecto y, aun activada, solo se
// aplica a fuentes verificadas de confianza alta marcadas expresamente y a candidatos completos.
@Service
public class IngestaService {
    private static final Logger log = LoggerFactory.getLogger(IngestaService.class);
    static final int CALIDAD_MINIMA_PUBLICACION = 80;
    private static final String VERSION_PRIVACIDAD = "2026-12-10";

    enum Resultado { NUEVO, DUPLICADO, DESCARTADO, PUBLICADO }

    // Datos de referencia del clasificador, cargados una vez por ejecución (municipios del ámbito y categorías por slug).
    record ContextoClasificacion(List<MunicipioConocido> ambito, Map<String, Long> categorias) {}

    private final FuenteEventoRepository fuentes;
    private final EjecucionIngestaRepository ejecuciones;
    private final CandidatoEventoRepository candidatos;
    private final EventoRepository eventos;
    private final MunicipioRepository municipios;
    private final CategoriaEventoRepository categorias;
    private final AdminEventoService adminEventos;
    private final EventoService eventosPublicos;
    private final ClienteHttpSeguro http;
    private final Clock reloj;
    private final boolean publicacionAutomaticaGlobal;

    public IngestaService(FuenteEventoRepository fuentes, EjecucionIngestaRepository ejecuciones, CandidatoEventoRepository candidatos,
                          EventoRepository eventos, MunicipioRepository municipios, CategoriaEventoRepository categorias,
                          AdminEventoService adminEventos, EventoService eventosPublicos, ClienteHttpSeguro http, Clock reloj,
                          @Value("${localia.ingesta.publicacion-automatica:false}") boolean publicacionAutomaticaGlobal) {
        this.fuentes = fuentes;
        this.ejecuciones = ejecuciones;
        this.candidatos = candidatos;
        this.eventos = eventos;
        this.municipios = municipios;
        this.categorias = categorias;
        this.adminEventos = adminEventos;
        this.eventosPublicos = eventosPublicos;
        this.http = http;
        this.reloj = reloj;
        this.publicacionAutomaticaGlobal = publicacionAutomaticaGlobal;
        if (publicacionAutomaticaGlobal) log.warn("operacion=configurar_ingesta publicacion_automatica=activada");
    }

    // Fuentes que la ingesta programada debe consultar (activas, con ingesta habilitada y estrategia automática).
    @Transactional(readOnly = true)
    public List<FuenteIngestaDto> fuentesProgramables() {
        return fuentes.findByActivaTrueAndIngestaHabilitadaTrueOrderByIdAsc().stream().filter(f -> !"MANUAL".equals(f.getEstrategia()))
                .map(f -> new FuenteIngestaDto(f.getId(), f.getNombre(), f.getMunicipio() == null ? null : f.getMunicipio().getSlug(), f.getEstrategia(),
                        f.getFrecuencia(), f.getUltimaEjecucion(), f.getUltimoResultado(), f.getErroresConsecutivos())).toList();
    }

    // Descarga y procesa una fuente. Cada ejecución queda registrada, también si falla.
    public ResultadoEjecucionDto ejecutar(Long fuenteId, String iniciadaPor) {
        FuenteEvento fuente = fuenteEjecutable(fuenteId);
        if (fuente.getEstrategia().equals("MANUAL")) throw ErrorNegocio.conflicto("Esta fuente se revisa a mano: no admite ejecución automática");
        EjecucionIngesta ejecucion = iniciar(fuente, iniciadaPor);
        try {
            URI url = URI.create(fuente.getUrlFeed() != null ? fuente.getUrlFeed() : fuente.getUrl());
            var respuesta = http.descargar(url, hostsRegistrados());
            List<EventoExtraido> extraidos = ExtractorEventos.extraer(fuente.getEstrategia(), respuesta.cuerpo());
            return finalizar(ejecucion, fuente, procesar(fuente, ejecucion, extraidos, iniciadaPor, true), null);
        } catch (ClienteHttpSeguro.DescargaRechazada | IllegalArgumentException e) {
            return finalizar(ejecucion, fuente, new int[5], e.getMessage());
        }
    }

    // Lote de candidatos enviado por n8n para una fuente (p. ej. una página que n8n procesa con su propio flujo).
    // Nunca se publican solos: no proceden de una descarga directa de la fuente y el ámbito CANDIDATOS no permite publicar.
    public ResultadoEjecucionDto recibirLote(LoteCandidatosDto lote, String credencial) {
        FuenteEvento fuente = fuenteEjecutable(lote.fuenteId());
        EjecucionIngesta ejecucion = iniciar(fuente, credencial);
        List<EventoExtraido> extraidos = lote.candidatos().stream().map(c -> new EventoExtraido(ExtractorEventos.limpiar(c.idExterno(), 300),
                ExtractorEventos.limpiar(c.titulo(), 200), ExtractorEventos.limpiar(c.descripcion(), 5000), c.fechaInicio(), c.horaInicio(),
                c.fechaFin(), c.horaFin(), ExtractorEventos.limpiar(c.lugar(), 200), ExtractorEventos.limpiar(c.direccion(), 300), c.gratuito(),
                ExtractorEventos.limpiar(c.precio(), 120), ExtractorEventos.limpiar(c.organizador(), 200), ExtractorEventos.urlSegura(c.url()),
                "PROGRAMADO")).filter(e -> e.titulo() != null).toList();
        return finalizar(ejecucion, fuente, procesar(fuente, ejecucion, extraidos, credencial, false), null);
    }

    private FuenteEvento fuenteEjecutable(Long fuenteId) {
        FuenteEvento f = fuentes.findConMunicipioById(fuenteId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la fuente"));
        if (!f.isActiva() || !f.isIngestaHabilitada()) throw ErrorNegocio.conflicto("La ingesta no está habilitada para esta fuente");
        if (ejecuciones.existsByFuenteIdAndEstadoAndIniciadaEnAfter(fuenteId, "EN_CURSO", reloj.instant().minus(Duration.ofMinutes(10)))) {
            throw ErrorNegocio.conflicto("Ya hay una ejecución en curso para esta fuente");
        }
        return f;
    }

    private EjecucionIngesta iniciar(FuenteEvento fuente, String iniciadaPor) {
        EjecucionIngesta e = new EjecucionIngesta();
        e.setFuente(fuente);
        e.setIniciadaPor(iniciadaPor.length() > 80 ? iniciadaPor.substring(0, 80) : iniciadaPor);
        e.setIniciadaEn(reloj.instant());
        e.setEstado("EN_CURSO");
        return ejecuciones.save(e);
    }

    // Registra los candidatos y devuelve [recibidos, nuevos, duplicados, descartados, publicados].
    private int[] procesar(FuenteEvento fuente, EjecucionIngesta ejecucion, List<EventoExtraido> extraidos, String iniciadaPor, boolean permitirPublicacion) {
        int[] c = new int[5];
        c[0] = extraidos.size();
        ContextoClasificacion contexto = contextoClasificacion();
        for (EventoExtraido e : extraidos.subList(0, Math.min(extraidos.size(), ExtractorEventos.MAXIMO_EVENTOS))) {
            switch (registrar(fuente, ejecucion, e, iniciadaPor, permitirPublicacion, contexto)) {
                case NUEVO -> c[1]++;
                case DUPLICADO -> c[2]++;
                case DESCARTADO -> c[3]++;
                case PUBLICADO -> { c[1]++; c[4]++; }
            }
        }
        return c;
    }

    private ResultadoEjecucionDto finalizar(EjecucionIngesta e, FuenteEvento fuente, int[] c, String error) {
        e.setFinalizadaEn(reloj.instant());
        e.setEstado(error == null ? "OK" : "ERROR");
        e.setRecibidos(c[0]); e.setNuevos(c[1]); e.setDuplicados(c[2]); e.setDescartados(c[3]); e.setPublicados(c[4]);
        e.setError(error == null ? null : error.length() > 500 ? error.substring(0, 500) : error);
        ejecuciones.save(e);
        fuente.setUltimaEjecucion(reloj.instant());
        fuente.setUltimoResultado(e.getEstado());
        fuente.setErroresConsecutivos(error == null ? 0 : fuente.getErroresConsecutivos() + 1);
        fuentes.save(fuente);
        log.info("operacion=ingesta fuente_id={} estado={} recibidos={} nuevos={} duplicados={} descartados={} publicados={}",
                fuente.getId(), e.getEstado(), c[0], c[1], c[2], c[3], c[4]);
        return new ResultadoEjecucionDto(e.getId(), fuente.getId(), e.getEstado(), c[0], c[1], c[2], c[3], c[4], e.getError());
    }

    // Municipios del ámbito (tabla municipio) y categorías de evento, para clasificar sin consultas por candidato.
    ContextoClasificacion contextoClasificacion() {
        List<MunicipioConocido> ambito = municipios.findAll().stream().map(m -> new MunicipioConocido(m.getId(), m.getNombre(), m.getSlug())).toList();
        Map<String, Long> cats = new HashMap<>();
        categorias.findAll().forEach(c -> cats.put(c.getSlug(), c.getId()));
        return new ContextoClasificacion(ambito, cats);
    }

    // Registra un evento extraído: descarta los pasados con fecha estructurada, deduplica por id externo, huella y eventos
    // ya existentes, lo clasifica (sugerencias, sin alterar lo extraído), puntúa su calidad y, solo si la política lo
    // permite (y el origen es una descarga directa), lo publica.
    Resultado registrar(FuenteEvento fuente, EjecucionIngesta ejecucion, EventoExtraido e, String iniciadaPor, boolean permitirPublicacion,
                        ContextoClasificacion contexto) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        if (e.titulo() == null) return Resultado.DESCARTADO;
        LocalDate ultimoDia = e.fechaFin() != null ? e.fechaFin() : e.fechaInicio();
        if (ultimoDia != null && ultimoDia.isBefore(hoy)) return Resultado.DESCARTADO;
        if (e.fechaInicio() != null && e.fechaInicio().isAfter(hoy.plusYears(2))) return Resultado.DESCARTADO;
        if (e.idExterno() != null && candidatos.existsByFuenteIdAndIdExterno(fuente.getId(), e.idExterno())) return Resultado.DUPLICADO;
        Municipio municipio = fuente.getMunicipio();
        String huella = huella(e.titulo(), e.fechaInicio(), municipio == null ? null : municipio.getId(), fuente.getId(), e.idExterno() != null ? e.idExterno() : e.url());
        if (candidatos.existsByHuella(huella)) return Resultado.DUPLICADO;
        CandidatoEvento c = nuevoCandidato("INGESTA", huella, e, municipio);
        c.setFuente(fuente);
        c.setEjecucion(ejecucion);
        c.setEstrategiaExtraccion(ejecucion.getIniciadaPor() != null && ejecucion.getIniciadaPor().startsWith("credencial:") && !permitirPublicacion
                ? "LOTE_N8N" : fuente.getEstrategia());
        aplicarClasificacion(c, e, fuente, contexto);
        Long existente = eventoExistente(municipio, e);
        if (existente != null) {
            c.setEstado("DUPLICADO");
            c.setEventoId(existente);
            c.setMotivoRevision("Coincide con un evento ya registrado");
        }
        try {
            c = candidatos.save(c);
        } catch (DataIntegrityViolationException carrera) {
            return Resultado.DUPLICADO;
        }
        if (existente != null) return Resultado.DUPLICADO;
        if (permitirPublicacion && puedePublicarseSolo(fuente, c)) {
            Long id = adminEventos.crearPublicadoDesdeIngesta(entradaEvento(c, categoriaPorDefecto(), fuente), iniciadaPor);
            c.setEstado("APROBADO");
            c.setEventoId(id);
            c.setRevisadoEn(reloj.instant());
            c.setRevisadoPor(iniciadaPor);
            candidatos.save(c);
            return Resultado.PUBLICADO;
        }
        return Resultado.NUEVO;
    }

    // Aplica la clasificación determinista al candidato: guarda las sugerencias y la evidencia por separado de los datos
    // extraídos y, si el texto no encaja con el municipio de la fuente, deja el municipio sin asignar (nunca en silencio).
    void aplicarClasificacion(CandidatoEvento c, EventoExtraido e, FuenteEvento fuente, ContextoClasificacion contexto) {
        Municipio mf = fuente == null ? null : fuente.getMunicipio();
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        Clasificacion r = ClasificadorCandidatos.clasificar(e, mf == null ? null : new MunicipioConocido(mf.getId(), mf.getNombre(), mf.getSlug()),
                contexto.ambito(), hoy);
        c.setClasificacion(r.codigo());
        c.setMotivoClasificacion(recortar(r.motivo(), 500));
        c.setMunicipioSugeridoId(r.municipioSugeridoId());
        c.setCategoriaSugeridaId(r.categoriaSugerida() == null ? null : contexto.categorias().get(r.categoriaSugerida()));
        c.setFechaDetectada(r.fechaDetectada());
        c.setFechaPublicacionOrigen(e.fechaPublicacion());
        c.setFragmentoEvidencia(recortar(r.fragmento(), 300));
        c.setMunicipio(r.municipioIncoherente() ? null : mf);
        List<String> avisos = new ArrayList<>();
        c.setCalidad(calidad(e, c.getMunicipio() != null, avisos));
        avisos.addAll(r.avisos());
        c.setAvisos(avisos.isEmpty() ? null : recortar(String.join(" · ", new LinkedHashSet<>(avisos)), 1000));
    }

    // Vuelve a clasificar candidatos de ingesta PENDIENTES (p. ej. los recibidos antes de V18). No cambia su estado ni
    // los datos extraídos; solo sugerencias, avisos, calidad y, si hay incoherencia geográfica, retira el municipio.
    @Transactional
    public int reclasificarPendientes(int maximo) {
        ContextoClasificacion contexto = contextoClasificacion();
        List<CandidatoEvento> lista = candidatos.pendientesDeIngesta(org.springframework.data.domain.PageRequest.of(0, maximo));
        for (CandidatoEvento c : lista) {
            EventoExtraido e = new EventoExtraido(c.getIdExterno(), c.getTitulo(), c.getDescripcion(), c.getFechaInicio(), c.getHoraInicio(),
                    c.getFechaFin(), c.getHoraFin(), c.getLugar(), c.getDireccion(), c.getGratuito(), c.getPrecio(), c.getOrganizador(),
                    c.getUrlOriginal(), c.getEstadoEvento(), c.getFechaPublicacionOrigen());
            if (c.getEstrategiaExtraccion() == null && c.getFuente() != null) c.setEstrategiaExtraccion(c.getFuente().getEstrategia());
            aplicarClasificacion(c, e, c.getFuente(), contexto);
        }
        return lista.size();
    }

    private static String recortar(String v, int maximo) {
        return v == null || v.length() <= maximo ? v : v.substring(0, maximo - 1) + "…";
    }

    // Política de publicación automática: todo debe cumplirse; por defecto la global está desactivada. Además, el
    // clasificador debe considerarlo un próximo evento (sin incoherencias geográficas ni dudas de fecha) y la fuente no puede
    // tener un riesgo de seguridad anotado (spam o posible compromiso: hallazgo I4), aunque conserve confianza ALTA.
    boolean puedePublicarseSolo(FuenteEvento f, CandidatoEvento c) {
        return publicacionAutomaticaGlobal && f.isPublicacionAutomatica() && f.isVerificada() && "ALTA".equals(f.getConfianza())
                && !AdminIngestaService.riesgoSeguridad(f)
                && ClasificadorCandidatos.PROXIMO_EVENTO.equals(c.getClasificacion())
                && c.getMunicipio() != null && c.getFechaInicio() != null && c.getLugar() != null && c.getUrlOriginal() != null
                && "PROGRAMADO".equals(c.getEstadoEvento()) && c.getCalidad() >= CALIDAD_MINIMA_PUBLICACION;
    }

    private CandidatoEvento nuevoCandidato(String origen, String huella, EventoExtraido e, Municipio municipio) {
        CandidatoEvento c = new CandidatoEvento();
        c.setOrigen(origen);
        c.setHuella(huella);
        c.setIdExterno(e.idExterno());
        c.setTitulo(e.titulo());
        c.setDescripcion(e.descripcion());
        c.setMunicipio(municipio);
        c.setFechaInicio(e.fechaInicio());
        c.setHoraInicio(e.horaInicio());
        c.setFechaFin(e.fechaFin());
        c.setHoraFin(e.horaInicio() == null ? null : e.horaFin());
        c.setLugar(e.lugar());
        c.setDireccion(e.direccion());
        c.setGratuito(e.gratuito());
        c.setPrecio(e.precio());
        c.setOrganizador(e.organizador());
        c.setUrlOriginal(e.url());
        c.setEstadoEvento(e.estadoEvento());
        List<String> avisos = new ArrayList<>();
        c.setCalidad(calidad(e, municipio != null, avisos));
        c.setAvisos(avisos.isEmpty() ? null : String.join(" · ", avisos));
        c.setEstado("PENDIENTE");
        c.setRecibidoEn(reloj.instant());
        return c;
    }

    // Puntuación 0–100 según los datos presentes; los avisos explican lo que falta.
    static int calidad(EventoExtraido e, boolean conMunicipio, List<String> avisos) {
        int p = 0;
        if (e.fechaInicio() != null) p += 30; else avisos.add("Sin fecha de evento: revisa el enlace original");
        if (e.horaInicio() != null) p += 15; else avisos.add("Sin hora");
        if (e.lugar() != null) p += 15; else avisos.add("Sin lugar");
        if (e.url() != null) p += 10; else avisos.add("Sin enlace original");
        if (conMunicipio) p += 15; else avisos.add("Sin municipio confirmado: indícalo al aprobar");
        if (e.descripcion() != null && e.descripcion().length() >= 40) p += 10;
        if (e.titulo().length() >= 8) p += 5;
        if (!"PROGRAMADO".equals(e.estadoEvento())) avisos.add("Estado en origen: " + e.estadoEvento().toLowerCase(Locale.ROOT));
        return p;
    }

    // Huella determinista: título normalizado + fecha + municipio (o fuente). Sin fecha, se usa el id externo o la URL.
    static String huella(String titulo, LocalDate fecha, Long municipioId, Long fuenteId, String referencia) {
        String base = AdminComercioService.normalizarNombre(titulo) + "|" + (fecha == null ? "sin-fecha|" + Objects.toString(referencia, "") : fecha)
                + "|" + (municipioId != null ? "m" + municipioId : "f" + fuenteId);
        return TokenSeguro.huella(base);
    }

    // Busca un evento del mismo municipio y fecha con el mismo título normalizado.
    private Long eventoExistente(Municipio municipio, EventoExtraido e) {
        if (municipio == null || e.fechaInicio() == null) return null;
        String titulo = AdminComercioService.normalizarNombre(e.titulo());
        return eventos.findByMunicipioIdAndFechaInicio(municipio.getId(), e.fechaInicio()).stream()
                .filter(ev -> AdminComercioService.normalizarNombre(ev.getTitulo()).equals(titulo)).map(Evento::getId).findFirst().orElse(null);
    }

    private Long categoriaPorDefecto() {
        return categorias.findBySlug("otros").map(CategoriaEvento::getId).orElseThrow();
    }

    // Datos de un candidato como entrada de evento. La fuente del evento es el enlace original o, si falta, la web de la fuente.
    EventoEntradaDto entradaEvento(CandidatoEvento c, Long categoriaId, FuenteEvento fuente) {
        String fuenteUrl = c.getUrlOriginal() != null && c.getUrlOriginal().startsWith("https://") ? c.getUrlOriginal()
                : fuente != null && fuente.getUrl().startsWith("https://") ? fuente.getUrl() : null;
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        return new EventoEntradaDto(c.getMunicipio() == null ? null : c.getMunicipio().getId(), categoriaId, c.getTitulo(), null, null, null,
                c.getFechaInicio(), c.getHoraInicio(), c.getFechaFin(), c.getHoraFin(), c.getLugar(), c.getDireccion(), null, null, c.getGratuito(),
                c.getPrecio(), c.getOrganizador(), c.getUrlOriginal() != null && c.getUrlOriginal().startsWith("https://") ? c.getUrlOriginal() : null,
                null, null, null, null, fuente != null ? fuente.getNombre() : "Envío de la organización", fuenteUrl,
                fuente != null ? hoy : null, false);
    }

    // Envío público: queda pendiente de revisión con el contacto (no publicado). El honeypot se valida en el DTO.
    @Transactional
    public void registrarEnvioPublico(SolicitudEventoDto d) {
        Municipio municipio = municipios.findBySlug(d.municipio()).filter(Municipio::isActivo)
                .orElseThrow(() -> ErrorNegocio.invalido("Municipio no válido"));
        if (d.fechaInicio().isAfter(LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)).plusYears(2))) throw ErrorNegocio.invalido("Fecha demasiado lejana");
        AdminEventoService.validarFechas(d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin());
        EventoExtraido e = new EventoExtraido(null, d.titulo(), d.descripcion(), d.fechaInicio(), d.horaInicio(), d.fechaFin(), d.horaFin(), d.lugar(),
                null, d.gratuito(), d.precio(), d.organizador(), d.urlInformacion(), "PROGRAMADO");
        String huella = TokenSeguro.huella("publico|" + huella(d.titulo(), d.fechaInicio(), municipio.getId(), null, null) + "|" + d.email().toLowerCase(Locale.ROOT));
        if (candidatos.existsByHuella(huella)) return; // reenvío idéntico: se acepta sin duplicar
        CandidatoEvento c = nuevoCandidato("PUBLICO", huella, e, municipio);
        c.setContactoNombre(d.personaContacto());
        c.setContactoEmail(d.email());
        c.setConsentimientoPrivacidad(true);
        c.setVersionPrivacidad(VERSION_PRIVACIDAD);
        candidatos.save(c);
        log.info("operacion=envio_evento_publico resultado=registrado candidato_id={}", c.getId());
    }

    // Informe para el resumen semanal: eventos publicados del fin de semana y un texto base que se revisa antes de difundir.
    @Transactional(readOnly = true)
    public InformeFinDeSemanaDto informeFinDeSemana() {
        var rango = CalendarioEventos.finDeSemana(reloj.instant());
        List<EventoResumenDto> lista = eventosPublicos.listar("fin-de-semana", "", "", false, 0, 100).elementos();
        return new InformeFinDeSemanaDto(LocalDate.ofInstant(rango.desde(), CalendarioEventos.MADRID), rango.hasta(), lista,
                candidatos.countByEstado("PENDIENTE"), textoFinDeSemana(lista));
    }

    // Texto base del resumen: omite los cancelados, marca los aplazados (no son planes del fin de semana) y, si no queda
    // ningún plan, lo dice expresamente.
    static String textoFinDeSemana(List<EventoResumenDto> lista) {
        StringBuilder texto = new StringBuilder("Planes para este fin de semana en el norte de Madrid:\n");
        int planes = 0;
        List<String> aplazados = new ArrayList<>();
        for (EventoResumenDto e : lista) {
            if ("CANCELADO".equals(e.estadoEvento())) continue;
            if ("APLAZADO".equals(e.estadoEvento())) { aplazados.add(e.titulo() + " (" + e.municipio().nombre() + ")"); continue; }
            planes++;
            texto.append("\n• ").append(e.titulo()).append(" (").append(e.municipio().nombre()).append(", ").append(e.fechaInicio())
                    .append(e.horaInicio() != null ? " " + e.horaInicio().toString().substring(0, 5) : "").append(")");
        }
        if (planes == 0) texto.append("\nNo hay eventos publicados para este fin de semana.");
        if (!aplazados.isEmpty()) texto.append("\n\nAplazados (no se celebran en la fecha prevista): ").append(String.join("; ", aplazados)).append(".");
        texto.append("\n\nMás información y fuentes en la agenda de ProxiMolar.");
        return texto.toString();
    }

    // Informe de calidad: fuentes con errores o sin ejecutar y candidatos pendientes antiguos.
    @Transactional(readOnly = true)
    public InformeCalidadDto informeCalidad() {
        Instant ahora = reloj.instant();
        List<FuenteConProblemaDto> problemas = new ArrayList<>();
        // Mismo conjunto para el recuento y para los problemas: fuentes activas con ingesta habilitada.
        List<FuenteEvento> conIngesta = fuentes.findByActivaTrueAndIngestaHabilitadaTrueOrderByIdAsc();
        for (FuenteEvento f : conIngesta) {
            String motivo = f.getErroresConsecutivos() > 0 ? f.getErroresConsecutivos() + " ejecuciones seguidas con error"
                    : f.getUltimaEjecucion() == null ? "Nunca se ha ejecutado"
                    : f.getUltimaEjecucion().isBefore(ahora.minus(Duration.ofDays(8))) ? "Sin ejecutar desde hace más de 8 días" : null;
            if (motivo != null) problemas.add(new FuenteConProblemaDto(f.getId(), f.getNombre(), motivo, f.getUltimaEjecucion(), f.getErroresConsecutivos()));
        }
        return new InformeCalidadDto(conIngesta.size(), problemas, candidatos.countByEstado("PENDIENTE"),
                candidatos.countByEstadoAndRecibidoEnBefore("PENDIENTE", ahora.minus(Duration.ofDays(7))),
                eventosPublicos.listar("proximos", "", "", false, 0, 1).total());
    }

    // Cada noche marca como caducados los candidatos pendientes cuya fecha ya pasó.
    @Scheduled(cron = "0 15 3 * * *", zone = "Europe/Madrid")
    @Transactional
    public void caducarCandidatos() {
        int n = candidatos.caducar(LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)));
        if (n > 0) log.info("operacion=caducar_candidatos total={}", n);
    }

    // Retención: los datos de contacto de propuestas públicas resueltas se anonimizan a los 12 meses de recibirlas.
    @Scheduled(cron = "0 20 3 * * *", zone = "Europe/Madrid")
    @Transactional
    public void anonimizarContactos() {
        int n = candidatos.anonimizarContactos(reloj.instant().minus(Duration.ofDays(365)));
        if (n > 0) log.info("operacion=anonimizar_contactos_eventos total={}", n);
    }

    // Hosts de todas las fuentes registradas: la única lista a la que el cliente HTTP puede conectarse.
    private Set<String> hostsRegistrados() {
        Set<String> hosts = new HashSet<>();
        for (FuenteEvento f : fuentes.findAll()) {
            for (String u : new String[]{f.getUrl(), f.getUrlFeed()}) {
                if (u == null) continue;
                try { String h = URI.create(u).getHost(); if (h != null) hosts.add(h.toLowerCase(Locale.ROOT)); }
                catch (IllegalArgumentException ignorado) { /* URL mal formada: no amplía la lista */ }
            }
        }
        return hosts;
    }
}
