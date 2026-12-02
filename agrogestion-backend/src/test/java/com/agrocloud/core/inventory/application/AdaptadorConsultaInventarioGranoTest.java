package com.agrocloud.core.inventory.application;

import com.agrocloud.core.inventory.domain.InventarioGrano;
import com.agrocloud.core.inventory.infrastructure.InventarioGranoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaInventarioGranoTest {

    @Mock
    private InventarioGranoRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaInventarioGrano adaptador;

    @Test
    void porCultivoMasReciente_delegaLaMismaConsulta() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.findByCultivoIdOrderByFechaIngresoDesc(4L)).thenReturn(List.of(inventario));

        assertSame(inventario, adaptador.porCultivoMasReciente(4L).get(0));
    }

    @Test
    void porId_delegaLaMismaConsulta() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.findById(8L)).thenReturn(Optional.of(inventario));

        assertSame(inventario, adaptador.porId(8L).orElseThrow());
    }

    @Test
    void porCosecha_delegaLaMismaConsulta() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.findByCosechaId(3L)).thenReturn(Optional.of(inventario));

        assertSame(inventario, adaptador.porCosecha(3L).orElseThrow());
    }

    @Test
    void porUsuarioMasReciente_delegaLaMismaConsulta() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.findByUsuarioIdOrderByFechaIngresoDesc(2L)).thenReturn(List.of(inventario));

        assertSame(inventario, adaptador.porUsuarioMasReciente(2L).get(0));
    }

    @Test
    void porUsuarioYEstadoMasReciente_delegaLaMismaConsulta() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.findByUsuarioIdAndEstadoOrderByFechaIngresoDesc(2L, "DISPONIBLE"))
                .thenReturn(List.of(inventario));

        assertSame(inventario, adaptador.porUsuarioYEstadoMasReciente(2L, "DISPONIBLE").get(0));
    }

    @Test
    void guardar_delegaSave() {
        InventarioGrano inventario = new InventarioGrano();
        when(repositorio.save(inventario)).thenReturn(inventario);

        assertSame(inventario, adaptador.guardar(inventario));
    }
}
