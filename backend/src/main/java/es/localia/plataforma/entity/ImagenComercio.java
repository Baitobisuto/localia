package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.List;

@Entity
@Table(name = "imagen_comercio")
public class ImagenComercio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comercio_id")
    private Comercio comercio;
    private String url;
    private String textoAlternativo;
    private int orden;
    private String fuenteUrl;
    private String sitioFuente;
    private String autor;
    private String licencia;
    private String estadoPermiso;
    private String requisitosAtribucion;
    private LocalDate fechaVerificacion;
    @jakarta.persistence.Column(length = 64)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private String checksumSha256;
    private boolean muestraEstablecimiento;
    private java.time.LocalDate fechaCaptura;

    protected ImagenComercio() {}

    public Long getId() { return id; }
    public Comercio getComercio() { return comercio; }
    public String getUrl() { return url; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public int getOrden() { return orden; }
    public String getFuenteUrl() { return fuenteUrl; }
    public String getSitioFuente() { return sitioFuente; }
    public String getAutor() { return autor; }
    public String getLicencia() { return licencia; }
    public String getEstadoPermiso() { return estadoPermiso; }
    public String getRequisitosAtribucion() { return requisitosAtribucion; }
    public LocalDate getFechaVerificacion() { return fechaVerificacion; }
    public String getChecksumSha256() { return checksumSha256; }
    public boolean isMuestraEstablecimiento() { return muestraEstablecimiento; }
    public java.time.LocalDate getFechaCaptura() { return fechaCaptura; }
}
