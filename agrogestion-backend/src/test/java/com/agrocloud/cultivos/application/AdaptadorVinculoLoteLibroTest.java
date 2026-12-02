package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorVinculoLoteLibroTest {

    @Mock
    private PlotRepository repositorioLotes;

    @InjectMocks
    private AdaptadorVinculoLoteLibro adaptador;

    @Test
    void vincularEnEgreso_loteExistente_loAsigna() {
        Plot lote = new Plot();
        lote.setId(7L);
        when(repositorioLotes.findById(7L)).thenReturn(Optional.of(lote));
        Egreso egreso = new Egreso();

        adaptador.vincularEnEgreso(egreso, 7L);

        assertEquals(7L, egreso.getLote().getId());
    }

    @Test
    void vincularEnIngreso_loteAusente_rechazaConElMismoMensaje() {
        when(repositorioLotes.findById(7L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> adaptador.vincularEnIngreso(new Ingreso(), 7L));

        assertEquals("El lote no existe", error.getMessage());
    }

    @Test
    void asignarEnEgresoSiExiste_loteAusente_noCambiaElEgreso() {
        when(repositorioLotes.findById(7L)).thenReturn(Optional.empty());
        Egreso egreso = new Egreso();

        assertFalse(adaptador.asignarEnEgresoSiExiste(egreso, 7L));
        assertEquals(null, egreso.getLote());
    }

    @Test
    void loteEsDelUsuario_otroUsuario_esFalso() {
        User dueno = new User();
        dueno.setId(3L);
        Plot lote = new Plot();
        lote.setUser(dueno);
        when(repositorioLotes.findById(7L)).thenReturn(Optional.of(lote));

        assertFalse(adaptador.loteEsDelUsuario(7L, 9L));
    }

    @Test
    void loteEsDelUsuario_mismoUsuario_esVerdadero() {
        User dueno = new User();
        dueno.setId(3L);
        Plot lote = new Plot();
        lote.setUser(dueno);
        when(repositorioLotes.findById(7L)).thenReturn(Optional.of(lote));

        assertTrue(adaptador.loteEsDelUsuario(7L, 3L));
    }
}
