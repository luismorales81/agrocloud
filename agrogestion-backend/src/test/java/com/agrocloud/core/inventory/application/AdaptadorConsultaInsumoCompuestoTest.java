package com.agrocloud.core.inventory.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.core.inventory.infrastructure.InsumoCompuestoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaInsumoCompuestoTest {

    @Mock
    private InsumoCompuestoRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaInsumoCompuesto adaptador;

    @Test
    void porId_delegaLaMismaConsulta() {
        InsumoCompuesto insumo = new InsumoCompuesto();
        when(repositorio.findById(7L)).thenReturn(Optional.of(insumo));

        assertSame(insumo, adaptador.porId(7L).orElseThrow());
    }

    @Test
    void activoPorEmpresaYNombre_delegaLaMismaConsulta() {
        Empresa empresa = new Empresa();
        when(repositorio.findFirstByEmpresaAndNombreIgnoreCaseAndActivoTrue(empresa, "Maiz"))
                .thenReturn(Optional.empty());

        assertTrue(adaptador.activoPorEmpresaYNombre(empresa, "Maiz").isEmpty());
    }
}
