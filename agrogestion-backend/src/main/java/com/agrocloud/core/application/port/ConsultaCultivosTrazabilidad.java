package com.agrocloud.core.application.port;

import com.agrocloud.cultivos.domain.AplicacionAgroquimica;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de cultivos que usa el expediente de trazabilidad.
 */
public interface ConsultaCultivosTrazabilidad {

    Optional<HistorialCosecha> cosechaPorIdConLoteCampoEmpresa(Long id);

    Optional<Plot> lotePorIdConCampoYEmpresa(Long id);

    Optional<Plot> lotePorId(Long id);

    List<Labor> laboresActivasPorLote(Long idLote);

    List<LaborInsumo> insumosPorLabores(List<Long> idsLabor);

    List<AplicacionAgroquimica> aplicacionesActivasPorLabores(List<Long> idsLabor);
}
