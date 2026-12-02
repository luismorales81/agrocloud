package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Impide dos siembras o dos cosechas solapadas en el mismo lote.
 * La firma pública sigue en {@link LaborService}.
 */
@Service
public class SolapamientoLabor {

    private final LaborRepository laborRepository;

    public SolapamientoLabor(LaborRepository laborRepository) {
        this.laborRepository = laborRepository;
    }

    public void validarSolapamientoT1(Long loteId, Labor.TipoLabor tipo, LocalDate fechaInicio, LocalDate fechaFin, Long laborIdExcluir) {
        if (tipo != Labor.TipoLabor.SIEMBRA && tipo != Labor.TipoLabor.COSECHA) return;
        LocalDate fechaFinMax = fechaFin != null ? fechaFin : fechaInicio;
        LocalDate fechaInicioMin = fechaInicio;
        Long excluirId = laborIdExcluir != null ? laborIdExcluir : -1L;
        List<Labor> solapadas = laborRepository.findLaboresActivasSolapadas(loteId, tipo, fechaInicioMin, fechaFinMax, excluirId);
        if (!solapadas.isEmpty()) {
            throw new IllegalArgumentException(
                "Ya existe una labor de tipo " + tipo + " en este lote con fechas solapadas. " +
                "No se permiten dos siembras ni dos cosechas solapadas en el mismo lote."
            );
        }
    }
}
