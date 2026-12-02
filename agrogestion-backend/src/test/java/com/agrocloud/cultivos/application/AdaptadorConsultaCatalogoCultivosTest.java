package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.HistorialCosecha;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Maquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.agrocloud.cultivos.infrastructure.HistorialCosechaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.MaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaCatalogoCultivosTest {

    @Mock
    private FieldRepository campos;

    @Mock
    private PlotRepository lotes;

    @Mock
    private LaborRepository labores;

    @Mock
    private MaquinariaRepository maquinaria;

    @Mock
    private HistorialCosechaRepository cosechas;

    @InjectMocks
    private AdaptadorConsultaCatalogoCultivos adaptador;

    @Test
    void camposActivosPorEmpresa_delegaLaMismaConsulta() {
        Field campo = new Field();
        when(campos.findByEmpresaIdAndActivoTrue(6L)).thenReturn(List.of(campo));

        assertSame(campo, adaptador.camposActivosPorEmpresa(6L).get(0));
    }

    @Test
    void lotesActivosPorEmpresa_delegaLaMismaConsulta() {
        Plot lote = new Plot();
        when(lotes.findByCampo_Empresa_IdAndActivoTrue(6L)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesActivosPorEmpresa(6L).get(0));
    }

    @Test
    void laboresActivasFiltradas_delegaLaMismaConsulta() {
        Labor labor = new Labor();
        List<Long> ids = List.of(1L, 2L);
        LocalDate desde = LocalDate.of(2026, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 31);
        when(labores.findActivasFiltradasByLoteIdIn(
                ids, 2L, Labor.EstadoLabor.PLANIFICADA, true, desde, hasta, "riego"))
                .thenReturn(List.of(labor));

        assertSame(labor, adaptador.laboresActivasFiltradas(
                ids, 2L, Labor.EstadoLabor.PLANIFICADA, true, desde, hasta, "riego").get(0));
    }

    @Test
    void maquinariaActivaPorEmpresa_delegaLaMismaConsulta() {
        Maquinaria maquina = new Maquinaria();
        when(maquinaria.findByEmpresaIdAndActivoTrue(6L)).thenReturn(List.of(maquina));

        assertSame(maquina, adaptador.maquinariaActivaPorEmpresa(6L).get(0));
    }

    @Test
    void lotesAccesiblesActivos_delegaLaMismaConsulta() {
        User usuario = new User();
        Plot lote = new Plot();
        when(lotes.findAccessibleByUserAndActivoTrue(usuario)).thenReturn(List.of(lote));

        assertSame(lote, adaptador.lotesAccesiblesActivos(usuario).get(0));
    }

    @Test
    void laboresPorLoteMasReciente_delegaLaMismaConsulta() {
        Labor labor = new Labor();
        when(labores.findByLoteIdOrderByFechaInicioDesc(4L)).thenReturn(List.of(labor));

        assertSame(labor, adaptador.laboresPorLoteMasReciente(4L).get(0));
    }

    @Test
    void laboresPorLoteYTipoMasReciente_delegaLaMismaConsulta() {
        Plot lote = new Plot();
        Labor labor = new Labor();
        when(labores.findByLoteAndTipoLaborOrderByFechaInicioDesc(lote, Labor.TipoLabor.SIEMBRA))
                .thenReturn(List.of(labor));

        assertSame(labor, adaptador.laboresPorLoteYTipoMasReciente(lote, Labor.TipoLabor.SIEMBRA).get(0));
    }

    @Test
    void cosechasAccesibles_delegaLaMismaConsulta() {
        User usuario = new User();
        HistorialCosecha cosecha = new HistorialCosecha();
        when(cosechas.findAccessibleByUserConLoteYCultivo(usuario)).thenReturn(List.of(cosecha));

        assertSame(cosecha, adaptador.cosechasAccesibles(usuario).get(0));
    }
}
