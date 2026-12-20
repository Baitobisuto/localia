package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminCarreraDtos.*;
import es.localia.plataforma.dto.AdministradorAutenticado;
import es.localia.plataforma.dto.CarreraDtos.CarreraDto;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.exception.ErrorNegocio;
import es.localia.plataforma.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

// Alta y edición de la capa de carrera de un evento desde el panel, con auditoría. Repetir la misma entrada no cambia nada.
@Service
public class AdminCarreraService {
    private final CarreraRepository carreras;
    private final RecorridoCarreraRepository recorridos;
    private final EventoRepository eventos;
    private final SerieCarreraRepository series;
    private final NucleoPoblacionRepository nucleos;
    private final ExclusionCarreraRepository exclusiones;
    private final AuditoriaService auditoria;
    private final Clock reloj;

    public AdminCarreraService(CarreraRepository carreras, RecorridoCarreraRepository recorridos, EventoRepository eventos,
                               SerieCarreraRepository series, NucleoPoblacionRepository nucleos, ExclusionCarreraRepository exclusiones,
                               AuditoriaService auditoria, Clock reloj) {
        this.exclusiones = exclusiones;
        this.carreras = carreras;
        this.recorridos = recorridos;
        this.eventos = eventos;
        this.series = series;
        this.nucleos = nucleos;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    // Crea o sustituye la capa de carrera; conserva los recorridos con el mismo nombre (mismo id) y elimina los ausentes.
    @Transactional
    public CarreraDto guardar(AdministradorAutenticado admin, Long eventoId, CarreraEntradaDto d) {
        Evento e = eventos.findById(eventoId).filter(x -> x.getEliminadoEn() == null)
                .orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el evento"));
        validar(d);
        Carrera c = carreras.findById(eventoId).orElseGet(() -> new Carrera(e));
        c.setDisciplina(d.disciplina());
        c.setSerie(vacio(d.serie()) ? null : series.findBySlug(d.serie()).orElseThrow(() -> ErrorNegocio.invalido("La serie no existe")));
        c.setNucleo(vacio(d.nucleo()) ? null : nucleos.findByMunicipioIdAndSlug(e.getMunicipio().getId(), d.nucleo())
                .orElseThrow(() -> ErrorNegocio.invalido("El núcleo no pertenece al municipio del evento")));
        c.setNocturna(d.nocturna());
        c.setSolidaria(d.solidaria());
        c.setInfantil(d.infantil());
        c.setSanSilvestre(d.sanSilvestre());
        c.setFechaConfirmada(d.fechaConfirmada());
        c.setEstadoInscripcion(d.estadoInscripcion());
        c.setInscripcionAbre(d.inscripcionAbre());
        c.setInscripcionCierra(d.inscripcionCierra());
        c.setInscripcionCierraHora(d.inscripcionCierraHora());
        c.setUrlInscripcion(d.urlInscripcion());
        c.setUrlReglamento(d.urlReglamento());
        c.setUrlResultados(d.urlResultados());
        c.setNota(d.nota());
        c.setFuenteUrl(d.fuenteUrl());
        c.setFechaVerificacion(d.fechaVerificacion());
        c.setActualizadoPor(admin.usuario());
        carreras.save(c);
        sincronizarRecorridos(eventoId, d.recorridos());
        auditoria.registrar(admin, "EDITAR_CARRERA", "EVENTO", eventoId, e.getTitulo() + " (" + d.recorridos().size() + " recorridos)");
        Instant ahora = reloj.instant();
        List<RecorridoCarrera> rs = recorridos.findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(List.of(eventoId));
        return CarreraService.convertir(c, rs, null, CarreraService.ubicacion(c), ahora, LocalDate.ofInstant(ahora, CalendarioEventos.MADRID));
    }

    // Situación del evento para el panel: capa revisada (con sus recorridos), detección por título o exclusión editorial.
    @Transactional(readOnly = true)
    public EstadoCarreraAdminDto estado(Long eventoId) {
        Evento e = eventos.findById(eventoId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el evento"));
        Instant ahora = reloj.instant();
        LocalDate hoy = LocalDate.ofInstant(ahora, CalendarioEventos.MADRID);
        List<OpcionDto> opcionesSerie = series.findAllByOrderByNombreAsc().stream().map(x -> new OpcionDto(x.getSlug(), x.getNombre())).toList();
        List<OpcionDto> opcionesNucleo = nucleos.todos().stream().filter(n -> n.getMunicipio().getId().equals(e.getMunicipio().getId()))
                .map(n -> new OpcionDto(n.getSlug(), n.getNombre())).toList();
        Optional<Carrera> revisada = carreras.findById(eventoId);
        if (revisada.isPresent()) {
            List<RecorridoCarrera> rs = recorridos.findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(List.of(eventoId));
            return new EstadoCarreraAdminDto("REVISADA", CarreraService.convertir(revisada.get(), rs, null, CarreraService.ubicacion(revisada.get()), ahora, hoy),
                    null, null, opcionesSerie, opcionesNucleo);
        }
        Optional<ExclusionCarrera> exclusion = exclusiones.findById(eventoId);
        if (exclusion.isPresent()) return new EstadoCarreraAdminDto("EXCLUIDA", null, exclusion.get().getMotivo(), exclusion.get().getCreadoPor(), opcionesSerie, opcionesNucleo);
        Optional<Carrera> detectada = CarreraService.detectada(e);
        return detectada.map(c -> new EstadoCarreraAdminDto("DETECTADA", CarreraService.convertir(c, List.of(), null, CarreraService.ubicacion(c), ahora, hoy),
                null, null, opcionesSerie, opcionesNucleo)).orElseGet(() -> new EstadoCarreraAdminDto("NO_DETECTADA", null, null, null, opcionesSerie, opcionesNucleo));
    }

    // Retira la capa de carrera (el evento sigue en la agenda).
    @Transactional
    public void eliminar(AdministradorAutenticado admin, Long eventoId) {
        Carrera c = carreras.findById(eventoId).orElseThrow(() -> ErrorNegocio.noEncontrado("El evento no tiene datos de carrera"));
        carreras.delete(c);
        auditoria.registrar(admin, "ELIMINAR_CARRERA", "EVENTO", eventoId, null);
    }

    // Marca un evento como «no es una carrera a pie»: deja de aparecer en /carreras aunque su título lo parezca.
    // Si tenía capa revisada, se conserva (la exclusión solo afecta a la detección automática) y se avisa del conflicto.
    @Transactional
    public void excluir(AdministradorAutenticado admin, Long eventoId, String motivo) {
        Evento e = eventos.findById(eventoId).orElseThrow(() -> ErrorNegocio.noEncontrado("No se ha encontrado el evento"));
        if (carreras.existsById(eventoId)) throw ErrorNegocio.invalido("El evento tiene datos de carrera revisados: retíralos antes de excluirlo");
        if (exclusiones.existsById(eventoId)) return;
        exclusiones.save(new ExclusionCarrera(eventoId, motivo.trim(), admin.usuario()));
        auditoria.registrar(admin, "EXCLUIR_CARRERA", "EVENTO", eventoId, e.getTitulo() + ": " + motivo.trim());
    }

    // Deshace la exclusión: la detección automática vuelve a decidir.
    @Transactional
    public void readmitir(AdministradorAutenticado admin, Long eventoId) {
        if (!exclusiones.existsById(eventoId)) return;
        exclusiones.deleteById(eventoId);
        auditoria.registrar(admin, "READMITIR_CARRERA", "EVENTO", eventoId, null);
    }

    // Reglas que no expresan las anotaciones: plazos coherentes, precios ordenados y nombres de recorrido únicos.
    static void validar(CarreraEntradaDto d) {
        if (d.inscripcionAbre() != null && d.inscripcionCierra() != null && d.inscripcionCierra().isBefore(d.inscripcionAbre())) {
            throw ErrorNegocio.invalido("El cierre de inscripción es anterior a la apertura");
        }
        if (d.inscripcionCierraHora() != null && d.inscripcionCierra() == null) throw ErrorNegocio.invalido("Indica el día de cierre si conoces la hora");
        Set<String> nombres = new HashSet<>();
        for (RecorridoEntradaDto r : d.recorridos()) {
            if (!nombres.add(r.nombre().trim().toLowerCase(Locale.ROOT))) throw ErrorNegocio.invalido("Hay dos recorridos con el mismo nombre");
            if (r.precioMax() != null && (r.precioMin() == null || r.precioMax().compareTo(r.precioMin()) < 0)) {
                throw ErrorNegocio.invalido("El precio máximo necesita un mínimo menor o igual");
            }
        }
    }

    private void sincronizarRecorridos(Long eventoId, List<RecorridoEntradaDto> entrada) {
        Map<String, RecorridoCarrera> existentes = new HashMap<>();
        for (RecorridoCarrera r : recorridos.findByEventoIdInOrderByEventoIdAscOrdenAscIdAsc(List.of(eventoId))) existentes.put(r.getNombre(), r);
        Set<String> nombres = new HashSet<>();
        for (RecorridoEntradaDto d : entrada) {
            String nombre = d.nombre().trim();
            nombres.add(nombre);
            RecorridoCarrera r = existentes.getOrDefault(nombre, new RecorridoCarrera(eventoId, nombre));
            r.setOrden(d.orden());
            r.setModalidad(d.modalidad());
            r.setDistanciaM(d.distanciaM());
            r.setDesnivelPositivoM(d.desnivelPositivoM());
            r.setHoraSalida(d.horaSalida());
            r.setPrecioMin(d.precioMin());
            r.setPrecioMax(d.precioMax());
            r.setNotaPrecio(d.notaPrecio());
            r.setTerreno(d.terreno());
            r.setUrlGpx(d.urlGpx());
            r.setNota(d.nota());
            recorridos.save(r);
        }
        existentes.values().stream().filter(r -> !nombres.contains(r.getNombre())).forEach(recorridos::delete);
        recorridos.flush();
    }

    private static boolean vacio(String s) { return s == null || s.isBlank(); }
}
