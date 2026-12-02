package com.agrocloud.feedlot.service;

import com.agrocloud.feedlot.model.entity.FeedlotLote;
import com.agrocloud.feedlot.repository.FeedlotConsumoRepository;
import com.agrocloud.feedlot.repository.FeedlotLoteRepository;
import com.agrocloud.feedlot.repository.FeedlotPesadaRepository;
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
class AdaptadorConsultaFeedlotChatTest {

    @Mock
    private FeedlotLoteRepository lotes;
    @Mock
    private FeedlotConsumoRepository consumos;
    @Mock
    private FeedlotPesadaRepository pesadas;
    @InjectMocks
    private AdaptadorConsultaFeedlotChat adaptador;

    @Test
    void lotesPorEmpresaYCampana_delegaLaMismaConsulta() {
        FeedlotLote lote = mock(FeedlotLote.class);
        when(lotes.listarPorEmpresaIdYCampanaId(1L, 2L)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesPorEmpresaYCampana(1L, 2L).get(0));
    }
}
