package es.localia.plataforma.entity;

import jakarta.persistence.*;

// Municipio del diccionario oficial del INE (referencia de solo lectura; no es una página de la web).
@Entity
@Table(name = "municipio_ine")
public class MunicipioIne {
    @Id
    @Column(name = "codigo_ine")
    private String codigoIne;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provincia_id")
    private Provincia provincia;
    private String nombre;
    private String slug;
    private String busqueda;

    protected MunicipioIne() {}

    public String getCodigoIne() { return codigoIne; }
    public Provincia getProvincia() { return provincia; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public String getBusqueda() { return busqueda; }
}
