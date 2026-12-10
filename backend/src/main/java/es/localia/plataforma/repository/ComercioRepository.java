package es.localia.plataforma.repository;

import es.localia.plataforma.entity.Comercio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ComercioRepository extends JpaRepository<Comercio, Long> {
    // Busca el texto literal en nombre, subcategoría o categoría y aplica filtros combinables, excluyendo catálogos inactivos.
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
        select c from Comercio c where c.activo = true
        and c.municipio.activo = true and c.categoria.activo = true
        and (:buscar = '' or locate(lower(:buscar), lower(c.nombre)) > 0
             or locate(lower(:buscar), lower(coalesce(c.subcategoria, ''))) > 0
             or locate(lower(:buscar), lower(c.categoria.nombre)) > 0)
        and (:categoria = '' or c.categoria.slug = :categoria)
        and (:municipio = '' or c.municipio.slug = :municipio)
        and (:destacado is null or c.destacado = :destacado)
        and (:verificado is null or c.verificado = :verificado)
        order by c.destacado desc, c.nombre asc, c.id asc
        """)
    List<Comercio> buscarComercios(@Param("buscar") String buscar, @Param("categoria") String categoria,
            @Param("municipio") String municipio, @Param("destacado") Boolean destacado,
            @Param("verificado") Boolean verificado);

    // Resuelve el slug dentro del municipio o detecta colisiones entre municipios.
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
        select c from Comercio c where c.slug = :slug and c.activo = true
        and c.municipio.activo = true and c.categoria.activo = true
        and (:municipio = '' or c.municipio.slug = :municipio)
        """)
    List<Comercio> obtenerPorSlug(@Param("slug") String slug, @Param("municipio") String municipio);

    // Búsqueda administrativa paginada por nombre o teléfono, municipio, categoría y estado (incluye inactivos y papelera).
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("""
        select c from Comercio c where
        (:buscar = '' or locate(lower(:buscar), lower(c.nombre)) > 0 or locate(:buscar, coalesce(c.telefono, '')) > 0
             or locate(lower(:buscar), lower(c.slug)) > 0)
        and (:municipioId is null or c.municipio.id = :municipioId)
        and (:categoriaId is null or c.categoria.id = :categoriaId)
        and ((:estado = 'TODOS' and c.eliminadoEn is null)
             or (:estado = 'PUBLICADOS' and c.activo = true)
             or (:estado = 'BORRADORES' and c.activo = false and c.eliminadoEn is null)
             or (:estado = 'SIN_VERIFICAR' and c.verificado = false and c.eliminadoEn is null)
             or (:estado = 'PAPELERA' and c.eliminadoEn is not null))
        """)
    Page<Comercio> buscarAdmin(@Param("buscar") String buscar, @Param("municipioId") Long municipioId,
            @Param("categoriaId") Long categoriaId, @Param("estado") String estado, Pageable pagina);

    // Todos los negocios fuera de la papelera, para detectar duplicados.
    @EntityGraph(attributePaths = {"municipio", "categoria"})
    @Query("select c from Comercio c where c.eliminadoEn is null order by c.id")
    List<Comercio> obtenerNoEliminados();

    boolean existsByMunicipioIdAndSlug(Long municipioId, String slug);

    boolean existsByMunicipioIdAndSlugAndIdNot(Long municipioId, String slug, Long id);

    long countByCategoriaId(Long categoriaId);

    long countByMunicipioId(Long municipioId);

    long countByMunicipioIdAndActivoTrueAndDemoFalse(Long municipioId);

    // Recuento de negocios publicados por municipio (para el panel y los umbrales de indexación).
    @Query("select c.municipio.id, count(c) from Comercio c where c.activo = true and c.demo = false group by c.municipio.id")
    List<Object[]> contarPublicadosPorMunicipio();

    // Recuento de negocios (fuera de la papelera) por categoría.
    @Query("select c.categoria.id, count(c) from Comercio c where c.eliminadoEn is null group by c.categoria.id")
    List<Object[]> contarPorCategoria();

    // Renombra la subcategoría mostrada en todas las fichas de una categoría.
    @org.springframework.data.jpa.repository.Modifying
    @Query("update Comercio c set c.subcategoria = :nuevo where c.categoria.id = :categoriaId and c.subcategoria = :anterior")
    int renombrarSubcategoria(@Param("categoriaId") Long categoriaId, @Param("anterior") String anterior, @Param("nuevo") String nuevo);

    long countByCategoriaIdAndSubcategoria(Long categoriaId, String subcategoria);
}
