package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.EstadoLoteConfig;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.domain.TareaPorEstadoConfig;
import com.agrocloud.cultivos.domain.TipoCultivo;
import com.agrocloud.cultivos.domain.TransicionEstadoConfig;
import com.agrocloud.cultivos.util.MapeadorEstadoLoteConfig;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.model.enums.EstadoLote;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agrocloud.cultivos.domain.ModoAvanceEstado;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Actualiza el estado del lote de forma derivada.
 * Cuando el lote tiene tipo de cultivo con configuración, usa EstadoLoteConfigCalculator (config por cultivo).
 * Cuando no tiene config, usa EstadoLoteCalculator (enum fijo).
 */
@Service
public class EstadoLoteUpdater {

    private final PlotRepository plotRepository;
    private final LaborRepository laborRepository;
    private final HistorialCosechaRepository historialCosechaRepository;
    private final ConfiguracionEstadosService configuracionEstadosService;

    public EstadoLoteUpdater(PlotRepository plotRepository,
                             LaborRepository laborRepository,
                             HistorialCosechaRepository historialCosechaRepository,
                             ConfiguracionEstadosService configuracionEstadosService) {
        this.plotRepository = plotRepository;
        this.laborRepository = laborRepository;
        this.historialCosechaRepository = historialCosechaRepository;
        this.configuracionEstadosService = configuracionEstadosService;
    }

    @Transactional
    public void recalcularEstado(Long loteId) {
        Plot lote = plotRepository.findById(loteId).orElse(null);
        if (lote == null) {
            return;
        }
        List<Labor> labores = laborRepository.findByLoteId(loteId);
        Optional<HistorialCosecha> cosechaVigente = obtenerCosechaVigente(lote);

        Long tipoCultivoId = obtenerTipoCultivoId(lote);
        Long empresaId = lote.getCampo() != null && lote.getCampo().getEmpresa() != null
                ? lote.getCampo().getEmpresa().getId() : null;

        // Prioridad: usar configuración por tipo de cultivo cuando exista
        if (tipoCultivoId != null && empresaId != null) {
            List<EstadoLoteConfig> estadosConfig = configuracionEstadosService.obtenerEstadosPorTipoCultivo(tipoCultivoId, empresaId);
            Optional<EstadoLoteConfig> estadoConfigOpt = EstadoLoteConfigCalculator.calcularEstadoConfigurado(lote, labores, cosechaVigente, estadosConfig);
            if (estadoConfigOpt.isPresent()) {
                if (debeConservarEstadoFijado(lote, labores, cosechaVigente)) {
                    return;
                }
                EstadoLoteConfig nuevo = resolverPorModo(
                        lote, estadoConfigOpt.get(), estadosConfig, labores, tipoCultivoId, empresaId);
                boolean cambia = lote.getEstadoConfigurado() == null
                        || !nuevo.getId().equals(lote.getEstadoConfigurado().getId());
                if (cambia) {
                    lote.setEstadoConfigurado(nuevo);
                    lote.setEstado(MapeadorEstadoLoteConfig.mapearAEnum(nuevo));
                    lote.setFechaUltimoCambioEstado(LocalDateTime.now());
                    lote.setMotivoCambioEstado("Recálculo derivado (config)");
                }
                if (cambia || Boolean.TRUE.equals(lote.getEstadoFijadoManualmente())) {
                    lote.setEstadoFijadoManualmente(false);
                    plotRepository.save(lote);
                }
                return;
            }
        }

        // Fallback: enum fijo cuando no hay configuración
        EstadoLote nuevoEstado = EstadoLoteCalculator.calcularEstado(lote, labores, cosechaVigente);
        if (Boolean.TRUE.equals(lote.getEstadoFijadoManualmente())
                && !hayEventoPosteriorAlFijado(lote, labores, cosechaVigente)) {
            return;
        }
        boolean cambiaEnum = !nuevoEstado.equals(lote.getEstado()) || lote.getEstadoConfigurado() != null;
        if (!cambiaEnum && !Boolean.TRUE.equals(lote.getEstadoFijadoManualmente())) {
            return;
        }
        if (cambiaEnum) {
            lote.setEstadoConfigurado(null);
            lote.setEstado(nuevoEstado);
            lote.setFechaUltimoCambioEstado(LocalDateTime.now());
            lote.setMotivoCambioEstado("Recálculo derivado");
        }
        lote.setEstadoFijadoManualmente(false);
        plotRepository.save(lote);
    }

    private boolean debeConservarEstadoFijado(
            Plot lote,
            List<Labor> labores,
            Optional<HistorialCosecha> cosechaVigente) {
        return Boolean.TRUE.equals(lote.getEstadoFijadoManualmente())
                && !hayEventoPosteriorAlFijado(lote, labores, cosechaVigente);
    }

    private boolean hayEventoPosteriorAlFijado(
            Plot lote,
            List<Labor> labores,
            Optional<HistorialCosecha> cosechaVigente) {
        LocalDate fechaCosecha = cosechaVigente.map(HistorialCosecha::getFechaCosecha).orElse(null);
        LocalDate fechaSiembra = ResolutorAvanceEstado.fechaSiembraCompletadaMasReciente(labores).orElse(null);
        return ResolutorAvanceEstado.hayEventoPosterior(
                lote.getFechaUltimoCambioEstado(), fechaSiembra, fechaCosecha);
    }

    /**
     * El modo del estado persistido decide si entran los días y los hitos.
     * Una tarea obligatoria que no es hito no abre la transición.
     */
    private EstadoLoteConfig resolverPorModo(
            Plot lote,
            EstadoLoteConfig estadoEvento,
            List<EstadoLoteConfig> estadosConfig,
            List<Labor> labores,
            Long tipoCultivoId,
            Long empresaId) {
        ModoAvanceEstado modo = ResolutorAvanceEstado.modoEfectivo(lote.getEstadoConfigurado());
        boolean haySiembraCompletada = ResolutorAvanceEstado.fechaSiembraCompletadaMasReciente(labores).isPresent();
        long dias = lote.getFechaSiembra() != null
                ? ChronoUnit.DAYS.between(lote.getFechaSiembra(), LocalDate.now())
                : 0;
        EstadoLoteConfig candidato = ResolutorAvanceEstado.aplicarTiempo(
                modo, estadoEvento, estadosConfig, dias, haySiembraCompletada);
        if (candidato == null) {
            return estadoEvento;
        }
        List<TareaPorEstadoConfig> tareas = configuracionEstadosService
                .obtenerTareasPorEstado(candidato.getId(), empresaId);
        boolean hitosOk = ResolutorAvanceEstado.hitosDelEstadoCumplidos(tareas, labores, lote.getFechaSiembra());
        List<TransicionEstadoConfig> transiciones = configuracionEstadosService
                .obtenerTransicionesValidasDesdeEstado(candidato.getId(), empresaId);
        if (transiciones != null && tipoCultivoId != null) {
            transiciones = transiciones.stream()
                    .filter(t -> t.getTipoCultivoId() == null || tipoCultivoId.equals(t.getTipoCultivoId()))
                    .toList();
        }
        return ResolutorAvanceEstado.aplicarHito(modo, candidato, transiciones, hitosOk);
    }

    private Long obtenerTipoCultivoId(Plot lote) {
        if (lote.getTipoCultivo() != null) {
            return lote.getTipoCultivo().getId();
        }
        if (lote.getCultivo() != null) {
            String tipo = lote.getCultivo().getTipo();
            String nombre = lote.getCultivo().getNombre();
            return configuracionEstadosService.obtenerTodosLosTiposCultivo().stream()
                    .filter(tc -> tc.getNombre() != null && (
                            (tipo != null && tc.getNombre().equalsIgnoreCase(tipo)) ||
                            (nombre != null && tc.getNombre().equalsIgnoreCase(nombre))))
                    .map(TipoCultivo::getId)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    /** Mapeo para compatibilidad con código que lee Plot.estado (enum). */
    private EstadoLote mapearConfigAEnumParaLegacy(EstadoLoteConfig config) {
        return MapeadorEstadoLoteConfig.mapearAEnum(config);
    }

    private Optional<HistorialCosecha> obtenerCosechaVigente(Plot lote) {
        if (lote.getCicloActivoId() != null) {
            return Optional.empty();
        }
        // Si el lote está liberado para una nueva siembra, no considerar cosechas previas
        if (Boolean.TRUE.equals(lote.getLiberadoParaSiembra())) {
            return Optional.empty();
        }
        Optional<HistorialCosecha> ultimaCosechaOpt =
            historialCosechaRepository.findFirstByLoteIdOrderByFechaCosechaDesc(lote.getId());
        if (ultimaCosechaOpt.isEmpty()) {
            return Optional.empty();
        }

        HistorialCosecha ultima = ultimaCosechaOpt.get();
        // Regla: una cosecha es "vigente" solo si es posterior (o igual) a la fecha de siembra actual del lote.
        // Si la cosecha es de un ciclo anterior (fechaCosecha < fechaSiembra), no debe forzar estado COSECHADO.
        if (lote.getFechaSiembra() != null
                && ultima.getFechaCosecha() != null
                && ultima.getFechaCosecha().isBefore(lote.getFechaSiembra())) {
            return Optional.empty();
        }

        return ultimaCosechaOpt;
    }
}
