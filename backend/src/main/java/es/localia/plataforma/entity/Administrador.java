package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "administrador")
public class Administrador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String usuario;
    private String nombreVisible;
    private String hashContrasena;
    private boolean activo;
    private boolean debeCambiarContrasena;
    private int intentosFallidos;
    private Instant bloqueadoHasta;
    private Instant ultimoAcceso;
    private Instant contrasenaCambiadaEn;
    // Valores de la base de datos (DEFAULT y trigger); Hibernate los relee tras escribir.
    @org.hibernate.annotations.Generated(event = org.hibernate.generator.EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @org.hibernate.annotations.Generated(event = {org.hibernate.generator.EventType.INSERT, org.hibernate.generator.EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Administrador() {}

    // Crea un administrador activo con la contraseña inicial ya cifrada por el servicio.
    public Administrador(String usuario, String nombreVisible, String hashContrasena, Instant ahora) {
        this.usuario = usuario;
        this.nombreVisible = nombreVisible;
        this.hashContrasena = hashContrasena;
        this.activo = true;
        this.debeCambiarContrasena = true;
        this.contrasenaCambiadaEn = ahora;
    }

    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public String getNombreVisible() { return nombreVisible; }
    public String getHashContrasena() { return hashContrasena; }
    public boolean isActivo() { return activo; }
    public boolean isDebeCambiarContrasena() { return debeCambiarContrasena; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public Instant getBloqueadoHasta() { return bloqueadoHasta; }
    public Instant getUltimoAcceso() { return ultimoAcceso; }
    public Instant getContrasenaCambiadaEn() { return contrasenaCambiadaEn; }

    public void setHashContrasena(String hashContrasena) { this.hashContrasena = hashContrasena; }
    public void setDebeCambiarContrasena(boolean debeCambiarContrasena) { this.debeCambiarContrasena = debeCambiarContrasena; }
    public void setIntentosFallidos(int intentosFallidos) { this.intentosFallidos = intentosFallidos; }
    public void setBloqueadoHasta(Instant bloqueadoHasta) { this.bloqueadoHasta = bloqueadoHasta; }
    public void setUltimoAcceso(Instant ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }
    public void setContrasenaCambiadaEn(Instant contrasenaCambiadaEn) { this.contrasenaCambiadaEn = contrasenaCambiadaEn; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
