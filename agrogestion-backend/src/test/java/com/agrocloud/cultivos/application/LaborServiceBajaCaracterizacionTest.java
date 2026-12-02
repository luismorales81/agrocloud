package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.model.enums.RolEmpresa;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija la baja de una labor: cancelación de la planificada, anulación formal y baja física.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceBajaCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private LaborInsumoRepository laborInsumoRepository;

    @Mock
    private InventarioService inventarioService;

    @Mock
    private LaborQueryService laborQueryService;

    @Mock
    private EstadoLoteUpdater estadoLoteUpdater;

    @Mock
    private PlotRepository plotRepository;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarBaja() {
        ReflectionTestUtils.setField(servicio, "bajaLabor", new BajaLabor(
                laborRepository, laborInsumoRepository, inventarioService, laborQueryService,
                estadoLoteUpdater, plotRepository));
    }

    @Test
    void laborInexistenteNoSeElimina() {
        when(laborRepository.findById(4L)).thenReturn(Optional.empty());

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.eliminarLabor(4L, usuario()));

        assertEquals("Labor no encontrada con ID: 4", error.getMessage());
    }

    @Test
    void laborYaEliminadaNoSeVuelveABorrar() {
        Labor labor = laborActiva();
        labor.setActivo(false);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.eliminarLabor(4L, usuario()));

        assertEquals("La labor ya está eliminada", error.getMessage());
    }

    @Test
    void sinAccesoAlLoteNoElimina() {
        Labor labor = laborActiva();
        labor.setLote(lote());
        User usuario = usuario();
        when(usuario.getEmail()).thenReturn("ana@campo.test");
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)).thenReturn(false);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.eliminarLabor(4L, usuario));

        assertEquals("No tiene permisos para eliminar esta labor. Usuario: ana@campo.test, Lote: 9", error.getMessage());
    }

    @Test
    void operarioNoEliminaLaborAjena() {
        Labor labor = laborActiva();
        labor.setResponsable("Otro Campo");
        User usuario = usuario();
        when(usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)).thenReturn(true);
        when(usuario.getFirstName()).thenReturn("Ana");
        when(usuario.getLastName()).thenReturn("Campo");
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.eliminarLabor(4L, usuario));

        assertEquals("Los operarios solo pueden eliminar sus propias labores", error.getMessage());
    }

    @Test
    void planificadaCancelaYReponeElStock() {
        Labor labor = laborActiva();
        labor.setLote(lote());
        User usuario = usuario();
        when(usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)).thenReturn(false);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)).thenReturn(true);
        LaborInsumo insumo = mock(LaborInsumo.class);
        when(laborInsumoRepository.findByLaborId(4L)).thenReturn(List.of(insumo));

        servicio.eliminarLabor(4L, usuario);

        verify(inventarioService).restaurarInventarioLabor(eq(List.of(insumo)), eq(usuario), eq("Cancelación de labor planificada"));
        assertEquals(Labor.EstadoLabor.CANCELADA, labor.getEstado());
        assertFalse(labor.getActivo());
        verify(laborRepository).save(labor);
        verify(estadoLoteUpdater).recalcularEstado(9L);
    }

    @Test
    void completadaPideAnulacionFormal() {
        Labor labor = laborActiva();
        labor.setEstado(Labor.EstadoLabor.COMPLETADA);
        User usuario = usuario();
        when(usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)).thenReturn(false);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.eliminarLabor(4L, usuario));

        assertEquals(
                "Esta labor está COMPLETADA y requiere anulación formal. Use el proceso de anulación con justificación (solo ADMINISTRADOR).",
                error.getMessage());
        verify(inventarioService, never()).restaurarInventarioLabor(any(), any(), any());
    }

    @Test
    void canceladaSoloSeDesactiva() {
        Labor labor = laborActiva();
        labor.setEstado(Labor.EstadoLabor.CANCELADA);
        labor.setLote(lote());
        User usuario = usuario();
        when(usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)).thenReturn(false);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)).thenReturn(true);

        servicio.eliminarLabor(4L, usuario);

        assertEquals(Labor.EstadoLabor.CANCELADA, labor.getEstado());
        assertFalse(labor.getActivo());
        verify(inventarioService, never()).restaurarInventarioLabor(any(), any(), any());
        verify(estadoLoteUpdater).recalcularEstado(9L);
    }

    @Test
    void bajaLogicaRechazaUnaLaborQueNoEstaCanceladaNiAnulada() {
        Labor labor = laborActiva();
        labor.setLote(lote());
        User usuario = usuario();
        when(usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)).thenReturn(false);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of(lote()));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.deleteLabor(4L, usuario));

        assertEquals("Cannot deactivate labor unless it is CANCELADA or ANULADA", error.getMessage());
    }

    @Test
    void bajaFisicaSoloLaHaceUnAdministrador() {
        User usuario = usuario();
        when(usuario.isAdmin()).thenReturn(false);

        assertFalse(servicio.deleteLaborFisicamente(4L, usuario));
        verify(laborRepository, never()).delete(any(Labor.class));
    }

    @Test
    void administradorBorraLaLaborYRecalculaElLote() {
        Labor labor = laborActiva();
        labor.setLote(lote());
        User usuario = usuario();
        when(usuario.isAdmin()).thenReturn(true);
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));

        assertTrue(servicio.deleteLaborFisicamente(4L, usuario));

        verify(laborRepository).delete(labor);
        verify(estadoLoteUpdater).recalcularEstado(9L);
    }

    private Labor laborActiva() {
        Labor labor = new Labor();
        labor.setId(4L);
        labor.setActivo(true);
        labor.setEstado(Labor.EstadoLabor.PLANIFICADA);
        return labor;
    }

    private Plot lote() {
        Plot lote = new Plot();
        lote.setId(9L);
        return lote;
    }

    private User usuario() {
        return mock(User.class);
    }
}
