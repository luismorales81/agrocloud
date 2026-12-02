package com.agrocloud.core.application.port;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoConsumo;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoEventoSanitario;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoProduccionDiaria;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de huevos que usa el expediente de trazabilidad.
 */
public interface ConsultaHuevosTrazabilidad {

    Optional<AvicolaHuevoLote> lotePorIdYEmpresa(Long id, Long idEmpresa);

    List<AvicolaHuevoProduccionDiaria> produccionPorLote(Long idLote, Long idEmpresa);

    List<AvicolaHuevoConsumo> consumosPorLote(Long idLote, Long idEmpresa);

    List<AvicolaHuevoEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa);
}
