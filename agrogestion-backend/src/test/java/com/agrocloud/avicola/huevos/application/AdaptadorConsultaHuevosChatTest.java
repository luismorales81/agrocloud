package com.agrocloud.avicola.huevos.application;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoLoteRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoProduccionDiariaRepository;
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
class AdaptadorConsultaHuevosChatTest {

    @Mock
    private AvicolaHuevoLoteRepository lotes;
    @Mock
    private AvicolaHuevoProduccionDiariaRepository produccion;
    @InjectMocks
    private AdaptadorConsultaHuevosChat adaptador;

    @Test
    void lotesPorEmpresa_delegaLaMismaConsulta() {
        AvicolaHuevoLote lote = mock(AvicolaHuevoLote.class);
        when(lotes.listarPorEmpresaId(4L)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesPorEmpresa(4L).get(0));
    }
}
