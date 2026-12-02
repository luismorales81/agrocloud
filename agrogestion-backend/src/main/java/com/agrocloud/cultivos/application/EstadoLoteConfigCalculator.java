package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.EstadoLoteConfig;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Calcula el EstadoLoteConfig (estado de la configuración) para un lote cuando tiene tipo de cultivo configurado.
 * Usa la configuración definida para cada cultivo en lugar del enum fijo.
 */
public final class EstadoLoteConfigCalculator {

    private EstadoLoteConfigCalculator() {}

    /**
     * Deriva el estado configurado a partir de labores, historial de cosecha y fecha de siembra.
     * Prioridad: cosecha vigente → sin siembra completada → cosecha completada → estado de sembrado.
     * Los días los aplica el resolutor solo si el modo del estado lo permite.
     */
    public static Optional<EstadoLoteConfig> calcularEstadoConfigurado(
            Plot lote,
            List<Labor> labores,
            Optional<HistorialCosecha> cosechaVigente,
            List<EstadoLoteConfig> estadosConfig) {

        if (lote == null || estadosConfig == null || estadosConfig.isEmpty()) {
            return Optional.empty();
        }

        // 1. Cosecha vigente (post-corte) → Rebrote, Cosechado, Levantado o Dormancia según config.
        // El abandono no se infiere del texto de una labor: es un cambio manual.
        if (cosechaVigente.isPresent()) {
            return buscarEstadoPostCosecha(estadosConfig);
        }

        // 2. Sin siembra completada → estado inicial. Planificar la siembra no alcanza.
        boolean haySiembraCompletada = labores.stream().anyMatch(EstadoLoteConfigCalculator::esSiembraCompletada);
        if (!haySiembraCompletada) {
            return estadosConfig.stream()
                    .filter(e -> Boolean.TRUE.equals(e.getEsEstadoInicial()))
                    .findFirst();
        }

        // 3. Labor COSECHA completada → buscar "Listo para Cosecha", "Primer Corte", etc.
        boolean hayCosechaCompletada = labores.stream().anyMatch(EstadoLoteConfigCalculator::esCosechaCompletada);
        if (hayCosechaCompletada) {
            return buscarEstadoPorNombre(estadosConfig, "listo", "cosecha", "corte");
        }

        return buscarEstadoPorNombre(estadosConfig, "sembrado")
                .or(() -> estadosConfig.stream()
                        .filter(e -> !Boolean.TRUE.equals(e.getEsEstadoInicial()))
                        .min(Comparator.comparing(e -> e.getOrden() != null ? e.getOrden() : 0)));
    }

    private static Optional<EstadoLoteConfig> buscarEstadoPostCosecha(List<EstadoLoteConfig> estados) {
        for (EstadoLoteConfig e : estados) {
            if (e.getNombre() == null) continue;
            String n = e.getNombre().toLowerCase().replace(" ", "");
            if (n.contains("rebrote") || n.contains("cosechado") || n.contains("levantado") || n.contains("dormancia")) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    private static Optional<EstadoLoteConfig> buscarEstadoPorNombre(List<EstadoLoteConfig> estados, String... terminos) {
        for (String termino : terminos) {
            for (EstadoLoteConfig e : estados) {
                if (e.getNombre() != null && e.getNombre().toLowerCase().replace(" ", "").contains(termino)) {
                    return Optional.of(e);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean esSiembraCompletada(Labor labor) {
        return esLaborCompletada(labor) && labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA;
    }

    private static boolean esCosechaCompletada(Labor labor) {
        return esLaborCompletada(labor) && labor.getTipoLabor() == Labor.TipoLabor.COSECHA;
    }

    private static boolean esLaborCompletada(Labor labor) {
        return labor.getActivo() != null
                && labor.getActivo()
                && labor.getEstado() == Labor.EstadoLabor.COMPLETADA;
    }
}
