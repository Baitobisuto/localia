package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

// Serie o circuito de carreras (p. ej., Circuito Iberika Trail) que agrupa ediciones de distintas pruebas.
@Entity
@Table(name = "serie_carrera")
public class SerieCarrera {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String slug;
    private String organizador;
    @Column(name = "url_oficial")
    private String urlOficial;
    @Column(name = "fuente_url")
    private String fuenteUrl;
    @Column(name = "fecha_consulta")
    private LocalDate fechaConsulta;

    protected SerieCarrera() {}

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public String getOrganizador() { return organizador; }
    public String getUrlOficial() { return urlOficial; }
    public String getFuenteUrl() { return fuenteUrl; }
    public LocalDate getFechaConsulta() { return fechaConsulta; }
}
