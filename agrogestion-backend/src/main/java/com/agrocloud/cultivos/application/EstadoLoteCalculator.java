package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.model.enums.EstadoLote;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Calcula el estado del lote de forma determinística a partir de labores activas,
 * historial de cosecha vigente y fecha de siembra. Clase pura, sin repositorios ni efectos secundarios.
 */
public final class EstadoLoteCalculator {

    private static final int DIAS_CRECIMIENTO = 15;
    private static final int DIAS_FLORACION = 45;
    private static final int DIAS_PARA_COSECHA = 100;

    private EstadoLoteCalculator() {}

    /**
     * Orden de prioridad:
     * 1. HistorialCosecha vigente → COSECHADO
     * 2. No hay siembra COMPLETADA → DISPONIBLE
     * 3. Labor COSECHA COMPLETADA → EN_COSECHA
     * 4. días >= díasParaCosecha → LISTO_PARA_COSECHA
     * 5. días >= díasFloracion → EN_FLORACION
     * 6. días >= díasCrecimiento → EN_CRECIMIENTO
     * 7. Caso contrario → SEMBRADO
     * El abandono no se lee del texto de la labor. Riego y fertilización no adelantan los días.
     */
    public static EstadoLote calcularEstado(
            Plot lote,
            List<Labor> labores,
            Optional<HistorialCosecha> cosechaVigente) {

        if (cosechaVigente.isPresent()) {
            return EstadoLote.COSECHADO;
        }

        boolean haySiembraCompletada = labores.stream().anyMatch(EstadoLoteCalculator::esSiembraCompletada);
        if (!haySiembraCompletada) {
            return EstadoLote.DISPONIBLE;
        }

        boolean hayCosechaCompletada = labores.stream().anyMatch(EstadoLoteCalculator::esCosechaCompletada);
        if (hayCosechaCompletada) {
            return EstadoLote.EN_COSECHA;
        }

        LocalDate fechaSiembra = lote.getFechaSiembra();
        if (fechaSiembra == null) {
            return EstadoLote.SEMBRADO;
        }
        long dias = ChronoUnit.DAYS.between(fechaSiembra, LocalDate.now());

        if (dias >= DIAS_PARA_COSECHA) {
            return EstadoLote.LISTO_PARA_COSECHA;
        }
        if (dias >= DIAS_FLORACION) {
            return EstadoLote.EN_FLORACION;
        }
        if (dias >= DIAS_CRECIMIENTO) {
            return EstadoLote.EN_CRECIMIENTO;
        }
        return EstadoLote.SEMBRADO;
    }

    private static boolean esSiembraCompletada(Labor labor) {
        return esLaborCompletada(labor) && labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA;
    }

    private static boolean esCosechaCompletada(Labor labor) {
        return esLaborCompletada(labor) && labor.getTipoLabor() == Labor.TipoLabor.COSECHA;
    }

    private static boolean esLaborCompletada(Labor labor) {
        return Boolean.TRUE.equals(labor.getActivo())
                && labor.getEstado() == Labor.EstadoLabor.COMPLETADA;
    }
}
