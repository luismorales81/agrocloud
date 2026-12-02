package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaSalidasInventario;
import com.agrocloud.core.inventory.domain.MovimientoInventario;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee salidas de inventario sin que porcinos abra el repositorio.
 */
@Service
public class AdaptadorConsultaSalidasInventario implements ConsultaSalidasInventario {

    private final MovimientoInventarioRepository repositorio;

    public AdaptadorConsultaSalidasInventario(
            @Qualifier("movimientoInventarioRepositoryInventario") MovimientoInventarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<MovimientoInventario> salidasPorOrigenYReferencias(String origen, List<Long> referenciaIds) {
        return repositorio.listarSalidasPorOrigenYReferencias(origen, referenciaIds);
    }
}
