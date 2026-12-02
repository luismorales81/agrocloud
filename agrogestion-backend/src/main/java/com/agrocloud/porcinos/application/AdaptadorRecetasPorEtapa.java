package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.port.RecetasPorEtapa;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.porcinos.domain.RecetaAlimentacionPorEtapa;
import com.agrocloud.porcinos.infrastructure.RecetaAlimentacionPorEtapaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Delega las recetas por etapa sin que el inventario abra el repositorio.
 */
@Service
public class AdaptadorRecetasPorEtapa implements RecetasPorEtapa {

    private final RecetaAlimentacionPorEtapaRepository repositorio;

    public AdaptadorRecetasPorEtapa(RecetaAlimentacionPorEtapaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<RecetaAlimentacionPorEtapa> activas(Empresa empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion etapa) {
        return repositorio.findByEmpresaAndEtapaAndActivoTrue(empresa, etapa);
    }

    @Override
    public Optional<RecetaAlimentacionPorEtapa> porDefectoActiva(
            Empresa empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion etapa) {
        return repositorio.findByEmpresaAndEtapaAndEsPorDefectoTrueAndActivoTrue(empresa, etapa);
    }

    @Override
    public RecetaAlimentacionPorEtapa guardar(RecetaAlimentacionPorEtapa receta) {
        return repositorio.save(receta);
    }
}
