package es.localia.plataforma.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalTime;

// Opción de una edición (10K, corta, larga, marcha) con su distancia, desnivel, salida y precio; null = no consta.
@Entity
@Table(name = "recorrido_carrera")
public class RecorridoCarrera {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "evento_id")
    private Long eventoId;
    private String nombre;
    private int orden;
    private String modalidad;
    @Column(name = "distancia_m")
    private Integer distanciaM;
    @Column(name = "desnivel_positivo_m")
    private Integer desnivelPositivoM;
    @Column(name = "hora_salida")
    private LocalTime horaSalida;
    @Column(name = "precio_min")
    private BigDecimal precioMin;
    @Column(name = "precio_max")
    private BigDecimal precioMax;
    @Column(name = "nota_precio")
    private String notaPrecio;
    private String terreno;
    @Column(name = "url_gpx")
    private String urlGpx;
    private String nota;

    protected RecorridoCarrera() {}

    public RecorridoCarrera(Long eventoId, String nombre) {
        this.eventoId = eventoId;
        this.nombre = nombre;
    }

    public Long getId() { return id; }
    public Long getEventoId() { return eventoId; }
    public String getNombre() { return nombre; }
    public int getOrden() { return orden; }
    public String getModalidad() { return modalidad; }
    public Integer getDistanciaM() { return distanciaM; }
    public Integer getDesnivelPositivoM() { return desnivelPositivoM; }
    public LocalTime getHoraSalida() { return horaSalida; }
    public BigDecimal getPrecioMin() { return precioMin; }
    public BigDecimal getPrecioMax() { return precioMax; }
    public String getNotaPrecio() { return notaPrecio; }
    public String getTerreno() { return terreno; }
    public String getUrlGpx() { return urlGpx; }
    public String getNota() { return nota; }

    public void setOrden(int orden) { this.orden = orden; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public void setDistanciaM(Integer distanciaM) { this.distanciaM = distanciaM; }
    public void setDesnivelPositivoM(Integer desnivelPositivoM) { this.desnivelPositivoM = desnivelPositivoM; }
    public void setHoraSalida(LocalTime horaSalida) { this.horaSalida = horaSalida; }
    public void setPrecioMin(BigDecimal precioMin) { this.precioMin = precioMin; }
    public void setPrecioMax(BigDecimal precioMax) { this.precioMax = precioMax; }
    public void setNotaPrecio(String notaPrecio) { this.notaPrecio = notaPrecio; }
    public void setTerreno(String terreno) { this.terreno = terreno; }
    public void setUrlGpx(String urlGpx) { this.urlGpx = urlGpx; }
    public void setNota(String nota) { this.nota = nota; }
}
