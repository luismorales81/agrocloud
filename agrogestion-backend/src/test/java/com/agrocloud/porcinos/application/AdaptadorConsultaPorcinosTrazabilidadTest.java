package com.agrocloud.porcinos.application;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaPorcinosTrazabilidadTest {

    @Mock private RecriaRepository recrias;
    @Mock private EventoSanitarioRepository eventos;
    @Mock private VentaPorcinoRepository ventas;
    @Mock private RegistroPesoRepository pesadas;
    @Mock private MuerteRecriaRepository muertes;
    @Mock private ConsumoDiarioAutomaticoRepository consumos;
    @InjectMocks private AdaptadorConsultaPorcinosTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        Empresa empresa = mock(Empresa.class);
        Recria recria = mock(Recria.class);
        EventoSanitario evento = mock(EventoSanitario.class);
        VentaPorcino venta = mock(VentaPorcino.class);
        RegistroPeso peso = mock(RegistroPeso.class);
        MuerteRecria muerte = mock(MuerteRecria.class);
        ConsumoDiarioAutomatico consumo = mock(ConsumoDiarioAutomatico.class);
        when(recrias.findByIdAndEmpresa(1L, empresa)).thenReturn(Optional.of(recria));
        when(recrias.findByLoteIdAndActivoTrue(2L)).thenReturn(List.of(recria));
        when(eventos.findByEmpresaYEntidadConTipo(empresa, EventoSanitario.TipoEntidad.LOTE, 1L))
                .thenReturn(List.of(evento));
        when(ventas.findById(4L)).thenReturn(Optional.of(venta));
        when(pesadas.findByRecriaOrderByFechaPesajeDesc(recria)).thenReturn(List.of(peso));
        when(muertes.findByRecriaAndActivoTrue(recria)).thenReturn(List.of(muerte));
        when(consumos.findByRecria(recria)).thenReturn(List.of(consumo));

        assertSame(recria, adaptador.recriaPorIdYEmpresa(1L, empresa).orElseThrow());
        assertSame(recria, adaptador.recriasActivasPorLote(2L).get(0));
        assertSame(evento, adaptador.eventosPorEmpresaYEntidad(
                empresa, EventoSanitario.TipoEntidad.LOTE, 1L).get(0));
        assertSame(venta, adaptador.ventaPorId(4L).orElseThrow());
        assertSame(peso, adaptador.pesadasPorRecria(recria).get(0));
        assertSame(muerte, adaptador.muertesActivasPorRecria(recria).get(0));
        assertSame(consumo, adaptador.consumosPorRecria(recria).get(0));
    }
}
