package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaInsumoCompuesto;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.core.inventory.infrastructure.InsumoCompuestoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Lee insumos compuestos sin que porcinos abra el repositorio.
 */
@Service
public class AdaptadorConsultaInsumoCompuesto implements ConsultaInsumoCompuesto {

    private final InsumoCompuestoRepository repositorio;

    public AdaptadorConsultaInsumoCompuesto(
            @Qualifier("insumoCompuestoRepositoryInventario") InsumoCompuestoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<InsumoCompuesto> porId(Long id) {
        return repositorio.findById(id);
    }

    @Override
    public Optional<InsumoCompuesto> activoPorEmpresaYNombre(Empresa empresa, String nombre) {
        return repositorio.findFirstByEmpresaAndNombreIgnoreCaseAndActivoTrue(empresa, nombre);
    }
}
