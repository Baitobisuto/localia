package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Capa deportiva de una edición: un evento de la agenda (misma clave y misma URL pública) que es una carrera a pie.
@Entity
@Table(name = "carrera")
public class Carrera {
    @Id
    @Column(name = "evento_id")
    private Long eventoId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "evento_id")
    private Evento evento;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serie_id")
    private SerieCarrera serie;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nucleo_id")
    private NucleoPoblacion nucleo;
    private String disciplina;
    private boolean nocturna;
    private boolean solidaria;
    private boolean infantil;
    @Column(name = "san_silvestre")
    private boolean sanSilvestre;
    @Column(name = "fecha_confirmada")
    private boolean fechaConfirmada;
    @Column(name = "estado_inscripcion")
    private String estadoInscripcion = "DESCONOCIDO";
    @Column(name = "inscripcion_abre")
    private LocalDate inscripcionAbre;
    @Column(name = "inscripcion_cierra")
    private LocalDate inscripcionCierra;
    @Column(name = "inscripcion_cierra_hora")
    private LocalTime inscripcionCierraHora;
    @Column(name = "url_inscripcion")
    private String urlInscripcion;
    @Column(name = "url_reglamento")
    private String urlReglamento;
    @Column(name = "url_resultados")
    private String urlResultados;
    private String nota;
    @Column(name = "fuente_url")
    private String fuenteUrl;
    @Column(name = "fecha_verificacion")
    private LocalDate fechaVerificacion;
    @Column(name = "actualizado_por")
    private String actualizadoPor;
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;
    // TRUE en las carreras detectadas por título que aún no tienen capa revisada (no se guarda: solo lectura pública).
    @Transient
    private boolean detectada;

    protected Carrera() {}

    // El id lo deriva Hibernate del evento al persistir (@MapsId); no se asigna aquí. Con el id ya relleno, Spring Data
    // trataría una capa nueva como existente (merge en vez de persist) y Hibernate 6.6 lo rechaza con un error de
    // bloqueo optimista porque la fila aún no existe.
    public Carrera(Evento evento) {
        this.evento = evento;
    }

    // Id del evento; antes de persistir (capa nueva o detectada en memoria) se toma del propio evento.
    public Long getEventoId() { return eventoId != null ? eventoId : evento == null ? null : evento.getId(); }
    public Evento getEvento() { return evento; }
    public SerieCarrera getSerie() { return serie; }
    public NucleoPoblacion getNucleo() { return nucleo; }
    public String getDisciplina() { return disciplina; }
    public boolean isNocturna() { return nocturna; }
    public boolean isSolidaria() { return solidaria; }
    public boolean isInfantil() { return infantil; }
    public boolean isSanSilvestre() { return sanSilvestre; }
    public boolean isFechaConfirmada() { return fechaConfirmada; }
    public String getEstadoInscripcion() { return estadoInscripcion; }
    public LocalDate getInscripcionAbre() { return inscripcionAbre; }
    public LocalDate getInscripcionCierra() { return inscripcionCierra; }
    public LocalTime getInscripcionCierraHora() { return inscripcionCierraHora; }
    public String getUrlInscripcion() { return urlInscripcion; }
    public String getUrlReglamento() { return urlReglamento; }
    public String getUrlResultados() { return urlResultados; }
    public String getNota() { return nota; }
    public String getFuenteUrl() { return fuenteUrl; }
    public LocalDate getFechaVerificacion() { return fechaVerificacion; }
    public String getActualizadoPor() { return actualizadoPor; }
    public Instant getUpdatedAt() { return updatedAt; }
    public boolean isDetectada() { return detectada; }
    public void setDetectada(boolean detectada) { this.detectada = detectada; }

    public void setSerie(SerieCarrera serie) { this.serie = serie; }
    public void setNucleo(NucleoPoblacion nucleo) { this.nucleo = nucleo; }
    public void setDisciplina(String disciplina) { this.disciplina = disciplina; }
    public void setNocturna(boolean nocturna) { this.nocturna = nocturna; }
    public void setSolidaria(boolean solidaria) { this.solidaria = solidaria; }
    public void setInfantil(boolean infantil) { this.infantil = infantil; }
    public void setSanSilvestre(boolean sanSilvestre) { this.sanSilvestre = sanSilvestre; }
    public void setFechaConfirmada(boolean fechaConfirmada) { this.fechaConfirmada = fechaConfirmada; }
    public void setEstadoInscripcion(String estadoInscripcion) { this.estadoInscripcion = estadoInscripcion; }
    public void setInscripcionAbre(LocalDate inscripcionAbre) { this.inscripcionAbre = inscripcionAbre; }
    public void setInscripcionCierra(LocalDate inscripcionCierra) { this.inscripcionCierra = inscripcionCierra; }
    public void setInscripcionCierraHora(LocalTime inscripcionCierraHora) { this.inscripcionCierraHora = inscripcionCierraHora; }
    public void setUrlInscripcion(String urlInscripcion) { this.urlInscripcion = urlInscripcion; }
    public void setUrlReglamento(String urlReglamento) { this.urlReglamento = urlReglamento; }
    public void setUrlResultados(String urlResultados) { this.urlResultados = urlResultados; }
    public void setNota(String nota) { this.nota = nota; }
    public void setFuenteUrl(String fuenteUrl) { this.fuenteUrl = fuenteUrl; }
    public void setFechaVerificacion(LocalDate fechaVerificacion) { this.fechaVerificacion = fechaVerificacion; }
    public void setActualizadoPor(String actualizadoPor) { this.actualizadoPor = actualizadoPor; }
}
