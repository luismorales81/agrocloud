package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.AplicacionAgroquimica;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.AplicacionAgroquimicaRepository;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaCultivosTrazabilidadTest {

    @Mock private HistorialCosechaRepository cosechas;
    @Mock private PlotRepository lotes;
    @Mock private LaborRepository labores;
    @Mock private LaborInsumoRepository insumos;
    @Mock private AplicacionAgroquimicaRepository aplicaciones;
    @InjectMocks private AdaptadorConsultaCultivosTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        HistorialCosecha cosecha = mock(HistorialCosecha.class);
        Plot lote = mock(Plot.class);
        Labor labor = mock(Labor.class);
        LaborInsumo insumo = mock(LaborInsumo.class);
        AplicacionAgroquimica aplicacion = mock(AplicacionAgroquimica.class);
        List<Long> ids = List.of(3L);
        when(cosechas.findByIdConLoteCampoEmpresa(1L)).thenReturn(Optional.of(cosecha));
        when(lotes.findByIdConCampoYEmpresa(2L)).thenReturn(Optional.of(lote));
        when(lotes.findById(2L)).thenReturn(Optional.of(lote));
        when(labores.findByLoteIdAndActivoTrue(2L)).thenReturn(List.of(labor));
        when(insumos.findByLaborIdInWithInsumo(ids)).thenReturn(List.of(insumo));
        when(aplicaciones.findActivasByLaborIdIn(ids)).thenReturn(List.of(aplicacion));

        assertSame(cosecha, adaptador.cosechaPorIdConLoteCampoEmpresa(1L).orElseThrow());
        assertSame(lote, adaptador.lotePorIdConCampoYEmpresa(2L).orElseThrow());
        assertSame(lote, adaptador.lotePorId(2L).orElseThrow());
        assertSame(labor, adaptador.laboresActivasPorLote(2L).get(0));
        assertSame(insumo, adaptador.insumosPorLabores(ids).get(0));
        assertSame(aplicacion, adaptador.aplicacionesActivasPorLabores(ids).get(0));
    }
}
