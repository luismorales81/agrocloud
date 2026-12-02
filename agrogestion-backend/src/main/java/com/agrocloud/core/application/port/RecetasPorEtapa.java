package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.porcinos.domain.RecetaAlimentacionPorEtapa;

import java.util.List;
import java.util.Optional;

/**
 * Lectura y alta de la receta de alimentación por etapa.
 * La implementación vive en porcinos. El inventario no abre el repositorio.
 */
public interface RecetasPorEtapa {

    List<RecetaAlimentacionPorEtapa> activas(Empresa empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion etapa);

    Optional<RecetaAlimentacionPorEtapa> porDefectoActiva(
            Empresa empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion etapa);

    RecetaAlimentacionPorEtapa guardar(RecetaAlimentacionPorEtapa receta);
}
