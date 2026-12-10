package es.localia.plataforma.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Evento de la agenda regional. Fechas y horas en hora local de Madrid; fin_efectivo lo calcula el servicio.
@Entity
@Table(name = "evento")
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "municipio_id")
    private Municipio municipio;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_evento_id")
    private CategoriaEvento categoria;
    @Column(name = "titulo")
    private String titulo;
    @Column(name = "slug")
    private String slug;
    @Column(name = "resumen")
    private String resumen;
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
    @Column(name = "fin_efectivo")
    private Instant finEfectivo;
    @Column(name = "lugar")
    private String lugar;
    @Column(name = "direccion")
    private String direccion;
    @Column(name = "latitud")
    private BigDecimal latitud;
    @Column(name = "longitud")
    private BigDecimal longitud;
    @Column(name = "gratuito")
    private Boolean gratuito;
    @Column(name = "precio")
    private String precio;
    @Column(name = "organizador")
    private String organizador;
    @Column(name = "url_informacion")
    private String urlInformacion;
    @Column(name = "url_entradas")
    private String urlEntradas;
    @Column(name = "imagen_url")
    private String imagenUrl;
    @Column(name = "imagen_credito")
    private String imagenCredito;
    @Column(name = "accesibilidad")
    private String accesibilidad;
    @Column(name = "estado_publicacion")
    private String estadoPublicacion;
    @Column(name = "estado_evento")
    private String estadoEvento;
    @Column(name = "fecha_inicio_anterior")
    private LocalDate fechaInicioAnterior;
    @Column(name = "nota_estado")
    private String notaEstado;
    @Column(name = "fuente_nombre")
    private String fuenteNombre;
    @Column(name = "fuente_url")
    private String fuenteUrl;
    @Column(name = "fecha_consulta")
    private LocalDate fechaConsulta;
    @Column(name = "origen")
    private String origen;
    @Column(name = "destacado")
    private boolean destacado;
    @Column(name = "eliminado_en")
    private Instant eliminadoEn;
    @Column(name = "creado_por")
    private String creadoPor;
    @Column(name = "actualizado_por")
    private String actualizadoPor;
    @Column(name = "publicado_en")
    private Instant publicadoEn;
    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected Evento() {}

    // Crea un borrador programado con los datos mínimos; el resto se completa con setters.
    public Evento(Municipio municipio, CategoriaEvento categoria, String titulo, String slug, LocalDate fechaInicio, String origen) {
        this.municipio = municipio;
        this.categoria = categoria;
        this.titulo = titulo;
        this.slug = slug;
        this.fechaInicio = fechaInicio;
        this.origen = origen;
        this.estadoPublicacion = "BORRADOR";
        this.estadoEvento = "PROGRAMADO";
    }

    public Long getId() { return id; }
    public Municipio getMunicipio() { return municipio; }
    public CategoriaEvento getCategoria() { return categoria; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getTitulo() { return titulo; }
    public String getSlug() { return slug; }
    public String getResumen() { return resumen; }
    public String getDescripcion() { return descripcion; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public LocalTime getHoraFin() { return horaFin; }
    public Instant getFinEfectivo() { return finEfectivo; }
    public String getLugar() { return lugar; }
    public String getDireccion() { return direccion; }
    public BigDecimal getLatitud() { return latitud; }
    public BigDecimal getLongitud() { return longitud; }
    public Boolean getGratuito() { return gratuito; }
    public String getPrecio() { return precio; }
    public String getOrganizador() { return organizador; }
    public String getUrlInformacion() { return urlInformacion; }
    public String getUrlEntradas() { return urlEntradas; }
    public String getImagenUrl() { return imagenUrl; }
    public String getImagenCredito() { return imagenCredito; }
    public String getAccesibilidad() { return accesibilidad; }
    public String getEstadoPublicacion() { return estadoPublicacion; }
    public String getEstadoEvento() { return estadoEvento; }
    public LocalDate getFechaInicioAnterior() { return fechaInicioAnterior; }
    public String getNotaEstado() { return notaEstado; }
    public String getFuenteNombre() { return fuenteNombre; }
    public String getFuenteUrl() { return fuenteUrl; }
    public LocalDate getFechaConsulta() { return fechaConsulta; }
    public String getOrigen() { return origen; }
    public boolean isDestacado() { return destacado; }
    public Instant getEliminadoEn() { return eliminadoEn; }
    public String getCreadoPor() { return creadoPor; }
    public String getActualizadoPor() { return actualizadoPor; }
    public Instant getPublicadoEn() { return publicadoEn; }
    public void setMunicipio(Municipio municipio) { this.municipio = municipio; }
    public void setCategoria(CategoriaEvento categoria) { this.categoria = categoria; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setResumen(String resumen) { this.resumen = resumen; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public void setFinEfectivo(Instant finEfectivo) { this.finEfectivo = finEfectivo; }
    public void setLugar(String lugar) { this.lugar = lugar; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }
    public void setGratuito(Boolean gratuito) { this.gratuito = gratuito; }
    public void setPrecio(String precio) { this.precio = precio; }
    public void setOrganizador(String organizador) { this.organizador = organizador; }
    public void setUrlInformacion(String urlInformacion) { this.urlInformacion = urlInformacion; }
    public void setUrlEntradas(String urlEntradas) { this.urlEntradas = urlEntradas; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }
    public void setImagenCredito(String imagenCredito) { this.imagenCredito = imagenCredito; }
    public void setAccesibilidad(String accesibilidad) { this.accesibilidad = accesibilidad; }
    public void setEstadoPublicacion(String estadoPublicacion) { this.estadoPublicacion = estadoPublicacion; }
    public void setEstadoEvento(String estadoEvento) { this.estadoEvento = estadoEvento; }
    public void setFechaInicioAnterior(LocalDate fechaInicioAnterior) { this.fechaInicioAnterior = fechaInicioAnterior; }
    public void setNotaEstado(String notaEstado) { this.notaEstado = notaEstado; }
    public void setFuenteNombre(String fuenteNombre) { this.fuenteNombre = fuenteNombre; }
    public void setFuenteUrl(String fuenteUrl) { this.fuenteUrl = fuenteUrl; }
    public void setFechaConsulta(LocalDate fechaConsulta) { this.fechaConsulta = fechaConsulta; }
    public void setOrigen(String origen) { this.origen = origen; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
    public void setEliminadoEn(Instant eliminadoEn) { this.eliminadoEn = eliminadoEn; }
    public void setCreadoPor(String creadoPor) { this.creadoPor = creadoPor; }
    public void setActualizadoPor(String actualizadoPor) { this.actualizadoPor = actualizadoPor; }
    public void setPublicadoEn(Instant publicadoEn) { this.publicadoEn = publicadoEn; }
}
