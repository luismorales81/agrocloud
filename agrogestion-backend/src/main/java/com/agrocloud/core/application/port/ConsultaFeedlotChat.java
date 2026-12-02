package com.agrocloud.core.application.port;

import com.agrocloud.feedlot.model.entity.FeedlotConsumo;
import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.model.entity.FeedlotPesada;

import java.util.List;

/**
 * Lecturas de feedlot que el chat usa sin abrir los repositorios.
 */
public interface ConsultaFeedlotChat {

    List<FeedlotLote> lotesPorEmpresaYCampana(Long idEmpresa, Long idCampana);

    List<FeedlotConsumo> consumosPorLote(Long idLote, Long idEmpresa);

    List<FeedlotPesada> pesadasPorLote(Long idLote, Long idEmpresa);
}
