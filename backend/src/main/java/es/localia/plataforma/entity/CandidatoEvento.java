package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Evento detectado por la ingesta o enviado por el público, pendiente de revisión. Su contenido es dato no fiable.
@Entity
@Table(name = "candidato_evento")
public class CandidatoEvento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fuente_id")
    private FuenteEvento fuente;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ejecucion_id")
    private EjecucionIngesta ejecucion;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "municipio_id")
    private Municipio municipio;
    @Column(name = "origen")
    private String origen;
    @Column(name = "huella", length = 64)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String huella;
    @Column(name = "id_externo")
    private String idExterno;
    @Column(name = "titulo")
    private String titulo;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;
    @Column(name = "hora_inicio")
    private LocalTime horaInicio;
    @Column(name = "fecha_fin")
    private LocalDate fechaFin;
    @Column(name = "hora_fin")
    private LocalTime horaFin;
    @Column(name = "lugar")
    private String lugar;
    @Column(name = "direccion")
    private String direccion;
    @Column(name = "gratuito")
    private Boolean gratuito;
    @Column(name = "precio")
    private String precio;
    @Column(name = "organizador")
    private String organizador;
    @Column(name = "url_original")
    private String urlOriginal;
    @Column(name = "estado_evento")
    private String estadoEvento;
    @Column(name = "calidad")
    private int calidad;
    @Column(name = "avisos")
    private String avisos;
    @Column(name = "estado")
    private String estado;
    @Column(name = "motivo_revision")
    private String motivoRevision;
    @Column(name = "evento_id")
    private Long eventoId;
    @Column(name = "contacto_nombre")
    private String contactoNombre;
    @Column(name = "contacto_email")
    private String contactoEmail;
    @Column(name = "consentimiento_privacidad")
    private Boolean consentimientoPrivacidad;
    @Column(name = "version_privacidad")
    private String versionPrivacidad;
    @Column(name = "recibido_en")
    private Instant recibidoEn;
    @Column(name = "revisado_en")
    private Instant revisadoEn;
    @Column(name = "revisado_por")
    private String revisadoPor;
    // Sugerencias del clasificador determinista (V18): nunca sustituyen a los datos extraídos.
    @Column(name = "clasificacion")
    private String clasificacion;
    @Column(name = "motivo_clasificacion")
    private String motivoClasificacion;
    @Column(name = "municipio_sugerido_id")
    private Long municipioSugeridoId;
    @Column(name = "categoria_sugerida_id")
    private Long categoriaSugeridaId;
    @Column(name = "fecha_detectada")
    private LocalDate fechaDetectada;
    // Evidencia de extracción (V18).
    @Column(name = "fecha_publicacion_origen")
    private Instant fechaPublicacionOrigen;
    @Column(name = "estrategia_extraccion")
    private String estrategiaExtraccion;
    @Column(name = "fragmento_evidencia")
    private String fragmentoEvidencia;
    // Cambio que la fuente publica de un elemento ya aprobado (otra fecha, cancelación o aplazamiento), pendiente de revisión.
    @Column(name = "cambio_detectado")
    private String cambioDetectado;
    @Column(name = "cambio_detectado_en")
    private Instant cambioDetectadoEn;

    public CandidatoEvento() {}

    public Long getId() { return id; }
    public FuenteEvento getFuente() { return fuente; }
    public void setFuente(FuenteEvento fuente) { this.fuente = fuente; }
    public EjecucionIngesta getEjecucion() { return ejecucion; }
    public void setEjecucion(EjecucionIngesta ejecucion) { this.ejecucion = ejecucion; }
    public Municipio getMunicipio() { return municipio; }
    public void setMunicipio(Municipio municipio) { this.municipio = municipio; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getHuella() { return huella; }
    public void setHuella(String huella) { this.huella = huella; }
    public String getIdExterno() { return idExterno; }
    public void setIdExterno(String idExterno) { this.idExterno = idExterno; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public String getLugar() { return lugar; }
    public void setLugar(String lugar) { this.lugar = lugar; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public Boolean getGratuito() { return gratuito; }
    public void setGratuito(Boolean gratuito) { this.gratuito = gratuito; }
    public String getPrecio() { return precio; }
    public void setPrecio(String precio) { this.precio = precio; }
    public String getOrganizador() { return organizador; }
    public void setOrganizador(String organizador) { this.organizador = organizador; }
    public String getUrlOriginal() { return urlOriginal; }
    public void setUrlOriginal(String urlOriginal) { this.urlOriginal = urlOriginal; }
    public String getEstadoEvento() { return estadoEvento; }
    public void setEstadoEvento(String estadoEvento) { this.estadoEvento = estadoEvento; }
    public int getCalidad() { return calidad; }
    public void setCalidad(int calidad) { this.calidad = calidad; }
    public String getAvisos() { return avisos; }
    public void setAvisos(String avisos) { this.avisos = avisos; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getMotivoRevision() { return motivoRevision; }
    public void setMotivoRevision(String motivoRevision) { this.motivoRevision = motivoRevision; }
    public Long getEventoId() { return eventoId; }
    public void setEventoId(Long eventoId) { this.eventoId = eventoId; }
    public String getContactoNombre() { return contactoNombre; }
    public void setContactoNombre(String contactoNombre) { this.contactoNombre = contactoNombre; }
    public String getContactoEmail() { return contactoEmail; }
    public void setContactoEmail(String contactoEmail) { this.contactoEmail = contactoEmail; }
    public Boolean getConsentimientoPrivacidad() { return consentimientoPrivacidad; }
    public void setConsentimientoPrivacidad(Boolean consentimientoPrivacidad) { this.consentimientoPrivacidad = consentimientoPrivacidad; }
    public String getVersionPrivacidad() { return versionPrivacidad; }
    public void setVersionPrivacidad(String versionPrivacidad) { this.versionPrivacidad = versionPrivacidad; }
    public Instant getRecibidoEn() { return recibidoEn; }
    public void setRecibidoEn(Instant recibidoEn) { this.recibidoEn = recibidoEn; }
    public Instant getRevisadoEn() { return revisadoEn; }
    public void setRevisadoEn(Instant revisadoEn) { this.revisadoEn = revisadoEn; }
    public String getRevisadoPor() { return revisadoPor; }
    public void setRevisadoPor(String revisadoPor) { this.revisadoPor = revisadoPor; }
    public String getClasificacion() { return clasificacion; }
    public void setClasificacion(String clasificacion) { this.clasificacion = clasificacion; }
    public String getMotivoClasificacion() { return motivoClasificacion; }
    public void setMotivoClasificacion(String motivoClasificacion) { this.motivoClasificacion = motivoClasificacion; }
    public Long getMunicipioSugeridoId() { return municipioSugeridoId; }
    public void setMunicipioSugeridoId(Long municipioSugeridoId) { this.municipioSugeridoId = municipioSugeridoId; }
    public Long getCategoriaSugeridaId() { return categoriaSugeridaId; }
    public void setCategoriaSugeridaId(Long categoriaSugeridaId) { this.categoriaSugeridaId = categoriaSugeridaId; }
    public LocalDate getFechaDetectada() { return fechaDetectada; }
    public void setFechaDetectada(LocalDate fechaDetectada) { this.fechaDetectada = fechaDetectada; }
    public Instant getFechaPublicacionOrigen() { return fechaPublicacionOrigen; }
    public void setFechaPublicacionOrigen(Instant fechaPublicacionOrigen) { this.fechaPublicacionOrigen = fechaPublicacionOrigen; }
    public String getEstrategiaExtraccion() { return estrategiaExtraccion; }
    public void setEstrategiaExtraccion(String estrategiaExtraccion) { this.estrategiaExtraccion = estrategiaExtraccion; }
    public String getFragmentoEvidencia() { return fragmentoEvidencia; }
    public void setFragmentoEvidencia(String fragmentoEvidencia) { this.fragmentoEvidencia = fragmentoEvidencia; }
    public String getCambioDetectado() { return cambioDetectado; }
    public void setCambioDetectado(String cambioDetectado) { this.cambioDetectado = cambioDetectado; }
    public Instant getCambioDetectadoEn() { return cambioDetectadoEn; }
    public void setCambioDetectadoEn(Instant cambioDetectadoEn) { this.cambioDetectadoEn = cambioDetectadoEn; }
}
