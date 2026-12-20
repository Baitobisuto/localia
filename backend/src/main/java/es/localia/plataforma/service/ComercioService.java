package es.localia.plataforma.service;

import es.localia.plataforma.dto.*;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ComercioService {
    private final ComercioRepository comercios;
    private final CategoriaRepository categorias;
    private final MunicipioRepository municipios;
    private final HorarioEspecialComercioRepository especiales;
    private final RedireccionComercioRepository redirecciones;
    private final java.time.Clock reloj;

    public ComercioService(ComercioRepository comercios, CategoriaRepository categorias, MunicipioRepository municipios,
                           HorarioEspecialComercioRepository especiales, RedireccionComercioRepository redirecciones, java.time.Clock reloj) {
        this.comercios = comercios;
        this.categorias = categorias;
        this.municipios = municipios;
        this.especiales = especiales;
        this.redirecciones = redirecciones;
        this.reloj = reloj;
    }

    // Expone los municipios activos de la guía (con las coordenadas de su centro urbano) sin acoplar el contrato HTTP a JPA.
    // Los municipios solo de carreras no aparecen: no tienen guía ni agenda propias.
    public List<MunicipioDto> obtenerMunicipios() {
        return municipios.obtenerActivosDeLaGuia().stream().map(m -> new MunicipioDto(m.getId(), m.getNombre(), m.getSlug(), m.getLatitud(), m.getLongitud())).toList();
    }

    // Expone las categorías activas para navegación y filtros.
    public List<CategoriaDto> obtenerCategorias() {
        return categorias.obtenerActivas().stream().map(this::convertirCategoria).toList();
    }

    // Normaliza el texto de búsqueda y transforma los comercios publicados en resúmenes.
    public List<ComercioResumenDto> buscarComercios(String buscar, String categoria, String municipio,
                                                  Boolean destacado, Boolean verificado) {
        return comercios.buscarComercios(buscar.strip(), categoria, municipio, destacado, verificado)
                .stream().map(this::convertirResumen).toList();
    }

    // Obtiene la ficha publicada con sus datos ampliados y obliga a indicar municipio si el slug es ambiguo.
    public ComercioDetalleDto obtenerComercioPorSlug(String slug, String municipio) {
        List<Comercio> encontrados = comercios.obtenerPorSlug(slug, municipio);
        if (encontrados.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se ha encontrado el comercio solicitado");
        }
        if (encontrados.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Indica el municipio para identificar el comercio");
        }
        Comercio c = encontrados.getFirst();
        return new ComercioDetalleDto(c.getId(), c.getNombre(), c.getSlug(), convertirCategoria(c.getCategoria()),
                convertirMunicipio(c.getMunicipio()), c.getDescripcion(), c.getDireccion(), c.getCodigoPostal(),
                c.getTelefono(), c.getWhatsapp(), c.getEmail(), c.getWeb(), c.getInstagram(), c.getGoogleMapsUrl(),
                c.isDestacado(), c.isVerificado(), c.isDemo(), c.getFechaVerificacion(),
                convertirHorarios(c),
                c.getImagenes().stream().map(this::convertirImagen).toList(),
                c.getFuentes().stream().map(f -> new FuenteComercioDto(f.getTipoFuente(), f.getUrl(), f.getFechaConsulta())).toList(),
                c.getSubcategoria(), c.getLatitud(), c.getLongitud(), c.getServicios(), c.getNotaHorario(), c.getFacebook(),
                horariosEspeciales(c.getId()));
    }

    // Horarios especiales y cierres que siguen vigentes o empiezan en los próximos 60 días (fecha de Madrid).
    private List<HorarioEspecialDto> horariosEspeciales(Long comercioId) {
        java.time.LocalDate hoy = java.time.LocalDate.now(reloj.withZone(java.time.ZoneId.of("Europe/Madrid")));
        return especiales.obtenerVigentes(comercioId, hoy, hoy.plusDays(60)).stream()
                .map(e -> new HorarioEspecialDto(e.getFechaInicio(), e.getFechaFin(), e.isCerrado(), e.getHoraApertura(), e.getHoraCierre(), e.getMotivo()))
                .toList();
    }

    // Resuelve una URL antigua de ficha (slug cambiado o fusión) a la ruta vigente, solo si la ficha destino está publicada.
    public String resolverRedireccion(String municipio, String slug) {
        return redirecciones.findByMunicipioSlugAndSlugAntiguo(municipio, slug)
                .map(RedireccionComercio::getComercio)
                .filter(c -> c.isActivo() && c.getMunicipio().isActivo() && c.getCategoria().isActivo())
                .map(c -> "/" + c.getMunicipio().getSlug() + "/comercios/" + c.getSlug())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay redirección para esa ficha"));
    }

    // Selecciona la imagen principal, limita la descripción e incluye horario y fecha de alta para «abierto ahora» y novedades.
    public ComercioResumenDto convertirResumen(Comercio c) {
        String descripcion = c.getDescripcion();
        if (descripcion != null && descripcion.length() > 180) descripcion = descripcion.substring(0, 177) + "…";
        return new ComercioResumenDto(c.getId(), c.getNombre(), c.getSlug(), convertirCategoria(c.getCategoria()),
                convertirMunicipio(c.getMunicipio()), descripcion, c.getDireccion(), c.getTelefono(), c.getWhatsapp(),
                c.isDestacado(), c.isVerificado(), c.isDemo(),
                c.getImagenes().isEmpty() ? null : convertirImagen(c.getImagenes().getFirst()), c.getSubcategoria(),
                convertirHorarios(c), c.getCreatedAt());
    }

    // Copia las franjas horarias registradas, ya ordenadas por día y apertura.
    private List<HorarioDto> convertirHorarios(Comercio c) {
        return c.getHorarios().stream().map(h -> new HorarioDto(h.getDiaSemana(), h.getHoraApertura(), h.getHoraCierre(), h.isCerrado())).toList();
    }

    // Copia únicamente los datos públicos de la categoría.
    private CategoriaDto convertirCategoria(Categoria c) {
        return new CategoriaDto(c.getId(), c.getNombre(), c.getSlug(), c.getIcono());
    }

    // Copia únicamente los datos públicos del municipio.
    private MunicipioDto convertirMunicipio(Municipio m) {
        return new MunicipioDto(m.getId(), m.getNombre(), m.getSlug());
    }

    // Conserva URL, descripción accesible, orden y la atribución pública exigida por la licencia.
    private ImagenDto convertirImagen(ImagenComercio i) {
        return new ImagenDto(i.getUrl(), i.getTextoAlternativo(), i.getOrden(), i.getEstadoPermiso(), i.isMuestraEstablecimiento(),
                i.getAutor(), i.getLicencia(), i.getFuenteUrl(), i.getRequisitosAtribucion(), i.getFechaCaptura());
    }
}
