package com.agrocloud.avicola.crianza.application;

import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.enums.AvicolaModuloOrigen;
import com.agrocloud.avicola.crianza.repository.AvicolaLoteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaMuerteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaPesadaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaCrianzaChatTest {

    @Mock
    private AvicolaLoteRepository lotes;
    @Mock
    private AvicolaMuerteRepository muertes;
    @Mock
    private AvicolaPesadaRepository pesadas;
    @InjectMocks
    private AdaptadorConsultaCrianzaChat adaptador;

    @Test
    void lotesPorEmpresaYModulo_delegaLaMismaConsulta() {
        AvicolaLote lote = mock(AvicolaLote.class);
        when(lotes.listarPorEmpresaIdYModulo(4L, AvicolaModuloOrigen.AVICOLA_CRIANZA)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesPorEmpresaYModulo(4L, AvicolaModuloOrigen.AVICOLA_CRIANZA).get(0));
    }
}
