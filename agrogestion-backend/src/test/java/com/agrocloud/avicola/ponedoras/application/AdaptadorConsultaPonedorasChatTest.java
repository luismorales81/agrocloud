package com.agrocloud.avicola.ponedoras.application;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasAmbienteDiarioRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasGalponRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasPosturaRepository;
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
class AdaptadorConsultaPonedorasChatTest {

    @Mock
    private AvicolaPonedorasGalponRepository galpones;
    @Mock
    private AvicolaPonedorasPosturaRepository posturas;
    @Mock
    private AvicolaPonedorasAmbienteDiarioRepository ambiente;
    @InjectMocks
    private AdaptadorConsultaPonedorasChat adaptador;

    @Test
    void galponesPorEmpresa_delegaLaMismaConsulta() {
        AvicolaPonedorasGalpon galpon = mock(AvicolaPonedorasGalpon.class);
        when(galpones.buscarPorEmpresaId(4L)).thenReturn(List.of(galpon));

        assertSame(galpon, adaptador.galponesPorEmpresa(4L).get(0));
    }
}
