package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "credencial_ingesta")
public class CredencialIngesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String hashToken;
    private String ambitos;
    private boolean activa;
    private Instant ultimoUso;
    private Instant creadaEn;
    private Instant revocadaEn;

    protected CredencialIngesta() {}

    // Crea una credencial activa con el hash del token y sus ámbitos ya validados.
    public CredencialIngesta(String nombre, String hashToken, String ambitos, Instant creadaEn) {
        this.nombre = nombre;
        this.hashToken = hashToken;
        this.ambitos = ambitos;
        this.activa = true;
        this.creadaEn = creadaEn;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getHashToken() { return hashToken; }
    public String getAmbitos() { return ambitos; }
    public boolean isActiva() { return activa; }
    public Instant getUltimoUso() { return ultimoUso; }
    public Instant getCreadaEn() { return creadaEn; }
    public Instant getRevocadaEn() { return revocadaEn; }
    public void setUltimoUso(Instant ultimoUso) { this.ultimoUso = ultimoUso; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public void setRevocadaEn(Instant revocadaEn) { this.revocadaEn = revocadaEn; }
}
