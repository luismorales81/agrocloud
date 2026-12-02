package com.agrocloud.core.inventory.application;

import com.agrocloud.core.inventory.domain.MovimientoInventario;
import com.agrocloud.core.inventory.infrastructure.MovimientoInventarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaMovimientosInventarioTest {

    @Mock
    private MovimientoInventarioRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaMovimientosInventario adaptador;

    @Test
    void recientesPorEmpresa_delegaLaMismaConsulta() {
        MovimientoInventario movimiento = new MovimientoInventario();
        Pageable pagina = PageRequest.of(0, 9);
        when(repositorio.findRecientesPorEmpresa(6L, pagina)).thenReturn(List.of(movimiento));

        assertSame(movimiento, adaptador.recientesPorEmpresa(6L, pagina).get(0));
    }
}
