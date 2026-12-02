package com.agrocloud.porcinos.application;

import com.agrocloud.porcinos.model.entity.PorcinosLote;
import com.agrocloud.porcinos.repository.PorcinosConsumoRepository;
import com.agrocloud.porcinos.repository.PorcinosEventoSanitarioRepository;
import com.agrocloud.porcinos.repository.PorcinosLoteRepository;
import com.agrocloud.porcinos.repository.PorcinosPesadaRepository;
import com.agrocloud.porcinos.repository.PorcinosVentaRepository;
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
class AdaptadorConsultaPorcinosChatTest {

    @Mock
    private PorcinosLoteRepository lotes;
    @Mock
    private PorcinosConsumoRepository consumos;
    @Mock
    private PorcinosEventoSanitarioRepository eventos;
    @Mock
    private PorcinosVentaRepository ventas;
    @Mock
    private PorcinosPesadaRepository pesadas;
    @InjectMocks
    private AdaptadorConsultaPorcinosChat adaptador;

    @Test
    void lotesPorEmpresaYCampana_delegaLaMismaConsulta() {
        PorcinosLote lote = mock(PorcinosLote.class);
        when(lotes.listarPorEmpresaIdYCampanaId(1L, 2L)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesPorEmpresaYCampana(1L, 2L).get(0));
    }
}
