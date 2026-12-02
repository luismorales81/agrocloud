package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija el alta de maquinaria y mano de obra sobre una labor ya creada.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceRecursosCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private LaborMaquinariaRepository laborMaquinariaRepository;

    @Mock
    private LaborManoObraRepository laborManoObraRepository;

    @Mock
    private PlotRepository plotRepository;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarRecursos() {
        ReflectionTestUtils.setField(servicio, "recursosLabor", new RecursosLabor(
                laborRepository, laborMaquinariaRepository, laborManoObraRepository, plotRepository));
    }

    @Test
    void maquinariaSinLaborNoSeGuarda() {
        when(laborRepository.findById(4L)).thenReturn(Optional.empty());

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.agregarMaquinaria(4L, new LaborMaquinaria(), usuario()));

        assertEquals("Labor no encontrada", error.getMessage());
    }

    @Test
    void maquinariaSinAccesoAlLoteNoSeGuarda() {
        Labor labor = laborConLote(9L);
        User usuario = usuario();
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of(lote(8L)));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.agregarMaquinaria(4L, new LaborMaquinaria(), usuario));

        assertEquals("No tiene acceso a esta labor", error.getMessage());
    }

    @Test
    void maquinariaSeAsociaALaLaborYSeGuarda() {
        Labor labor = laborConLote(9L);
        User usuario = usuario();
        LaborMaquinaria maquinaria = new LaborMaquinaria();
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of(lote(9L)));
        when(laborMaquinariaRepository.save(maquinaria)).thenReturn(maquinaria);

        LaborMaquinaria guardada = servicio.agregarMaquinaria(4L, maquinaria, usuario);

        assertSame(labor, guardada.getLabor());
        verify(laborMaquinariaRepository).save(maquinaria);
    }

    @Test
    void manoDeObraSinAccesoAlLoteNoSeGuarda() {
        Labor labor = laborConLote(9L);
        User usuario = usuario();
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of());

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.agregarManoObra(4L, new LaborManoObra(), usuario));

        assertEquals("No tiene acceso a esta labor", error.getMessage());
    }

    @Test
    void manoDeObraSeAsociaALaLaborYSeGuarda() {
        Labor labor = laborConLote(9L);
        User usuario = usuario();
        LaborManoObra mano = new LaborManoObra();
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of(lote(9L)));
        when(laborManoObraRepository.save(mano)).thenReturn(mano);

        LaborManoObra guardada = servicio.agregarManoObra(4L, mano, usuario);

        assertSame(labor, guardada.getLabor());
        verify(laborManoObraRepository).save(mano);
    }

    private Labor laborConLote(Long loteId) {
        Labor labor = new Labor();
        labor.setId(4L);
        labor.setLote(lote(loteId));
        return labor;
    }

    private Plot lote(Long id) {
        Plot lote = new Plot();
        lote.setId(id);
        return lote;
    }

    private User usuario() {
        return org.mockito.Mockito.mock(User.class);
    }
}
