package com.agrocloud.core.application.port;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoProduccionDiaria;

import java.time.LocalDate;
import java.util.List;

/**
 * Lecturas de huevos que el chat usa sin abrir los repositorios.
 */
public interface ConsultaHuevosChat {

    List<AvicolaHuevoLote> lotesPorEmpresa(Long idEmpresa);

    List<AvicolaHuevoProduccionDiaria> produccionPorLoteEnRango(
            Long idLote, Long idEmpresa, LocalDate desde, LocalDate hasta);

    List<AvicolaHuevoProduccionDiaria> produccionPorLote(Long idLote, Long idEmpresa);
}
