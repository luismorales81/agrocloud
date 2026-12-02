package com.agrocloud.core.application.port;

import com.agrocloud.dto.PlotDTO;

import java.util.List;

/**
 * Lotes activos que el balance consulta sin autenticación.
 */
public interface ConsultaLotesPublicos {

    List<PlotDTO> activos();

    List<PlotDTO> activosDeUsuario(Long idUsuario);
}
