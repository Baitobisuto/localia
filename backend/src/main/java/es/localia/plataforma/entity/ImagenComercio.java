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
    private String autorizacionPublicacion;

    protected ImagenComercio() {}

    // Publica una foto aprobada copiando su procedencia y licencia.
    public ImagenComercio(Comercio comercio, String url, String textoAlternativo, int orden, String estadoPermiso, String autor,
                          String licencia, String fuenteUrl, String autorizacionPublicacion, String requisitosAtribucion,
                          LocalDate fechaVerificacion, String checksumSha256, boolean muestraEstablecimiento, LocalDate fechaCaptura) {
        this.comercio = comercio;
        this.url = url;
        this.textoAlternativo = textoAlternativo;
        this.orden = orden;
        this.estadoPermiso = estadoPermiso;
        this.autor = autor;
        this.licencia = licencia;
        this.fuenteUrl = fuenteUrl;
        this.autorizacionPublicacion = autorizacionPublicacion;
        this.requisitosAtribucion = requisitosAtribucion;
        this.fechaVerificacion = fechaVerificacion;
        this.checksumSha256 = checksumSha256;
        this.muestraEstablecimiento = muestraEstablecimiento;
        this.fechaCaptura = fechaCaptura;
    }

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
    public String getAutorizacionPublicacion() { return autorizacionPublicacion; }
    public void setComercio(Comercio comercio) { this.comercio = comercio; }
    public void setOrden(int orden) { this.orden = orden; }
    public void setTextoAlternativo(String textoAlternativo) { this.textoAlternativo = textoAlternativo; }
    public void setAutor(String autor) { this.autor = autor; }
    public void setLicencia(String licencia) { this.licencia = licencia; }
    public void setRequisitosAtribucion(String requisitosAtribucion) { this.requisitosAtribucion = requisitosAtribucion; }
    public void setFechaCaptura(java.time.LocalDate fechaCaptura) { this.fechaCaptura = fechaCaptura; }
    public void setMuestraEstablecimiento(boolean muestraEstablecimiento) { this.muestraEstablecimiento = muestraEstablecimiento; }
}
