package com.agrocloud.feedlot.service;

import com.agrocloud.core.application.port.ConsultaFeedlotTrazabilidad;
import com.agrocloud.feedlot.model.dto.FeedlotCloseoutRespuesta;
import com.agrocloud.feedlot.model.entity.FeedlotConsumo;
import com.agrocloud.feedlot.model.entity.FeedlotEventoSanitario;
import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.model.entity.FeedlotMuerte;
import com.agrocloud.feedlot.model.entity.FeedlotPesada;
import com.agrocloud.feedlot.model.entity.FeedlotVenta;
import com.agrocloud.feedlot.repository.FeedlotConsumoRepository;
import com.agrocloud.feedlot.repository.FeedlotEventoSanitarioRepository;
import com.agrocloud.feedlot.repository.FeedlotLoteRepository;
import com.agrocloud.feedlot.repository.FeedlotMuerteRepository;
import com.agrocloud.feedlot.repository.FeedlotPesadaRepository;
import com.agrocloud.feedlot.repository.FeedlotVentaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee feedlot para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaFeedlotTrazabilidad implements ConsultaFeedlotTrazabilidad {

    private final FeedlotLoteRepository lotes;
    private final FeedlotPesadaRepository pesadas;
    private final FeedlotConsumoRepository consumos;
    private final FeedlotMuerteRepository muertes;
    private final FeedlotEventoSanitarioRepository sanidad;
    private final FeedlotVentaRepository ventas;
    private final ServicioFeedlotCloseout closeout;

    public AdaptadorConsultaFeedlotTrazabilidad(
            FeedlotLoteRepository lotes,
            FeedlotPesadaRepository pesadas,
            FeedlotConsumoRepository consumos,
            FeedlotMuerteRepository muertes,
            FeedlotEventoSanitarioRepository sanidad,
            FeedlotVentaRepository ventas,
            ServicioFeedlotCloseout closeout) {
        this.lotes = lotes;
        this.pesadas = pesadas;
        this.consumos = consumos;
        this.muertes = muertes;
        this.sanidad = sanidad;
        this.ventas = ventas;
        this.closeout = closeout;
    }

    @Override
    public Optional<FeedlotLote> lotePorIdYEmpresa(Long id, Long idEmpresa) {
        return lotes.buscarPorIdYEmpresaId(id, idEmpresa);
    }

    @Override
    public List<FeedlotPesada> pesadasPorLote(Long idLote, Long idEmpresa) {
        return pesadas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<FeedlotConsumo> consumosPorLote(Long idLote, Long idEmpresa) {
        return consumos.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<FeedlotMuerte> muertesPorLote(Long idLote, Long idEmpresa) {
        return muertes.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<FeedlotEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa) {
        return sanidad.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<FeedlotVenta> ventasPorLote(Long idLote, Long idEmpresa) {
        return ventas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public FeedlotCloseoutRespuesta closeout(FeedlotLote lote, Long idEmpresa) {
        return closeout.construirCloseout(lote, idEmpresa);
    }
}
