package es.localia.plataforma.service;

import es.localia.plataforma.dto.AdminComercioDtos.FranjaEntradaDto;
import es.localia.plataforma.dto.AdminComercioDtos.HorarioEspecialEntradaDto;
import es.localia.plataforma.exception.ErrorNegocio;
import java.time.LocalTime;
import java.util.*;

// Reglas de horarios compartidas con los generadores de migraciones: franjas crecientes sin solapes, cierre a medianoche
// como 23:59 y «cerrado» como única entrada del día. Los días sin entradas quedan como horario desconocido.
public final class ValidadorHorarios {
    private static final String[] DIAS = {"", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    private ValidadorHorarios() {}

    // Valida el horario semanal completo.
    public static void validarSemana(List<FranjaEntradaDto> franjas) {
        Map<Short, List<FranjaEntradaDto>> porDia = new TreeMap<>();
        for (FranjaEntradaDto f : franjas) porDia.computeIfAbsent(f.diaSemana(), d -> new ArrayList<>()).add(f);
        for (var dia : porDia.entrySet()) {
            String nombre = DIAS[dia.getKey()];
            List<FranjaEntradaDto> lista = dia.getValue();
            if (lista.stream().anyMatch(FranjaEntradaDto::cerrado)) {
                if (lista.size() > 1) throw ErrorNegocio.invalido("El " + nombre + " está marcado como cerrado y también tiene franjas");
                continue;
            }
            if (lista.size() > 4) throw ErrorNegocio.invalido("El " + nombre + " tiene más de 4 franjas");
            lista.sort(Comparator.comparing(FranjaEntradaDto::horaApertura, Comparator.nullsFirst(Comparator.naturalOrder())));
            LocalTime finAnterior = null;
            for (FranjaEntradaDto f : lista) {
                validarFranja(f.horaApertura(), f.horaCierre(), "el " + nombre);
                if (finAnterior != null && f.horaApertura().isBefore(finAnterior)) throw ErrorNegocio.invalido("Las franjas del " + nombre + " se solapan");
                finAnterior = f.horaCierre();
            }
        }
    }

    // Valida horarios especiales y cierres temporales: rango de fechas coherente, acotado y sin solapes entre sí.
    public static void validarEspeciales(List<HorarioEspecialEntradaDto> especiales) {
        List<HorarioEspecialEntradaDto> ordenados = new ArrayList<>(especiales);
        ordenados.sort(Comparator.comparing(HorarioEspecialEntradaDto::fechaInicio));
        HorarioEspecialEntradaDto previo = null;
        for (HorarioEspecialEntradaDto e : ordenados) {
            if (e.fechaFin().isBefore(e.fechaInicio())) throw ErrorNegocio.invalido("Un horario especial termina antes de empezar");
            if (e.fechaFin().isAfter(e.fechaInicio().plusDays(366))) throw ErrorNegocio.invalido("Un horario especial no puede durar más de un año");
            if (!e.cerrado()) validarFranja(e.horaApertura(), e.horaCierre(), "el horario especial del " + e.fechaInicio());
            if (previo != null && !e.fechaInicio().isAfter(previo.fechaFin())) throw ErrorNegocio.invalido("Hay horarios especiales con fechas solapadas");
            previo = e;
        }
    }

    // Una franja abierta necesita apertura anterior al cierre; 24:00 se guarda como 23:59.
    private static void validarFranja(LocalTime apertura, LocalTime cierre, String donde) {
        if (apertura == null || cierre == null) throw ErrorNegocio.invalido("Falta la hora de apertura o de cierre en " + donde);
        if (!apertura.isBefore(cierre)) throw ErrorNegocio.invalido("En " + donde + " la apertura debe ser anterior al cierre (usa 23:59 para medianoche)");
    }
}
