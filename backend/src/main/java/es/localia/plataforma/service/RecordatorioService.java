package es.localia.plataforma.service;

import es.localia.plataforma.dto.RecordatorioDtos.EstadoSuscripcionDto;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.EnvioRecordatorioRepository;
import es.localia.plataforma.repository.SuscripcionRecordatorioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

// Recordatorios opt-in de carreras: alta con doble confirmación, baja en un clic, avisos de apertura y cierre de
// inscripción publicados, 7 días y 24 horas antes y cambios confirmados de fecha o estado. Cada aviso tiene una clave
// única (nunca se repite), se descarta si llega más de 12 h tarde y se reintenta como máximo 3 veces si falla.
@Service
public class RecordatorioService {
    private static final Logger log = LoggerFactory.getLogger(RecordatorioService.class);
    public static final String CONSENTIMIENTO = "Acepto recibir por email los avisos elegidos sobre esta carrera. Sin publicidad. "
            + "Puedo darme de baja en cualquier momento con el enlace de cada correo. (v1)";
    static final Duration CADUCIDAD_CONFIRMACION = Duration.ofHours(48);
    static final Duration MARGEN_TARDIO = Duration.ofHours(12);
    static final Duration ESPERA_REENVIO_CONFIRMACION = Duration.ofMinutes(10);
    static final int MAXIMO_INTENTOS = 3;
    static final LocalTime HORA_AVISO = LocalTime.of(9, 0);

    // Aviso calculado para una suscripción: tipo, momento objetivo y clave única.
    public record Aviso(String tipo, Instant objetivo, String clave, String asunto, String texto) {}

    private final SuscripcionRecordatorioRepository suscripciones;
    private final EnvioRecordatorioRepository envios;
    private final CarreraService carreras;
    private final EntregaRecordatorios entrega;
    private final Clock reloj;
    private final String urlBase;
    private final byte[] secreto;
    private final boolean habilitado;

    public RecordatorioService(SuscripcionRecordatorioRepository suscripciones, EnvioRecordatorioRepository envios, CarreraService carreras,
                               EntregaRecordatorios entrega, Clock reloj,
                               @Value("${localia.recordatorios.url-base:https://proximolar.es}") String urlBase,
                               @Value("${localia.recordatorios.secreto:}") String secreto,
                               @Value("${localia.recordatorios.habilitado:false}") boolean habilitado) {
        this.suscripciones = suscripciones;
        this.envios = envios;
        this.carreras = carreras;
        this.entrega = entrega;
        this.reloj = reloj;
        this.urlBase = urlBase.replaceAll("/+$", "");
        if (secreto.isBlank() && "RESEND".equals(entrega.modo())) throw new IllegalStateException("Falta localia.recordatorios.secreto");
        // Sin secreto (solo en modo simulado) los enlaces de baja valen mientras dure el proceso.
        this.secreto = (secreto.isBlank() ? TokenSeguro.generar() : secreto).getBytes(StandardCharsets.UTF_8);
        this.habilitado = habilitado;
    }

    // Alta o renovación de una suscripción pendiente y envío del enlace de confirmación. Siempre responde igual (no revela
    // si el email ya estaba suscrito); una suscripción ya confirmada no cambia desde aquí.
    @Transactional
    public void suscribir(Long eventoId, String email, List<String> tipos) {
        Instant ahora = reloj.instant();
        Carrera c = carreras.carreraDeEvento(eventoId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se admiten avisos para este evento"));
        if (c.getEvento().getFinEfectivo().isBefore(ahora)) throw ErrorNegocio.invalido("La carrera ya se ha celebrado");
        String normalizado = email.trim().toLowerCase(Locale.ROOT);
        String huella = TokenSeguro.huella(normalizado);
        SuscripcionRecordatorio s = suscripciones.findByEventoIdAndEmailHuella(eventoId, huella).orElseGet(() -> {
            SuscripcionRecordatorio n = new SuscripcionRecordatorio(eventoId, huella);
            n.setTokenBaja(TokenSeguro.huella(TokenSeguro.generar()));
            return n;
        });
        if ("CONFIRMADA".equals(s.getEstado())) return;
        if (s.getUltimaConfirmacionEnviada() != null && s.getUltimaConfirmacionEnviada().isAfter(ahora.minus(ESPERA_REENVIO_CONFIRMACION))) return;
        String token = TokenSeguro.generar();
        s.setEmail(normalizado);
        s.setTipos(String.join(",", new TreeSet<>(tipos)));
        s.setEstado("PENDIENTE");
        s.setTokenConfirmacion(TokenSeguro.huella(token));
        s.setConsentimiento(CONSENTIMIENTO);
        s.setCaducaEn(ahora.plus(CADUCIDAD_CONFIRMACION));
        s.setUltimaConfirmacionEnviada(ahora);
        s.setBajaEn(null);
        suscripciones.saveAndFlush(s);
        s.setTokenBaja(TokenSeguro.huella(tokenBaja(s.getId())));
        Evento e = c.getEvento();
        entrega.entregar(new EntregaRecordatorios.Mensaje(s.getId(), "CONFIRMACION", normalizado, "Confirma tus avisos de " + e.getTitulo(),
                "Has pedido avisos por email sobre " + e.getTitulo() + ".\n\nConfírmalo aquí (caduca en 48 horas):\n" + urlBase
                        + "/carreras/recordatorios/confirmar?token=" + token + "\n\nSi no lo has pedido tú, ignora este correo: no recibirás nada más."));
    }

    // Confirma una suscripción pendiente y no caducada; guarda la fecha y el estado del evento como referencia de cambios.
    @Transactional
    public EstadoSuscripcionDto confirmar(String token) {
        Instant ahora = reloj.instant();
        SuscripcionRecordatorio s = suscripciones.findByTokenConfirmacion(TokenSeguro.huella(token))
                .filter(x -> x.getCaducaEn().isAfter(ahora)).orElseThrow(() -> ErrorNegocio.noEncontrado("El enlace no es válido o ha caducado"));
        Carrera c = carreras.carreraDeEvento(s.getEventoId()).orElseThrow(() -> ErrorNegocio.noEncontrado("La carrera ya no está publicada"));
        s.setEstado("CONFIRMADA");
        s.setTokenConfirmacion(null);
        s.setConfirmadaEn(ahora);
        s.setFechaReferencia(c.getEvento().getFechaInicio());
        s.setEstadoReferencia(c.getEvento().getEstadoEvento());
        return estado(s, c);
    }

    // Baja en un clic: borra el email y deja la huella para no duplicar. Repetirla no cambia nada.
    @Transactional
    public EstadoSuscripcionDto baja(String token) {
        SuscripcionRecordatorio s = suscripciones.findByTokenBaja(TokenSeguro.huella(token))
                .orElseThrow(() -> ErrorNegocio.noEncontrado("El enlace no es válido"));
        if (!"BAJA".equals(s.getEstado())) {
            s.setEstado("BAJA");
            s.setEmail(null);
            s.setTokenConfirmacion(null);
            s.setBajaEn(reloj.instant());
        }
        return estado(s, carreras.carreraDeEvento(s.getEventoId()).orElse(null));
    }

    // Ejecución periódica (desactivada por defecto): calcula y entrega los avisos debidos. La transacción se abre aquí porque
    // la llamada interna a procesar() no pasa por el proxy de Spring.
    @Scheduled(fixedDelayString = "${localia.recordatorios.intervalo:PT10M}", initialDelayString = "PT2M")
    @Transactional
    public void programado() {
        if (habilitado) procesar();
    }

    // Recorre las suscripciones confirmadas y entrega los avisos debidos; devuelve cuántos se entregaron.
    @Transactional
    public int procesar() {
        Instant ahora = reloj.instant();
        int borradas = suscripciones.borrarPendientesCaducadas(ahora);
        int entregados = 0;
        for (SuscripcionRecordatorio s : suscripciones.findByEstadoOrderByIdAsc("CONFIRMADA")) {
            Optional<Carrera> c = carreras.carreraDeEvento(s.getEventoId());
            if (c.isEmpty()) continue;
            String ficha = urlBase + "/" + c.get().getEvento().getMunicipio().getSlug() + "/agenda/" + c.get().getEvento().getSlug();
            String baja = urlBase + "/carreras/recordatorios/baja?token=" + tokenBaja(s.getId());
            for (Aviso a : avisosDebidos(s, c.get(), ahora, ficha, baja)) {
                if (entregar(s, a, ahora)) {
                    entregados++;
                    if ("CAMBIO".equals(a.tipo())) {
                        s.setFechaReferencia(c.get().getEvento().getFechaInicio());
                        s.setEstadoReferencia(c.get().getEvento().getEstadoEvento());
                    }
                }
            }
        }
        if (borradas > 0 || entregados > 0) log.info("operacion=procesar_recordatorios entregados={} pendientes_caducadas={}", entregados, borradas);
        return entregados;
    }

    // Entrega un aviso una sola vez: si su clave ya existe y no está en error reintentable, no hace nada.
    private boolean entregar(SuscripcionRecordatorio s, Aviso a, Instant ahora) {
        EnvioRecordatorio envio = envios.findByClave(a.clave()).orElse(null);
        if (envio != null && !("ERROR".equals(envio.getEstado()) && envio.getIntentos() < MAXIMO_INTENTOS)) return false;
        if (envio == null) envio = envios.save(new EnvioRecordatorio(s.getId(), a.tipo(), a.clave(), a.objetivo()));
        envio.setIntentos(envio.getIntentos() + 1);
        try {
            envio.setEstado(entrega.entregar(new EntregaRecordatorios.Mensaje(s.getId(), a.tipo(), s.getEmail(), a.asunto(), a.texto())));
            envio.setEnviadoEn(ahora);
            envio.setError(null);
            return true;
        } catch (RuntimeException ex) {
            envio.setEstado("ERROR");
            envio.setError(ex.getClass().getSimpleName());
            log.warn("operacion=recordatorio_fallido tipo={} suscripcion={} intento={}", a.tipo(), s.getId(), envio.getIntentos());
            return false;
        }
    }

    // Avisos debidos ahora para una suscripción, solo con datos publicados: fecha de la edición (7 días y 24 h antes, a las
    // 9:00 si no hay hora), apertura y cierre de inscripción solo de capas revisadas con fecha (y hora, para el cierre)
    // publicadas, y cambio de fecha o estado respecto a la referencia. Nada tras la salida ni para carreras canceladas
    // (salvo el aviso del cambio). Un aviso que llega más de 12 h tarde se omite.
    static List<Aviso> avisosDebidos(SuscripcionRecordatorio s, Carrera c, Instant ahora, String ficha, String baja) {
        Evento e = c.getEvento();
        Set<String> tipos = new HashSet<>(Arrays.asList(s.getTipos().split(",")));
        ZoneId zona = e.getMunicipio().getProvincia() == null ? CalendarioEventos.MADRID : ZoneId.of(e.getMunicipio().getProvincia().getZonaHoraria());
        Instant inicio = ZonedDateTime.of(e.getFechaInicio(), e.getHoraInicio() == null ? HORA_AVISO : e.getHoraInicio(), zona).toInstant();
        String fecha = e.getFechaInicio() + (e.getHoraInicio() == null ? "" : "T" + e.getHoraInicio());
        String pie = "\n\nFicha: " + ficha + "\nConfirma siempre en la web oficial de la organización.\nDarte de baja: " + baja;
        List<Aviso> r = new ArrayList<>();
        String estado = e.getEstadoEvento() == null ? "PROGRAMADO" : e.getEstadoEvento();
        if (tipos.contains("CAMBIO") && s.getFechaReferencia() != null
                && (!s.getFechaReferencia().equals(e.getFechaInicio()) || !estado.equals(Objects.toString(s.getEstadoReferencia(), "PROGRAMADO")))) {
            String que = "CANCELADO".equals(estado) ? "se ha cancelado" : "APLAZADO".equals(estado) ? "se ha aplazado"
                    : "ha cambiado de fecha: ahora es el " + e.getFechaInicio();
            r.add(new Aviso("CAMBIO", ahora, s.getId() + ":CAMBIO:" + e.getFechaInicio() + ":" + estado, "Cambio en " + e.getTitulo(),
                    e.getTitulo() + " " + que + " (dato publicado y revisado en ProxiMolar)." + pie));
        }
        if ("CANCELADO".equals(estado) || "APLAZADO".equals(estado) || !inicio.isAfter(ahora)) return r;
        if (tipos.contains("CARRERA_7D")) debido(r, ahora, inicio, new Aviso("CARRERA_7D", inicio.minus(Duration.ofDays(7)),
                s.getId() + ":CARRERA_7D:" + fecha, "Falta una semana: " + e.getTitulo(), e.getTitulo() + " es dentro de 7 días, el " + e.getFechaInicio() + "." + pie));
        if (tipos.contains("CARRERA_24H")) debido(r, ahora, inicio, new Aviso("CARRERA_24H", inicio.minus(Duration.ofHours(24)),
                s.getId() + ":CARRERA_24H:" + fecha, "Mañana: " + e.getTitulo(), e.getTitulo() + " es mañana, el " + e.getFechaInicio()
                + (e.getHoraInicio() == null ? "" : " a las " + e.getHoraInicio()) + "." + pie));
        if (c.isDetectada()) return r;
        String ins = c.getEstadoInscripcion();
        boolean cerrada = "CERRADA".equals(ins) || "COMPLETA".equals(ins);
        if (tipos.contains("APERTURA") && c.getInscripcionAbre() != null && !cerrada) {
            Instant abre = ZonedDateTime.of(c.getInscripcionAbre(), HORA_AVISO, zona).toInstant();
            debido(r, ahora, inicio, new Aviso("APERTURA", abre, s.getId() + ":APERTURA:" + c.getInscripcionAbre(), "Abre la inscripción: " + e.getTitulo(),
                    "La organización publicó que la inscripción de " + e.getTitulo() + " abre el " + c.getInscripcionAbre() + "." + pie));
        }
        if (tipos.contains("CIERRE_48H") && c.getInscripcionCierra() != null && c.getInscripcionCierraHora() != null && !cerrada) {
            Instant cierre = ZonedDateTime.of(c.getInscripcionCierra(), c.getInscripcionCierraHora(), zona).toInstant();
            Aviso a = new Aviso("CIERRE_48H", cierre.minus(Duration.ofHours(48)), s.getId() + ":CIERRE_48H:" + c.getInscripcionCierra() + "T" + c.getInscripcionCierraHora(),
                    "Cierra la inscripción: " + e.getTitulo(), "La inscripción de " + e.getTitulo() + " cierra el " + c.getInscripcionCierra() + " a las "
                    + c.getInscripcionCierraHora() + " (según la organización)." + pie);
            if (ahora.isBefore(cierre)) debido(r, ahora, inicio, a);
        }
        return r;
    }

    private static void debido(List<Aviso> r, Instant ahora, Instant inicio, Aviso a) {
        if (!ahora.isBefore(a.objetivo()) && ahora.isBefore(a.objetivo().plus(MARGEN_TARDIO)) && ahora.isBefore(inicio)) r.add(a);
    }

    // Token de baja derivado (HMAC) del id: no se guarda en claro y se puede incluir en cada correo.
    String tokenBaja(Long id) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(("baja:" + id).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static EstadoSuscripcionDto estado(SuscripcionRecordatorio s, Carrera c) {
        Evento e = c == null ? null : c.getEvento();
        return new EstadoSuscripcionDto(s.getEstado(), e == null ? null : e.getTitulo(),
                e == null ? null : "/" + e.getMunicipio().getSlug() + "/agenda/" + e.getSlug(), List.of(s.getTipos().split(",")));
    }
}
