package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.infrastructure.CultivoRepository;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaConteosCultivosTest {

    @Mock
    private FieldRepository repositorioCampos;
    @Mock
    private PlotRepository repositorioLotes;
    @Mock
    private CultivoRepository repositorioCultivos;
    @Mock
    private MaquinariaRepository repositorioMaquinaria;
    @Mock
    private LaborRepository repositorioLabores;
    @Mock
    private HistorialCosechaRepository repositorioCosechas;

    @InjectMocks
    private AdaptadorConsultaConteosCultivos adaptador;

    @Test
    void contarCamposActivos_listaNula_esCero() {
        when(repositorioCampos.findByUserIdAndActivoTrue(4L)).thenReturn(null);

        assertEquals(0, adaptador.contarCamposActivos(4L));
    }

    @Test
    void contarLotes_usaElTamanoDeLaListaCompleta() {
        when(repositorioLotes.findByUserId(4L)).thenReturn(List.of());

        assertEquals(0, adaptador.contarLotes(4L));
    }

    @Test
    void contarCultivos_delegaElConteo() {
        when(repositorioCultivos.countByUsuarioId(4L)).thenReturn(3L);

        assertEquals(3, adaptador.contarCultivos(4L));
    }

    @Test
    void contarMaquinariaListada_cuentaCadaElemento() {
        when(repositorioMaquinaria.findByUserId(4L)).thenReturn(java.util.Arrays.asList(null, null));

        assertEquals(2, adaptador.contarMaquinariaListada(4L));
    }

    @Test
    void contarLaboresTotales_delegaElConteoGlobal() {
        when(repositorioLabores.count()).thenReturn(11L);

        assertEquals(11, adaptador.contarLaboresTotales());
    }
}
