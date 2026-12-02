package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaInventarioGrano;
import com.agrocloud.core.inventory.domain.InventarioGrano;
import com.agrocloud.core.inventory.infrastructure.InventarioGranoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee el inventario de grano sin que porcinos abra el repositorio.
 */
@Service
public class AdaptadorConsultaInventarioGrano implements ConsultaInventarioGrano {

    private final InventarioGranoRepository repositorio;

    public AdaptadorConsultaInventarioGrano(
            @Qualifier("inventarioGranoRepositoryInventario") InventarioGranoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<InventarioGrano> porCultivoMasReciente(Long idCultivo) {
        return repositorio.findByCultivoIdOrderByFechaIngresoDesc(idCultivo);
    }

    @Override
    public Optional<InventarioGrano> porId(Long id) {
        return repositorio.findById(id);
    }

    @Override
    public Optional<InventarioGrano> porCosecha(Long idCosecha) {
        return repositorio.findByCosechaId(idCosecha);
    }

    @Override
    public List<InventarioGrano> porUsuarioMasReciente(Long idUsuario) {
        return repositorio.findByUsuarioIdOrderByFechaIngresoDesc(idUsuario);
    }

    @Override
    public List<InventarioGrano> porUsuarioYEstadoMasReciente(Long idUsuario, String estado) {
        return repositorio.findByUsuarioIdAndEstadoOrderByFechaIngresoDesc(idUsuario, estado);
    }

    @Override
    public InventarioGrano guardar(InventarioGrano inventario) {
        return repositorio.save(inventario);
    }
}
