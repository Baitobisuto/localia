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
    // Solo se publica sin revisión lo que empieza en los próximos 30 días: lo posterior espera en la bandeja.
    static final int DIAS_PUBLICACION_AUTOMATICA = 30;
    // Horizonte de las pruebas deportivas confirmadas con datos estructurados (feed o API) de una fuente deportiva: las carreras
    // se anuncian con meses de antelación y su fecha viene del propio calendario del organizador, no del texto.
    static final int DIAS_PUBLICACION_DEPORTES = 365;
    private static final String VERSION_PRIVACIDAD = "2026-12-10";

    enum Resultado { NUEVO, DUPLICADO, DESCARTADO, PUBLICADO }

    // Datos de referencia del clasificador, cargados una vez por ejecución: municipios del ámbito de la guía, categorías por
    // slug, firmas de los candidatos recientes (se amplía con los nuevos de la misma ejecución) para detectar equivalentes y
    // municipios solo de carreras (ámbito CARRERAS), que únicamente se usan con las fuentes de la vertical de carreras.
    record ContextoClasificacion(List<MunicipioConocido> ambito, Map<String, Long> categorias, List<Firma> firmas, List<MunicipioConocido> soloCarreras) {
        ContextoClasificacion(List<MunicipioConocido> ambito, Map<String, Long> categorias) { this(ambito, categorias, new ArrayList<>(), List.of()); }
    }

    // Rasgos comparables de un candidato o evento: palabras significativas del título, números y ordinales romanos
    // (distinguen ediciones: «VIII» frente a «IX», 2026 frente a 2027), fechas, ámbito y URL canónica.
    record Firma(Long candidatoId, Set<String> palabras, Set<String> distintivos, LocalDate inicio, LocalDate fin, Long municipioId,
                 Long fuenteId, String url, String estado, int calidad) {}

    // Resultado de completar un evento con lo escrito en su texto: qué se tomó del texto (para la evidencia y el reproceso).
    record Completado(EventoExtraido evento, boolean fechasDelTexto, boolean lugarDelTexto) {}

    // Lectura de la página original de los artículos RSS (solo del host de la propia fuente, respetando robots.txt).
    @Value("${localia.ingesta.paginas-originales:true}")
    boolean paginasOriginales = true;
    @Value("${localia.ingesta.maximo-paginas:8}")
    int maximoPaginas = 8;
    private static final Duration TIEMPO_MAXIMO_PAGINAS = Duration.ofSeconds(45);
    private static final int DIAS_DEDUPLICACION = 180;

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
            String huellaContenido = huellaContenido(extraidos);
            if (sinCambios(fuente, huellaContenido, iniciadaPor)) {
                log.info("operacion=ingesta fuente_id={} resultado=sin_cambios", fuente.getId());
                return finalizar(ejecucion, fuente, new int[] {extraidos.size(), 0, 0, 0, 0}, null);
            }
            Set<EventoExtraido> conPagina = Collections.newSetFromMap(new IdentityHashMap<>());
            extraidos = completarConPaginas(fuente, extraidos, conPagina);
            ResultadoEjecucionDto resultado = finalizar(ejecucion, fuente, procesar(fuente, ejecucion, extraidos, iniciadaPor, true, conPagina), null);
            fuente.setHuellaContenido(huellaContenido);
            fuentes.save(fuente);
            return resultado;
        } catch (ClienteHttpSeguro.DescargaRechazada | IllegalArgumentException e) {
            return finalizar(ejecucion, fuente, new int[5], e.getMessage());
        } catch (RuntimeException inesperado) {
            throw cerrarConError(ejecucion, fuente, inesperado);
        }
    }

    // Versión de las reglas de procesado: cambiarla obliga a reprocesar todas las fuentes aunque su contenido no cambie.
    private static final String VERSION_PROCESADO = "2026-12-20";

    // Huella SHA-256 de lo extraído de la fuente (no del HTML/XML descargado: así las marcas de tiempo del feed no cuentan),
    // de la semana ISO en curso (fuerza un reproceso completo al menos semanal, para fechas relativas y caducidades) y de la
    // versión de las reglas.
    String huellaContenido(List<EventoExtraido> extraidos) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        String semana = hoy.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) + "-W" + hoy.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        try {
            byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest((VERSION_PROCESADO + "|" + semana + "|" + extraidos)
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(h);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // Ingesta incremental: una ejecución programada (no la manual del panel) no reprocesa una fuente cuya última ejecución fue
    // correcta y que devuelve exactamente los mismos eventos esta semana: no lee páginas de artículos ni vuelve a clasificar.
    static boolean sinCambios(FuenteEvento fuente, String huella, String iniciadaPor) {
        return !iniciadaPor.startsWith("admin:") && "OK".equals(fuente.getUltimoResultado()) && huella.equals(fuente.getHuellaContenido());
    }

    // Un fallo inesperado no puede dejar la ejecución EN_CURSO (bloquearía la fuente 10 minutos con 409): se registra como
    // ERROR y la excepción se relanza tal cual (la API responde con su error; nada se oculta).
    private RuntimeException cerrarConError(EjecucionIngesta ejecucion, FuenteEvento fuente, RuntimeException e) {
        try {
            finalizar(ejecucion, fuente, new int[5], "Error interno: " + e.getClass().getSimpleName());
        } catch (RuntimeException alCerrar) {
            e.addSuppressed(alCerrar);
        }
        log.error("operacion=ingesta fuente_id={} resultado=error_inesperado", fuente.getId(), e);
        return e;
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
        try {
            return finalizar(ejecucion, fuente, procesar(fuente, ejecucion, extraidos, credencial, false, Set.of()), null);
        } catch (RuntimeException inesperado) {
            throw cerrarConError(ejecucion, fuente, inesperado);
        }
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
    private int[] procesar(FuenteEvento fuente, EjecucionIngesta ejecucion, List<EventoExtraido> extraidos, String iniciadaPor, boolean permitirPublicacion,
                           Set<EventoExtraido> conPagina) {
        int[] c = new int[5];
        c[0] = extraidos.size();
        ContextoClasificacion contexto = contextoClasificacion();
        for (EventoExtraido e : extraidos.subList(0, Math.min(extraidos.size(), ExtractorEventos.MAXIMO_EVENTOS))) {
            switch (registrar(fuente, ejecucion, e, iniciadaPor, permitirPublicacion, contexto, conPagina.contains(e))) {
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

    // Municipios del ámbito de la guía (tabla municipio, ámbito GUIA) y, aparte, los de solo carreras (solo para las fuentes
    // de carreras: las de la agenda nunca los ven), categorías de evento y firmas de los candidatos de los últimos 180 días,
    // para clasificar y deduplicar sin consultas por candidato.
    ContextoClasificacion contextoClasificacion() {
        List<MunicipioConocido> ambito = new ArrayList<>(), soloCarreras = new ArrayList<>();
        for (Municipio m : municipios.findAll()) (m.esDeLaGuia() ? ambito : soloCarreras).add(new MunicipioConocido(m.getId(), m.getNombre(), m.getSlug()));
        Map<String, Long> cats = new HashMap<>();
        categorias.findAll().forEach(c -> cats.put(c.getSlug(), c.getId()));
        List<Firma> firmas = new ArrayList<>();
        for (Object[] f : candidatos.firmasRecientes(reloj.instant().minus(Duration.ofDays(DIAS_DEDUPLICACION)),
                org.springframework.data.domain.PageRequest.of(0, 5000))) {
            firmas.add(firma((Long) f[0], (String) f[1], (LocalDate) f[2], (LocalDate) f[3], (Long) f[4], (Long) f[5], (String) f[6], (String) f[7],
                    f[8] == null ? 0 : ((Number) f[8]).intValue()));
        }
        return new ContextoClasificacion(ambito, cats, firmas, soloCarreras);
    }

    // Lee la página original de los artículos RSS que llegan sin fecha o sin lugar, para completar el texto (y usar su
    // JSON-LD Event si lo tiene). Solo hosts de la propia fuente, robots.txt respetado (lo comprueba el cliente HTTP),
    // como máximo maximoPaginas páginas y 45 s por ejecución, y nunca para publicaciones antiguas o ya completas.
    List<EventoExtraido> completarConPaginas(FuenteEvento fuente, List<EventoExtraido> extraidos, Set<EventoExtraido> conPagina) {
        if (!paginasOriginales || maximoPaginas <= 0 || !"RSS".equals(fuente.getEstrategia())) return extraidos;
        Set<String> hostsFuente = hostsDe(fuente);
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        Instant limite = Instant.now().plus(TIEMPO_MAXIMO_PAGINAS); // tiempo real, no el reloj de negocio
        int usadas = 0;
        List<EventoExtraido> resultado = new ArrayList<>(extraidos.size());
        for (EventoExtraido e : extraidos) {
            // No se empieza una página si quedan menos de 20 s del presupuesto (una descarga puede tardar más que eso).
            if (usadas >= maximoPaginas || Instant.now().plusSeconds(20).isAfter(limite) || !necesitaPagina(fuente, e, hostsFuente, hoy)) { resultado.add(e); continue; }
            usadas++;
            try {
                var pagina = ExtractorEventos.paginaArticulo(http.descargar(URI.create(e.url()), hostsFuente).cuerpo());
                EventoExtraido completado = conPagina(e, pagina);
                resultado.add(completado);
                conPagina.add(completado);
            } catch (RuntimeException fallo) { // una página hostil o mal formada se omite: nunca tumba la ejecución
                log.info("operacion=leer_pagina_original fuente_id={} resultado=omitida motivo={}", fuente.getId(), fallo.getMessage());
                resultado.add(e);
            }
        }
        if (usadas > 0) log.info("operacion=leer_paginas_originales fuente_id={} paginas={}", fuente.getId(), usadas);
        return resultado;
    }

    // Una página merece leerse si es del host de la fuente, no es una publicación antigua, el feed no trae ya fecha, lugar y
    // texto suficiente, y no corresponde a un candidato ya revisado o ya fechado.
    private boolean necesitaPagina(FuenteEvento fuente, EventoExtraido e, Set<String> hostsFuente, LocalDate hoy) {
        if (e.url() == null || e.titulo() == null) return false;
        String host;
        try { host = URI.create(e.url()).getHost(); } catch (IllegalArgumentException mal) { return false; }
        if (host == null || !hostsFuente.contains(host.toLowerCase(Locale.ROOT))) return false;
        if (e.fechaPublicacion() != null && LocalDate.ofInstant(e.fechaPublicacion(), CalendarioEventos.MADRID)
                .isBefore(hoy.minusDays(ClasificadorCandidatos.DIAS_NOTICIA_ANTIGUA))) return false;
        var texto = ExtractorTexto.analizar(e.titulo(), e.descripcion(), e.fechaPublicacion(), hoy);
        if (texto.intervalo() != null && texto.lugar() != null && e.descripcion() != null && e.descripcion().length() >= 200) return false;
        if (e.idExterno() != null) {
            var previo = candidatos.findByFuenteIdAndIdExterno(fuente.getId(), e.idExterno());
            if (previo.isPresent() && (!"PENDIENTE".equals(previo.get().getEstado()) || previo.get().getFechaInicio() != null)) return false;
        }
        return true;
    }

    // Une el elemento del feed con su página: el JSON-LD Event (si hay uno) aporta los datos estructurados que falten y el
    // cuerpo del artículo sustituye a la descripción si es más completo. Título, enlace, id y publicación son los del feed.
    static EventoExtraido conPagina(EventoExtraido e, ExtractorEventos.PaginaArticulo p) {
        EventoExtraido ev = p.eventos().size() == 1 ? p.eventos().get(0) : null;
        String descripcion = e.descripcion();
        for (String alternativa : new String[]{p.texto(), ev == null ? null : ev.descripcion()}) {
            if (alternativa != null && (descripcion == null || alternativa.length() > descripcion.length())) descripcion = alternativa;
        }
        if (ev == null) {
            return new EventoExtraido(e.idExterno(), e.titulo(), descripcion, e.fechaInicio(), e.horaInicio(), e.fechaFin(), e.horaFin(), e.lugar(),
                    e.direccion(), e.gratuito(), e.precio(), e.organizador(), e.url(), e.estadoEvento(), e.fechaPublicacion());
        }
        boolean fechasDelEvento = e.fechaInicio() == null && ev.fechaInicio() != null;
        return new EventoExtraido(e.idExterno(), e.titulo(), descripcion,
                fechasDelEvento ? ev.fechaInicio() : e.fechaInicio(), fechasDelEvento ? ev.horaInicio() : e.horaInicio(),
                fechasDelEvento ? ev.fechaFin() : e.fechaFin(), fechasDelEvento ? ev.horaFin() : e.horaFin(),
                e.lugar() != null ? e.lugar() : ev.lugar(), e.direccion() != null ? e.direccion() : ev.direccion(),
                e.gratuito() != null ? e.gratuito() : ev.gratuito(), e.precio() != null ? e.precio() : ev.precio(),
                e.organizador() != null ? e.organizador() : ev.organizador(), e.url(),
                "PROGRAMADO".equals(e.estadoEvento()) ? ev.estadoEvento() : e.estadoEvento(), e.fechaPublicacion());
    }

    // Completa un evento sin fecha estructurada con las fechas y horas escritas en su texto, y el lugar si falta. No
    // completa nada de un aviso administrativo ni deduce lo que el texto no dice (ExtractorTexto devuelve null).
    static Completado completarDesdeTexto(EventoExtraido e, Clasificacion r) {
        var t = r.texto();
        if (t == null || ClasificadorCandidatos.AVISO_ADMINISTRATIVO.equals(r.codigo())) return new Completado(e, false, false);
        boolean fechas = e.fechaInicio() == null && t.intervalo() != null;
        boolean lugar = e.lugar() == null && t.lugar() != null;
        if (!fechas && !lugar) return new Completado(e, false, false);
        return new Completado(new EventoExtraido(e.idExterno(), e.titulo(), e.descripcion(),
                fechas ? t.intervalo().inicio() : e.fechaInicio(), fechas ? t.horaInicio() : e.horaInicio(),
                fechas ? t.intervalo().fin() : e.fechaFin(), fechas && t.horaInicio() != null ? t.horaFin() : fechas ? null : e.horaFin(),
                lugar ? t.lugar() : e.lugar(), e.direccion(), e.gratuito(), e.precio(), e.organizador(), e.url(), e.estadoEvento(),
                e.fechaPublicacion()), fechas, lugar);
    }

    // Registra un evento extraído: lo clasifica y lo completa con lo escrito en su texto, descarta los pasados y las
    // noticias antiguas sin fechas, actualiza el candidato pendiente si ya se importó (mismo id externo), evita
    // equivalentes (mismo título significativo, ámbito y fechas compatibles; conserva el más completo) y eventos ya
    // existentes, y solo si la política lo permite (y el origen es una descarga directa con fechas estructuradas) publica.
    Resultado registrar(FuenteEvento fuente, EjecucionIngesta ejecucion, EventoExtraido original, String iniciadaPor, boolean permitirPublicacion,
                        ContextoClasificacion contexto, boolean conPagina) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        if (original.titulo() == null) return Resultado.DESCARTADO;
        Clasificacion r = clasificar(original, fuente, contexto);
        Completado k = completarDesdeTexto(original, r);
        EventoExtraido e = k.evento();
        LocalDate ultimoDia = e.fechaFin() != null ? e.fechaFin() : e.fechaInicio();
        if (ultimoDia != null && ultimoDia.isBefore(hoy)) return Resultado.DESCARTADO;
        if (e.fechaInicio() != null && e.fechaInicio().isAfter(hoy.plusYears(2))) return Resultado.DESCARTADO;
        if (e.fechaInicio() == null && publicacionAntigua(e, hoy)) return Resultado.DESCARTADO;
        String base = ejecucion.getIniciadaPor() != null && ejecucion.getIniciadaPor().startsWith("credencial:") && !permitirPublicacion
                ? "LOTE_N8N" : fuente.getEstrategia();
        if (conPagina) base += "+PAGINA";
        if (e.idExterno() != null) {
            Optional<CandidatoEvento> previo = candidatos.findByFuenteIdAndIdExterno(fuente.getId(), e.idExterno());
            if (previo.isPresent()) {
                detectarCambio(previo.get(), original);
                boolean publicado = actualizarPendiente(previo.get(), fuente, original, conPagina, contexto, permitirPublicacion, iniciadaPor);
                return publicado ? Resultado.PUBLICADO : Resultado.DUPLICADO;
            }
        }
        Municipio municipio = fuente.getMunicipio();
        String huella = huella(e.titulo(), e.fechaInicio(), municipio == null ? null : municipio.getId(), fuente.getId(),
                e.idExterno() != null ? e.idExterno() : urlCanonica(e.url()));
        if (candidatos.existsByHuella(huella)) return Resultado.DUPLICADO;
        CandidatoEvento c = nuevoCandidato("INGESTA", huella, e, municipio);
        c.setFuente(fuente);
        c.setEjecucion(ejecucion);
        c.setEstrategiaExtraccion(estrategia(base, k));
        aplicarClasificacion(c, r, e, k, fuente, contexto);
        Firma nueva = firma(null, c);
        Firma equivalente = equivalente(nueva, contexto.firmas());
        if (equivalente != null && !("PENDIENTE".equals(equivalente.estado()) && c.getCalidad() > equivalente.calidad())) {
            return Resultado.DUPLICADO; // ya hay uno equivalente igual o más completo (o ya revisado): no se repite
        }
        Long existente = eventoExistente(municipio != null ? municipio.getId() : c.getMunicipioSugeridoId(), e);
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
        contexto.firmas().add(firma(c.getId(), c));
        if (equivalente != null) sustituir(equivalente, c, contexto);
        if (permitirPublicacion && puedePublicarseSolo(fuente, c, r.texto()) && !anuncioConOtroEseDia(c, contexto)) {
            publicar(c, fuente, iniciadaPor);
            return Resultado.PUBLICADO;
        }
        return Resultado.NUEVO;
    }

    // Publica un candidato que cumple la política automática: crea el evento con la categoría sugerida por el clasificador
    // («Otros» si no hay) y deja el candidato APROBADO y enlazado.
    private void publicar(CandidatoEvento c, FuenteEvento fuente, String iniciadaPor) {
        Long categoria = c.getCategoriaSugeridaId() != null ? c.getCategoriaSugeridaId() : categoriaPorDefecto();
        Long id = adminEventos.crearPublicadoDesdeIngesta(entradaEvento(c, categoria, fuente), iniciadaPor);
        c.setEstado("APROBADO");
        c.setEventoId(id);
        c.setRevisadoEn(reloj.instant());
        c.setRevisadoPor(iniciadaPor);
        candidatos.save(c);
    }

    // Publicación sin fecha de evento y con más de 60 días: noticia antigua que no aporta nada a la agenda.
    private static boolean publicacionAntigua(EventoExtraido e, LocalDate hoy) {
        return e.fechaPublicacion() != null && LocalDate.ofInstant(e.fechaPublicacion(), CalendarioEventos.MADRID)
                .isBefore(hoy.minusDays(ClasificadorCandidatos.DIAS_NOTICIA_ANTIGUA));
    }

    // Estrategia registrada como evidencia: la de la fuente (o LOTE_N8N), +PAGINA si se leyó el artículo, +TEXTO si las
    // fechas salen del texto y +LUGAR si el lugar sale del texto.
    static String estrategia(String base, Completado k) {
        String marcas = (k.fechasDelTexto() ? "+TEXTO" : "") + (k.lugarDelTexto() ? "+LUGAR" : "");
        return base.substring(0, Math.min(base.length(), 30 - marcas.length())) + marcas; // se recorta la base, nunca las marcas
    }

    // Un equivalente pendiente y menos completo queda como DUPLICADO del nuevo (no se borra: conserva su trazabilidad).
    private void sustituir(Firma anterior, CandidatoEvento nuevo, ContextoClasificacion contexto) {
        candidatos.findById(anterior.candidatoId()).filter(a -> "PENDIENTE".equals(a.getEstado())).ifPresent(a -> {
            a.setEstado("DUPLICADO");
            a.setMotivoRevision("Equivalente al candidato #" + nuevo.getId() + ", más completo");
            a.setRevisadoEn(reloj.instant());
            a.setRevisadoPor("ingesta");
            candidatos.save(a);
            contexto.firmas().remove(anterior);
        });
    }

    // Un elemento ya importado vuelve a llegar: si sigue PENDIENTE se reprocesa con los datos nuevos (los estructurados de
    // la fuente prevalecen; la descripción más completa se conserva). Aprobados, rechazados o publicados no se tocan.
    // Si ahora cumple la política automática y no existe ya un evento equivalente, se publica (devuelve true).
    // fuente es la de la ejecución, ya cargada con su municipio: la del candidato es un proxy perezoso fuera de transacción.
    private boolean actualizarPendiente(CandidatoEvento c, FuenteEvento fuente, EventoExtraido nuevo, boolean conPagina, ContextoClasificacion contexto,
                                        boolean permitirPublicacion, String iniciadaPor) {
        if (!"PENDIENTE".equals(c.getEstado()) || !"INGESTA".equals(c.getOrigen())) return false;
        EventoExtraido previo = originalDe(c);
        String descripcion = nuevo.descripcion() != null && (previo.descripcion() == null || nuevo.descripcion().length() > previo.descripcion().length())
                ? nuevo.descripcion() : previo.descripcion();
        boolean fechasNuevas = nuevo.fechaInicio() != null;
        EventoExtraido unido = new EventoExtraido(c.getIdExterno(), nuevo.titulo(), descripcion,
                fechasNuevas ? nuevo.fechaInicio() : previo.fechaInicio(), fechasNuevas ? nuevo.horaInicio() : previo.horaInicio(),
                fechasNuevas ? nuevo.fechaFin() : previo.fechaFin(), fechasNuevas ? nuevo.horaFin() : previo.horaFin(),
                nuevo.lugar() != null ? nuevo.lugar() : previo.lugar(), nuevo.direccion() != null ? nuevo.direccion() : previo.direccion(),
                nuevo.gratuito() != null ? nuevo.gratuito() : previo.gratuito(), nuevo.precio() != null ? nuevo.precio() : previo.precio(),
                nuevo.organizador() != null ? nuevo.organizador() : previo.organizador(), nuevo.url() != null ? nuevo.url() : previo.url(),
                nuevo.estadoEvento(), nuevo.fechaPublicacion() != null ? nuevo.fechaPublicacion() : previo.fechaPublicacion());
        Clasificacion r = reprocesar(c, fuente, unido, conPagina, contexto);
        candidatos.save(c);
        if (!permitirPublicacion || !puedePublicarseSolo(fuente, c, r.texto()) || anuncioConOtroEseDia(c, contexto)) return false;
        if (eventoExistente(fuente.getMunicipio() == null ? null : fuente.getMunicipio().getId(), unidoConFechas(c, unido)) != null) return false; // ya está en la agenda
        Firma propia = firma(c.getId(), c);
        if (contexto.firmas().stream().anyMatch(o -> !Objects.equals(o.candidatoId(), c.getId()) && "APROBADO".equals(o.estado()) && equivalentes(propia, o)))
            return false; // otro candidato equivalente ya se aprobó (p. ej. desde otra fuente)
        publicar(c, fuente, iniciadaPor);
        return true;
    }

    // Un elemento ya APROBADO y enlazado a un evento no archivado que vuelve a llegar de su fuente con otra fecha de inicio
    // estructurada, o como cancelado o aplazado, deja el cambio anotado en el candidato para revisión: el evento publicado no
    // se toca (lo confirma un administrador con «Cambiar estado», que también avisa a los suscritos). Si el evento ya coincide
    // con la fuente, la anotación se retira. Sin cambios respecto a lo anotado no escribe nada.
    void detectarCambio(CandidatoEvento c, EventoExtraido nuevo) {
        if (!"APROBADO".equals(c.getEstado()) || c.getEventoId() == null) return;
        es.localia.plataforma.entity.Evento ev = eventos.findById(c.getEventoId()).orElse(null);
        if (ev == null || "ARCHIVADO".equals(ev.getEstadoPublicacion())) return;
        String cambio = describirCambio(ev.getFechaInicio(), ev.getEstadoEvento(), nuevo);
        if (Objects.equals(cambio, c.getCambioDetectado())) return;
        c.setCambioDetectado(cambio);
        c.setCambioDetectadoEn(cambio == null ? null : reloj.instant());
        candidatos.save(c);
        if (cambio != null) log.info("operacion=ingesta candidato_id={} evento_id={} resultado=cambio_detectado", c.getId(), c.getEventoId());
    }

    // Diferencias entre lo publicado y lo que la fuente dice ahora (solo datos estructurados: fecha de inicio y estado
    // cancelado o aplazado). null si no hay ninguna.
    static String describirCambio(LocalDate fechaPublicada, String estadoPublicado, EventoExtraido fuente) {
        List<String> partes = new ArrayList<>();
        String estado = fuente.estadoEvento();
        if (("CANCELADO".equals(estado) || "APLAZADO".equals(estado)) && !estado.equals(estadoPublicado)) {
            partes.add("La fuente lo marca como " + estado.toLowerCase(Locale.ROOT));
        }
        if (fuente.fechaInicio() != null && !fuente.fechaInicio().equals(fechaPublicada) && !"CANCELADO".equals(estado)) {
            partes.add("La fuente publica el " + fuente.fechaInicio() + " (en ProxiMolar: " + fechaPublicada + ")");
        }
        return partes.isEmpty() ? null : recortar(String.join(" · ", partes), 500);
    }

    // Evento con las fechas y el lugar ya completados del candidato, para buscar equivalentes en la agenda.
    private static EventoExtraido unidoConFechas(CandidatoEvento c, EventoExtraido e) {
        return new EventoExtraido(e.idExterno(), c.getTitulo(), e.descripcion(), c.getFechaInicio(), c.getHoraInicio(), c.getFechaFin(), c.getHoraFin(),
                c.getLugar(), e.direccion(), e.gratuito(), e.precio(), e.organizador(), e.url(), e.estadoEvento(), e.fechaPublicacion());
    }

    // Datos ORIGINALES de un candidato: sin lo que se completó a partir del texto (marcas +TEXTO / +LUGAR), para que un
    // reproceso con reglas mejores no arrastre interpretaciones anteriores.
    static EventoExtraido originalDe(CandidatoEvento c) {
        String est = Objects.toString(c.getEstrategiaExtraccion(), "");
        boolean fechasTexto = est.contains("+TEXTO"), lugarTexto = est.contains("+LUGAR");
        return new EventoExtraido(c.getIdExterno(), c.getTitulo(), c.getDescripcion(), fechasTexto ? null : c.getFechaInicio(),
                fechasTexto ? null : c.getHoraInicio(), fechasTexto ? null : c.getFechaFin(), fechasTexto ? null : c.getHoraFin(),
                lugarTexto ? null : c.getLugar(), c.getDireccion(), c.getGratuito(), c.getPrecio(), c.getOrganizador(), c.getUrlOriginal(),
                c.getEstadoEvento(), c.getFechaPublicacionOrigen());
    }

    // Vuelve a clasificar y completar un candidato a partir de sus datos originales. Solo cambia campos del candidato
    // (nunca eventos); el título, la huella, el estado y la fuente se conservan.
    // fuente: la del candidato con su municipio accesible (la de la ejecución o, en el reproceso transaccional, c.getFuente()).
    Clasificacion reprocesar(CandidatoEvento c, FuenteEvento fuente, EventoExtraido original, boolean conPagina, ContextoClasificacion contexto) {
        Clasificacion r = clasificar(original, fuente, contexto);
        Completado k = completarDesdeTexto(original, r);
        EventoExtraido e = k.evento();
        c.setDescripcion(e.descripcion());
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
        String anterior = Objects.toString(c.getEstrategiaExtraccion(), fuente != null ? fuente.getEstrategia() : "LOTE_N8N");
        String base = anterior.split("\\+")[0] + (conPagina || anterior.contains("+PAGINA") ? "+PAGINA" : "");
        c.setEstrategiaExtraccion(estrategia(base, k));
        aplicarClasificacion(c, r, e, k, fuente, contexto);
        return r;
    }

    // Clasificación determinista con el municipio de la fuente y la fecha de hoy en Madrid. Las fuentes de carreras cubren
    // toda España: reconocen también los municipios solo de carreras y no aplican la lista «fuera del área» de la agenda (su
    // municipio oficial lo sugiere avisosCarrera con el INE). Las fuentes de la agenda clasifican exactamente como antes.
    Clasificacion clasificar(EventoExtraido e, FuenteEvento fuente, ContextoClasificacion contexto) {
        Municipio mf = fuente == null ? null : fuente.getMunicipio();
        boolean carreras = fuente != null && "CARRERAS".equals(fuente.getVertical());
        List<MunicipioConocido> ambito = carreras && !contexto.soloCarreras().isEmpty()
                ? java.util.stream.Stream.concat(contexto.ambito().stream(), contexto.soloCarreras().stream()).toList() : contexto.ambito();
        return ClasificadorCandidatos.clasificar(e, mf == null ? null : new MunicipioConocido(mf.getId(), mf.getNombre(), mf.getSlug()),
                ambito, LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)), !carreras);
    }

    // Guarda en el candidato la clasificación (sugerencias y evidencia, separadas de los datos extraídos) y, si el texto no
    // encaja con el municipio de la fuente, deja el municipio sin asignar (nunca en silencio). Los datos completados a
    // partir del texto se señalan en los avisos con su fragmento.
    void aplicarClasificacion(CandidatoEvento c, Clasificacion r, EventoExtraido e, Completado k, FuenteEvento fuente, ContextoClasificacion contexto) {
        Municipio mf = fuente == null ? null : fuente.getMunicipio();
        c.setClasificacion(r.codigo());
        c.setMotivoClasificacion(recortar(r.motivo(), 500));
        c.setMunicipioSugeridoId(r.municipioSugeridoId());
        c.setCategoriaSugeridaId(r.categoriaSugerida() == null ? null : contexto.categorias().get(r.categoriaSugerida()));
        c.setFechaDetectada(r.fechaDetectada());
        c.setFechaPublicacionOrigen(e.fechaPublicacion());
        c.setFragmentoEvidencia(recortar(r.fragmento(), 300));
        c.setMunicipio(r.municipioIncoherente() ? null : mf);
        List<String> avisos = new ArrayList<>();
        if (k.lugarDelTexto()) avisos.add("Lugar tomado del texto: compruébalo");
        if (k.fechasDelTexto() && e.horaInicio() != null) avisos.add("Hora tomada del texto: compruébala");
        c.setCalidad(calidad(e, c.getMunicipio() != null, avisos));
        avisos.addAll(r.avisos());
        avisos.addAll(avisosCarrera(e, fuente, c.getMunicipio() == null));
        c.setAvisos(avisos.isEmpty() ? null : recortar(String.join(" · ", new LinkedHashSet<>(avisos)), 1000));
    }

    // Geografía oficial para las fuentes de carreras supramunicipales; opcional (los tests unitarios no la necesitan).
    private GeografiaService geografia;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setGeografia(GeografiaService geografia) { this.geografia = geografia; }

    // Avisos para el revisor de un candidato de una fuente de carreras: si el título describe una carrera a pie y, sin
    // municipio asignado, el municipio oficial que el texto cita de forma inequívoca en el territorio de la fuente. Son
    // sugerencias: no asignan municipio ni publican nada.
    List<String> avisosCarrera(EventoExtraido e, FuenteEvento fuente, boolean sinMunicipio) {
        if (fuente == null || !"CARRERAS".equals(fuente.getVertical())) return List.of();
        List<String> avisos = new ArrayList<>();
        ClasificadorCarreras.detectar(e.titulo(), e.descripcion()).ifPresentOrElse(
                d -> avisos.add("Carrera a pie" + (d.disciplina() == null ? "" : " (" + d.disciplina().toLowerCase(Locale.ROOT) + ")") + " según el título"),
                () -> avisos.add("El título no describe una carrera a pie: revisa si corresponde a la vertical de carreras"));
        if (sinMunicipio && geografia != null) {
            String texto = String.join(" ", Objects.toString(e.lugar(), ""), Objects.toString(e.direccion(), ""), Objects.toString(e.titulo(), ""));
            geografia.resolver(texto, fuente.getProvinciaId(), fuente.getComunidadId()).ifPresent(m -> avisos.add("Municipio oficial probable: "
                    + m.nombre() + " (" + m.provincia() + ", INE " + m.codigoIne() + ")" + (m.slugPublicado() == null ? "; aún no está dado de alta en la web" : "")));
        }
        return avisos;
    }

    // Resultado del reproceso: candidatos reprocesados, cuántos quedan con fecha y cuántos se marcaron como duplicados.
    public record Reproceso(int reprocesados, int conFecha, int duplicados, int recategorizados) {}

    // Reprocesa candidatos de ingesta PENDIENTES ya importados (p. ej. antes de esta versión): vuelve a extraer fechas,
    // horas y lugar del texto guardado, los reclasifica y marca como DUPLICADO los equivalentes (conserva el más completo
    // y, a igualdad, el más antiguo). No descarga nada, no borra nada y no toca eventos ni candidatos ya revisados.
    @Transactional
    public Reproceso reclasificarPendientes(int maximo) {
        ContextoClasificacion contexto = contextoClasificacion();
        List<CandidatoEvento> lista = new ArrayList<>(candidatos.pendientesDeIngesta(org.springframework.data.domain.PageRequest.of(0, maximo)));
        lista.sort(Comparator.comparing(CandidatoEvento::getId));
        Set<Long> enLote = new HashSet<>();
        lista.forEach(c -> enLote.add(c.getId()));
        // Referencias: lo ya revisado (aprobado) y los pendientes que no entran en este lote.
        List<Firma> vistas = new ArrayList<>(contexto.firmas().stream().filter(f -> !enLote.contains(f.candidatoId())).toList());
        Map<Long, CandidatoEvento> porId = new HashMap<>();
        int conFecha = 0, duplicados = 0;
        for (CandidatoEvento c : lista) {
            if (c.getEstrategiaExtraccion() == null && c.getFuente() != null) c.setEstrategiaExtraccion(c.getFuente().getEstrategia());
            reprocesar(c, c.getFuente(), originalDe(c), false, contexto);
            Firma propia = firma(c.getId(), c);
            // Un candidato que un administrador ya revisó y dejó pendiente no se vuelve a marcar como duplicado.
            boolean revisadoPorPersona = c.getRevisadoPor() != null && !"ingesta".equals(c.getRevisadoPor());
            Firma eq = revisadoPorPersona ? null : equivalente(propia, vistas);
            if (eq == null) { vistas.add(propia); porId.put(c.getId(), c); continue; }
            CandidatoEvento otro = porId.get(eq.candidatoId());
            boolean otroRevisado = otro != null && otro.getRevisadoPor() != null && !"ingesta".equals(otro.getRevisadoPor());
            if (otro != null && !otroRevisado && c.getCalidad() > otro.getCalidad()) {
                marcarDuplicado(otro, c.getId());
                vistas.remove(eq);
                vistas.add(propia);
                porId.put(c.getId(), c);
            } else {
                marcarDuplicado(c, eq.candidatoId());
            }
            duplicados++;
        }
        for (CandidatoEvento c : porId.values()) if (c.getFechaInicio() != null) conFecha++;
        return new Reproceso(lista.size(), conFecha, duplicados, recategorizarAutomaticos(contexto));
    }

    // Los eventos publicados por la ingesta automática que quedaron en «Otros» reciben la categoría que ahora sugiere el
    // clasificador por su titular y texto. Los creados o editados por un administrador no se tocan.
    private int recategorizarAutomaticos(ContextoClasificacion contexto) {
        int n = 0;
        for (Evento e : eventos.automaticosEnOtros()) {
            String slug = ClasificadorCandidatos.categoriaSugerida(ClasificadorCandidatos.normalizar(e.getTitulo()), ClasificadorCandidatos.normalizar(e.getDescripcion()));
            if (slug == null || !contexto.categorias().containsKey(slug)) continue;
            categorias.findBySlug(slug).ifPresent(e::setCategoria);
            n++;
        }
        return n;
    }

    // Marca un pendiente como DUPLICADO de otro (no lo borra; queda trazable con su motivo).
    private void marcarDuplicado(CandidatoEvento c, Long principal) {
        c.setEstado("DUPLICADO");
        c.setMotivoRevision("Equivalente al candidato #" + principal + " (reproceso)");
        c.setRevisadoEn(reloj.instant());
        c.setRevisadoPor("ingesta");
    }

    // Firma de un candidato (id null si aún no está guardado).
    static Firma firma(Long id, CandidatoEvento c) {
        return firma(id, c.getTitulo(), c.getFechaInicio(), c.getFechaFin(), c.getMunicipio() == null ? null : c.getMunicipio().getId(),
                c.getFuente() == null ? null : c.getFuente().getId(), c.getUrlOriginal(), c.getEstado(), c.getCalidad());
    }

    private static final Set<String> VACIAS = Set.of("de", "del", "la", "las", "el", "los", "y", "e", "en", "a", "al", "para", "con", "por",
            "un", "una", "unos", "unas", "su", "sus", "lo", "que", "se", "o", "u", "ya", "esta", "este", "nuestro", "nuestra", "llega", "vuelve");
    private static final java.util.regex.Pattern ROMANO = java.util.regex.Pattern.compile("c{0,3}(?:xc|xl|l?x{0,3})(?:ix|iv|v?i{0,3})"); // ordinal romano válido (no «civil»)

    // Firma a partir de los datos sueltos: palabras significativas (sin vacías) y distintivos (números y ordinales romanos).
    static Firma firma(Long id, String titulo, LocalDate inicio, LocalDate fin, Long municipioId, Long fuenteId, String url, String estado, int calidad) {
        Set<String> palabras = new LinkedHashSet<>(), distintivos = new TreeSet<>();
        for (String p : ClasificadorCandidatos.normalizar(titulo).split(" ")) {
            if (p.isEmpty() || VACIAS.contains(p)) continue;
            if (p.chars().allMatch(Character::isDigit) || (ROMANO.matcher(p).matches() && p.length() >= 2)) distintivos.add(p);
            else palabras.add(p);
        }
        return new Firma(id, palabras, distintivos, inicio, fin, municipioId, fuenteId, urlCanonica(url), estado, calidad);
    }

    // Primer candidato equivalente de la lista (o null).
    static Firma equivalente(Firma f, List<Firma> otras) {
        for (Firma o : otras) {
            if (f.candidatoId() != null && f.candidatoId().equals(o.candidatoId())) continue;
            if (equivalentes(f, o)) return o;
        }
        return null;
    }

    // Dos candidatos son el mismo evento si tienen los mismos números y ordinales en el título (ediciones distintas NO se
    // fusionan), fechas compatibles (se solapan, o a alguno le falta la fecha) y, además, la misma URL canónica o el mismo
    // municipio (o fuente) con las palabras significativas del título casi idénticas. Sin fecha en uno de los dos, nunca se
    // fusiona con un candidato ya APROBADO salvo por la misma URL (sería otra edición del mismo título).
    static boolean equivalentes(Firma a, Firma b) {
        if (!a.distintivos().equals(b.distintivos())) return false;
        if (a.inicio() != null && b.inicio() != null) {
            LocalDate finA = a.fin() != null ? a.fin() : a.inicio(), finB = b.fin() != null ? b.fin() : b.inicio();
            if (a.inicio().isAfter(finB) || b.inicio().isAfter(finA)) return false;
        }
        boolean mismaUrl = a.url() != null && a.url().equals(b.url());
        if (mismaUrl) return true;
        if ((a.inicio() == null || b.inicio() == null) && ("APROBADO".equals(a.estado()) || "APROBADO".equals(b.estado()))) return false;
        boolean mismoAmbito = (a.municipioId() != null && a.municipioId().equals(b.municipioId()))
                || (a.fuenteId() != null && a.fuenteId().equals(b.fuenteId()));
        if (!mismoAmbito) return false;
        Set<String> comunes = new HashSet<>(a.palabras());
        comunes.retainAll(b.palabras());
        int menor = Math.min(a.palabras().size(), b.palabras().size());
        int union = a.palabras().size() + b.palabras().size() - comunes.size();
        if (menor == 0) return false;
        boolean contenido = comunes.size() >= Math.max(1, Math.ceil(menor * 0.8));
        return contenido && (comunes.size() >= 2 || menor == 1 && union == 1) && comunes.size() * 2 >= union;
    }

    // URL canónica para comparar: sin fragmento, sin parámetros de campaña (utm_*, fbclid, gclid), host en minúsculas sin
    // «www.» y sin barra final. Malformada o null → null.
    static String urlCanonica(String url) {
        if (url == null || url.isBlank()) return null;
        try {
            URI u = URI.create(url.strip());
            if (u.getHost() == null) return null;
            String host = u.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
            String ruta = u.getRawPath() == null ? "" : u.getRawPath().replaceAll("/+$", "");
            String consulta = u.getRawQuery() == null ? null : Arrays.stream(u.getRawQuery().split("&"))
                    .filter(p -> !p.matches("(?i)(utm_[a-z]+|fbclid|gclid|mc_[a-z]+)(=.*)?")).sorted().reduce((x, y) -> x + "&" + y).orElse(null);
            return host + ruta + (consulta == null ? "" : "?" + consulta);
        } catch (IllegalArgumentException mal) {
            return null;
        }
    }

    private static String recortar(String v, int maximo) {
        return v == null || v.length() <= maximo ? v : v.substring(0, maximo - 1) + "…";
    }

    // Política de publicación automática: todo debe cumplirse (fechas y lugar del propio feed o API, nunca deducidos del texto ni
    // tomados de la página del artículo, cuyo JSON-LD podría ser de otro evento); por defecto la global está desactivada. Además, el
    // clasificador debe considerarlo un próximo evento (sin incoherencias geográficas ni dudas de fecha) y la fuente no puede
    // tener un riesgo de seguridad anotado (spam o posible compromiso: hallazgo I4), aunque conserve confianza ALTA.
    boolean puedePublicarseSolo(FuenteEvento f, CandidatoEvento c) {
        return publicacionAutomaticaGlobal && f.isPublicacionAutomatica() && f.isVerificada() && "ALTA".equals(f.getConfianza())
                && !AdminIngestaService.riesgoSeguridad(f)
                && ClasificadorCandidatos.PROXIMO_EVENTO.equals(c.getClasificacion())
                && c.getMunicipio() != null && c.getFechaInicio() != null && c.getLugar() != null && c.getUrlOriginal() != null
                && "PROGRAMADO".equals(c.getEstadoEvento()) && c.getCalidad() >= CALIDAD_MINIMA_PUBLICACION
                && !Objects.toString(c.getEstrategiaExtraccion(), "").matches(".*\\+(TEXTO|LUGAR|PAGINA).*"); // texto libre o página del artículo: siempre se revisa
    }

    // Política automática ampliada (autorizada por el propietario el 2026-12-12) para lo leído del texto de la propia fuente
    // (+TEXTO, +LUGAR y +PAGINA con texto): todas las condiciones de la política base y, además, que el evento empiece en los
    // próximos 30 días (365 si son datos estructurados de una fuente del grupo DEPORTES; lo leído del texto, siempre 30). Las fechas leídas tienen que ser un día o un intervalo continuo (nunca días sueltos ni recurrencias)
    // y el lugar leído tiene que tener nombre propio («Bodegas de El Charcón», no «parque»). Los datos que solo vienen del
    // JSON-LD de la página (+PAGINA sin +TEXTO, aunque el lugar salga del texto) siguen sin publicarse solos, ni un texto que
    // cita otras fechas de actividades distintas (un programa).
    boolean puedePublicarseSolo(FuenteEvento f, CandidatoEvento c, ExtractorTexto.DatosTexto texto) {
        LocalDate hoy = LocalDate.now(reloj.withZone(CalendarioEventos.MADRID));
        String marcas = Objects.toString(c.getEstrategiaExtraccion(), "");
        boolean estructurado = !marcas.matches(".*\\+(TEXTO|LUGAR|PAGINA).*");
        int horizonte = estructurado && "DEPORTES".equals(f.getGrupo()) ? DIAS_PUBLICACION_DEPORTES : DIAS_PUBLICACION_AUTOMATICA;
        if (c.getFechaInicio() == null || c.getFechaInicio().isAfter(hoy.plusDays(horizonte))) return false;
        if (estructurado) return puedePublicarseSolo(f, c);
        boolean fechasDelTexto = marcas.contains("+TEXTO"), lugarDelTexto = marcas.contains("+LUGAR");
        if (marcas.contains("+PAGINA") && !fechasDelTexto) return false; // las fechas vendrían del JSON-LD de la página
        if (fechasDelTexto && (texto == null || texto.intervalo() == null || texto.intervalo().diasSueltos() || texto.recurrencia() != null
                || texto.variasFechas() || !texto.intervalo().inicio().equals(c.getFechaInicio()))) return false;
        if (lugarDelTexto && (!lugarConNombrePropio(c.getLugar()) || soloMunicipio(c.getLugar(), c.getMunicipio()))) return false;
        String base = marcas.replaceAll("\\+(TEXTO|LUGAR|PAGINA)", "");
        CandidatoEvento comoBase = new CandidatoEvento();
        comoBase.setMunicipio(c.getMunicipio());
        comoBase.setFechaInicio(c.getFechaInicio());
        comoBase.setLugar(c.getLugar());
        comoBase.setUrlOriginal(c.getUrlOriginal());
        comoBase.setEstadoEvento(c.getEstadoEvento());
        comoBase.setCalidad(c.getCalidad());
        comoBase.setClasificacion(c.getClasificacion());
        comoBase.setEstrategiaExtraccion(base);
        return puedePublicarseSolo(f, comoBase);
    }

    // Un evento reconocido solo por su texto (el titular no nombra la actividad, p. ej. «Pueblos con Vida en Navidad») que
    // coincide en municipio y día con otro candidato vigente puede ser un anuncio conjunto de actividades ya recogidas: se
    // deja para revisión en vez de arriesgar un duplicado con otro título.
    static boolean anuncioConOtroEseDia(CandidatoEvento c, ContextoClasificacion contexto) {
        if (c.getFechaInicio() == null || c.getMunicipio() == null || ClasificadorCandidatos.tituloNombraActividad(c.getTitulo())) return false;
        LocalDate fin = c.getFechaFin() != null ? c.getFechaFin() : c.getFechaInicio();
        return contexto.firmas().stream().anyMatch(o -> !Objects.equals(o.candidatoId(), c.getId()) && o.inicio() != null
                && Objects.equals(o.municipioId(), c.getMunicipio().getId()) && ("APROBADO".equals(o.estado()) || "PENDIENTE".equals(o.estado()))
                && !o.inicio().isAfter(fin) && !(o.fin() != null ? o.fin() : o.inicio()).isBefore(c.getFechaInicio()));
    }

    // Un lugar que solo nombra el municipio («Miraflores de la Sierra (Madrid)») no es un lugar concreto del evento.
    static boolean soloMunicipio(String lugar, Municipio municipio) {
        if (lugar == null || municipio == null) return false;
        String l = ClasificadorCandidatos.normalizar(lugar.replaceAll("\\([^)]*\\)", " ")).replaceAll("\\b(?:madrid|comunidad de madrid|espana)\\b", " ")
                .replaceAll("\\s+", " ").strip();
        String nombre = ClasificadorCandidatos.normalizar(municipio.getNombre());
        return l.isEmpty() || l.equals(nombre) || l.equals(ClasificadorCandidatos.normalizar(municipio.getSlug())) || nombre.startsWith(l + " ");
    }

    // Un lugar leído del texto es concreto si, tras la primera palabra, lleva otra con mayúscula inicial (nombre propio).
    static boolean lugarConNombrePropio(String lugar) {
        if (lugar == null) return false;
        String[] palabras = lugar.trim().split("\\s+");
        for (int i = 1; i < palabras.length; i++) if (!palabras[i].isEmpty() && Character.isUpperCase(palabras[i].codePointAt(0))) return true;
        return false;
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

    // Busca un evento del mismo municipio y fecha con el mismo título normalizado o equivalente (mismas palabras
    // significativas y mismos números de edición). municipioId: el de la fuente o, en fuentes comarcales y regionales, el
    // sugerido por el clasificador (así un agregador no repite una prueba ya publicada por otra fuente).
    private Long eventoExistente(Long municipioId, EventoExtraido e) {
        if (municipioId == null || e.fechaInicio() == null) return null;
        String titulo = AdminComercioService.normalizarNombre(e.titulo());
        Firma propia = firma(null, e.titulo(), e.fechaInicio(), null, municipioId, null, null, null, 0);
        return eventos.findByMunicipioIdAndFechaInicio(municipioId, e.fechaInicio()).stream()
                .filter(ev -> AdminComercioService.normalizarNombre(ev.getTitulo()).equals(titulo)
                        || equivalentes(propia, firma(null, ev.getTitulo(), e.fechaInicio(), null, municipioId, null, null, null, 0)))
                .map(Evento::getId).findFirst().orElse(null);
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

    // Envío público: queda pendiente de revisión con el contacto (no publicado). El honeypot se valida en el DTO. Solo para
    // municipios activos de la guía, los mismos que ofrece el formulario.
    @Transactional
    public void registrarEnvioPublico(SolicitudEventoDto d) {
        Municipio municipio = municipios.findBySlug(d.municipio()).filter(Municipio::isActivo).filter(Municipio::esDeLaGuia)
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

    // Hosts de una fuente (web y feed): los únicos desde los que se leen páginas originales de sus artículos.
    private static Set<String> hostsDe(FuenteEvento f) {
        Set<String> hosts = new HashSet<>();
        for (String u : new String[]{f.getUrl(), f.getUrlFeed()}) {
            if (u == null) continue;
            try { String h = URI.create(u).getHost(); if (h != null) hosts.add(h.toLowerCase(Locale.ROOT)); }
            catch (IllegalArgumentException ignorado) { /* URL mal formada: no amplía la lista */ }
        }
        return hosts;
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
