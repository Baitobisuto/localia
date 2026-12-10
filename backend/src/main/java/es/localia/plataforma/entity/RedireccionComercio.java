package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "redireccion_comercio")
public class RedireccionComercio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "municipio_id", nullable = false)
    private Municipio municipio;
    private String slugAntiguo;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comercio_id", nullable = false)
    private Comercio comercio;
    private String motivo;
    private Instant creadaEn;

    protected RedireccionComercio() {}

    // Conserva una URL antigua (municipio + slug) apuntando a la ficha vigente.
    public RedireccionComercio(Municipio municipio, String slugAntiguo, Comercio comercio, String motivo, Instant creadaEn) {
        this.municipio = municipio;
        this.slugAntiguo = slugAntiguo;
        this.comercio = comercio;
        this.motivo = motivo;
        this.creadaEn = creadaEn;
    }

    public Long getId() { return id; }
    public Municipio getMunicipio() { return municipio; }
    public String getSlugAntiguo() { return slugAntiguo; }
    public Comercio getComercio() { return comercio; }
    public String getMotivo() { return motivo; }
    public Instant getCreadaEn() { return creadaEn; }
    public void setComercio(Comercio comercio) { this.comercio = comercio; }
}
