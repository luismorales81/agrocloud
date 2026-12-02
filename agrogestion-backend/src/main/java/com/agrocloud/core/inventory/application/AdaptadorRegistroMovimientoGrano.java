package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.RegistroMovimientoGrano;
import com.agrocloud.core.inventory.domain.MovimientoInventarioGrano;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioGranoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Guarda el movimiento de grano sin que cultivos abra el repositorio.
 */
@Service
public class AdaptadorRegistroMovimientoGrano implements RegistroMovimientoGrano {

    private final MovimientoInventarioGranoRepository repositorio;

    public AdaptadorRegistroMovimientoGrano(
            @Qualifier("movimientoInventarioGranoRepositoryInventario") MovimientoInventarioGranoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public MovimientoInventarioGrano guardar(MovimientoInventarioGrano movimiento) {
        return repositorio.save(movimiento);
    }
}
