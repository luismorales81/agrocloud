package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * Suma de insumos, maquinaria y mano de obra de una labor. La firma pública sigue en {@link LaborService}.
 */
@Service
public class CostoLabor {

    private final LaborRepository laborRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final LaborMaquinariaRepository laborMaquinariaRepository;
    private final LaborManoObraRepository laborManoObraRepository;

    public CostoLabor(
            LaborRepository laborRepository,
            LaborInsumoRepository laborInsumoRepository,
            LaborMaquinariaRepository laborMaquinariaRepository,
            LaborManoObraRepository laborManoObraRepository) {
        this.laborRepository = laborRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.laborMaquinariaRepository = laborMaquinariaRepository;
        this.laborManoObraRepository = laborManoObraRepository;
    }

    public BigDecimal calcularCostoTotalLabor(Long laborId) {
        if (!laborRepository.findById(laborId).isPresent()) {
            throw new RuntimeException("Labor no encontrada con ID: " + laborId);
        }

        BigDecimal costoInsumos = laborInsumoRepository.findByLaborId(laborId).stream()
                .map(LaborInsumo::getCostoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoMaquinaria = laborMaquinariaRepository.findByLaborId(laborId).stream()
                .map(LaborMaquinaria::getCosto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoManoObra = laborManoObraRepository.findByLaborId(laborId).stream()
                .map(LaborManoObra::getCostoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return costoInsumos
                .add(costoMaquinaria)
                .add(costoManoObra);
    }

    public Map<String, BigDecimal> calcularDesgloseCostosLabor(Long laborId) {
        if (!laborRepository.findById(laborId).isPresent()) {
            throw new RuntimeException("Labor no encontrada con ID: " + laborId);
        }

        BigDecimal costoInsumos = laborInsumoRepository.findByLaborId(laborId).stream()
                .map(LaborInsumo::getCostoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoMaquinaria = laborMaquinariaRepository.findByLaborId(laborId).stream()
                .map(LaborMaquinaria::getCosto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoManoObra = laborManoObraRepository.findByLaborId(laborId).stream()
                .map(LaborManoObra::getCostoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoTotal = costoInsumos
                .add(costoMaquinaria)
                .add(costoManoObra);

        Map<String, BigDecimal> desglose = new java.util.HashMap<>();
        desglose.put("costoInsumos", costoInsumos);
        desglose.put("costoMaquinaria", costoMaquinaria);
        desglose.put("costoManoObra", costoManoObra);
        desglose.put("costoTotal", costoTotal);

        return desglose;
    }

    @Transactional
    public Labor actualizarCostoTotalLabor(Long laborId) {
        Optional<Labor> laborOpt = laborRepository.findById(laborId);

        if (!laborOpt.isPresent()) {
            throw new RuntimeException("Labor no encontrada con ID: " + laborId);
        }

        Labor labor = laborOpt.get();
        BigDecimal costoTotal = calcularCostoTotalLabor(laborId);
        labor.setCostoTotal(costoTotal);

        return laborRepository.save(labor);
    }
}
