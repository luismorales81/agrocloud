package com.agrocloud.feedlot.service;

import com.agrocloud.core.application.port.ConsultaFeedlotChat;
import com.agrocloud.feedlot.model.entity.FeedlotConsumo;
import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.model.entity.FeedlotPesada;
import com.agrocloud.feedlot.repository.FeedlotConsumoRepository;
import com.agrocloud.feedlot.repository.FeedlotLoteRepository;
import com.agrocloud.feedlot.repository.FeedlotPesadaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee feedlot sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaFeedlotChat implements ConsultaFeedlotChat {

    private final FeedlotLoteRepository lotes;
    private final FeedlotConsumoRepository consumos;
    private final FeedlotPesadaRepository pesadas;

    public AdaptadorConsultaFeedlotChat(
            FeedlotLoteRepository lotes,
            FeedlotConsumoRepository consumos,
            FeedlotPesadaRepository pesadas) {
        this.lotes = lotes;
        this.consumos = consumos;
        this.pesadas = pesadas;
    }

    @Override
    public List<FeedlotLote> lotesPorEmpresaYCampana(Long idEmpresa, Long idCampana) {
        return lotes.listarPorEmpresaIdYCampanaId(idEmpresa, idCampana);
    }

    @Override
    public List<FeedlotConsumo> consumosPorLote(Long idLote, Long idEmpresa) {
        return consumos.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<FeedlotPesada> pesadasPorLote(Long idLote, Long idEmpresa) {
        return pesadas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }
}
