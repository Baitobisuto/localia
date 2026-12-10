package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "subcategoria")
public class Subcategoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;
    private String nombre;
    private int orden;
    private boolean activo;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Subcategoria() {}

    // Crea una subcategoría activa dentro de su categoría.
    public Subcategoria(Categoria categoria, String nombre, int orden) {
        this.categoria = categoria;
        this.nombre = nombre;
        this.orden = orden;
        this.activo = true;
    }

    public Long getId() { return id; }
    public Categoria getCategoria() { return categoria; }
    public String getNombre() { return nombre; }
    public int getOrden() { return orden; }
    public boolean isActivo() { return activo; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setOrden(int orden) { this.orden = orden; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
