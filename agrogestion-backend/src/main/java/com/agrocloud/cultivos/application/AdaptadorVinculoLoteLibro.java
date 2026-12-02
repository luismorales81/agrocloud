package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.VinculoLoteLibro;
import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Resuelve el lote del libro sin que el core abra {@code PlotRepository}.
 */
@Service
public class AdaptadorVinculoLoteLibro implements VinculoLoteLibro {

    private final PlotRepository repositorioLotes;

    public AdaptadorVinculoLoteLibro(@Qualifier("plotRepositoryCultivos") PlotRepository repositorioLotes) {
        this.repositorioLotes = repositorioLotes;
    }

    @Override
    public void vincularEnEgreso(Egreso egreso, Long idLote) {
        egreso.setLote(buscar(idLote));
    }

    @Override
    public void vincularEnIngreso(Ingreso ingreso, Long idLote) {
        ingreso.setLote(buscar(idLote));
    }

    @Override
    public boolean asignarEnEgresoSiExiste(Egreso egreso, Long idLote) {
        return repositorioLotes.findById(idLote)
                .map(lote -> {
                    egreso.setLote(lote);
                    return true;
                })
                .orElse(false);
    }

    @Override
    public boolean loteEsDelUsuario(Long idLote, Long idUsuario) {
        return repositorioLotes.findById(idLote)
                .filter(lote -> lote.getUser().getId().equals(idUsuario))
                .isPresent();
    }

    private Plot buscar(Long idLote) {
        return repositorioLotes.findById(idLote)
                .orElseThrow(() -> new IllegalArgumentException("El lote no existe"));
    }
}
