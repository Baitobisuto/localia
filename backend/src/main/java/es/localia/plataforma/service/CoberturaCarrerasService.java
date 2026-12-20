package es.localia.plataforma.service;

import es.localia.plataforma.dto.CoberturaCarrerasDtos.*;
import es.localia.plataforma.entity.*;
import es.localia.plataforma.repository.CandidatoEventoRepository;
import es.localia.plataforma.repository.FuenteEventoRepository;
import es.localia.plataforma.repository.MunicipioIneRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

// Informe para el panel: cobertura real por comunidad, provincia, municipio, tipo y distancia; ediciones que hay que
// revalidar; posibles duplicados (no se fusionan: se señalan) y salud de las fuentes de carreras. Solo lectura.
@Service
public class CoberturaCarrerasService {
    static final int DIAS_REVALIDACION = 45;
    private final CarreraService carreras;
    private final FuenteEventoRepository fuentes;
    private final MunicipioIneRepository oficiales;
    private final Clock reloj;
    private final CandidatoEventoRepository candidatos;

    public CoberturaCarrerasService(CarreraService carreras, FuenteEventoRepository fuentes, MunicipioIneRepository oficiales, Clock reloj,
                                    CandidatoEventoRepository candidatos) {
        this.candidatos = candidatos;
        this.carreras = carreras;
        this.fuentes = fuentes;
        this.oficiales = oficiales;
        this.reloj = reloj;
    }

    // Construye el informe con las ediciones vigentes (revisadas y detectadas) y el registro de fuentes de carreras. Una edición
    // cuya fuente publica otra fecha, o la marca como cancelada o aplazada (detectado por la ingesta), encabeza su motivo.
    @Transactional(readOnly = true)
    public InformeCoberturaDto informe() {
        Instant ahora = reloj.instant();
        LocalDate hoy = LocalDate.ofInstant(ahora, CalendarioEventos.MADRID);
        List<Carrera> vigentes = carreras.vigentes(ahora);
        Map<Long, List<RecorridoCarrera>> rs = carreras.recorridosDe(vigentes);
        Map<String, long[]> comunidades = new TreeMap<>(), provincias = new TreeMap<>(), municipios = new TreeMap<>();
        Map<String, String> nombres = new HashMap<>();
        Map<String, Long> disciplinas = new TreeMap<>(), distancias = new LinkedHashMap<>();
        List.of("5k", "10k", "media-maraton", "maraton", "ultra").forEach(t -> distancias.put(t, 0L));
        long revisadas = 0, conDistancia = 0;
        List<PendienteDto> revalidar = new ArrayList<>();
        Map<Long, String> cambios = new HashMap<>();
        for (Object[] f : candidatos.cambiosDetectados()) cambios.merge((Long) f[0], (String) f[1], (a, b) -> a + " · " + b);
        for (Carrera c : vigentes) {
            Evento e = c.getEvento();
            Municipio m = e.getMunicipio();
            List<RecorridoCarrera> lista = rs.getOrDefault(c.getEventoId(), List.of());
            boolean distancia = CarreraService.enTramo(lista, 0, Integer.MAX_VALUE);
            if (!c.isDetectada()) revisadas++;
            if (distancia) conDistancia++;
            sumar(municipios, nombres, m.getSlug(), m.getNombre(), c, distancia);
            if (m.getProvincia() != null) {
                sumar(provincias, nombres, m.getProvincia().getSlug(), m.getProvincia().getNombre(), c, distancia);
                sumar(comunidades, nombres, "ca:" + m.getProvincia().getComunidad().getSlug(), m.getProvincia().getComunidad().getNombre(), c, distancia);
            }
            disciplinas.merge(c.getDisciplina() == null ? "SIN_TIPO_PUBLICADO" : c.getDisciplina(), 1L, Long::sum);
            for (String t : distancias.keySet()) if (CarreraService.enTramo(lista, CarreraService.TRAMOS.get(t)[0], CarreraService.TRAMOS.get(t)[1])) distancias.merge(t, 1L, Long::sum);
            String motivo = cambios.containsKey(c.getEventoId()) ? "Cambio publicado por la fuente: " + cambios.get(c.getEventoId()) : motivoRevalidar(c, hoy);
            if (motivo != null) revalidar.add(new PendienteDto(c.getEventoId(), e.getTitulo(), m.getNombre(), e.getFechaInicio(), motivo));
        }
        List<FuenteSaludDto> salud = fuentes.deCarreras().stream().map(f -> new FuenteSaludDto(f.getId(), f.getNombre(), f.getUrl(),
                f.getAmbitoTerritorial(), f.isActiva(), f.isIngestaHabilitada(), f.getUltimaEjecucion(), f.getUltimoResultado(),
                f.getErroresConsecutivos(), estadoFuente(f.isActiva(), f.isIngestaHabilitada(), f.getUltimoResultado(), f.getErroresConsecutivos()))).toList();
        return new InformeCoberturaDto(ahora, vigentes.size(), revisadas, vigentes.size() - revisadas, conDistancia,
                conteos(comunidades, nombres), conteos(provincias, nombres), conteos(municipios, nombres), disciplinas, distancias,
                oficiales.count(), municipios.size(), revalidar, posiblesDuplicados(vigentes), salud,
                "Cobertura de lo publicado en ProxiMolar. No es el total de carreras de España ni de ninguna comunidad: para medir "
                        + "el porcentaje hace falta un calendario oficial enumerado como denominador.");
    }

    // Una edición revisada debe revalidarse si su verificación tiene más de 45 días; una detectada, siempre (le faltan datos).
    static String motivoRevalidar(Carrera c, LocalDate hoy) {
        if (c.isDetectada()) return "Detectada por el título: faltan tipo, recorridos y precios revisados";
        if (c.getFechaVerificacion() == null || c.getFechaVerificacion().isBefore(hoy.minusDays(DIAS_REVALIDACION))) {
            return "Verificada hace más de " + DIAS_REVALIDACION + " días";
        }
        return null;
    }

    // Estado legible de una fuente: inactiva, sin ingesta (registro manual), con fallos o correcta.
    static String estadoFuente(boolean activa, boolean ingesta, String ultimo, int errores) {
        if (!activa) return "INACTIVA";
        if (!ingesta) return "MANUAL";
        if (errores >= 3) return "FALLANDO";
        if (ultimo == null) return "SIN_EJECUTAR";
        return "ERROR".equals(ultimo) ? "CON_ERRORES" : "CORRECTA";
    }

    // Pares del mismo municipio y día con títulos casi iguales (palabras significativas): posibles duplicados para revisar.
    // Dos carreras distintas del mismo pueblo y día con títulos diferentes no se señalan.
    static List<PendienteDto> posiblesDuplicados(List<Carrera> vigentes) {
        List<PendienteDto> r = new ArrayList<>();
        for (int i = 0; i < vigentes.size(); i++) {
            Evento a = vigentes.get(i).getEvento();
            for (int j = i + 1; j < vigentes.size(); j++) {
                Evento b = vigentes.get(j).getEvento();
                if (!a.getFechaInicio().equals(b.getFechaInicio()) || !a.getMunicipio().getId().equals(b.getMunicipio().getId())) continue;
                if (similitud(a.getTitulo(), b.getTitulo()) >= 0.6) {
                    r.add(new PendienteDto(b.getId(), b.getTitulo(), b.getMunicipio().getNombre(), b.getFechaInicio(), "Parecida a «" + a.getTitulo() + "» (id " + a.getId() + ")"));
                }
            }
        }
        return r;
    }

    // Jaccard de palabras de 3 o más letras, sin tildes ni años; los números de edición distintos impiden la coincidencia.
    static double similitud(String x, String y) {
        Set<String> a = palabras(x), b = palabras(y);
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> comun = new HashSet<>(a);
        comun.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) comun.size() / union.size();
    }

    private static Set<String> palabras(String t) {
        Set<String> r = new HashSet<>();
        for (String p : ClasificadorCarreras.normalizar(t).split(" ")) if (p.length() >= 3 && !p.matches("20\\d\\d")) r.add(p);
        return r;
    }

    private static void sumar(Map<String, long[]> mapa, Map<String, String> nombres, String clave, String nombre, Carrera c, boolean distancia) {
        long[] v = mapa.computeIfAbsent(clave, k -> new long[3]);
        v[0]++;
        if (!c.isDetectada()) v[1]++;
        if (distancia) v[2]++;
        nombres.put(clave, nombre);
    }

    private static List<ConteoDto> conteos(Map<String, long[]> mapa, Map<String, String> nombres) {
        return mapa.entrySet().stream().map(e -> new ConteoDto(e.getKey().replaceFirst("^ca:", ""), nombres.get(e.getKey()), e.getValue()[0],
                e.getValue()[1], e.getValue()[2])).sorted(Comparator.comparingLong(ConteoDto::proximas).reversed()).toList();
    }
}
