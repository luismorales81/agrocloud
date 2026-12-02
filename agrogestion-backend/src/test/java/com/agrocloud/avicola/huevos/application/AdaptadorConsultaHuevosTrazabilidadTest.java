package com.agrocloud.avicola.huevos.application;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoConsumo;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoEventoSanitario;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoProduccionDiaria;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoConsumoRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoEventoSanitarioRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoLoteRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoProduccionDiariaRepository;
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
class AdaptadorConsultaHuevosTrazabilidadTest {

    @Mock private AvicolaHuevoLoteRepository lotes;
    @Mock private AvicolaHuevoProduccionDiariaRepository produccion;
    @Mock private AvicolaHuevoConsumoRepository consumos;
    @Mock private AvicolaHuevoEventoSanitarioRepository sanidad;
    @InjectMocks private AdaptadorConsultaHuevosTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        AvicolaHuevoLote lote = mock(AvicolaHuevoLote.class);
        AvicolaHuevoProduccionDiaria dia = mock(AvicolaHuevoProduccionDiaria.class);
        AvicolaHuevoConsumo consumo = mock(AvicolaHuevoConsumo.class);
        AvicolaHuevoEventoSanitario evento = mock(AvicolaHuevoEventoSanitario.class);
        when(lotes.buscarPorIdYEmpresaId(1L, 2L)).thenReturn(Optional.of(lote));
        when(produccion.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(dia));
        when(consumos.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(consumo));
        when(sanidad.listarPorLoteIdYEmpresaId(1L, 2L)).thenReturn(List.of(evento));

        assertSame(lote, adaptador.lotePorIdYEmpresa(1L, 2L).orElseThrow());
        assertSame(dia, adaptador.produccionPorLote(1L, 2L).get(0));
        assertSame(consumo, adaptador.consumosPorLote(1L, 2L).get(0));
        assertSame(evento, adaptador.sanidadPorLote(1L, 2L).get(0));
    }
}
