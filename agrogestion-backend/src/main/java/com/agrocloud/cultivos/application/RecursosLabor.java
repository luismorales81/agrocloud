package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Alta de maquinaria y mano de obra sobre una labor ya creada.
 * Las firmas públicas siguen en {@link LaborService}.
 */
@Service
public class RecursosLabor {

    private final LaborRepository laborRepository;
    private final LaborMaquinariaRepository laborMaquinariaRepository;
    private final LaborManoObraRepository laborManoObraRepository;
    private final PlotRepository plotRepository;

    public RecursosLabor(
            LaborRepository laborRepository,
            LaborMaquinariaRepository laborMaquinariaRepository,
            LaborManoObraRepository laborManoObraRepository,
            PlotRepository plotRepository) {
        this.laborRepository = laborRepository;
        this.laborMaquinariaRepository = laborMaquinariaRepository;
        this.laborManoObraRepository = laborManoObraRepository;
        this.plotRepository = plotRepository;
    }

    /**
     * Agregar maquinaria a una labor
     */
    public LaborMaquinaria agregarMaquinaria(Long laborId, LaborMaquinaria maquinaria, User user) {
        // Verificar que la labor existe y el usuario tiene acceso
        Labor labor = laborRepository.findById(laborId)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));

        // Verificar acceso del usuario a la labor
        if (!tieneAccesoALabor(labor, user)) {
            throw new RuntimeException("No tiene acceso a esta labor");
        }

        // Asignar la labor a la maquinaria
        maquinaria.setLabor(labor);

        // Guardar la maquinaria
        return laborMaquinariaRepository.save(maquinaria);
    }

    /**
     * Agregar mano de obra a una labor
     */
    public LaborManoObra agregarManoObra(Long laborId, LaborManoObra manoObra, User user) {
        // Verificar que la labor existe y el usuario tiene acceso
        Labor labor = laborRepository.findById(laborId)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));

        // Verificar acceso del usuario a la labor
        if (!tieneAccesoALabor(labor, user)) {
            throw new RuntimeException("No tiene acceso a esta labor");
        }

        // Asignar la labor a la mano de obra
        manoObra.setLabor(labor);

        // Guardar la mano de obra
        return laborManoObraRepository.save(manoObra);
    }

    /**
     * Verificar si el usuario tiene acceso a una labor
     */
    private boolean tieneAccesoALabor(Labor labor, User user) {
        // Obtener todos los lotes accesibles por el usuario
        List<Plot> lotesUsuario = plotRepository.findAccessibleByUser(user);

        // Verificar si el lote de la labor está en la lista de lotes accesibles
        return lotesUsuario.stream()
            .anyMatch(lote -> lote.getId().equals(labor.getLote().getId()));
    }
}
