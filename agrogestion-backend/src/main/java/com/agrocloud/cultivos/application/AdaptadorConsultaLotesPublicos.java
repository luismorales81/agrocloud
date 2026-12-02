package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaLotesPublicos;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.PlotDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Arma el DTO público del lote sin que el controlador abra {@code PlotRepository}.
 */
@Service
public class AdaptadorConsultaLotesPublicos implements ConsultaLotesPublicos {

    private final PlotRepository repositorioLotes;

    public AdaptadorConsultaLotesPublicos(@Qualifier("plotRepositoryCultivos") PlotRepository repositorioLotes) {
        this.repositorioLotes = repositorioLotes;
    }

    @Override
    public List<PlotDTO> activos() {
        return repositorioLotes.findByActivoTrue().stream().map(this::aDto).toList();
    }

    @Override
    public List<PlotDTO> activosDeUsuario(Long idUsuario) {
        return repositorioLotes.findByUserIdAndActivoTrue(idUsuario).stream().map(this::aDto).toList();
    }

    private PlotDTO aDto(Plot lote) {
        return new PlotDTO(
                lote.getId(),
                lote.getNombre(),
                lote.getDescripcion(),
                lote.getAreaHectareas(),
                lote.getEstado().name(),
                lote.getTipoSuelo(),
                lote.getActivo(),
                lote.getFechaCreacion(),
                lote.getFechaActualizacion(),
                lote.getCampo() != null ? lote.getCampo().getId() : null,
                lote.getUser() != null ? lote.getUser().getId() : null);
    }
}
