package com.agrocloud.core.application.port;

import com.agrocloud.feedlot.model.dto.FeedlotCloseoutRespuesta;
import com.agrocloud.feedlot.model.entity.FeedlotConsumo;
import com.agrocloud.feedlot.model.entity.FeedlotEventoSanitario;
import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.model.entity.FeedlotMuerte;
import com.agrocloud.feedlot.model.entity.FeedlotPesada;
import com.agrocloud.feedlot.model.entity.FeedlotVenta;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de feedlot que usa el expediente de trazabilidad.
 */
public interface ConsultaFeedlotTrazabilidad {

    Optional<FeedlotLote> lotePorIdYEmpresa(Long id, Long idEmpresa);

    List<FeedlotPesada> pesadasPorLote(Long idLote, Long idEmpresa);

    List<FeedlotConsumo> consumosPorLote(Long idLote, Long idEmpresa);

    List<FeedlotMuerte> muertesPorLote(Long idLote, Long idEmpresa);

    List<FeedlotEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa);

    List<FeedlotVenta> ventasPorLote(Long idLote, Long idEmpresa);

    FeedlotCloseoutRespuesta closeout(FeedlotLote lote, Long idEmpresa);
}
