package es.localia.plataforma.entity;

import jakarta.persistence.*;

// Provincia con su código INE (CPRO) como identificador estable y la zona horaria oficial de sus eventos (sembrada en V22).
@Entity
@Table(name = "provincia")
public class Provincia {
    @Id
    private Integer id;
    @Column(name = "codigo_ine")
    private String codigoIne;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comunidad_id")
    private ComunidadAutonoma comunidad;
    private String nombre;
    private String slug;
    @Column(name = "zona_horaria")
    private String zonaHoraria;

    protected Provincia() {}

    public Integer getId() { return id; }
    public String getCodigoIne() { return codigoIne; }
    public ComunidadAutonoma getComunidad() { return comunidad; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public String getZonaHoraria() { return zonaHoraria; }
}
