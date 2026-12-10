package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.List;

@Entity
@Table(name = "categoria")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String slug;
    private boolean activo;
    private String icono;
    private int orden;
    private String descripcion;
    // Valores de la base de datos (DEFAULT y trigger); Hibernate los relee tras escribir.
    @org.hibernate.annotations.Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @org.hibernate.annotations.Generated(event = {org.hibernate.generator.EventType.INSERT, org.hibernate.generator.EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Categoria() {}

    // Crea una categoría activa con su slug ya validado.
    public Categoria(String nombre, String slug) {
        this.nombre = nombre;
        this.slug = slug;
        this.activo = true;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getSlug() { return slug; }
    public boolean isActivo() { return activo; }
    public String getIcono() { return icono; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public int getOrden() { return orden; }
    public String getDescripcion() { return descripcion; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setIcono(String icono) { this.icono = icono; }
    public void setOrden(int orden) { this.orden = orden; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
