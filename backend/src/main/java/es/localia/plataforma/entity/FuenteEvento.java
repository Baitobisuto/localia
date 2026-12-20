package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Fuente registrada de eventos (web municipal, feed, API…). Sus flags controlan la ingesta y la publicación automática.
@Entity
@Table(name = "fuente_evento")
public class FuenteEvento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "municipio_id")
    private Municipio municipio;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "tipo")
    private String tipo;
    @Column(name = "grupo")
    private String grupo;
    @Column(name = "url")
    private String url;
    @Column(name = "estrategia")
    private String estrategia;
    @Column(name = "url_feed")
    private String urlFeed;
    @Column(name = "frecuencia")
    private String frecuencia;
    @Column(name = "confianza")
    private String confianza;
    @Column(name = "restricciones")
    private String restricciones;
    @Column(name = "evidencia")
    private String evidencia;
    @Column(name = "verificada")
    private boolean verificada;
    @Column(name = "fecha_revision")
    private LocalDate fechaRevision;
    @Column(name = "activa")
    private boolean activa;
    // AGENDA o CARRERAS; ámbito y territorio de las fuentes supramunicipales (federaciones, circuitos). Solo lectura aquí.
    @Column(name = "vertical", insertable = false, updatable = false)
    private String vertical;
    @Column(name = "ambito_territorial", insertable = false, updatable = false)
    private String ambitoTerritorial;
    @Column(name = "comunidad_id", insertable = false, updatable = false)
    private Integer comunidadId;
    @Column(name = "provincia_id", insertable = false, updatable = false)
    private Integer provinciaId;
    @Column(name = "ingesta_habilitada")
    private boolean ingestaHabilitada;
    @Column(name = "publicacion_automatica")
    private boolean publicacionAutomatica;
    @Column(name = "ultima_ejecucion")
    private Instant ultimaEjecucion;
    @Column(name = "ultimo_resultado")
    private String ultimoResultado;
    @Column(name = "errores_consecutivos")
    private int erroresConsecutivos;
    // SHA-256 de los eventos extraídos en la última ejecución correcta (ingesta incremental).
    @Column(name = "huella_contenido", length = 64)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String huellaContenido;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    public FuenteEvento() {}

    public Long getId() { return id; }
    public Municipio getMunicipio() { return municipio; }
    public String getVertical() { return vertical; }
    public String getAmbitoTerritorial() { return ambitoTerritorial; }
    public Integer getComunidadId() { return comunidadId; }
    public Integer getProvinciaId() { return provinciaId; }
    public void setMunicipio(Municipio municipio) { this.municipio = municipio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getGrupo() { return grupo; }
    public void setGrupo(String grupo) { this.grupo = grupo; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getEstrategia() { return estrategia; }
    public void setEstrategia(String estrategia) { this.estrategia = estrategia; }
    public String getUrlFeed() { return urlFeed; }
    public void setUrlFeed(String urlFeed) { this.urlFeed = urlFeed; }
    public String getFrecuencia() { return frecuencia; }
    public void setFrecuencia(String frecuencia) { this.frecuencia = frecuencia; }
    public String getConfianza() { return confianza; }
    public void setConfianza(String confianza) { this.confianza = confianza; }
    public String getRestricciones() { return restricciones; }
    public void setRestricciones(String restricciones) { this.restricciones = restricciones; }
    public String getEvidencia() { return evidencia; }
    public void setEvidencia(String evidencia) { this.evidencia = evidencia; }
    public boolean isVerificada() { return verificada; }
    public void setVerificada(boolean verificada) { this.verificada = verificada; }
    public LocalDate getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(LocalDate fechaRevision) { this.fechaRevision = fechaRevision; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public boolean isIngestaHabilitada() { return ingestaHabilitada; }
    public void setIngestaHabilitada(boolean ingestaHabilitada) { this.ingestaHabilitada = ingestaHabilitada; }
    public boolean isPublicacionAutomatica() { return publicacionAutomatica; }
    public void setPublicacionAutomatica(boolean publicacionAutomatica) { this.publicacionAutomatica = publicacionAutomatica; }
    public Instant getUltimaEjecucion() { return ultimaEjecucion; }
    public void setUltimaEjecucion(Instant ultimaEjecucion) { this.ultimaEjecucion = ultimaEjecucion; }
    public String getUltimoResultado() { return ultimoResultado; }
    public void setUltimoResultado(String ultimoResultado) { this.ultimoResultado = ultimoResultado; }
    public int getErroresConsecutivos() { return erroresConsecutivos; }
    public void setErroresConsecutivos(int erroresConsecutivos) { this.erroresConsecutivos = erroresConsecutivos; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getHuellaContenido() { return huellaContenido; }
    public void setHuellaContenido(String huellaContenido) { this.huellaContenido = huellaContenido; }
}
