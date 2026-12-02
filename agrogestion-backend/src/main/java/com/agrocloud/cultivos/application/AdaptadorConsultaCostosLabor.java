package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaCostosLabor;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.dto.DetalleBalanceDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Arma los renglones de costo de labor sin exponer la entidad al core.
 */
@Service
public class AdaptadorConsultaCostosLabor implements ConsultaCostosLabor {

    private final LaborRepository repositorioLabores;

    public AdaptadorConsultaCostosLabor(@Qualifier("laborRepositoryCultivos") LaborRepository repositorioLabores) {
        this.repositorioLabores = repositorioLabores;
    }

    @Override
    public List<DetalleBalanceDTO> costosPorUsuario(Long idUsuario, LocalDate fechaInicio, LocalDate fechaFin) {
        return aDetalles(repositorioLabores.findByUsuarioIdAndFechaInicioBetween(idUsuario, fechaInicio, fechaFin));
    }

    @Override
    public List<DetalleBalanceDTO> costosPorLote(Long idLote, LocalDate fechaInicio, LocalDate fechaFin) {
        return aDetalles(repositorioLabores.findByLoteIdAndFechaInicioBetween(idLote, fechaInicio, fechaFin));
    }

    private List<DetalleBalanceDTO> aDetalles(List<Labor> labores) {
        return labores.stream()
                .filter(labor -> labor.getCostoTotal() != null)
                .map(this::aDetalle)
                .toList();
    }

    private DetalleBalanceDTO aDetalle(Labor labor) {
        String nombreLote = labor.getLote() != null ? labor.getLote().getNombre() : null;
        String concepto = labor.getDescripcion();
        if (concepto == null || concepto.trim().isEmpty()) {
            concepto = labor.getTipoLabor().toString() + " en lote " + (nombreLote != null ? nombreLote : "sin lote");
        }
        return new DetalleBalanceDTO(
                "COSTO",
                concepto,
                labor.getFechaInicio(),
                labor.getCostoTotal(),
                "LABOR - " + labor.getTipoLabor().toString(),
                nombreLote,
                labor.getDescripcion());
    }
}
