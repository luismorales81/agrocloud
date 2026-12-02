package com.agrocloud.core.application.port;

import com.agrocloud.porcinos.model.entity.PorcinosConsumo;
import com.agrocloud.porcinos.model.entity.PorcinosEventoSanitario;
import com.agrocloud.porcinos.model.entity.PorcinosLote;
import com.agrocloud.porcinos.model.entity.PorcinosPesada;
import com.agrocloud.porcinos.model.entity.PorcinosVenta;

import java.util.List;

/**
 * Lecturas de porcinos que el chat usa sin abrir los repositorios.
 */
public interface ConsultaPorcinosChat {

    List<PorcinosLote> lotesPorEmpresaYCampana(Long idEmpresa, Long idCampana);

    List<PorcinosConsumo> consumosPorLote(Long idLote, Long idEmpresa);

    List<PorcinosConsumo> consumosPorEmpresa(Long idEmpresa);

    List<PorcinosEventoSanitario> eventosPorEmpresa(Long idEmpresa);

    List<PorcinosVenta> ventasPorEmpresa(Long idEmpresa);

    List<PorcinosPesada> pesadasPorEmpresa(Long idEmpresa);
}
