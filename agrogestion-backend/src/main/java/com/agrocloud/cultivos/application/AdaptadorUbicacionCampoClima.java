package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.UbicacionCampoClima;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Resuelve el centro del campo sin que el controlador de clima abra {@code FieldRepository}.
 */
@Service
public class AdaptadorUbicacionCampoClima implements UbicacionCampoClima {

    private final FieldRepository repositorioCampos;
    private final ObjectMapper mapeadorJson;

    public AdaptadorUbicacionCampoClima(
            @Qualifier("fieldRepositoryCultivos") FieldRepository repositorioCampos,
            ObjectMapper mapeadorJson) {
        this.repositorioCampos = repositorioCampos;
        this.mapeadorJson = mapeadorJson;
    }

    @Override
    public java.util.Optional<PuntoCampoClima> punto(Long idCampo) {
        return repositorioCampos.findById(idCampo).flatMap(campo ->
                UtilCentroideCoordenadasCampo.calcularCentroide(campo.getCoordenadas(), mapeadorJson)
                        .map(par -> new PuntoCampoClima(campo.getNombre(), par[0], par[1])));
    }
}
