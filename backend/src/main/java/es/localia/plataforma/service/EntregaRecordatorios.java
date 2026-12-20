package es.localia.plataforma.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Entrega de los correos de recordatorios. Modo SIMULADO por defecto: no envía nada, lo registra sin el email y guarda
// los últimos mensajes en memoria (pruebas). El modo RESEND solo arranca si el propietario lo ha autorizado expresamente
// (localia.recordatorios.proveedor-autorizado=true), el correo está habilitado y hay remitente.
@Component
public class EntregaRecordatorios {
    private static final Logger log = LoggerFactory.getLogger(EntregaRecordatorios.class);

    public record Mensaje(Long suscripcionId, String tipo, String para, String asunto, String texto) {}

    private final String modo;
    private final ResendClient resend;
    private final String remitente;
    private final List<Mensaje> simulados = Collections.synchronizedList(new ArrayList<>());

    public EntregaRecordatorios(@Value("${localia.recordatorios.modo:SIMULADO}") String modo,
                                @Value("${localia.recordatorios.proveedor-autorizado:false}") boolean autorizado,
                                @Value("${localia.mail.enabled:false}") boolean correoHabilitado,
                                @Value("${localia.resend.from:}") String remitente, ResendClient resend) {
        if (!"SIMULADO".equals(modo) && !"RESEND".equals(modo)) throw new IllegalStateException("localia.recordatorios.modo debe ser SIMULADO o RESEND");
        if ("RESEND".equals(modo) && (!autorizado || !correoHabilitado || remitente.isBlank())) {
            throw new IllegalStateException("Recordatorios en modo RESEND sin autorización expresa, correo habilitado y remitente");
        }
        this.modo = modo;
        this.resend = resend;
        this.remitente = remitente;
        log.info("operacion=configurar_recordatorios modo={}", modo);
    }

    // Entrega un mensaje; devuelve SIMULADO o ENVIADO. Los fallos se propagan para que el llamante los registre.
    public String entregar(Mensaje m) {
        if ("SIMULADO".equals(modo)) {
            simulados.add(m);
            if (simulados.size() > 200) simulados.remove(0);
            log.info("operacion=recordatorio_simulado tipo={} suscripcion={}", m.tipo(), m.suscripcionId());
            return "SIMULADO";
        }
        resend.enviar(remitente, m.para(), m.asunto(), m.texto());
        log.info("operacion=recordatorio_enviado tipo={} suscripcion={}", m.tipo(), m.suscripcionId());
        return "ENVIADO";
    }

    public String modo() { return modo; }

    // Copia de los mensajes simulados (solo para pruebas y diagnóstico local).
    public List<Mensaje> simulados() { synchronized (simulados) { return List.copyOf(simulados); } }
}
