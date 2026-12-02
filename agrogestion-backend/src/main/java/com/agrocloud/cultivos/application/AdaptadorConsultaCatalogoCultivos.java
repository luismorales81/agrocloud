package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaCatalogoCultivos;
import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Maquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.MaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Lee el catálogo de cultivos sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaCatalogoCultivos implements ConsultaCatalogoCultivos {

    private final FieldRepository campos;
    private final PlotRepository lotes;
    private final LaborRepository labores;
    private final MaquinariaRepository maquinaria;
    private final HistorialCosechaRepository cosechas;

    public AdaptadorConsultaCatalogoCultivos(
            @Qualifier("fieldRepositoryCultivos") FieldRepository campos,
            @Qualifier("plotRepositoryCultivos") PlotRepository lotes,
            @Qualifier("laborRepositoryCultivos") LaborRepository labores,
            @Qualifier("maquinariaRepositoryCultivos") MaquinariaRepository maquinaria,
            @Qualifier("historialCosechaRepositoryCultivos") HistorialCosechaRepository cosechas) {
        this.campos = campos;
        this.lotes = lotes;
        this.labores = labores;
        this.maquinaria = maquinaria;
        this.cosechas = cosechas;
    }

    @Override
    public List<Field> camposActivosPorEmpresa(Long idEmpresa) {
        return campos.findByEmpresaIdAndActivoTrue(idEmpresa);
    }

    @Override
    public List<Plot> lotesActivosPorEmpresa(Long idEmpresa) {
        return lotes.findByCampo_Empresa_IdAndActivoTrue(idEmpresa);
    }

    @Override
    public List<Labor> laboresActivasFiltradas(
            List<Long> idsLotes,
            Long idLote,
            Labor.EstadoLabor estado,
            boolean soloVencidas,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            String busqueda) {
        return labores.findActivasFiltradasByLoteIdIn(
                idsLotes, idLote, estado, soloVencidas, fechaDesde, fechaHasta, busqueda);
    }

    @Override
    public List<Maquinaria> maquinariaActivaPorEmpresa(Long idEmpresa) {
        return maquinaria.findByEmpresaIdAndActivoTrue(idEmpresa);
    }

    @Override
    public List<Plot> lotesAccesiblesActivos(User usuario) {
        return lotes.findAccessibleByUserAndActivoTrue(usuario);
    }

    @Override
    public List<Labor> laboresPorLoteMasReciente(Long idLote) {
        return labores.findByLoteIdOrderByFechaInicioDesc(idLote);
    }

    @Override
    public List<Labor> laboresPorLoteYTipoMasReciente(Plot lote, Labor.TipoLabor tipo) {
        return labores.findByLoteAndTipoLaborOrderByFechaInicioDesc(lote, tipo);
    }

    @Override
    public List<HistorialCosecha> cosechasAccesibles(User usuario) {
        return cosechas.findAccessibleByUserConLoteYCultivo(usuario);
    }
}
