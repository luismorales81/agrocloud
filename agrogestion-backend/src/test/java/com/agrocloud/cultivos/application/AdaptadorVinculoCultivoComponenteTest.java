package com.agrocloud.cultivos.application;

import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorVinculoCultivoComponenteTest {

    @Mock
    private CultivoRepository repositorioCultivos;

    @InjectMocks
    private AdaptadorVinculoCultivoComponente adaptador;

    @Test
    void reemplazarPorPersistidoSiExiste_cultivoExistente_loAsigna() {
        Cultivo persistido = new Cultivo();
        persistido.setId(4L);
        persistido.setNombre("Maíz");
        when(repositorioCultivos.findById(4L)).thenReturn(Optional.of(persistido));
        ComponenteInsumoCompuesto componente = new ComponenteInsumoCompuesto();
        Cultivo referencia = new Cultivo();
        referencia.setId(4L);
        componente.setCultivo(referencia);

        adaptador.reemplazarPorPersistidoSiExiste(componente, 4L);

        assertSame(persistido, componente.getCultivo());
        verify(repositorioCultivos).findById(4L);
    }

    @Test
    void reemplazarPorPersistidoSiExiste_cultivoAusente_conservaLaReferencia() {
        when(repositorioCultivos.findById(4L)).thenReturn(Optional.empty());
        Cultivo referencia = new Cultivo();
        referencia.setId(4L);
        ComponenteInsumoCompuesto componente = new ComponenteInsumoCompuesto();
        componente.setCultivo(referencia);

        adaptador.reemplazarPorPersistidoSiExiste(componente, 4L);

        assertEquals(4L, componente.getCultivo().getId());
        assertSame(referencia, componente.getCultivo());
    }
}
