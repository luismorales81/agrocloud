package com.agrocloud.feedlot.service;

import com.agrocloud.feedlot.model.dto.FeedlotCloseoutRespuesta;
import com.agrocloud.feedlot.model.entity.FeedlotConsumo;
import com.agrocloud.feedlot.model.entity.FeedlotEventoSanitario;
import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.model.entity.FeedlotMuerte;
import com.agrocloud.feedlot.model.entity.FeedlotPesada;
import com.agrocloud.feedlot.model.entity.FeedlotVenta;
import com.agrocloud.feedlot.repository.FeedlotConsumoRepository;
import com.agrocloud.feedlot.repository.FeedlotEventoSanitarioRepository;
import com.agrocloud.feedlot.repository.FeedlotLoteRepository;
import com.agrocloud.feedlot.repository.FeedlotMuerteRepository;
import com.agrocloud.feedlot.repository.FeedlotPesadaRepository;
import com.agrocloud.feedlot.repository.FeedlotVentaRepository;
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
class AdaptadorConsultaFeedlotTrazabilidadTest {

    @Mock private FeedlotLoteRepository lotes;
    @Mock private FeedlotPesadaRepository pesadas;
    @Mock private FeedlotConsumoRepository consumos;
    @Mock private FeedlotMuerteRepository muertes;
    @Mock private FeedlotEventoSanitarioRepository sanidad;
    @Mock private FeedlotVentaRepository ventas;
    @Mock private ServicioFeedlotCloseout servicioCloseout;
    @InjectMocks private AdaptadorConsultaFeedlotTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        FeedlotLote lote = mock(FeedlotLote.class);
        FeedlotPesada pesada = mock(FeedlotPesada.class);
        FeedlotConsumo consumo = mock(FeedlotConsumo.class);
        FeedlotMuerte muerte = mock(FeedlotMuerte.class);
        FeedlotEventoSanitario evento = mock(FeedlotEventoSanitario.class);
        FeedlotVenta venta = mock(FeedlotVenta.class);
        FeedlotCloseoutRespuesta closeout = mock(FeedlotCloseoutRespuesta.class);
        when(lotes.buscarPorIdYEmpresaId(1L, 2L)).thenReturn(Optional.of(lote));
        when(pesadas.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(pesada));
        when(consumos.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(consumo));
        when(muertes.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(muerte));
        when(sanidad.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(evento));
        when(ventas.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(venta));
        when(servicioCloseout.construirCloseout(lote, 2L)).thenReturn(closeout);

        assertSame(lote, adaptador.lotePorIdYEmpresa(1L, 2L).orElseThrow());
        assertSame(pesada, adaptador.pesadasPorLote(1L, 2L).get(0));
        assertSame(consumo, adaptador.consumosPorLote(1L, 2L).get(0));
        assertSame(muerte, adaptador.muertesPorLote(1L, 2L).get(0));
        assertSame(evento, adaptador.sanidadPorLote(1L, 2L).get(0));
        assertSame(venta, adaptador.ventasPorLote(1L, 2L).get(0));
        assertSame(closeout, adaptador.closeout(lote, 2L));
    }
}
