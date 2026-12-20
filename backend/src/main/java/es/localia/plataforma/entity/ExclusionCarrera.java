package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

// Decisión editorial: este evento deportivo no es una carrera a pie aunque su título lo parezca.
@Entity
@Table(name = "exclusion_carrera")
public class ExclusionCarrera {
    @Id
    @Column(name = "evento_id")
    private Long eventoId;
    private String motivo;
    @Column(name = "creado_por")
    private String creadoPor;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected ExclusionCarrera() {}

    public ExclusionCarrera(Long eventoId, String motivo, String creadoPor) {
        this.eventoId = eventoId;
        this.motivo = motivo;
        this.creadoPor = creadoPor;
    }

    public Long getEventoId() { return eventoId; }
    public String getMotivo() { return motivo; }
    public String getCreadoPor() { return creadoPor; }
    public Instant getCreatedAt() { return createdAt; }
}
