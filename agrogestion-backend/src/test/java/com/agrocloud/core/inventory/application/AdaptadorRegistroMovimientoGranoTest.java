package com.agrocloud.core.inventory.application;

import com.agrocloud.core.inventory.domain.MovimientoInventarioGrano;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioGranoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorRegistroMovimientoGranoTest {

    @Mock
    private MovimientoInventarioGranoRepository repositorio;

    @InjectMocks
    private AdaptadorRegistroMovimientoGrano adaptador;

    @Test
    void guardar_delegaSave() {
        MovimientoInventarioGrano movimiento = new MovimientoInventarioGrano();
        when(repositorio.save(movimiento)).thenReturn(movimiento);

        assertSame(movimiento, adaptador.guardar(movimiento));
    }
}
