package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaMovimientosInventario;
import com.agrocloud.core.inventory.domain.MovimientoInventario;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee movimientos recientes sin que el chat abra el repositorio.
 */
@Service
public class AdaptadorConsultaMovimientosInventario implements ConsultaMovimientosInventario {

    private final MovimientoInventarioRepository repositorio;

    public AdaptadorConsultaMovimientosInventario(
            @Qualifier("movimientoInventarioRepositoryInventario") MovimientoInventarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<MovimientoInventario> recientesPorEmpresa(Long idEmpresa, Pageable pagina) {
        return repositorio.findRecientesPorEmpresa(idEmpresa, pagina);
    }
}
