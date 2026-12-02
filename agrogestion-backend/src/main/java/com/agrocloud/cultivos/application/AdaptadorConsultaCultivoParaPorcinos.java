package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaCultivoParaPorcinos;
import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Implementación del puerto de lectura de cultivo usada por porcinos.
 * Delega en el repositorio de cultivos sin exponer la entidad.
 */
@Service
public class AdaptadorConsultaCultivoParaPorcinos implements ConsultaCultivoParaPorcinos {

    private final CultivoRepository repositorioCultivo;

    public AdaptadorConsultaCultivoParaPorcinos(CultivoRepository repositorioCultivo) {
        this.repositorioCultivo = repositorioCultivo;
    }

    @Override
    public Optional<String> obtenerNombre(Long idCultivo) {
        if (idCultivo == null) {
            return Optional.empty();
        }
        return repositorioCultivo.findById(idCultivo).map(Cultivo::getNombre);
    }

    @Override
    public boolean existe(Long idCultivo) {
        if (idCultivo == null) {
            return false;
        }
        return repositorioCultivo.existsById(idCultivo);
    }

    @Override
    public Optional<BigDecimal> precioPorTonelada(Long idCultivo) {
        if (idCultivo == null) {
            return Optional.empty();
        }
        return repositorioCultivo.findById(idCultivo)
                .map(Cultivo::getPrecioPorTonelada)
                .filter(precio -> precio != null);
    }
}
