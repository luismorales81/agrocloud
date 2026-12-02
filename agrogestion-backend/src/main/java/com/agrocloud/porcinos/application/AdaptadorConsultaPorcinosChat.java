package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.port.ConsultaPorcinosChat;
import com.agrocloud.porcinos.model.entity.PorcinosConsumo;
import com.agrocloud.porcinos.model.entity.PorcinosEventoSanitario;
import com.agrocloud.porcinos.model.entity.PorcinosLote;
import com.agrocloud.porcinos.model.entity.PorcinosPesada;
import com.agrocloud.porcinos.model.entity.PorcinosVenta;
import com.agrocloud.porcinos.repository.PorcinosConsumoRepository;
import com.agrocloud.porcinos.repository.PorcinosEventoSanitarioRepository;
import com.agrocloud.porcinos.repository.PorcinosLoteRepository;
import com.agrocloud.porcinos.repository.PorcinosPesadaRepository;
import com.agrocloud.porcinos.repository.PorcinosVentaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee porcinos sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaPorcinosChat implements ConsultaPorcinosChat {

    private final PorcinosLoteRepository lotes;
    private final PorcinosConsumoRepository consumos;
    private final PorcinosEventoSanitarioRepository eventos;
    private final PorcinosVentaRepository ventas;
    private final PorcinosPesadaRepository pesadas;

    public AdaptadorConsultaPorcinosChat(
            PorcinosLoteRepository lotes,
            PorcinosConsumoRepository consumos,
            PorcinosEventoSanitarioRepository eventos,
            PorcinosVentaRepository ventas,
            PorcinosPesadaRepository pesadas) {
        this.lotes = lotes;
        this.consumos = consumos;
        this.eventos = eventos;
        this.ventas = ventas;
        this.pesadas = pesadas;
    }

    @Override
    public List<PorcinosLote> lotesPorEmpresaYCampana(Long idEmpresa, Long idCampana) {
        return lotes.listarPorEmpresaIdYCampanaId(idEmpresa, idCampana);
    }

    @Override
    public List<PorcinosConsumo> consumosPorLote(Long idLote, Long idEmpresa) {
        return consumos.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<PorcinosConsumo> consumosPorEmpresa(Long idEmpresa) {
        return consumos.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<PorcinosEventoSanitario> eventosPorEmpresa(Long idEmpresa) {
        return eventos.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<PorcinosVenta> ventasPorEmpresa(Long idEmpresa) {
        return ventas.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<PorcinosPesada> pesadasPorEmpresa(Long idEmpresa) {
        return pesadas.listarPorEmpresaId(idEmpresa);
    }
}
