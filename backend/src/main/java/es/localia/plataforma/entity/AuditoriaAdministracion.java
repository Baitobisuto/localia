package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "auditoria_administracion")
public class AuditoriaAdministracion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long administradorId;
    private String usuario;
    private String accion;
    private String entidad;
    private Long entidadId;
    private String detalle;
    private Instant creadaEn;

    protected AuditoriaAdministracion() {}

    // Copia los datos de una acción administrativa ya decidida por el servicio.
    public AuditoriaAdministracion(Long administradorId, String usuario, String accion, String entidad, Long entidadId, String detalle, Instant creadaEn) {
        this.administradorId = administradorId;
        this.usuario = usuario;
        this.accion = accion;
        this.entidad = entidad;
        this.entidadId = entidadId;
        this.detalle = detalle;
        this.creadaEn = creadaEn;
    }

    public Long getId() { return id; }
    public Long getAdministradorId() { return administradorId; }
    public String getUsuario() { return usuario; }
    public String getAccion() { return accion; }
    public String getEntidad() { return entidad; }
    public Long getEntidadId() { return entidadId; }
    public String getDetalle() { return detalle; }
    public Instant getCreadaEn() { return creadaEn; }
}
