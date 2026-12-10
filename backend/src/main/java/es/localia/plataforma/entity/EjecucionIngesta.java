package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Registro de cada ejecución de ingesta de una fuente, con sus recuentos.
@Entity
@Table(name = "ejecucion_ingesta")
public class EjecucionIngesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fuente_id")
    private FuenteEvento fuente;
    @Column(name = "iniciada_por")
    private String iniciadaPor;
    @Column(name = "iniciada_en")
    private Instant iniciadaEn;
    @Column(name = "finalizada_en")
    private Instant finalizadaEn;
    @Column(name = "estado")
    private String estado;
    @Column(name = "recibidos")
    private int recibidos;
    @Column(name = "nuevos")
    private int nuevos;
    @Column(name = "duplicados")
    private int duplicados;
    @Column(name = "descartados")
    private int descartados;
    @Column(name = "publicados")
    private int publicados;
    @Column(name = "error")
    private String error;

    public EjecucionIngesta() {}

    public Long getId() { return id; }
    public FuenteEvento getFuente() { return fuente; }
    public void setFuente(FuenteEvento fuente) { this.fuente = fuente; }
    public String getIniciadaPor() { return iniciadaPor; }
    public void setIniciadaPor(String iniciadaPor) { this.iniciadaPor = iniciadaPor; }
    public Instant getIniciadaEn() { return iniciadaEn; }
    public void setIniciadaEn(Instant iniciadaEn) { this.iniciadaEn = iniciadaEn; }
    public Instant getFinalizadaEn() { return finalizadaEn; }
    public void setFinalizadaEn(Instant finalizadaEn) { this.finalizadaEn = finalizadaEn; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public int getRecibidos() { return recibidos; }
    public void setRecibidos(int recibidos) { this.recibidos = recibidos; }
    public int getNuevos() { return nuevos; }
    public void setNuevos(int nuevos) { this.nuevos = nuevos; }
    public int getDuplicados() { return duplicados; }
    public void setDuplicados(int duplicados) { this.duplicados = duplicados; }
    public int getDescartados() { return descartados; }
    public void setDescartados(int descartados) { this.descartados = descartados; }
    public int getPublicados() { return publicados; }
    public void setPublicados(int publicados) { this.publicados = publicados; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
