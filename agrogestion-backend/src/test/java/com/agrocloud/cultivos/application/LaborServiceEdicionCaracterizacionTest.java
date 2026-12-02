package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.dto.ActualizarLaborParcialRequest;
import com.agrocloud.dto.CrearLaborRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija la reposición de stock y el alias REALIZADA de la edición.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceEdicionCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private LaborInsumoRepository laborInsumoRepository;

    @Mock
    private LaborMaquinariaRepository laborMaquinariaRepository;

    @Mock
    private LaborManoObraRepository laborManoObraRepository;

    @Mock
    private InventarioService inventarioService;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarEdicion() {
        SolapamientoLabor solapamiento = new SolapamientoLabor(laborRepository);
        ReflectionTestUtils.setField(servicio, "solapamientoLabor", solapamiento);
        ReflectionTestUtils.setField(servicio, "edicionLabor", new EdicionLabor(
                laborRepository, null, laborInsumoRepository, laborMaquinariaRepository, laborManoObraRepository,
                null, inventarioService, null, null, null, null, solapamiento));
    }

    @Test
    void laborEliminadaNoSeActualiza() {
        Labor labor = laborActiva();
        labor.setActivo(false);
        when(laborRepository.findById(3L)).thenReturn(Optional.of(labor));
        CrearLaborRequest pedido = new CrearLaborRequest();

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.actualizarLaborDesdeRequest(3L, pedido, usuario()));

        assertEquals("No se puede actualizar una labor eliminada", error.getMessage());
    }

    @Test
    void reponeElStockAnteriorYBorraLasLineas() {
        Labor labor = laborActiva();
        when(laborRepository.findById(3L)).thenReturn(Optional.of(labor));
        LaborInsumo anterior = org.mockito.Mockito.mock(LaborInsumo.class);
        when(laborInsumoRepository.findByLaborId(3L)).thenReturn(List.of(anterior), List.of());
        when(laborMaquinariaRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        User usuario = usuario();
        CrearLaborRequest pedido = new CrearLaborRequest();

        servicio.actualizarLaborDesdeRequest(3L, pedido, usuario);

        verify(inventarioService).restaurarInventarioLabor(eq(List.of(anterior)), eq(usuario), eq("Edición de labor"));
        verify(laborInsumoRepository).deleteByLaborId(3L);
        verify(laborMaquinariaRepository).deleteByLabor(labor);
        verify(laborManoObraRepository).deleteByLabor(labor);
    }

    @Test
    void realizadaSignificaCompletada() {
        Labor labor = laborActiva();
        labor.setEstado(Labor.EstadoLabor.PLANIFICADA);
        labor.setFechaInicio(LocalDate.of(2026, 5, 1));
        when(laborRepository.findById(3L)).thenReturn(Optional.of(labor));
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        ActualizarLaborParcialRequest pedido = new ActualizarLaborParcialRequest();
        pedido.setEstado("realizada");

        Labor guardada = servicio.actualizarParcialLabor(3L, pedido, usuario());

        assertEquals(Labor.EstadoLabor.COMPLETADA, guardada.getEstado());
        assertNotNull(guardada.getFechaRealizacion());
    }

    private Labor laborActiva() {
        Labor labor = new Labor();
        labor.setId(3L);
        labor.setActivo(true);
        labor.setEstado(Labor.EstadoLabor.PLANIFICADA);
        labor.setTipoLabor(Labor.TipoLabor.RIEGO);
        return labor;
    }

    private User usuario() {
        User usuario = new User();
        usuario.setId(7L);
        return usuario;
    }
}
