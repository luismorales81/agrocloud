package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.EstadoLoteConfig;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.ModoAvanceEstado;
import com.agrocloud.cultivos.domain.TareaPorEstadoConfig;
import com.agrocloud.cultivos.domain.TransicionEstadoConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Decide si el lote conserva el estado fijado a mano y, si no, cómo avanza por días o por hitos.
 */
public final class ResolutorAvanceEstado {

    private ResolutorAvanceEstado() {}

    public static boolean hayEventoPosterior(
            LocalDateTime fechaFijacion,
            LocalDate fechaSiembraCompletadaMasReciente,
            LocalDate fechaCosechaVigente) {
        if (fechaFijacion == null) {
            return false;
        }
        LocalDate diaFijacion = fechaFijacion.toLocalDate();
        if (fechaCosechaVigente != null && fechaCosechaVigente.isAfter(diaFijacion)) {
            return true;
        }
        return fechaSiembraCompletadaMasReciente != null
                && fechaSiembraCompletadaMasReciente.isAfter(diaFijacion);
    }

    public static Optional<LocalDate> fechaSiembraCompletadaMasReciente(List<Labor> labores) {
        return labores.stream()
                .filter(ResolutorAvanceEstado::esSiembraCompletada)
                .map(Labor::getFechaRealizacion)
                .filter(fecha -> fecha != null)
                .max(Comparator.naturalOrder());
    }

    public static EstadoLoteConfig aplicarTiempo(
            ModoAvanceEstado modo,
            EstadoLoteConfig estadoEvento,
            List<EstadoLoteConfig> estados,
            long diasDesdeSiembra,
            boolean puedeAplicarTiempo) {
        if (estadoEvento == null || !puedeAplicarTiempo) {
            return estadoEvento;
        }
        if (modo != ModoAvanceEstado.TIEMPO && modo != ModoAvanceEstado.MIXTO) {
            return estadoEvento;
        }
        int ordenEvento = estadoEvento.getOrden() != null ? estadoEvento.getOrden() : 0;
        return estados.stream()
                .filter(estado -> estado.getDiasMinimos() != null && diasDesdeSiembra >= estado.getDiasMinimos())
                .filter(estado -> (estado.getOrden() != null ? estado.getOrden() : 0) >= ordenEvento)
                .max(Comparator.comparing(estado -> estado.getOrden() != null ? estado.getOrden() : 0))
                .orElse(estadoEvento);
    }

    /**
     * Sin hitos definidos no hay salto. Una obligatoria no alcanza.
     */
    public static boolean hitosDelEstadoCumplidos(
            List<TareaPorEstadoConfig> tareas,
            List<Labor> labores,
            LocalDate fechaSiembra) {
        if (tareas == null || tareas.isEmpty()) {
            return false;
        }
        List<TareaPorEstadoConfig> hitos = tareas.stream()
                .filter(tarea -> Boolean.TRUE.equals(tarea.getEsHito()))
                .toList();
        if (hitos.isEmpty()) {
            return false;
        }
        return hitos.stream().allMatch(hito -> labores.stream()
                .anyMatch(labor -> laborCumpleTarea(labor, hito.getTipoLabor(), fechaSiembra)));
    }

    public static boolean laborCumpleTarea(Labor labor, String tipoLabor, LocalDate fechaSiembra) {
        if (labor == null || tipoLabor == null || labor.getTipoLabor() == null) {
            return false;
        }
        if (!Boolean.TRUE.equals(labor.getActivo())) {
            return false;
        }
        if (labor.getEstado() != Labor.EstadoLabor.COMPLETADA) {
            return false;
        }
        if (!labor.getTipoLabor().name().equalsIgnoreCase(tipoLabor)) {
            return false;
        }
        LocalDate fecha = labor.getFechaRealizacion();
        if (fecha == null) {
            return false;
        }
        return fechaSiembra == null || !fecha.isBefore(fechaSiembra);
    }

    public static EstadoLoteConfig aplicarHito(
            ModoAvanceEstado modo,
            EstadoLoteConfig candidato,
            List<TransicionEstadoConfig> transiciones,
            boolean hitosCumplidos) {
        if (candidato == null || !hitosCumplidos) {
            return candidato;
        }
        if (modo != ModoAvanceEstado.TAREAS && modo != ModoAvanceEstado.MIXTO) {
            return candidato;
        }
        if (transiciones == null || transiciones.isEmpty()) {
            return candidato;
        }
        int ordenCandidato = candidato.getOrden() != null ? candidato.getOrden() : 0;
        return transiciones.stream()
                .map(TransicionEstadoConfig::getEstadoDestino)
                .filter(destino -> destino != null)
                .filter(destino -> (destino.getOrden() != null ? destino.getOrden() : 0) > ordenCandidato)
                .min(Comparator.comparing(destino -> destino.getOrden() != null ? destino.getOrden() : 0))
                .orElse(candidato);
    }

    public static ModoAvanceEstado modoEfectivo(EstadoLoteConfig estadoActual) {
        if (estadoActual == null || estadoActual.getModoAvance() == null) {
            return ModoAvanceEstado.MIXTO;
        }
        return estadoActual.getModoAvance();
    }

    private static boolean esSiembraCompletada(Labor labor) {
        return Boolean.TRUE.equals(labor.getActivo())
                && labor.getEstado() == Labor.EstadoLabor.COMPLETADA
                && labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA;
    }
}
