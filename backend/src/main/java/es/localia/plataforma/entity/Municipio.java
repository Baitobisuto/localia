package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.List;

@Entity
@Table(name = "municipio")
public class Municipio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String slug;
    private boolean activo;
    private String descripcion;
    private String informacionTuristica;
    private String webOficial;
    private String instagram;
    private String facebook;
    private java.math.BigDecimal latitud;
    private java.math.BigDecimal longitud;
    private String imagenUrl;
    private String imagenCredito;
    private String seoTitulo;
    private String seoDescripcion;
    private int orden;
    private String fuenteDatosUrl;
    private java.time.LocalDate fechaConsultaDatos;
    // Identificación oficial (V22): solo lectura desde la aplicación; se rellena por migración con el diccionario del INE.
    @Column(name = "codigo_ine", insertable = false, updatable = false)
    private String codigoIne;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provincia_id", insertable = false, updatable = false)
    private Provincia provincia;
    // Ámbito (V29): GUIA (guía local y agenda) o CARRERAS (solo sus carreras). Lo fijan la base de datos y el alta guiada.
    @Column(name = "ambito", insertable = false, updatable = false)
    private String ambito;
    // Valores de la base de datos (DEFAULT y trigger); Hibernate los relee tras escribir.
    @org.hibernate.annotations.Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @org.hibernate.annotations.Generated(event = {org.hibernate.generator.EventType.INSERT, org.hibernate.generator.EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Municipio() {}

    // Crea un municipio inactivo; se publica cuando el administrador lo activa.
    public Municipio(String nombre, String slug) {
        this.nombre = nombre;
        this.slug = slug;
        this.activo = false;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public boolean isActivo() { return activo; }
    // Un municipio nuevo sin releer (ámbito aún null) es de la guía, el valor por defecto de la columna.
    public boolean esDeLaGuia() { return ambito == null || "GUIA".equals(ambito); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getDescripcion() { return descripcion; }
    public String getInformacionTuristica() { return informacionTuristica; }
    public String getWebOficial() { return webOficial; }
    public String getInstagram() { return instagram; }
    public String getFacebook() { return facebook; }
    public java.math.BigDecimal getLatitud() { return latitud; }
    public java.math.BigDecimal getLongitud() { return longitud; }
    public String getImagenUrl() { return imagenUrl; }
    public String getImagenCredito() { return imagenCredito; }
    public String getSeoTitulo() { return seoTitulo; }
    public String getSeoDescripcion() { return seoDescripcion; }
    public int getOrden() { return orden; }
    public String getFuenteDatosUrl() { return fuenteDatosUrl; }
    public java.time.LocalDate getFechaConsultaDatos() { return fechaConsultaDatos; }
    public String getCodigoIne() { return codigoIne; }
    public Provincia getProvincia() { return provincia; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setInformacionTuristica(String informacionTuristica) { this.informacionTuristica = informacionTuristica; }
    public void setWebOficial(String webOficial) { this.webOficial = webOficial; }
    public void setInstagram(String instagram) { this.instagram = instagram; }
    public void setFacebook(String facebook) { this.facebook = facebook; }
    public void setLatitud(java.math.BigDecimal latitud) { this.latitud = latitud; }
    public void setLongitud(java.math.BigDecimal longitud) { this.longitud = longitud; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }
    public void setImagenCredito(String imagenCredito) { this.imagenCredito = imagenCredito; }
    public void setSeoTitulo(String seoTitulo) { this.seoTitulo = seoTitulo; }
    public void setSeoDescripcion(String seoDescripcion) { this.seoDescripcion = seoDescripcion; }
    public void setOrden(int orden) { this.orden = orden; }
    public void setFuenteDatosUrl(String fuenteDatosUrl) { this.fuenteDatosUrl = fuenteDatosUrl; }
    public void setFechaConsultaDatos(java.time.LocalDate fechaConsultaDatos) { this.fechaConsultaDatos = fechaConsultaDatos; }
}
