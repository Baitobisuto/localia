package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminCatalogoDtos.MunicipioAdminDto;
import es.localia.plataforma.dto.AdminCatalogoDtos.MunicipioEntradaDto;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.GeografiaDtos.MunicipioOficialDto;
import es.localia.plataforma.entity.Municipio;
import es.localia.plataforma.entity.MunicipioIne;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.MunicipioIneRepository;
import es.localia.plataforma.repository.MunicipioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

// Geografía oficial del INE: autocompletado de los 8.132 municipios, resolución de un municipio citado en un texto dentro
// de un territorio y alta guiada (inactiva) de un municipio en la web enlazado a su código INE.
@Service
public class GeografiaService {
    private final MunicipioIneRepository oficiales;
    private final MunicipioRepository municipios;
    private final AdminCatalogoService catalogo;

    public GeografiaService(MunicipioIneRepository oficiales, MunicipioRepository municipios, AdminCatalogoService catalogo) {
        this.oficiales = oficiales;
        this.municipios = municipios;
        this.catalogo = catalogo;
    }

    // Municipios oficiales que contienen el texto (sin tildes ni mayúsculas, también por nombres bilingües), los más
    // cortos primero; con provincia y comunidad para distinguir homónimos. Mínimo 2 letras, máximo 20 resultados.
    @Transactional(readOnly = true)
    public List<MunicipioOficialDto> buscar(String texto, int limite) {
        String t = ClasificadorCarreras.normalizar(texto);
        if (t.length() < 2) return List.of();
        Map<String, String> publicados = municipios.obtenerActivos().stream().filter(m -> m.getCodigoIne() != null)
                .collect(Collectors.toMap(Municipio::getCodigoIne, Municipio::getSlug, (a, b) -> a));
        return oficiales.buscar(t, PageRequest.of(0, Math.max(1, Math.min(limite, 20)))).stream().map(m -> convertir(m, publicados)).toList();
    }

    // Municipio oficial citado en el texto dentro de una provincia o comunidad: solo si hay uno inequívoco (el nombre
    // completo aparece como palabras; el más largo gana si uno contiene a otro). Sin territorio (ámbito nacional) no se
    // resuelve: hay demasiados homónimos. Vacío si hay dudas.
    @Transactional(readOnly = true)
    public Optional<MunicipioOficialDto> resolver(String texto, Integer provincia, Integer comunidad) {
        if (provincia == null && comunidad == null) return Optional.empty();
        return resolverEn(texto, oficiales.deTerritorio(provincia, comunidad)).map(m -> convertir(m, Map.of()));
    }

    // Núcleo de resolver, sin base de datos.
    static Optional<MunicipioIne> resolverEn(String texto, List<MunicipioIne> candidatos) {
        String t = " " + ClasificadorCarreras.normalizar(texto) + " ";
        List<MunicipioIne> citados = new ArrayList<>();
        List<String> formas = new ArrayList<>();
        for (MunicipioIne m : candidatos) {
            for (String variante : m.getBusqueda().split(" \\| ")) {
                if (variante.length() >= 4 && t.contains(" " + variante + " ")) { citados.add(m); formas.add(variante); break; }
            }
        }
        if (citados.isEmpty()) return Optional.empty();
        int mayor = formas.stream().mapToInt(String::length).max().orElse(0);
        List<MunicipioIne> mejores = new ArrayList<>();
        for (int i = 0; i < citados.size(); i++) {
            String f = formas.get(i);
            boolean contenido = formas.stream().anyMatch(o -> o.length() > f.length() && (" " + o + " ").contains(" " + f + " "));
            if (!contenido) mejores.add(citados.get(i));
        }
        return mejores.size() == 1 ? Optional.of(mejores.get(0)) : Optional.empty();
    }

    // Da de alta (inactivo) un municipio oficial en la web, enlazado a su código INE y provincia. Si el slug del nombre ya
    // existe en otra provincia, añade la provincia («villanueva-de-la-sierra-caceres»). Activarlo sigue siendo una decisión
    // aparte del panel (sus páginas no se publican al darlo de alta).
    @Transactional
    public MunicipioAdminDto darDeAlta(AdministradorAutenticado admin, String codigoIne) {
        MunicipioIne m = oficiales.findById(codigoIne).orElseThrow(() -> ErrorNegocio.noEncontrado("No existe ese código INE"));
        municipios.findAll().stream().filter(x -> codigoIne.equals(x.getCodigoIne())).findFirst()
                .ifPresent(x -> { throw ErrorNegocio.conflicto("Ese municipio ya está dado de alta: " + x.getSlug()); });
        String slug = municipios.existsBySlug(m.getSlug()) || Slugs.RESERVADOS_MUNICIPIO.contains(m.getSlug())
                ? m.getSlug() + "-" + m.getProvincia().getSlug() : m.getSlug();
        MunicipioAdminDto creado = catalogo.crearMunicipio(admin, new MunicipioEntradaDto(m.getNombre(), slug, false, null, null, null, null, null,
                null, null, null, null, null, null, 0, null, null));
        oficiales.enlazarMunicipio(creado.id(), codigoIne, m.getProvincia().getId());
        return creado;
    }

    private static MunicipioOficialDto convertir(MunicipioIne m, Map<String, String> publicados) {
        var p = m.getProvincia();
        return new MunicipioOficialDto(m.getCodigoIne(), m.getNombre(), p.getNombre(), p.getSlug(), p.getComunidad().getNombre(),
                p.getComunidad().getSlug(), publicados.get(m.getCodigoIne()));
    }
}
