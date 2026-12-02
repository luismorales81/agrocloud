package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.ConfirmacionCambioEstado;
import com.agrocloud.dto.RespuestaCambioEstado;
import com.agrocloud.model.enums.EstadoLote;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Alta y confirmación de una siembra. La firma pública sigue en {@link LaborService}.
 */
@Service
public class SiembraLabor {

    private final LaborRepository laborRepository;
    private final PlotRepository plotRepository;
    private final CultivoRepository cultivoRepository;
    private final EstadoLoteService estadoLoteService;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final SolapamientoLabor solapamientoLabor;
    private final TareasDisponiblesLabor tareasDisponiblesLabor;

    public SiembraLabor(
            LaborRepository laborRepository,
            PlotRepository plotRepository,
            CultivoRepository cultivoRepository,
            EstadoLoteService estadoLoteService,
            EstadoLoteUpdater estadoLoteUpdater,
            SolapamientoLabor solapamientoLabor,
            TareasDisponiblesLabor tareasDisponiblesLabor) {
        this.laborRepository = laborRepository;
        this.plotRepository = plotRepository;
        this.cultivoRepository = cultivoRepository;
        this.estadoLoteService = estadoLoteService;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.solapamientoLabor = solapamientoLabor;
        this.tareasDisponiblesLabor = tareasDisponiblesLabor;
    }

    public RespuestaCambioEstado crearLaborSiembraConConfirmacion(Labor labor, User usuario) {
        if (labor.getLote() == null) {
            throw new RuntimeException("La labor debe estar asociada a un lote");
        }

        Plot lote = plotRepository.findById(labor.getLote().getId())
            .orElseThrow(() -> new RuntimeException("Lote no encontrado"));

        if (!lote.puedeSembrar()) {
            throw new IllegalStateException(
                "El lote " + lote.getNombre() + " no está disponible para siembra. " +
                "Estado actual: " + lote.getEstado().getDescripcion()
            );
        }

        labor.setUsuario(usuario);
        labor.setActivo(true);
        labor.setTipoLabor(Labor.TipoLabor.SIEMBRA);

        solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), Labor.TipoLabor.SIEMBRA, labor.getFechaInicio(), labor.getFechaFin(), null);

        Labor laborGuardada = laborRepository.save(labor);

        return estadoLoteService.proponerCambioEstado(
            lote.getId(),
            EstadoLote.SEMBRADO,
            "Siembra realizada - Labor ID: " + laborGuardada.getId(),
            usuario
        );
    }

    public void confirmarLaborSiembra(Long laborId, ConfirmacionCambioEstado confirmacion, User usuario) {
        Labor labor = laborRepository.findById(laborId)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));
        if (confirmacion.isConfirmado()) {
            actualizarInformacionCultivo(labor.getLote(), labor);
            labor.setEstado(Labor.EstadoLabor.COMPLETADA);
            labor.setFechaRealizacion(labor.getFechaInicio() != null ? labor.getFechaInicio() : LocalDate.now());
            laborRepository.save(labor);
        } else {
            labor.setEstado(Labor.EstadoLabor.CANCELADA);
            labor.setObservaciones("Cancelada por el usuario - cambio de estado no confirmado");
            laborRepository.save(labor);
        }
        if (labor.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
        }
    }

    public void asignarCultivoAlLotePorSiembra(Long loteId, Long cultivoId, Labor laborGuardada) {
        Plot lote = plotRepository.findById(loteId).orElseThrow(() -> new RuntimeException("Lote no encontrado"));
        Cultivo cultivo = cultivoRepository.findById(cultivoId).orElseThrow(() -> new RuntimeException("Cultivo no encontrado"));
        lote.setCultivo(cultivo);
        lote.setCultivoActual(cultivo.getNombre());
        lote.setLiberadoParaSiembra(false);
        try {
            tareasDisponiblesLabor.resolverTipoCultivoParaCultivo(cultivo).ifPresent(lote::setTipoCultivo);
            if (laborGuardada.getFechaInicio() != null) {
                lote.setFechaSiembra(laborGuardada.getFechaInicio());
            }
        } catch (Exception e) {
            System.err.println("Error al asignar cultivo al lote por siembra: " + e.getMessage());
        }
        plotRepository.save(lote);
        estadoLoteUpdater.recalcularEstado(loteId);
    }

    private void actualizarInformacionCultivo(Plot lote, Labor labor) {
        lote.setFechaSiembra(labor.getFechaInicio());

        if (lote.getFechaSiembra() != null) {
            lote.setFechaCosechaEsperada(lote.getFechaSiembra().plusDays(120));
        }

        if (labor.getDescripcion() != null && !labor.getDescripcion().isEmpty()) {
            String descripcion = labor.getDescripcion().toLowerCase();
            String nombreCultivo = null;
            if (descripcion.contains("maíz") || descripcion.contains("maiz")) {
                nombreCultivo = "Maíz";
            } else if (descripcion.contains("soja")) {
                nombreCultivo = "Soja";
            } else if (descripcion.contains("trigo")) {
                nombreCultivo = "Trigo";
            } else {
                nombreCultivo = "Cultivo";
            }

            lote.setCultivoActual(nombreCultivo);

            try {
                if (lote.getCampo() != null && lote.getCampo().getEmpresa() != null) {
                    List<Cultivo> cultivosEncontrados = cultivoRepository.findByNombreContaining(nombreCultivo);
                    Cultivo cultivo = cultivosEncontrados.stream()
                        .filter(c -> c.getEmpresa() != null &&
                                c.getEmpresa().getId().equals(lote.getCampo().getEmpresa().getId()))
                        .findFirst()
                        .orElse(null);

                    if (cultivo != null) {
                        lote.setCultivo(cultivo);
                        tareasDisponiblesLabor.resolverTipoCultivoParaCultivo(cultivo).ifPresent(lote::setTipoCultivo);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error al asociar cultivo y tipo de cultivo en actualizarInformacionCultivo: " + e.getMessage());
            }
        }

        plotRepository.save(lote);
    }
}
