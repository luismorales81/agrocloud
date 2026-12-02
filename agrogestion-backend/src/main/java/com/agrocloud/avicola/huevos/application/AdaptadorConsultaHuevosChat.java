package com.agrocloud.avicola.huevos.application;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoProduccionDiaria;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoLoteRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoProduccionDiariaRepository;
import com.agrocloud.core.application.port.ConsultaHuevosChat;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Lee huevos sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaHuevosChat implements ConsultaHuevosChat {

    private final AvicolaHuevoLoteRepository lotes;
    private final AvicolaHuevoProduccionDiariaRepository produccion;

    public AdaptadorConsultaHuevosChat(
            AvicolaHuevoLoteRepository lotes,
            AvicolaHuevoProduccionDiariaRepository produccion) {
        this.lotes = lotes;
        this.produccion = produccion;
    }

    @Override
    public List<AvicolaHuevoLote> lotesPorEmpresa(Long idEmpresa) {
        return lotes.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<AvicolaHuevoProduccionDiaria> produccionPorLoteEnRango(
            Long idLote, Long idEmpresa, LocalDate desde, LocalDate hasta) {
        return produccion.listarPorLoteYEmpresaEnRango(idLote, idEmpresa, desde, hasta);
    }

    @Override
    public List<AvicolaHuevoProduccionDiaria> produccionPorLote(Long idLote, Long idEmpresa) {
        return produccion.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }
}
