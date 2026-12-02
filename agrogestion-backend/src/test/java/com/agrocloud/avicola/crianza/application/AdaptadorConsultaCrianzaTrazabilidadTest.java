package com.agrocloud.avicola.crianza.application;

import com.agrocloud.avicola.crianza.model.entity.AvicolaConsumo;
import com.agrocloud.avicola.crianza.model.entity.AvicolaEventoSanitario;
import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.entity.AvicolaMuerte;
import com.agrocloud.avicola.crianza.model.entity.AvicolaPesada;
import com.agrocloud.avicola.crianza.model.entity.AvicolaVenta;
import com.agrocloud.avicola.crianza.repository.AvicolaConsumoRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaEventoSanitarioRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaLoteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaMuerteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaPesadaRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaVentaRepository;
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
class AdaptadorConsultaCrianzaTrazabilidadTest {

    @Mock private AvicolaLoteRepository lotes;
    @Mock private AvicolaPesadaRepository pesadas;
    @Mock private AvicolaConsumoRepository consumos;
    @Mock private AvicolaEventoSanitarioRepository sanidad;
    @Mock private AvicolaMuerteRepository muertes;
    @Mock private AvicolaVentaRepository ventas;
    @InjectMocks private AdaptadorConsultaCrianzaTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        AvicolaLote lote = mock(AvicolaLote.class);
        AvicolaPesada pesada = mock(AvicolaPesada.class);
        AvicolaConsumo consumo = mock(AvicolaConsumo.class);
        AvicolaEventoSanitario evento = mock(AvicolaEventoSanitario.class);
        AvicolaMuerte muerte = mock(AvicolaMuerte.class);
        AvicolaVenta venta = mock(AvicolaVenta.class);
        when(lotes.buscarPorIdYEmpresaId(1L, 2L)).thenReturn(Optional.of(lote));
        when(pesadas.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(pesada));
        when(consumos.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(consumo));
        when(sanidad.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(evento));
        when(muertes.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(muerte));
        when(ventas.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(venta));

        assertSame(lote, adaptador.lotePorIdYEmpresa(1L, 2L).orElseThrow());
        assertSame(pesada, adaptador.pesadasPorLote(1L, 2L).get(0));
        assertSame(consumo, adaptador.consumosPorLote(1L, 2L).get(0));
        assertSame(evento, adaptador.sanidadPorLote(1L, 2L).get(0));
        assertSame(muerte, adaptador.muertesPorLote(1L, 2L).get(0));
        assertSame(venta, adaptador.ventasPorLote(1L, 2L).get(0));
    }
}
