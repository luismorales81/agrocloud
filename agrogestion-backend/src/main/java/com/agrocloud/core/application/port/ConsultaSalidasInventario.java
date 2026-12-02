package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.MovimientoInventario;

import java.util.List;

/**
 * Salidas de inventario de un origen y un conjunto de referencias.
 */
public interface ConsultaSalidasInventario {

    List<MovimientoInventario> salidasPorOrigenYReferencias(String origen, List<Long> referenciaIds);
}
