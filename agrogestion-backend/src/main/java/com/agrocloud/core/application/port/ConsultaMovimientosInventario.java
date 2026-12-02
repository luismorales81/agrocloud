package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.MovimientoInventario;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Movimientos de inventario recientes de una empresa.
 */
public interface ConsultaMovimientosInventario {

    List<MovimientoInventario> recientesPorEmpresa(Long idEmpresa, Pageable pagina);
}
