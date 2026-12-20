package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

// Núcleo de población (localidad) dentro de un municipio, solo si está documentado con su fuente.
@Entity
@Table(name = "nucleo_poblacion")
public class NucleoPoblacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "municipio_id")
    private Municipio municipio;
    private String nombre;
    private String slug;
    private BigDecimal latitud;
    private BigDecimal longitud;
    @Column(name = "fuente_url")
    private String fuenteUrl;
    @Column(name = "fecha_consulta")
    private LocalDate fechaConsulta;

    protected NucleoPoblacion() {}

    public Long getId() { return id; }
    public Municipio getMunicipio() { return municipio; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public BigDecimal getLatitud() { return latitud; }
    public BigDecimal getLongitud() { return longitud; }
    public String getFuenteUrl() { return fuenteUrl; }
    public LocalDate getFechaConsulta() { return fechaConsulta; }
}
