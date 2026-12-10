package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminComercioDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.Pagina;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.text.Normalizer;
import java.time.Clock;
import java.util.*;

// Operaciones administrativas sobre fichas de negocio: alta, edición, papelera, duplicados, fusión y horarios.
// Cada operación es una transacción y queda registrada en la auditoría.
@Service
public class AdminComercioService {
    private static final Set<String> ESTADOS_LISTADO = Set.of("TODOS", "PUBLICADOS", "BORRADORES", "SIN_VERIFICAR", "PAPELERA");

    private final ComercioRepository comercios;
    private final MunicipioRepository municipios;
    private final CategoriaRepository categorias;
    private final HorarioComercioRepository horarios;
    private final HorarioEspecialComercioRepository especiales;
    private final FuenteComercioRepository fuentes;
    private final ImagenComercioRepository imagenes;
    private final ImagenSubidaRepository subidas;
    private final RedireccionComercioRepository redirecciones;
    private final AdminSolicitudService solicitudes;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminComercioService(ComercioRepository comercios, MunicipioRepository municipios, CategoriaRepository categorias,
                                HorarioComercioRepository horarios, HorarioEspecialComercioRepository especiales,
                                FuenteComercioRepository fuentes, ImagenComercioRepository imagenes, ImagenSubidaRepository subidas,
                                RedireccionComercioRepository redirecciones, AdminSolicitudService solicitudes,
                                AuditoriaService auditoria, Clock reloj) {
        this.comercios = comercios;
        this.municipios = municipios;
        this.categorias = categorias;
        this.horarios = horarios;
        this.especiales = especiales;
        this.fuentes = fuentes;
        this.imagenes = imagenes;
        this.subidas = subidas;
        this.redirecciones = redirecciones;
        this.solicitudes = solicitudes;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Lista paginada con búsqueda y filtros; el estado PAPELERA muestra solo los eliminados.
    @Transactional(readOnly = true)
    public Pagina<ComercioFilaDto> listar(String buscar, Long municipioId, Long categoriaId, String estado, int pagina, int tamano) {
        String filtroEstado = ESTADOS_LISTADO.contains(estado) ? estado : "TODOS";
        var resultado = comercios.buscarAdmin(buscar == null ? "" : buscar.strip(), municipioId, categoriaId, filtroEstado,
                PageRequest.of(pagina, tamano, Sort.by("nombre").ascending().and(Sort.by("id"))));
        return Pagina.de(resultado, AdminComercioService::convertirFila);
    }

    // Ficha completa para editar, con horarios, fuentes, fotos, subidas pendientes y redirecciones.
    @Transactional(readOnly = true)
    public ComercioAdminDto obtener(Long id) {
        return convertirDetalle(buscar(id));
    }

    // Crea una ficha. Un negocio real solo puede publicarse con al menos una fuente (trazabilidad FUENTE_COMERCIO).
    @Transactional
    public ComercioAdminDto crear(AdministradorAutenticado admin, ComercioEntradaDto datos) {
        Municipio municipio = buscarMunicipio(datos.municipioId());
        Categoria categoria = buscarCategoria(datos.categoriaId());
        String slug = slugDisponible(municipio, datos.slug() != null ? datos.slug() : Slugs.generar(datos.nombre(), 160), null);
        Comercio c = new Comercio(municipio, categoria, datos.nombre(), slug);
        copiarDatos(c, datos);
        if (datos.activo() && datos.fuenteNueva() == null) throw ErrorNegocio.invalido("Para publicar un negocio real indica al menos una fuente (tipo, URL y fecha de consulta)");
        c = comercios.save(c);
        if (datos.fuenteNueva() != null) agregarFuente(c, datos.fuenteNueva());
        validarVerificacion(c);
        auditoria.registrar(admin, "CREAR_COMERCIO", "COMERCIO", c.getId(), c.getNombre());
        if (datos.solicitudId() != null) solicitudes.vincularAprobada(admin, datos.solicitudId(), c.getId());
        return convertirDetalle(c);
    }

    // Actualiza los datos editables; si cambia la URL (municipio o slug) conserva la antigua como redirección.
    @Transactional
    public ComercioAdminDto actualizar(AdministradorAutenticado admin, Long id, ComercioEntradaDto datos) {
        Comercio c = buscar(id);
        if (c.getEliminadoEn() != null) throw ErrorNegocio.conflicto("Restaura el negocio de la papelera antes de editarlo");
        Municipio municipio = buscarMunicipio(datos.municipioId());
        String slug = datos.slug() != null ? datos.slug() : c.getSlug();
        if (!municipio.getId().equals(c.getMunicipio().getId()) || !slug.equals(c.getSlug())) {
            slug = slugDisponible(municipio, slug, c.getId());
            registrarRedireccion(c.getMunicipio(), c.getSlug(), c, "CAMBIO_SLUG");
            // Si la nueva URL era una redirección antigua, la ficha la recupera.
            redirecciones.findByMunicipioIdAndSlugAntiguo(municipio.getId(), slug).ifPresent(redirecciones::delete);
            c.setMunicipio(municipio);
            c.setSlug(slug);
        }
        c.setCategoria(buscarCategoria(datos.categoriaId()));
        c.setNombre(datos.nombre());
        copiarDatos(c, datos);
        if (datos.fuenteNueva() != null) agregarFuente(c, datos.fuenteNueva());
        if (c.isActivo() && !c.isDemo() && fuentes.countByComercioId(c.getId()) == 0) {
            throw ErrorNegocio.invalido("Un negocio real publicado necesita al menos una fuente registrada");
        }
        validarVerificacion(c);
        auditoria.registrar(admin, "EDITAR_COMERCIO", "COMERCIO", c.getId(), c.getNombre());
        if (datos.solicitudId() != null) solicitudes.vincularAprobada(admin, datos.solicitudId(), c.getId());
        return convertirDetalle(c);
    }

    // Copia los campos comunes de alta y edición. La verificación siempre va acompañada de su fecha.
    private void copiarDatos(Comercio c, ComercioEntradaDto d) {
        c.setDescripcion(d.descripcion());
        c.setDireccion(d.direccion());
        c.setCodigoPostal(d.codigoPostal());
        c.setTelefono(d.telefono());
        c.setWhatsapp(d.whatsapp());
        c.setEmail(d.email());
        c.setWeb(d.web());
        c.setInstagram(d.instagram());
        c.setFacebook(d.facebook());
        c.setGoogleMapsUrl(d.googleMapsUrl());
        c.setDestacado(d.destacado());
        c.setActivo(d.activo());
        c.setSubcategoria(d.subcategoria());
        if ((d.latitud() == null) != (d.longitud() == null)) throw ErrorNegocio.invalido("Indica latitud y longitud juntas, o ninguna");
        c.setLatitud(d.latitud());
        c.setLongitud(d.longitud());
        c.setServicios(d.servicios());
        c.setNotaHorario(d.notaHorario());
        if (d.verificado() && d.fechaVerificacion() == null) throw ErrorNegocio.invalido("Indica la fecha real de verificación");
        c.setVerificado(d.verificado());
        c.setFechaVerificacion(d.verificado() ? d.fechaVerificacion() : null);
    }

    // «Verificado» exige evidencia registrada: al menos una fuente.
    private void validarVerificacion(Comercio c) {
        if (c.isVerificado() && fuentes.countByComercioId(c.getId()) == 0) {
            throw ErrorNegocio.invalido("Para marcar como verificado registra antes al menos una fuente");
        }
    }

    // Añade una fuente consultada sin duplicar la misma URL.
    private void agregarFuente(Comercio c, FuenteEntradaDto f) {
        if (!fuentes.existsByComercioIdAndUrl(c.getId(), f.url())) fuentes.save(new FuenteComercio(c, f.tipoFuente(), f.url(), f.fechaConsulta()));
    }

    // Añade una fuente a una ficha existente (las fuentes no se borran: son historial de procedencia).
    @Transactional
    public ComercioAdminDto anadirFuente(AdministradorAutenticado admin, Long id, FuenteEntradaDto fuente) {
        Comercio c = buscar(id);
        agregarFuente(c, fuente);
        auditoria.registrar(admin, "ANADIR_FUENTE", "COMERCIO", id, fuente.tipoFuente() + " " + fuente.url());
        return convertirDetalle(c);
    }

    // Sustituye horario semanal y especiales completos tras validar franjas, solapes y fechas.
    @Transactional
    public ComercioAdminDto guardarHorarios(AdministradorAutenticado admin, Long id, HorariosEntradaDto datos) {
        Comercio c = buscar(id);
        ValidadorHorarios.validarSemana(datos.franjas());
        ValidadorHorarios.validarEspeciales(datos.especiales());
        horarios.borrarDeComercio(id);
        especiales.borrarDeComercio(id);
        horarios.flush();
        for (FranjaEntradaDto f : datos.franjas()) {
            horarios.save(new HorarioComercio(c, f.diaSemana(), f.cerrado() ? null : f.horaApertura(), f.cerrado() ? null : f.horaCierre(), f.cerrado()));
        }
        for (HorarioEspecialEntradaDto e : datos.especiales()) {
            especiales.save(new HorarioEspecialComercio(c, e.fechaInicio(), e.fechaFin(), e.cerrado(),
                    e.cerrado() ? null : e.horaApertura(), e.cerrado() ? null : e.horaCierre(), e.motivo()));
        }
        auditoria.registrar(admin, "EDITAR_HORARIOS", "COMERCIO", id, datos.franjas().size() + " franjas, " + datos.especiales().size() + " especiales");
        horarios.flush();
        return convertirDetalle(buscar(id));
    }

    // Copia la ficha como borrador no publicado y sin verificar, con su horario y fuentes; sin fotos.
    @Transactional
    public ComercioAdminDto duplicar(AdministradorAutenticado admin, Long id) {
        Comercio o = buscar(id);
        String slug = slugDisponible(o.getMunicipio(), recortar(o.getSlug(), 150) + "-copia", null);
        Comercio c = new Comercio(o.getMunicipio(), o.getCategoria(), recortar(o.getNombre() + " (copia)", 160), slug);
        c.setDescripcion(o.getDescripcion());
        c.setDireccion(o.getDireccion());
        c.setCodigoPostal(o.getCodigoPostal());
        c.setTelefono(o.getTelefono());
        c.setWhatsapp(o.getWhatsapp());
        c.setEmail(o.getEmail());
        c.setWeb(o.getWeb());
        c.setInstagram(o.getInstagram());
        c.setFacebook(o.getFacebook());
        c.setGoogleMapsUrl(o.getGoogleMapsUrl());
        c.setSubcategoria(o.getSubcategoria());
        c.setLatitud(o.getLatitud());
        c.setLongitud(o.getLongitud());
        c.setServicios(o.getServicios());
        c.setNotaHorario(o.getNotaHorario());
        c.setActivo(false);
        c = comercios.save(c);
        for (HorarioComercio h : o.getHorarios()) horarios.save(new HorarioComercio(c, h.getDiaSemana(), h.getHoraApertura(), h.getHoraCierre(), h.isCerrado()));
        for (FuenteComercio f : o.getFuentes()) fuentes.save(new FuenteComercio(c, f.getTipoFuente(), f.getUrl(), f.getFechaConsulta()));
        auditoria.registrar(admin, "DUPLICAR_COMERCIO", "COMERCIO", c.getId(), "Copia de #" + id);
        comercios.flush();
        return convertirDetalle(buscar(c.getId()));
    }

    // Envía a la papelera: deja de publicarse (activo = false) pero conserva datos, fuentes y fotos.
    @Transactional
    public void eliminar(AdministradorAutenticado admin, Long id) {
        Comercio c = buscar(id);
        if (c.getEliminadoEn() != null) return;
        c.setActivo(false);
        c.setEliminadoEn(reloj.instant());
        auditoria.registrar(admin, "PAPELERA_COMERCIO", "COMERCIO", id, c.getNombre());
    }

    // Recupera de la papelera como borrador: el administrador decide cuándo volver a publicarlo.
    @Transactional
    public ComercioAdminDto restaurar(AdministradorAutenticado admin, Long id) {
        Comercio c = buscar(id);
        c.setEliminadoEn(null);
        auditoria.registrar(admin, "RESTAURAR_COMERCIO", "COMERCIO", id, c.getNombre());
        return convertirDetalle(c);
    }

    // Borrado definitivo muy restringido: solo desde la papelera, confirmando el slug y sin fuentes registradas
    // (un negocio real con fuentes conserva su trazabilidad y solo puede quedarse en la papelera).
    @Transactional
    public void eliminarDefinitivamente(AdministradorAutenticado admin, Long id, String confirmacion) {
        Comercio c = buscar(id);
        if (c.getEliminadoEn() == null) throw ErrorNegocio.conflicto("Primero envía el negocio a la papelera");
        if (!c.getSlug().equals(confirmacion)) throw ErrorNegocio.invalido("Escribe exactamente el slug del negocio para confirmar");
        if (!c.isDemo() && fuentes.countByComercioId(id) > 0) {
            throw ErrorNegocio.conflicto("Este negocio tiene fuentes registradas: se conserva en la papelera para mantener la trazabilidad");
        }
        auditoria.registrar(admin, "BORRAR_DEFINITIVO_COMERCIO", "COMERCIO", id, c.getNombre() + " (" + c.getSlug() + ")");
        comercios.delete(c);
    }

    // Detecta posibles duplicados por nombre normalizado o por teléfono dentro del mismo municipio.
    @Transactional(readOnly = true)
    public List<PosibleDuplicadoDto> detectarDuplicados() {
        List<Comercio> todos = comercios.obtenerNoEliminados();
        Map<String, Comercio> porNombre = new HashMap<>(), porTelefono = new HashMap<>();
        List<PosibleDuplicadoDto> resultado = new ArrayList<>();
        Set<String> parejas = new HashSet<>();
        for (Comercio c : todos) {
            String municipio = c.getMunicipio().getId() + "|";
            comprobar(porNombre, municipio + normalizarNombre(c.getNombre()), c, "Mismo nombre", resultado, parejas);
            String telefono = c.getTelefono() == null ? "" : c.getTelefono().replaceAll("\\D", "");
            if (telefono.length() >= 9) comprobar(porTelefono, municipio + telefono.substring(telefono.length() - 9), c, "Mismo teléfono", resultado, parejas);
        }
        return resultado;
    }

    private static void comprobar(Map<String, Comercio> vistos, String clave, Comercio c, String motivo, List<PosibleDuplicadoDto> resultado, Set<String> parejas) {
        Comercio previo = vistos.putIfAbsent(clave, c);
        if (previo != null && parejas.add(previo.getId() + "-" + c.getId())) resultado.add(new PosibleDuplicadoDto(convertirFila(previo), convertirFila(c), motivo));
    }

    // Nombre comparable: sin tildes, mayúsculas ni signos.
    static String normalizarNombre(String nombre) {
        return Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    // Fusiona el origen en el destino sin perder nada: mueve fuentes, fotos y solicitudes; copia el horario solo si el destino no
    // tiene; redirige la URL del origen y lo deja en la papelera.
    @Transactional
    public ComercioAdminDto fusionar(AdministradorAutenticado admin, Long origenId, Long destinoId) {
        if (origenId.equals(destinoId)) throw ErrorNegocio.invalido("Elige dos negocios distintos");
        Comercio origen = buscar(origenId), destino = buscar(destinoId);
        if (destino.getEliminadoEn() != null) throw ErrorNegocio.conflicto("El negocio de destino está en la papelera");
        for (FuenteComercio f : List.copyOf(origen.getFuentes())) {
            if (fuentes.existsByComercioIdAndUrl(destinoId, f.getUrl())) continue;
            f.setComercio(destino);
        }
        int orden = destino.getImagenes().stream().mapToInt(ImagenComercio::getOrden).max().orElse(-1) + 1;
        for (ImagenComercio i : List.copyOf(origen.getImagenes())) {
            i.setComercio(destino);
            i.setOrden(orden++);
        }
        for (ImagenSubida s : subidas.findByComercioIdAndEstadoOrderByCreadaEnAsc(origenId, "PENDIENTE")) s.setComercio(destino);
        if (horarios.findByComercioIdOrderByDiaSemanaAscHoraAperturaAsc(destinoId).isEmpty()) {
            for (HorarioComercio h : horarios.findByComercioIdOrderByDiaSemanaAscHoraAperturaAsc(origenId)) horarios.save(new HorarioComercio(destino, h.getDiaSemana(), h.getHoraApertura(), h.getHoraCierre(), h.isCerrado()));
        }
        redirecciones.reapuntar(origenId, destinoId);
        registrarRedireccion(origen.getMunicipio(), origen.getSlug(), destino, "FUSION");
        solicitudes.reasignarComercio(origenId, destinoId);
        origen.setActivo(false);
        origen.setDestacado(false);
        origen.setEliminadoEn(reloj.instant());
        auditoria.registrar(admin, "FUSIONAR_COMERCIO", "COMERCIO", destinoId, "#" + origenId + " fusionado en #" + destinoId);
        comercios.flush();
        return convertirDetalle(buscar(destinoId));
    }

    // Guarda la URL antigua para que siga funcionando (301 en la web) si no existe ya.
    private void registrarRedireccion(Municipio municipio, String slugAntiguo, Comercio destino, String motivo) {
        if (redirecciones.findByMunicipioIdAndSlugAntiguo(municipio.getId(), slugAntiguo).isEmpty()) {
            redirecciones.save(new RedireccionComercio(municipio, slugAntiguo, destino, motivo, reloj.instant()));
        }
    }

    // Devuelve un slug libre en el municipio (ni de otra ficha ni de una redirección ajena), añadiendo sufijo numérico si hace falta.
    private String slugDisponible(Municipio municipio, String propuesto, Long propioId) {
        String base = Slugs.esValido(propuesto, 160) ? propuesto : Slugs.generar(propuesto, 160);
        if (base.isEmpty()) throw ErrorNegocio.invalido("No se ha podido generar un slug a partir del nombre");
        String candidato = base;
        for (int n = 2; ocupado(municipio, candidato, propioId); n++) {
            if (n > 50) throw ErrorNegocio.conflicto("No hay un slug libre para este nombre; indica uno manualmente");
            candidato = recortar(base, 155) + "-" + n;
        }
        return candidato;
    }

    private boolean ocupado(Municipio municipio, String slug, Long propioId) {
        boolean deOtraFicha = propioId == null ? comercios.existsByMunicipioIdAndSlug(municipio.getId(), slug)
                : comercios.existsByMunicipioIdAndSlugAndIdNot(municipio.getId(), slug, propioId);
        boolean redireccionAjena = redirecciones.findByMunicipioIdAndSlugAntiguo(municipio.getId(), slug)
                .map(r -> propioId == null || !r.getComercio().getId().equals(propioId)).orElse(false);
        return deOtraFicha || redireccionAjena;
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo).replaceAll("[- ]+$", "");
    }

    Comercio buscar(Long id) {
        return comercios.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el negocio"));
    }

    private Municipio buscarMunicipio(Long id) {
        return municipios.findById(id).orElseThrow(() -> ErrorNegocio.invalido("El municipio indicado no existe"));
    }

    private Categoria buscarCategoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> ErrorNegocio.invalido("La categoría indicada no existe"));
    }

    static ComercioFilaDto convertirFila(Comercio c) {
        return new ComercioFilaDto(c.getId(), c.getNombre(), c.getSlug(), c.getMunicipio().getNombre(), c.getMunicipio().getSlug(),
                c.getCategoria().getNombre(), c.isActivo(), c.isVerificado(), c.isDestacado(), c.isDemo(), !c.getHorarios().isEmpty(),
                c.getEliminadoEn(), c.getUpdatedAt());
    }

    private ComercioAdminDto convertirDetalle(Comercio c) {
        Long id = c.getId();
        return new ComercioAdminDto(id, new ReferenciaDto(c.getMunicipio().getId(), c.getMunicipio().getNombre(), c.getMunicipio().getSlug()),
                new ReferenciaDto(c.getCategoria().getId(), c.getCategoria().getNombre(), c.getCategoria().getSlug()),
                c.getNombre(), c.getSlug(), c.getDescripcion(), c.getDireccion(), c.getCodigoPostal(), c.getTelefono(), c.getWhatsapp(),
                c.getEmail(), c.getWeb(), c.getInstagram(), c.getFacebook(), c.getGoogleMapsUrl(), c.isDestacado(), c.isActivo(), c.isDemo(),
                c.isVerificado(), c.getFechaVerificacion(), c.getSubcategoria(), c.getLatitud(), c.getLongitud(), c.getServicios(),
                c.getNotaHorario(), c.getEliminadoEn(), c.getCreatedAt(), c.getUpdatedAt(),
                horarios.findByComercioIdOrderByDiaSemanaAscHoraAperturaAsc(id).stream().map(h -> new FranjaDto(h.getDiaSemana(), h.getHoraApertura(), h.getHoraCierre(), h.isCerrado())).toList(),
                especiales.findByComercioIdOrderByFechaInicioAsc(id).stream().map(e -> new HorarioEspecialDto(e.getId(), e.getFechaInicio(),
                        e.getFechaFin(), e.isCerrado(), e.getHoraApertura(), e.getHoraCierre(), e.getMotivo())).toList(),
                fuentes.findByComercioIdOrderByFechaConsultaDescIdAsc(id).stream().map(f -> new FuenteDto(f.getId(), f.getTipoFuente(), f.getUrl(), f.getFechaConsulta())).toList(),
                imagenes.findByComercioIdOrderByOrdenAscIdAsc(id).stream().map(AdminComercioService::convertirImagen).toList(),
                subidas.findByComercioIdAndEstadoOrderByCreadaEnAsc(id, "PENDIENTE").stream().map(AdminComercioService::convertirSubida).toList(),
                redirecciones.findByComercioIdOrderByCreadaEnDesc(id).stream().map(r -> new RedireccionDto(r.getMunicipio().getSlug(), r.getSlugAntiguo(), r.getMotivo(), r.getCreadaEn())).toList(),
                "/" + c.getMunicipio().getSlug() + "/comercios/" + c.getSlug());
    }

    static ImagenAdminDto convertirImagen(ImagenComercio i) {
        return new ImagenAdminDto(i.getId(), i.getUrl(), i.getTextoAlternativo(), i.getOrden(), i.getEstadoPermiso(), i.getAutor(), i.getLicencia(),
                i.getFuenteUrl(), i.getAutorizacionPublicacion(), i.getRequisitosAtribucion(), i.getFechaVerificacion(), i.getFechaCaptura(),
                i.isMuestraEstablecimiento());
    }

    static SubidaDto convertirSubida(ImagenSubida s) {
        return new SubidaDto(s.getId(), s.getFichero(), s.getAncho(), s.getAlto(), s.getBytes(), s.getTextoAlternativo(), s.getEstadoPermiso(),
                s.getAutor(), s.getLicencia(), s.getFuenteUrl(), s.getAutorizacionPublicacion(), s.getFechaCaptura(), s.getEstado(),
                s.getSubidaPor(), s.getCreadaEn());
    }
}
