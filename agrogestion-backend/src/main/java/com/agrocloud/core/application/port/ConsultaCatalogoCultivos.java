package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Maquinaria;
import com.agrocloud.cultivos.domain.Plot;

import java.time.LocalDate;
import java.util.List;

/**
 * Campos, lotes, labores y maquinaria activos que el chat consulta sin abrir los repositorios.
 */
public interface ConsultaCatalogoCultivos {

    List<Field> camposActivosPorEmpresa(Long idEmpresa);

    List<Plot> lotesActivosPorEmpresa(Long idEmpresa);

    List<Labor> laboresActivasFiltradas(
            List<Long> idsLotes,
            Long idLote,
            Labor.EstadoLabor estado,
            boolean soloVencidas,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            String busqueda);

    List<Maquinaria> maquinariaActivaPorEmpresa(Long idEmpresa);

    List<Plot> lotesAccesiblesActivos(User usuario);

    List<Labor> laboresPorLoteMasReciente(Long idLote);

    List<Labor> laboresPorLoteYTipoMasReciente(Plot lote, Labor.TipoLabor tipo);

    List<HistorialCosecha> cosechasAccesibles(User usuario);
}
