package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

// Suscripción con doble confirmación a los recordatorios de una carrera. Tokens solo como huella SHA-256.
@Entity
@Table(name = "suscripcion_recordatorio")
public class SuscripcionRecordatorio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "evento_id")
    private Long eventoId;
    private String email;
    @Column(name = "email_huella")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String emailHuella;
    private String tipos;
    private String estado;
    @Column(name = "token_confirmacion")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String tokenConfirmacion;
    @Column(name = "token_baja")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String tokenBaja;
    private String consentimiento;
    @Column(name = "fecha_referencia")
    private LocalDate fechaReferencia;
    @Column(name = "estado_referencia")
    private String estadoReferencia;
    @Column(name = "caduca_en")
    private Instant caducaEn;
    @Column(name = "ultima_confirmacion_enviada")
    private Instant ultimaConfirmacionEnviada;
    @Column(name = "confirmada_en")
    private Instant confirmadaEn;
    @Column(name = "baja_en")
    private Instant bajaEn;

    protected SuscripcionRecordatorio() {}

    public SuscripcionRecordatorio(Long eventoId, String emailHuella) {
        this.eventoId = eventoId;
        this.emailHuella = emailHuella;
    }

    public Long getId() { return id; }
    public Long getEventoId() { return eventoId; }
    public String getEmail() { return email; }
    public String getEmailHuella() { return emailHuella; }
    public String getTipos() { return tipos; }
    public String getEstado() { return estado; }
    public String getTokenConfirmacion() { return tokenConfirmacion; }
    public String getTokenBaja() { return tokenBaja; }
    public String getConsentimiento() { return consentimiento; }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
    public String getEstadoReferencia() { return estadoReferencia; }
    public Instant getCaducaEn() { return caducaEn; }
    public Instant getUltimaConfirmacionEnviada() { return ultimaConfirmacionEnviada; }
    public Instant getConfirmadaEn() { return confirmadaEn; }
    public Instant getBajaEn() { return bajaEn; }

    public void setEmail(String email) { this.email = email; }
    public void setTipos(String tipos) { this.tipos = tipos; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setTokenConfirmacion(String tokenConfirmacion) { this.tokenConfirmacion = tokenConfirmacion; }
    public void setTokenBaja(String tokenBaja) { this.tokenBaja = tokenBaja; }
    public void setConsentimiento(String consentimiento) { this.consentimiento = consentimiento; }
    public void setFechaReferencia(LocalDate fechaReferencia) { this.fechaReferencia = fechaReferencia; }
    public void setEstadoReferencia(String estadoReferencia) { this.estadoReferencia = estadoReferencia; }
    public void setCaducaEn(Instant caducaEn) { this.caducaEn = caducaEn; }
    public void setUltimaConfirmacionEnviada(Instant v) { this.ultimaConfirmacionEnviada = v; }
    public void setConfirmadaEn(Instant confirmadaEn) { this.confirmadaEn = confirmadaEn; }
    public void setBajaEn(Instant bajaEn) { this.bajaEn = bajaEn; }
}
