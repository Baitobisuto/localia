package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "horario_especial_comercio")
public class HorarioEspecialComercio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comercio_id", nullable = false)
    private Comercio comercio;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private boolean cerrado;
    private LocalTime horaApertura;
    private LocalTime horaCierre;
    private String motivo;

    protected HorarioEspecialComercio() {}

    // Crea un horario especial o cierre temporal ya validado por el servicio.
    public HorarioEspecialComercio(Comercio comercio, LocalDate fechaInicio, LocalDate fechaFin, boolean cerrado,
                                   LocalTime horaApertura, LocalTime horaCierre, String motivo) {
        this.comercio = comercio;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.cerrado = cerrado;
        this.horaApertura = horaApertura;
        this.horaCierre = horaCierre;
        this.motivo = motivo;
    }

    public Long getId() { return id; }
    public Comercio getComercio() { return comercio; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public boolean isCerrado() { return cerrado; }
    public LocalTime getHoraApertura() { return horaApertura; }
    public LocalTime getHoraCierre() { return horaCierre; }
    public String getMotivo() { return motivo; }
}
