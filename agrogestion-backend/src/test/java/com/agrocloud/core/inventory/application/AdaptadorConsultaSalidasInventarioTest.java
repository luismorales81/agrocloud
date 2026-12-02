package com.agrocloud.core.inventory.application;

import com.agrocloud.core.inventory.domain.MovimientoInventario;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaSalidasInventarioTest {

    @Mock
    private MovimientoInventarioRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaSalidasInventario adaptador;

    @Test
    void salidasPorOrigenYReferencias_delegaLaMismaConsulta() {
        MovimientoInventario movimiento = new MovimientoInventario();
        List<Long> referencias = List.of(8L, 9L);
        when(repositorio.listarSalidasPorOrigenYReferencias("PORCINOS", referencias))
                .thenReturn(List.of(movimiento));

        assertSame(movimiento, adaptador.salidasPorOrigenYReferencias("PORCINOS", referencias).get(0));
    }
}
