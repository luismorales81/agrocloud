package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaConteosCultivos;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.MaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Conteos del tablero delegados en los repositorios de cultivos, sin cambiar las consultas.
 */
@Service
public class AdaptadorConsultaConteosCultivos implements ConsultaConteosCultivos {

    private final FieldRepository repositorioCampos;
    private final PlotRepository repositorioLotes;
    private final CultivoRepository repositorioCultivos;
    private final MaquinariaRepository repositorioMaquinaria;
    private final LaborRepository repositorioLabores;
    private final HistorialCosechaRepository repositorioCosechas;

    public AdaptadorConsultaConteosCultivos(
            @Qualifier("fieldRepositoryCultivos") FieldRepository repositorioCampos,
            @Qualifier("plotRepositoryCultivos") PlotRepository repositorioLotes,
            @Qualifier("cultivoRepositoryCultivos") CultivoRepository repositorioCultivos,
            @Qualifier("maquinariaRepositoryCultivos") MaquinariaRepository repositorioMaquinaria,
            @Qualifier("laborRepositoryCultivos") LaborRepository repositorioLabores,
            @Qualifier("historialCosechaRepositoryCultivos") HistorialCosechaRepository repositorioCosechas) {
        this.repositorioCampos = repositorioCampos;
        this.repositorioLotes = repositorioLotes;
        this.repositorioCultivos = repositorioCultivos;
        this.repositorioMaquinaria = repositorioMaquinaria;
        this.repositorioLabores = repositorioLabores;
        this.repositorioCosechas = repositorioCosechas;
    }

    @Override
    public long contarCampos(Long idUsuario) {
        return repositorioCampos.countByUserId(idUsuario);
    }

    @Override
    public long contarCamposActivos(Long idUsuario) {
        return tamano(repositorioCampos.findByUserIdAndActivoTrue(idUsuario));
    }

    @Override
    public long contarLotesActivos(Long idUsuario) {
        return repositorioLotes.countByUserIdAndActivoTrue(idUsuario);
    }

    @Override
    public long contarLotes(Long idUsuario) {
        return tamano(repositorioLotes.findByUserId(idUsuario));
    }

    @Override
    public long contarCultivos(Long idUsuario) {
        return repositorioCultivos.countByUsuarioId(idUsuario);
    }

    @Override
    public long contarCultivosListados(Long idUsuario) {
        return tamano(repositorioCultivos.findByUsuarioId(idUsuario));
    }

    @Override
    public long contarMaquinaria(Long idUsuario) {
        return repositorioMaquinaria.countByUserId(idUsuario);
    }

    @Override
    public long contarMaquinariaListada(Long idUsuario) {
        return tamano(repositorioMaquinaria.findByUserId(idUsuario));
    }

    @Override
    public long contarLabores(Long idUsuario) {
        return repositorioLabores.countByUsuarioId(idUsuario);
    }

    @Override
    public long contarCosechas(Long idUsuario) {
        return repositorioCosechas.countByUsuarioId(idUsuario);
    }

    @Override
    public long contarCamposTotales() {
        return repositorioCampos.count();
    }

    @Override
    public long contarLotesTotales() {
        return repositorioLotes.count();
    }

    @Override
    public long contarCultivosTotales() {
        return repositorioCultivos.count();
    }

    @Override
    public long contarMaquinariaTotal() {
        return repositorioMaquinaria.count();
    }

    @Override
    public long contarLaboresTotales() {
        return repositorioLabores.count();
    }

    private static long tamano(List<?> lista) {
        return lista == null ? 0 : lista.size();
    }
}
