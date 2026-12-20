package es.localia.plataforma.entity;

import jakarta.persistence.*;

// Comunidad o ciudad autónoma con su código INE (CODAUTO) como identificador estable (sembrada en V22).
@Entity
@Table(name = "comunidad_autonoma")
public class ComunidadAutonoma {
    @Id
    private Integer id;
    @Column(name = "codigo_ine")
    private String codigoIne;
    private String nombre;
    private String slug;

    protected ComunidadAutonoma() {}

    public Integer getId() { return id; }
    public String getCodigoIne() { return codigoIne; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
}
