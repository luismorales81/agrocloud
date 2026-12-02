package com.agrocloud.core.application.port;

import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.entity.AvicolaMuerte;
import com.agrocloud.avicola.crianza.model.entity.AvicolaPesada;
import com.agrocloud.avicola.crianza.model.enums.AvicolaModuloOrigen;

import java.util.List;

/**
 * Lecturas de crianza que el chat usa sin abrir los repositorios.
 */
public interface ConsultaCrianzaChat {

    List<AvicolaLote> lotesPorEmpresaYModulo(Long idEmpresa, AvicolaModuloOrigen modulo);

    List<AvicolaMuerte> muertesPorLote(Long idLote, Long idEmpresa);

    List<AvicolaPesada> pesadasPorLote(Long idLote, Long idEmpresa);
}
