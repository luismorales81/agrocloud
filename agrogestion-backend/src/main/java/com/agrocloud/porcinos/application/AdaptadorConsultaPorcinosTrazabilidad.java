package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.port.ConsultaPorcinosTrazabilidad;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.porcinos.domain.ConsumoDiarioAutomatico;
import com.agrocloud.porcinos.domain.EventoSanitario;
import com.agrocloud.porcinos.domain.MuerteRecria;
import com.agrocloud.porcinos.domain.Recria;
import com.agrocloud.porcinos.domain.RegistroPeso;
import com.agrocloud.porcinos.domain.VentaPorcino;
import com.agrocloud.porcinos.infrastructure.ConsumoDiarioAutomaticoRepository;
import com.agrocloud.porcinos.infrastructure.EventoSanitarioRepository;
import com.agrocloud.porcinos.infrastructure.MuerteRecriaRepository;
import com.agrocloud.porcinos.infrastructure.RecriaRepository;
import com.agrocloud.porcinos.infrastructure.RegistroPesoRepository;
import com.agrocloud.porcinos.infrastructure.VentaPorcinoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee porcinos para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaPorcinosTrazabilidad implements ConsultaPorcinosTrazabilidad {

    private final RecriaRepository recrias;
    private final EventoSanitarioRepository eventos;
    private final VentaPorcinoRepository ventas;
    private final RegistroPesoRepository pesadas;
    private final MuerteRecriaRepository muertes;
    private final ConsumoDiarioAutomaticoRepository consumos;

    public AdaptadorConsultaPorcinosTrazabilidad(
            RecriaRepository recrias,
            EventoSanitarioRepository eventos,
            VentaPorcinoRepository ventas,
            RegistroPesoRepository pesadas,
            MuerteRecriaRepository muertes,
            ConsumoDiarioAutomaticoRepository consumos) {
        this.recrias = recrias;
        this.eventos = eventos;
        this.ventas = ventas;
        this.pesadas = pesadas;
        this.muertes = muertes;
        this.consumos = consumos;
    }

    @Override
    public Optional<Recria> recriaPorIdYEmpresa(Long id, Empresa empresa) {
        return recrias.findByIdAndEmpresa(id, empresa);
    }

    @Override
    public List<Recria> recriasActivasPorLote(Long idLote) {
        return recrias.findByLoteIdAndActivoTrue(idLote);
    }

    @Override
    public List<EventoSanitario> eventosPorEmpresaYEntidad(
            Empresa empresa, EventoSanitario.TipoEntidad tipo, Long idEntidad) {
        return eventos.findByEmpresaYEntidadConTipo(empresa, tipo, idEntidad);
    }

    @Override
    public Optional<VentaPorcino> ventaPorId(Long id) {
        return ventas.findById(id);
    }

    @Override
    public List<RegistroPeso> pesadasPorRecria(Recria recria) {
        return pesadas.findByRecriaOrderByFechaPesajeDesc(recria);
    }

    @Override
    public List<MuerteRecria> muertesActivasPorRecria(Recria recria) {
        return muertes.findByRecriaAndActivoTrue(recria);
    }

    @Override
    public List<ConsumoDiarioAutomatico> consumosPorRecria(Recria recria) {
        return consumos.findByRecria(recria);
    }
}
