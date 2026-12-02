package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaComponentesReceta;
import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.core.inventory.infrastructure.ComponenteInsumoCompuestoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee los ingredientes sin que porcinos abra el repositorio.
 */
@Service
public class AdaptadorConsultaComponentesReceta implements ConsultaComponentesReceta {

    private final ComponenteInsumoCompuestoRepository repositorio;

    public AdaptadorConsultaComponentesReceta(
            @Qualifier("componenteInsumoCompuestoRepositoryInventario") ComponenteInsumoCompuestoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<ComponenteInsumoCompuesto> deReceta(InsumoCompuesto receta) {
        return repositorio.findByInsumoCompuesto(receta);
    }
}
