package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.VinculoCultivoComponente;
import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Resuelve el grano propio de un insumo compuesto sin que el inventario abra {@code CultivoRepository}.
 */
@Service
public class AdaptadorVinculoCultivoComponente implements VinculoCultivoComponente {

    private final CultivoRepository repositorioCultivos;

    public AdaptadorVinculoCultivoComponente(
            @Qualifier("cultivoRepositoryCultivos") CultivoRepository repositorioCultivos) {
        this.repositorioCultivos = repositorioCultivos;
    }

    @Override
    public void reemplazarPorPersistidoSiExiste(ComponenteInsumoCompuesto componente, Long idCultivo) {
        repositorioCultivos.findById(idCultivo).ifPresent(componente::setCultivo);
    }
}
