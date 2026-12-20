package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

// Historial de un aviso: su clave única impide enviarlo dos veces; intentos acotados si falla la entrega.
@Entity
@Table(name = "envio_recordatorio")
public class EnvioRecordatorio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "suscripcion_id")
    private Long suscripcionId;
    private String tipo;
    private String clave;
    private String estado;
    private int intentos;
    private String error;
    @Column(name = "programado_para")
    private Instant programadoPara;
    @Column(name = "enviado_en")
    private Instant enviadoEn;

    protected EnvioRecordatorio() {}

    public EnvioRecordatorio(Long suscripcionId, String tipo, String clave, Instant programadoPara) {
        this.suscripcionId = suscripcionId;
        this.tipo = tipo;
        this.clave = clave;
        this.programadoPara = programadoPara;
        this.estado = "PENDIENTE";
    }

    public Long getId() { return id; }
    public Long getSuscripcionId() { return suscripcionId; }
    public String getTipo() { return tipo; }
    public String getClave() { return clave; }
    public String getEstado() { return estado; }
    public int getIntentos() { return intentos; }
    public String getError() { return error; }
    public Instant getProgramadoPara() { return programadoPara; }
    public Instant getEnviadoEn() { return enviadoEn; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setIntentos(int intentos) { this.intentos = intentos; }
    public void setError(String error) { this.error = error; }
    public void setEnviadoEn(Instant enviadoEn) { this.enviadoEn = enviadoEn; }
}
