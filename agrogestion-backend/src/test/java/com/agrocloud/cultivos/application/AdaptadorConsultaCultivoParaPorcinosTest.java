package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaCultivoParaPorcinosTest {

    @Mock
    private CultivoRepository repositorioCultivo;

    @InjectMocks
    private AdaptadorConsultaCultivoParaPorcinos adaptador;

    @Test
    void obtenerNombre_idNulo_noConsultaElRepositorio() {
        assertTrue(adaptador.obtenerNombre(null).isEmpty());
        verify(repositorioCultivo, never()).findById(null);
    }

    @Test
    void obtenerNombre_cultivoExistente_devuelveElNombre() {
        Cultivo cultivo = new Cultivo();
        cultivo.setNombre("Maíz");
        when(repositorioCultivo.findById(8L)).thenReturn(Optional.of(cultivo));

        assertEquals(Optional.of("Maíz"), adaptador.obtenerNombre(8L));
    }

    @Test
    void obtenerNombre_cultivoAusente_devuelveVacio() {
        when(repositorioCultivo.findById(8L)).thenReturn(Optional.empty());

        assertTrue(adaptador.obtenerNombre(8L).isEmpty());
    }

    @Test
    void existe_idNulo_esFalso() {
        assertFalse(adaptador.existe(null));
        verify(repositorioCultivo, never()).existsById(null);
    }

    @Test
    void existe_delegaEnElRepositorio() {
        when(repositorioCultivo.existsById(8L)).thenReturn(true);

        assertTrue(adaptador.existe(8L));
    }

    @Test
    void precioPorTonelada_devuelveElPrecioDelCultivo() {
        Cultivo cultivo = new Cultivo();
        cultivo.setPrecioPorTonelada(new BigDecimal("180000.00"));
        when(repositorioCultivo.findById(8L)).thenReturn(Optional.of(cultivo));

        assertEquals(new BigDecimal("180000.00"), adaptador.precioPorTonelada(8L).orElseThrow());
    }

    @Test
    void precioPorTonelada_idNulo_noConsultaElRepositorio() {
        assertTrue(adaptador.precioPorTonelada(null).isEmpty());
        verify(repositorioCultivo, never()).findById(null);
    }
}
