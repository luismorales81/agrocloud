package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.MovimientoInventarioGrano;

/**
 * Alta de un movimiento de inventario de grano.
 */
public interface RegistroMovimientoGrano {

    MovimientoInventarioGrano guardar(MovimientoInventarioGrano movimiento);
}
