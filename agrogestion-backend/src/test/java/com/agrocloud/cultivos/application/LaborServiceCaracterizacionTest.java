package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.security.ServicioSeguridadContexto;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.model.enums.EstadoLote;
import com.agrocloud.model.enums.RolEmpresa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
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
 * Fija el comportamiento de anulación, costos y tareas por estado
 * a través de las firmas que sigue exponiendo {@link LaborService}.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceCaracterizacionTest {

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

    @Mock
    private ServicioSeguridadContexto servicioSeguridadContexto;

    @Mock
    private EstadoLoteUpdater estadoLoteUpdater;

    @Mock
    private LaborQueryService laborQueryService;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarColaboradores() {
        ReflectionTestUtils.setField(servicio, "tareasDisponiblesLabor",
                new TareasDisponiblesLabor(null, null, null, null, null, null));
        ReflectionTestUtils.setField(servicio, "costoLabor",
                new CostoLabor(laborRepository, laborInsumoRepository, laborMaquinariaRepository, laborManoObraRepository));
        ReflectionTestUtils.setField(servicio, "anulacionLabor",
                new AnulacionLabor(laborRepository, laborInsumoRepository, inventarioService,
                        servicioSeguridadContexto, laborQueryService, estadoLoteUpdater));
    }

    @Test
    void sembradoPermiteRiegoYNoSiembra() {
        List<String> tareas = servicio.getTareasDisponiblesPorEstado(EstadoLote.SEMBRADO);

        assertTrue(tareas.contains("riego"));
        assertTrue(tareas.contains("pulverizacion"));
        assertFalse(tareas.contains("siembra"));
        assertTrue(servicio.validarTareaParaEstado(EstadoLote.LISTO_PARA_COSECHA, "cosecha"));
        assertFalse(servicio.validarTareaParaEstado(EstadoLote.LISTO_PARA_COSECHA, "arado"));
    }

    @Test
    void costoTotalSumaInsumosMaquinariaYManoDeObra() {
        when(laborRepository.findById(4L)).thenReturn(Optional.of(new Labor()));
        LaborInsumo insumo = mock(LaborInsumo.class);
        LaborMaquinaria maquinaria = mock(LaborMaquinaria.class);
        LaborManoObra mano = mock(LaborManoObra.class);
        when(insumo.getCostoTotal()).thenReturn(new BigDecimal("10.50"));
        when(maquinaria.getCosto()).thenReturn(new BigDecimal("3.25"));
        when(mano.getCostoTotal()).thenReturn(new BigDecimal("2.25"));
        when(laborInsumoRepository.findByLaborId(4L)).thenReturn(List.of(insumo));
        when(laborMaquinariaRepository.findByLaborId(4L)).thenReturn(List.of(maquinaria));
        when(laborManoObraRepository.findByLaborId(4L)).thenReturn(List.of(mano));

        assertEquals(new BigDecimal("16.00"), servicio.calcularCostoTotalLabor(4L));
        assertEquals(new BigDecimal("16.00"), servicio.calcularDesgloseCostosLabor(4L).get("costoTotal"));
    }

    @Test
    void anularSinJustificacionNoTocaLaLabor() {
        Labor labor = laborActiva();
        when(laborRepository.findById(8L)).thenReturn(Optional.of(labor));
        User usuario = usuarioJefe(9L);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.anularLabor(8L, "  ", false, usuario));

        assertEquals("La justificación es obligatoria para anular una labor", error.getMessage());
        verify(laborRepository, never()).save(any());
    }

    @Test
    void anularSinRolDeEsaEmpresaRechaza() {
        when(laborRepository.findById(8L)).thenReturn(Optional.of(laborActiva()));
        when(servicioSeguridadContexto.idEmpresaDeCabecera()).thenReturn(Optional.of(9L));
        User usuario = mock(User.class);
        when(usuario.isSuperAdmin()).thenReturn(false);
        when(usuario.esAdministradorEmpresa(9L)).thenReturn(false);
        when(usuario.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, 9L)).thenReturn(false);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.anularLabor(8L, "Granizo", false, usuario));

        assertEquals("Solo los ADMINISTRADORES y JEFE_CAMPO pueden anular labores ejecutadas", error.getMessage());
    }

    @Test
    void anularConJefeDeLaCabeceraMarcaAnuladaYRestauraInsumos() {
        Plot lote = mock(Plot.class);
        when(lote.getId()).thenReturn(3L);
        Labor labor = laborActiva();
        labor.setLote(lote);
        when(laborRepository.findById(8L)).thenReturn(Optional.of(labor));
        User usuario = usuarioJefe(9L);
        when(laborQueryService.tieneAccesoAlLote(lote, usuario)).thenReturn(true);
        LaborInsumo insumo = mock(LaborInsumo.class);
        when(laborInsumoRepository.findByLaborId(8L)).thenReturn(List.of(insumo));

        servicio.anularLabor(8L, "Granizo", true, usuario);

        ArgumentCaptor<Labor> guardada = ArgumentCaptor.forClass(Labor.class);
        verify(laborRepository).save(guardada.capture());
        assertEquals(Labor.EstadoLabor.ANULADA, guardada.getValue().getEstado());
        assertFalse(guardada.getValue().getActivo());
        assertEquals("Granizo", guardada.getValue().getMotivoAnulacion());
        verify(inventarioService).restaurarInventarioLabor(eq(List.of(insumo)), eq(usuario), eq("Anulación de labor: Granizo"));
        verify(estadoLoteUpdater).recalcularEstado(3L);
    }

    @Test
    void anularSinCabeceraUsaLaEmpresaDelUsuario() {
        when(laborRepository.findById(8L)).thenReturn(Optional.of(laborActiva()));
        when(servicioSeguridadContexto.idEmpresaDeCabecera()).thenReturn(Optional.empty());
        User usuario = mock(User.class);
        com.agrocloud.core.domain.Empresa empresa = mock(com.agrocloud.core.domain.Empresa.class);
        when(empresa.getId()).thenReturn(4L);
        when(usuario.getEmpresa()).thenReturn(empresa);
        when(usuario.isSuperAdmin()).thenReturn(false);
        when(usuario.esAdministradorEmpresa(4L)).thenReturn(true);
        when(usuario.getEmail()).thenReturn("jefe@campo.test");
        when(laborInsumoRepository.findByLaborId(8L)).thenReturn(List.of());

        servicio.anularLabor(8L, "Error de carga", false, usuario);

        verify(usuario).esAdministradorEmpresa(4L);
        verify(inventarioService, never()).restaurarInventarioLabor(any(), any(), any());
        verify(estadoLoteUpdater, never()).recalcularEstado(any());
    }

    private Labor laborActiva() {
        Labor labor = new Labor();
        labor.setId(8L);
        labor.setActivo(true);
        labor.setEstado(Labor.EstadoLabor.COMPLETADA);
        return labor;
    }

    private User usuarioJefe(Long empresaId) {
        when(servicioSeguridadContexto.idEmpresaDeCabecera()).thenReturn(Optional.of(empresaId));
        User usuario = mock(User.class);
        when(usuario.isSuperAdmin()).thenReturn(false);
        when(usuario.esAdministradorEmpresa(empresaId)).thenReturn(false);
        when(usuario.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, empresaId)).thenReturn(true);
        org.mockito.Mockito.lenient().when(usuario.getEmail()).thenReturn("jefe@campo.test");
        return usuario;
    }
}
