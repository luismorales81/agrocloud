package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaCultivosTrazabilidad;
import com.agrocloud.cultivos.domain.AplicacionAgroquimica;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.AplicacionAgroquimicaRepository;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee cultivos para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaCultivosTrazabilidad implements ConsultaCultivosTrazabilidad {

    private final HistorialCosechaRepository cosechas;
    private final PlotRepository lotes;
    private final LaborRepository labores;
    private final LaborInsumoRepository insumos;
    private final AplicacionAgroquimicaRepository aplicaciones;

    public AdaptadorConsultaCultivosTrazabilidad(
            @Qualifier("historialCosechaRepositoryCultivos") HistorialCosechaRepository cosechas,
            @Qualifier("plotRepositoryCultivos") PlotRepository lotes,
            @Qualifier("laborRepositoryCultivos") LaborRepository labores,
            @Qualifier("laborInsumoRepositoryCultivos") LaborInsumoRepository insumos,
            @Qualifier("aplicacionAgroquimicaRepositoryCultivos") AplicacionAgroquimicaRepository aplicaciones) {
        this.cosechas = cosechas;
        this.lotes = lotes;
        this.labores = labores;
        this.insumos = insumos;
        this.aplicaciones = aplicaciones;
    }

    @Override
    public Optional<HistorialCosecha> cosechaPorIdConLoteCampoEmpresa(Long id) {
        return cosechas.findByIdConLoteCampoEmpresa(id);
    }

    @Override
    public Optional<Plot> lotePorIdConCampoYEmpresa(Long id) {
        return lotes.findByIdConCampoYEmpresa(id);
    }

    @Override
    public Optional<Plot> lotePorId(Long id) {
        return lotes.findById(id);
    }

    @Override
    public List<Labor> laboresActivasPorLote(Long idLote) {
        return labores.findByLoteIdAndActivoTrue(idLote);
    }

    @Override
    public List<LaborInsumo> insumosPorLabores(List<Long> idsLabor) {
        return insumos.findByLaborIdInWithInsumo(idsLabor);
    }

    @Override
    public List<AplicacionAgroquimica> aplicacionesActivasPorLabores(List<Long> idsLabor) {
        return aplicaciones.findActivasByLaborIdIn(idsLabor);
    }
}
