package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.porcinos.domain.ConsumoDiarioAutomatico;
import com.agrocloud.porcinos.domain.EventoSanitario;
import com.agrocloud.porcinos.domain.MuerteRecria;
import com.agrocloud.porcinos.domain.Recria;
import com.agrocloud.porcinos.domain.RegistroPeso;
import com.agrocloud.porcinos.domain.VentaPorcino;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de porcinos que usa el expediente de trazabilidad.
 */
public interface ConsultaPorcinosTrazabilidad {

    Optional<Recria> recriaPorIdYEmpresa(Long id, Empresa empresa);

    List<Recria> recriasActivasPorLote(Long idLote);

    List<EventoSanitario> eventosPorEmpresaYEntidad(
            Empresa empresa, EventoSanitario.TipoEntidad tipo, Long idEntidad);

    Optional<VentaPorcino> ventaPorId(Long id);

    List<RegistroPeso> pesadasPorRecria(Recria recria);

    List<MuerteRecria> muertesActivasPorRecria(Recria recria);

    List<ConsumoDiarioAutomatico> consumosPorRecria(Recria recria);
}
