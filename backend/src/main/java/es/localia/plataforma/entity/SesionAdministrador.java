package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sesion_administrador")
public class SesionAdministrador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "administrador_id", nullable = false)
    private Administrador administrador;
    private String hashToken;
    private Instant creadaEn;
    private Instant ultimaActividad;
    private Instant expiraEn;

    protected SesionAdministrador() {}

    // Registra una sesión con el hash del token y su caducidad absoluta.
    public SesionAdministrador(Administrador administrador, String hashToken, Instant creadaEn, Instant expiraEn) {
        this.administrador = administrador;
        this.hashToken = hashToken;
        this.creadaEn = creadaEn;
        this.ultimaActividad = creadaEn;
        this.expiraEn = expiraEn;
    }

    public Long getId() { return id; }
    public Administrador getAdministrador() { return administrador; }
    public String getHashToken() { return hashToken; }
    public Instant getCreadaEn() { return creadaEn; }
    public Instant getUltimaActividad() { return ultimaActividad; }
    public Instant getExpiraEn() { return expiraEn; }
    public void setUltimaActividad(Instant ultimaActividad) { this.ultimaActividad = ultimaActividad; }
}
