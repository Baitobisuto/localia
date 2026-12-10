package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminCatalogoDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.entity.Categoria;
import es.localia.plataforma.entity.Municipio;
import es.localia.plataforma.entity.Subcategoria;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.CategoriaRepository;
import es.localia.plataforma.repository.ComercioRepository;
import es.localia.plataforma.repository.MunicipioRepository;
import es.localia.plataforma.repository.SubcategoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

// Gestión de municipios, categorías y subcategorías. Los slugs con contenido no cambian para no romper URLs.
@Service
public class AdminCatalogoService {
    private final MunicipioRepository municipios;
    private final CategoriaRepository categorias;
    private final SubcategoriaRepository subcategorias;
    private final ComercioRepository comercios;
    private final AuditoriaService auditoria;

    public AdminCatalogoService(MunicipioRepository municipios, CategoriaRepository categorias, SubcategoriaRepository subcategorias,
                                ComercioRepository comercios, AuditoriaService auditoria) {
        this.municipios = municipios;
        this.categorias = categorias;
        this.subcategorias = subcategorias;
        this.comercios = comercios;
        this.auditoria = auditoria;
    }

    // Lista todos los municipios (activos o no) con su número de negocios.
    @Transactional(readOnly = true)
    public List<MunicipioAdminDto> listarMunicipios() {
        Map<Long, Long> publicados = new HashMap<>();
        for (Object[] fila : comercios.contarPublicadosPorMunicipio()) publicados.put((Long) fila[0], (Long) fila[1]);
        return municipios.findAllByOrderByOrdenAscNombreAsc().stream().map(m -> convertir(m, publicados.getOrDefault(m.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public MunicipioAdminDto obtenerMunicipio(Long id) {
        return convertir(buscarMunicipio(id));
    }

    // Crea un municipio; nace inactivo salvo que se indique lo contrario. El slug no puede tapar rutas fijas de la web.
    @Transactional
    public MunicipioAdminDto crearMunicipio(AdministradorAutenticado admin, MunicipioEntradaDto d) {
        validarSlugMunicipio(d.slug(), null);
        Municipio m = municipios.save(new Municipio(d.nombre(), d.slug()));
        copiar(m, d);
        auditoria.registrar(admin, "CREAR_MUNICIPIO", "MUNICIPIO", m.getId(), m.getNombre());
        return convertir(m);
    }

    // Actualiza un municipio; su slug solo puede cambiar mientras no tenga negocios (las URLs de las fichas dependen de él).
    @Transactional
    public MunicipioAdminDto actualizarMunicipio(AdministradorAutenticado admin, Long id, MunicipioEntradaDto d) {
        Municipio m = buscarMunicipio(id);
        if (!m.getSlug().equals(d.slug())) {
            if (comercios.countByMunicipioId(id) > 0) throw ErrorNegocio.conflicto("No se puede cambiar el slug de un municipio con negocios: se romperían sus URLs");
            validarSlugMunicipio(d.slug(), id);
            m.setSlug(d.slug());
        }
        m.setNombre(d.nombre());
        copiar(m, d);
        auditoria.registrar(admin, "EDITAR_MUNICIPIO", "MUNICIPIO", id, m.getNombre() + (m.isActivo() ? " (activo)" : " (inactivo)"));
        return convertir(m);
    }

    // Copia los campos editables y exige coordenadas completas o ausentes.
    private static void copiar(Municipio m, MunicipioEntradaDto d) {
        if ((d.latitud() == null) != (d.longitud() == null)) throw ErrorNegocio.invalido("Indica latitud y longitud juntas, o ninguna");
        m.setActivo(d.activo());
        m.setDescripcion(d.descripcion());
        m.setInformacionTuristica(d.informacionTuristica());
        m.setWebOficial(d.webOficial());
        m.setInstagram(d.instagram());
        m.setFacebook(d.facebook());
        m.setLatitud(d.latitud());
        m.setLongitud(d.longitud());
        m.setImagenUrl(d.imagenUrl());
        m.setImagenCredito(d.imagenCredito());
        m.setSeoTitulo(d.seoTitulo());
        m.setSeoDescripcion(d.seoDescripcion());
        m.setOrden(d.orden());
        m.setFuenteDatosUrl(d.fuenteDatosUrl());
        m.setFechaConsultaDatos(d.fechaConsultaDatos());
    }

    private void validarSlugMunicipio(String slug, Long propioId) {
        if (Slugs.RESERVADOS_MUNICIPIO.contains(slug)) throw ErrorNegocio.invalido("Ese slug está reservado por una sección de la web");
        municipios.findBySlug(slug).filter(m -> !m.getId().equals(propioId))
                .ifPresent(m -> { throw ErrorNegocio.conflicto("Ya existe un municipio con ese slug"); });
    }

    // Lista categorías con sus subcategorías y recuentos de uso.
    @Transactional(readOnly = true)
    public List<CategoriaAdminDto> listarCategorias() {
        Map<Long, Long> usos = new HashMap<>();
        for (Object[] fila : comercios.contarPorCategoria()) usos.put((Long) fila[0], (Long) fila[1]);
        return categorias.findAllByOrderByOrdenAscNombreAsc().stream().map(c -> convertir(c, usos.getOrDefault(c.getId(), 0L))).toList();
    }

    // Crea una categoría con slug libre y no reservado.
    @Transactional
    public CategoriaAdminDto crearCategoria(AdministradorAutenticado admin, CategoriaEntradaDto d) {
        validarSlugCategoria(d.slug(), null);
        Categoria c = categorias.save(new Categoria(d.nombre(), d.slug()));
        copiar(c, d);
        auditoria.registrar(admin, "CREAR_CATEGORIA", "CATEGORIA", c.getId(), c.getNombre());
        return convertir(c, 0);
    }

    // Edita una categoría. Desactivarla oculta sus negocios de la web pública (se avisa en el panel).
    @Transactional
    public CategoriaAdminDto actualizarCategoria(AdministradorAutenticado admin, Long id, CategoriaEntradaDto d) {
        Categoria c = buscarCategoria(id);
        long usos = comercios.countByCategoriaId(id);
        if (!c.getSlug().equals(d.slug())) {
            if (usos > 0) throw ErrorNegocio.conflicto("No se puede cambiar el slug de una categoría con negocios: se romperían sus URLs");
            validarSlugCategoria(d.slug(), id);
            c.setSlug(d.slug());
        }
        c.setNombre(d.nombre());
        copiar(c, d);
        auditoria.registrar(admin, "EDITAR_CATEGORIA", "CATEGORIA", id, c.getNombre() + (c.isActivo() ? "" : " (desactivada)"));
        return convertir(c, usos);
    }

    // Elimina una categoría solo si nada la usa (ni negocios ni subcategorías).
    @Transactional
    public void eliminarCategoria(AdministradorAutenticado admin, Long id) {
        Categoria c = buscarCategoria(id);
        if (comercios.countByCategoriaId(id) > 0 || subcategorias.countByCategoriaId(id) > 0) {
            throw ErrorNegocio.conflicto("La categoría tiene negocios o subcategorías: desactívala en lugar de eliminarla");
        }
        auditoria.registrar(admin, "ELIMINAR_CATEGORIA", "CATEGORIA", id, c.getNombre());
        categorias.delete(c);
    }

    private static void copiar(Categoria c, CategoriaEntradaDto d) {
        c.setIcono(es.localia.plataforma.dto.NormalizacionSolicitud.limpiar(d.icono()));
        c.setActivo(d.activo());
        c.setOrden(d.orden());
        c.setDescripcion(es.localia.plataforma.dto.NormalizacionSolicitud.limpiar(d.descripcion()));
    }

    private void validarSlugCategoria(String slug, Long propioId) {
        if (Slugs.RESERVADOS_CATEGORIA.contains(slug)) throw ErrorNegocio.invalido("Ese slug está reservado por una sección de la web");
        if (categorias.findBySlug(slug).filter(c -> !c.getId().equals(propioId)).isPresent()) {
            throw ErrorNegocio.conflicto("Ya existe una categoría con ese slug");
        }
    }

    // Crea una subcategoría única dentro de su categoría.
    @Transactional
    public CategoriaAdminDto crearSubcategoria(AdministradorAutenticado admin, Long categoriaId, SubcategoriaEntradaDto d) {
        Categoria c = buscarCategoria(categoriaId);
        if (subcategorias.findByCategoriaIdAndNombre(categoriaId, d.nombre().strip()).isPresent()) throw ErrorNegocio.conflicto("Ya existe esa subcategoría");
        Subcategoria s = subcategorias.save(new Subcategoria(c, d.nombre().strip(), d.orden()));
        s.setActivo(d.activo());
        auditoria.registrar(admin, "CREAR_SUBCATEGORIA", "CATEGORIA", categoriaId, s.getNombre());
        return convertir(c, comercios.countByCategoriaId(categoriaId));
    }

    // Renombra (y actualiza en la misma transacción el texto mostrado en las fichas), reordena o desactiva una subcategoría.
    @Transactional
    public CategoriaAdminDto actualizarSubcategoria(AdministradorAutenticado admin, Long categoriaId, Long id, SubcategoriaEntradaDto d) {
        Subcategoria s = buscarSubcategoria(categoriaId, id);
        String nuevo = d.nombre().strip();
        if (!s.getNombre().equals(nuevo)) {
            if (subcategorias.findByCategoriaIdAndNombre(categoriaId, nuevo).isPresent()) throw ErrorNegocio.conflicto("Ya existe esa subcategoría");
            int fichas = comercios.renombrarSubcategoria(categoriaId, s.getNombre(), nuevo);
            auditoria.registrar(admin, "RENOMBRAR_SUBCATEGORIA", "CATEGORIA", categoriaId, s.getNombre() + " → " + nuevo + " (" + fichas + " fichas)");
            s.setNombre(nuevo);
        }
        s.setOrden(d.orden());
        s.setActivo(d.activo());
        return convertir(s.getCategoria(), comercios.countByCategoriaId(categoriaId));
    }

    // Elimina una subcategoría que ninguna ficha usa.
    @Transactional
    public CategoriaAdminDto eliminarSubcategoria(AdministradorAutenticado admin, Long categoriaId, Long id) {
        Subcategoria s = buscarSubcategoria(categoriaId, id);
        if (comercios.countByCategoriaIdAndSubcategoria(categoriaId, s.getNombre()) > 0) throw ErrorNegocio.conflicto("Hay fichas con esa subcategoría: desactívala o renómbrala");
        subcategorias.delete(s);
        auditoria.registrar(admin, "ELIMINAR_SUBCATEGORIA", "CATEGORIA", categoriaId, s.getNombre());
        return convertir(s.getCategoria(), comercios.countByCategoriaId(categoriaId));
    }

    private Subcategoria buscarSubcategoria(Long categoriaId, Long id) {
        Subcategoria s = subcategorias.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la subcategoría"));
        if (!s.getCategoria().getId().equals(categoriaId)) throw ErrorNegocio.noEncontrado("No se ha encontrado la subcategoría");
        return s;
    }

    private Municipio buscarMunicipio(Long id) {
        return municipios.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el municipio"));
    }

    private Categoria buscarCategoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la categoría"));
    }

    private MunicipioAdminDto convertir(Municipio m) {
        return convertir(m, comercios.countByMunicipioIdAndActivoTrueAndDemoFalse(m.getId()));
    }

    private MunicipioAdminDto convertir(Municipio m, long publicados) {
        return new MunicipioAdminDto(m.getId(), m.getNombre(), m.getSlug(), m.isActivo(), m.getDescripcion(), m.getInformacionTuristica(),
                m.getWebOficial(), m.getInstagram(), m.getFacebook(), m.getLatitud(), m.getLongitud(), m.getImagenUrl(), m.getImagenCredito(),
                m.getSeoTitulo(), m.getSeoDescripcion(), m.getOrden(), m.getFuenteDatosUrl(), m.getFechaConsultaDatos(),
                comercios.countByMunicipioId(m.getId()), publicados);
    }

    private CategoriaAdminDto convertir(Categoria c, long usos) {
        List<SubcategoriaDto> subs = subcategorias.findByCategoriaIdOrderByOrdenAscNombreAsc(c.getId()).stream()
                .map(s -> new SubcategoriaDto(s.getId(), s.getNombre(), s.getOrden(), s.isActivo(), comercios.countByCategoriaIdAndSubcategoria(c.getId(), s.getNombre())))
                .toList();
        return new CategoriaAdminDto(c.getId(), c.getNombre(), c.getSlug(), c.getIcono(), c.isActivo(), c.getOrden(), c.getDescripcion(), usos, subs);
    }
}
