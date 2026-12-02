package com.agrocloud.porcinos.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.porcinos.domain.RecetaAlimentacionPorEtapa;
import com.agrocloud.porcinos.infrastructure.RecetaAlimentacionPorEtapaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorRecetasPorEtapaTest {

    @Mock
    private RecetaAlimentacionPorEtapaRepository repositorio;

    @InjectMocks
    private AdaptadorRecetasPorEtapa adaptador;

    @Test
    void activas_delegaLaMismaConsulta() {
        Empresa empresa = new Empresa();
        RecetaAlimentacionPorEtapa receta = new RecetaAlimentacionPorEtapa();
        when(repositorio.findByEmpresaAndEtapaAndActivoTrue(empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion.GESTACION))
                .thenReturn(List.of(receta));

        assertSame(receta, adaptador.activas(empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion.GESTACION).get(0));
    }

    @Test
    void porDefectoActiva_sinFila_esVacio() {
        Empresa empresa = new Empresa();
        when(repositorio.findByEmpresaAndEtapaAndEsPorDefectoTrueAndActivoTrue(
                empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion.GESTACION))
                .thenReturn(Optional.empty());

        assertTrue(adaptador.porDefectoActiva(empresa, RecetaAlimentacionPorEtapa.EtapaAlimentacion.GESTACION).isEmpty());
    }

    @Test
    void guardar_devuelveLoPersistido() {
        RecetaAlimentacionPorEtapa receta = new RecetaAlimentacionPorEtapa();
        RecetaAlimentacionPorEtapa guardada = new RecetaAlimentacionPorEtapa();
        when(repositorio.save(receta)).thenReturn(guardada);

        assertSame(guardada, adaptador.guardar(receta));
        verify(repositorio).save(receta);
    }
}
