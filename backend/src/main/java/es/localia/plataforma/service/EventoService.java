package es.localia.plataforma.service;

import es.localia.plataforma.dto.EventoDtos.*;
import es.localia.plataforma.dto.MunicipioDto;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.Evento;
import es.localia.plataforma.repository.CategoriaEventoRepository;
import es.localia.plataforma.repository.EventoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

// Lectura pública de la agenda: solo eventos publicados (con fuente) de municipios visibles.
@Service
public class EventoService {
    public static final List<String> PERIODOS = List.of("proximos", "hoy", "fin-de-semana", "recientes");
    private final EventoRepository eventos;
    private final CategoriaEventoRepository categorias;
    private final Clock reloj;

    public EventoService(EventoRepository eventos, CategoriaEventoRepository categorias, Clock reloj) {
        this.eventos = eventos;
        this.categorias = categorias;
        this.reloj = reloj;
    }

    // Lista eventos vigentes del periodo pedido; «recientes» incluye además los terminados hace menos de 30 días (sitemap).
    @Transactional(readOnly = true)
    public Pagina<EventoResumenDto> listar(String periodo, String municipio, String categoria, boolean soloGratis, int pagina, int tamano) {
        var ahora = reloj.instant();
        CalendarioEventos.Rango rango = switch (periodo) {
            case "hoy" -> CalendarioEventos.hoy(ahora);
            case "fin-de-semana" -> CalendarioEventos.finDeSemana(ahora);
            case "recientes" -> new CalendarioEventos.Rango(ahora.minus(Duration.ofDays(30)), CalendarioEventos.proximos(ahora).hasta());
            default -> CalendarioEventos.proximos(ahora);
        };
        var resultado = eventos.buscarPublicados(rango.desde(), rango.hasta(), municipio == null ? "" : municipio, categoria == null ? "" : categoria,
                soloGratis, PageRequest.of(pagina, tamano));
        return Pagina.de(resultado, EventoService::convertirResumen);
    }

    // Ficha pública de un evento publicado; si ya terminó se sigue mostrando con ese aviso.
    @Transactional(readOnly = true)
    public EventoDetalleDto obtener(String municipio, String slug) {
        Evento e = eventos.buscarPublicado(municipio, slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se ha encontrado el evento"));
        return new EventoDetalleDto(e.getId(), e.getTitulo(), e.getSlug(), e.getResumen(), e.getDescripcion(), municipio(e), categoria(e),
                e.getFechaInicio(), e.getHoraInicio(), e.getFechaFin(), e.getHoraFin(), e.getFinEfectivo(), e.getFinEfectivo().isBefore(reloj.instant()),
                e.getLugar(), e.getDireccion(), e.getLatitud(), e.getLongitud(), e.getGratuito(), e.getPrecio(), e.getOrganizador(),
                e.getUrlInformacion(), e.getUrlEntradas(), e.getImagenUrl(), e.getImagenCredito(), e.getAccesibilidad(), e.getEstadoEvento(),
                e.getFechaInicioAnterior(), e.getNotaEstado(), e.getFuenteNombre(), e.getFuenteUrl(), e.getFechaConsulta(), e.getUpdatedAt());
    }

    // Categorías activas de la agenda.
    @Transactional(readOnly = true)
    public List<CategoriaEventoDto> categorias() {
        return categorias.findByActivoTrueOrderByOrdenAscNombreAsc().stream().map(c -> new CategoriaEventoDto(c.getId(), c.getNombre(), c.getSlug())).toList();
    }

    // Próximos eventos por municipio, para decidir qué agendas municipales se indexan.
    @Transactional(readOnly = true)
    public List<AgendaMunicipioDto> resumenPorMunicipio() {
        return eventos.contarProximosPorMunicipio(reloj.instant()).stream().map(f -> new AgendaMunicipioDto((String) f[0], (Long) f[1])).toList();
    }

    static EventoResumenDto convertirResumen(Evento e) {
        return new EventoResumenDto(e.getId(), e.getTitulo(), e.getSlug(), e.getResumen(), municipio(e), categoria(e), e.getFechaInicio(),
                e.getHoraInicio(), e.getFechaFin(), e.getHoraFin(), e.getLugar(), e.getGratuito(), e.getPrecio(), e.getEstadoEvento(),
                e.getFechaInicioAnterior(), e.getImagenUrl(), e.getImagenCredito(), e.isDestacado());
    }

    private static MunicipioDto municipio(Evento e) {
        return new MunicipioDto(e.getMunicipio().getId(), e.getMunicipio().getNombre(), e.getMunicipio().getSlug());
    }

    private static CategoriaEventoDto categoria(Evento e) {
        return new CategoriaEventoDto(e.getCategoria().getId(), e.getCategoria().getNombre(), e.getCategoria().getSlug());
    }
}
