package com.agrocloud.core.inventory.application;

import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.core.inventory.infrastructure.ComponenteInsumoCompuestoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaComponentesRecetaTest {

    @Mock
    private ComponenteInsumoCompuestoRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaComponentesReceta adaptador;

    @Test
    void deReceta_devuelveLosIngredientesDelRepositorio() {
        InsumoCompuesto receta = new InsumoCompuesto();
        ComponenteInsumoCompuesto componente = new ComponenteInsumoCompuesto();
        when(repositorio.findByInsumoCompuesto(receta)).thenReturn(List.of(componente));

        assertSame(componente, adaptador.deReceta(receta).get(0));
    }
}
