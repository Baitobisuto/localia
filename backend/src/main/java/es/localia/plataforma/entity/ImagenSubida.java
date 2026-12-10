package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "imagen_subida")
public class ImagenSubida {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comercio_id", nullable = false)
    private Comercio comercio;
    private String fichero;
    private int ancho;
    private int alto;
    private int bytes;
    private String checksumSha256;
    private String textoAlternativo;
    private String estadoPermiso;
    private String autor;
    private String licencia;
    private String fuenteUrl;
    private String autorizacionPublicacion;
    private String requisitosAtribucion;
    private LocalDate fechaCaptura;
    private boolean muestraEstablecimiento;
    private String estado;
    private String motivoRechazo;
    private Long imagenComercioId;
    private String subidaPor;
    private Instant creadaEn;
    private Instant revisadaEn;

    protected ImagenSubida() {}

    // Registra una subida pendiente con los metadatos de derechos validados por el servicio.
    public ImagenSubida(Comercio comercio, String fichero, int ancho, int alto, int bytes, String checksumSha256, String textoAlternativo,
                        String estadoPermiso, String autor, String licencia, String fuenteUrl, String autorizacionPublicacion,
                        String requisitosAtribucion, LocalDate fechaCaptura, boolean muestraEstablecimiento, String subidaPor, Instant creadaEn) {
        this.comercio = comercio;
        this.fichero = fichero;
        this.ancho = ancho;
        this.alto = alto;
        this.bytes = bytes;
        this.checksumSha256 = checksumSha256;
        this.textoAlternativo = textoAlternativo;
        this.estadoPermiso = estadoPermiso;
        this.autor = autor;
        this.licencia = licencia;
        this.fuenteUrl = fuenteUrl;
        this.autorizacionPublicacion = autorizacionPublicacion;
        this.requisitosAtribucion = requisitosAtribucion;
        this.fechaCaptura = fechaCaptura;
        this.muestraEstablecimiento = muestraEstablecimiento;
        this.estado = "PENDIENTE";
        this.subidaPor = subidaPor;
        this.creadaEn = creadaEn;
    }

    public Long getId() { return id; }
    public Comercio getComercio() { return comercio; }
    public String getFichero() { return fichero; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public int getBytes() { return bytes; }
    public String getChecksumSha256() { return checksumSha256; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public String getEstadoPermiso() { return estadoPermiso; }
    public String getAutor() { return autor; }
    public String getLicencia() { return licencia; }
    public String getFuenteUrl() { return fuenteUrl; }
    public String getAutorizacionPublicacion() { return autorizacionPublicacion; }
    public String getRequisitosAtribucion() { return requisitosAtribucion; }
    public LocalDate getFechaCaptura() { return fechaCaptura; }
    public boolean isMuestraEstablecimiento() { return muestraEstablecimiento; }
    public String getEstado() { return estado; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public Long getImagenComercioId() { return imagenComercioId; }
    public String getSubidaPor() { return subidaPor; }
    public Instant getCreadaEn() { return creadaEn; }
    public Instant getRevisadaEn() { return revisadaEn; }

    public void setComercio(Comercio comercio) { this.comercio = comercio; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }
    public void setImagenComercioId(Long imagenComercioId) { this.imagenComercioId = imagenComercioId; }
    public void setRevisadaEn(Instant revisadaEn) { this.revisadaEn = revisadaEn; }
}
