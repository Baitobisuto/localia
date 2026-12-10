package es.localia.plataforma.entity;

import jakarta.persistence.*;

// Categoría editorial de la agenda (taxonomía fija sembrada en V15).
@Entity
@Table(name = "categoria_evento")
public class CategoriaEvento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String slug;
    private int orden;
    private boolean activo;

    protected CategoriaEvento() {}

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public int getOrden() { return orden; }
    public boolean isActivo() { return activo; }
}
