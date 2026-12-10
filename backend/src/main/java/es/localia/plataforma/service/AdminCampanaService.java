package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.AnaliticaDtos.CampanaAdminDto;
import es.localia.plataforma.dto.AnaliticaDtos.CampanaEntradaDto;
import es.localia.plataforma.entity.CampanaPromocion;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Campañas de promoción gratuitas o editoriales. No hay importes, cobros, contratos ni facturación.
@Service
public class AdminCampanaService {
    private final CampanaPromocionRepository campanas;
    private final ComercioRepository comercios;
    private final EventoRepository eventos;
    private final MunicipioRepository municipios;
    private final CategoriaRepository categorias;
    private final MetricaRepository metricas;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminCampanaService(CampanaPromocionRepository campanas, ComercioRepository comercios, EventoRepository eventos, MunicipioRepository municipios,
                               CategoriaRepository categorias, MetricaRepository metricas, AuditoriaService auditoria, Clock reloj) {
        this.campanas = campanas;
        this.comercios = comercios;
        this.eventos = eventos;
        this.municipios = municipios;
        this.categorias = categorias;
        this.metricas = metricas;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Lista las campañas con sus impresiones e interacciones atribuidas (solo tráfico de producción).
    @Transactional(readOnly = true)
    public List<CampanaAdminDto> listar() {
        Map<Long, long[]> resultados = metricas.resultadosCampanas();
        LocalDate hoy = hoy();
        return campanas.findAllByOrderByActivaDescFechaFinDescIdDesc().stream().map(c -> convertir(c, resultados.getOrDefault(c.getId(), new long[2]), hoy)).toList();
    }

    @Transactional
    public CampanaAdminDto crear(AdministradorAutenticado admin, CampanaEntradaDto d) {
        CampanaPromocion c = new CampanaPromocion();
        c.setCreadaPor(admin.usuario());
        copiar(c, d);
        c = campanas.save(c);
        auditoria.registrar(admin, "CREAR_CAMPANA", "CAMPANA_PROMOCION", c.getId(), c.getTipo() + " · " + c.getNombre());
        return convertir(c, new long[2], hoy());
    }

    @Transactional
    public CampanaAdminDto actualizar(AdministradorAutenticado admin, Long id, CampanaEntradaDto d) {
        CampanaPromocion c = campanas.findById(id).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado la campaña"));
        boolean antes = c.isActiva();
        copiar(c, d);
        auditoria.registrar(admin, "EDITAR_CAMPANA", "CAMPANA_PROMOCION", id, c.getNombre() + (antes != c.isActiva() ? (c.isActiva() ? " · activada" : " · pausada") : ""));
        return convertir(c, metricas.resultadosCampanas().getOrDefault(id, new long[2]), hoy());
    }

    // Valida el objetivo y el ámbito (mismas reglas que las restricciones CHECK de V17).
    private void copiar(CampanaPromocion c, CampanaEntradaDto d) {
        if ((d.comercioId() == null) == (d.eventoId() == null)) throw ErrorNegocio.invalido("Elige un negocio o un evento (solo uno)");
        if (d.fechaFin().isBefore(d.fechaInicio()) || d.fechaFin().isAfter(d.fechaInicio().plusDays(366))) throw ErrorNegocio.invalido("Fechas no válidas (máximo un año)");
        if (d.ubicacion().equals("MUNICIPIO") && d.municipioId() == null) throw ErrorNegocio.invalido("Indica el municipio");
        if (d.ubicacion().equals("CATEGORIA") && d.categoriaId() == null) throw ErrorNegocio.invalido("Indica la categoría");
        if (d.ubicacion().equals("AGENDA") && d.eventoId() == null) throw ErrorNegocio.invalido("En la agenda solo se promocionan eventos");
        c.setComercio(d.comercioId() == null ? null : comercios.findById(d.comercioId()).filter(x -> x.getEliminadoEn() == null)
                .orElseThrow(() -> ErrorNegocio.invalido("El negocio no existe")));
        c.setEvento(d.eventoId() == null ? null : eventos.findById(d.eventoId()).filter(x -> x.getEliminadoEn() == null)
                .orElseThrow(() -> ErrorNegocio.invalido("El evento no existe")));
        c.setMunicipio(d.municipioId() == null ? null : municipios.findById(d.municipioId()).orElseThrow(() -> ErrorNegocio.invalido("El municipio no existe")));
        c.setCategoria(d.categoriaId() == null ? null : categorias.findById(d.categoriaId()).orElseThrow(() -> ErrorNegocio.invalido("La categoría no existe")));
        c.setNombre(d.nombre());
        c.setTipo(d.tipo());
        c.setUbicacion(d.ubicacion());
        c.setPrioridad(d.prioridad());
        c.setFechaInicio(d.fechaInicio());
        c.setFechaFin(d.fechaFin());
        c.setActiva(d.activa());
        c.setNotas(d.notas());
    }

    private LocalDate hoy() { return LocalDate.now(reloj.withZone(CalendarioEventos.MADRID)); }

    private static CampanaAdminDto convertir(CampanaPromocion c, long[] r, LocalDate hoy) {
        boolean vigente = c.isActiva() && !hoy.isBefore(c.getFechaInicio()) && !hoy.isAfter(c.getFechaFin());
        return new CampanaAdminDto(c.getId(), c.getNombre(), c.getTipo(), c.getComercio() == null ? null : c.getComercio().getId(),
                c.getComercio() == null ? null : c.getComercio().getNombre(), c.getEvento() == null ? null : c.getEvento().getId(),
                c.getEvento() == null ? null : c.getEvento().getTitulo(), c.getUbicacion(), c.getMunicipio() == null ? null : c.getMunicipio().getId(),
                c.getMunicipio() == null ? null : c.getMunicipio().getNombre(), c.getCategoria() == null ? null : c.getCategoria().getId(),
                c.getCategoria() == null ? null : c.getCategoria().getNombre(), c.getPrioridad(), c.getFechaInicio(), c.getFechaFin(), c.isActiva(), vigente,
                c.getNotas(), c.getCreadaPor(), c.getCreatedAt(), r[0], r[1]);
    }
}
