package com.agrocloud.core.application.port;

import com.agrocloud.dto.DetalleBalanceDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Costos de labores para el balance. Omite labores sin costo total.
 * El texto del detalle es el mismo que armaba el balance al leer la entidad.
 */
public interface ConsultaCostosLabor {

    List<DetalleBalanceDTO> costosPorUsuario(Long idUsuario, LocalDate fechaInicio, LocalDate fechaFin);

    List<DetalleBalanceDTO> costosPorLote(Long idLote, LocalDate fechaInicio, LocalDate fechaFin);
}
