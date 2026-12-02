package com.agrocloud.avicola.crianza.application;

import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.entity.AvicolaMuerte;
import com.agrocloud.avicola.crianza.model.entity.AvicolaPesada;
import com.agrocloud.avicola.crianza.model.enums.AvicolaModuloOrigen;
import com.agrocloud.avicola.crianza.repository.AvicolaLoteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaMuerteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaPesadaRepository;
import com.agrocloud.core.application.port.ConsultaCrianzaChat;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee crianza sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaCrianzaChat implements ConsultaCrianzaChat {

    private final AvicolaLoteRepository lotes;
    private final AvicolaMuerteRepository muertes;
    private final AvicolaPesadaRepository pesadas;

    public AdaptadorConsultaCrianzaChat(
            AvicolaLoteRepository lotes,
            AvicolaMuerteRepository muertes,
            AvicolaPesadaRepository pesadas) {
        this.lotes = lotes;
        this.muertes = muertes;
        this.pesadas = pesadas;
    }

    @Override
    public List<AvicolaLote> lotesPorEmpresaYModulo(Long idEmpresa, AvicolaModuloOrigen modulo) {
        return lotes.listarPorEmpresaIdYModulo(idEmpresa, modulo);
    }

    @Override
    public List<AvicolaMuerte> muertesPorLote(Long idLote, Long idEmpresa) {
        return muertes.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaPesada> pesadasPorLote(Long idLote, Long idEmpresa) {
        return pesadas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }
}
