package com.agrocloud.core.application.port;

import com.agrocloud.avicola.crianza.model.entity.AvicolaConsumo;
import com.agrocloud.avicola.crianza.model.entity.AvicolaEventoSanitario;
import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.entity.AvicolaMuerte;
import com.agrocloud.avicola.crianza.model.entity.AvicolaPesada;
import com.agrocloud.avicola.crianza.model.entity.AvicolaVenta;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de crianza que usa el expediente de trazabilidad.
 */
public interface ConsultaCrianzaTrazabilidad {

    Optional<AvicolaLote> lotePorIdYEmpresa(Long id, Long idEmpresa);

    List<AvicolaPesada> pesadasPorLote(Long idLote, Long idEmpresa);

    List<AvicolaConsumo> consumosPorLote(Long idLote, Long idEmpresa);

    List<AvicolaEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa);

    List<AvicolaMuerte> muertesPorLote(Long idLote, Long idEmpresa);

    List<AvicolaVenta> ventasPorLote(Long idLote, Long idEmpresa);
}
