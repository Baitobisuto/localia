package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.List;

@Entity
@Table(name = "comercio")
public class Comercio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "municipio_id", nullable = false)
    private Municipio municipio;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;
    private String nombre;
    private String slug;
    private String descripcion;
    private String direccion;
    private String codigoPostal;
    private String telefono;
    private String whatsapp;
    private String email;
    private String web;
    private String instagram;
    private String googleMapsUrl;
    private boolean destacado;
    private boolean activo;
    private boolean demo;
    private boolean verificado;
    private LocalDate fechaVerificacion;
    private String subcategoria;
    private java.math.BigDecimal latitud;
    private java.math.BigDecimal longitud;
    private String servicios;
    private String notaHorario;
    private String facebook;
    private Instant eliminadoEn;
    // Valores de la base de datos (DEFAULT y trigger); Hibernate los relee tras escribir.
    @org.hibernate.annotations.Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @org.hibernate.annotations.Generated(event = {org.hibernate.generator.EventType.INSERT, org.hibernate.generator.EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;
    @OneToMany(mappedBy = "comercio")
    @OrderBy("diaSemana ASC, horaApertura ASC")
    private List<HorarioComercio> horarios = new java.util.ArrayList<>();
    @OneToMany(mappedBy = "comercio")
    @OrderBy("orden ASC, id ASC")
    private List<ImagenComercio> imagenes = new java.util.ArrayList<>();
    @OneToMany(mappedBy = "comercio")
    @OrderBy("fechaConsulta DESC, id ASC")
    private List<FuenteComercio> fuentes = new java.util.ArrayList<>();

    protected Comercio() {}

    // Crea una ficha nueva en un municipio y categoría; el resto de datos los fija el servicio con los setters.
    public Comercio(Municipio municipio, Categoria categoria, String nombre, String slug) {
        this.municipio = municipio;
        this.categoria = categoria;
        this.nombre = nombre;
        this.slug = slug;
        this.horarios = new java.util.ArrayList<>();
        this.imagenes = new java.util.ArrayList<>();
        this.fuentes = new java.util.ArrayList<>();
    }

    public Long getId() { return id; }
    public Municipio getMunicipio() { return municipio; }
    public Categoria getCategoria() { return categoria; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public String getDescripcion() { return descripcion; }
    public String getDireccion() { return direccion; }
    public String getCodigoPostal() { return codigoPostal; }
    public String getTelefono() { return telefono; }
    public String getWhatsapp() { return whatsapp; }
    public String getEmail() { return email; }
    public String getWeb() { return web; }
    public String getInstagram() { return instagram; }
    public String getGoogleMapsUrl() { return googleMapsUrl; }
    public boolean isDestacado() { return destacado; }
    public boolean isActivo() { return activo; }
    public boolean isDemo() { return demo; }
    public boolean isVerificado() { return verificado; }
    public LocalDate getFechaVerificacion() { return fechaVerificacion; }
    public String getSubcategoria() { return subcategoria; }
    public java.math.BigDecimal getLatitud() { return latitud; }
    public java.math.BigDecimal getLongitud() { return longitud; }
    public String getServicios() { return servicios; }
    public String getNotaHorario() { return notaHorario; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<HorarioComercio> getHorarios() { return horarios; }
    public List<ImagenComercio> getImagenes() { return imagenes; }
    public List<FuenteComercio> getFuentes() { return fuentes; }
    public String getFacebook() { return facebook; }
    public Instant getEliminadoEn() { return eliminadoEn; }

    public void setMunicipio(Municipio municipio) { this.municipio = municipio; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setCodigoPostal(String codigoPostal) { this.codigoPostal = codigoPostal; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public void setEmail(String email) { this.email = email; }
    public void setWeb(String web) { this.web = web; }
    public void setInstagram(String instagram) { this.instagram = instagram; }
    public void setFacebook(String facebook) { this.facebook = facebook; }
    public void setGoogleMapsUrl(String googleMapsUrl) { this.googleMapsUrl = googleMapsUrl; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setVerificado(boolean verificado) { this.verificado = verificado; }
    public void setFechaVerificacion(LocalDate fechaVerificacion) { this.fechaVerificacion = fechaVerificacion; }
    public void setSubcategoria(String subcategoria) { this.subcategoria = subcategoria; }
    public void setLatitud(java.math.BigDecimal latitud) { this.latitud = latitud; }
    public void setLongitud(java.math.BigDecimal longitud) { this.longitud = longitud; }
    public void setServicios(String servicios) { this.servicios = servicios; }
    public void setNotaHorario(String notaHorario) { this.notaHorario = notaHorario; }
    public void setEliminadoEn(Instant eliminadoEn) { this.eliminadoEn = eliminadoEn; }
}
