package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.ConfirmacionCambioEstado;
import com.agrocloud.dto.ReporteCosechaDTO;
import com.agrocloud.dto.RespuestaCambioEstado;
import com.agrocloud.model.enums.EstadoLote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija el alta, el cierre, el rendimiento y el reporte de cosecha
 * a través de las firmas que sigue exponiendo {@link LaborService}.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceCosechaCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private PlotRepository plotRepository;

    @Mock
    private EstadoLoteService estadoLoteService;

    @Mock
    private EstadoLoteUpdater estadoLoteUpdater;

    @Mock
    private LaborQueryService laborQueryService;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarCosecha() {
        SolapamientoLabor solapamiento = new SolapamientoLabor(laborRepository);
        ReflectionTestUtils.setField(servicio, "solapamientoLabor", solapamiento);
        ReflectionTestUtils.setField(servicio, "cosechaLabor", new CosechaLabor(
                laborRepository, plotRepository, estadoLoteService, estadoLoteUpdater, laborQueryService, solapamiento));
    }

    @Test
    void loteQueNoPuedeCosecharNoGuardaLaLabor() {
        Plot lote = lote(EstadoLote.DISPONIBLE);
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.crearLaborCosechaConConfirmacion(laborConLote(), usuario()));

        assertTrue(error.getMessage().contains("no está listo para cosecha"));
        verify(laborRepository, never()).save(any());
    }

    @Test
    void loteListoGuardaCosechaYProponeEstadoCosechado() {
        Plot lote = lote(EstadoLote.LISTO_PARA_COSECHA);
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborRepository.findLaboresActivasSolapadas(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(9L);
            return guardada;
        });
        RespuestaCambioEstado respuesta = new RespuestaCambioEstado();
        User usuario = usuario();
        when(estadoLoteService.proponerCambioEstado(eq(5L), eq(EstadoLote.COSECHADO),
                eq("Cosecha realizada - Labor ID: 9"), eq(usuario))).thenReturn(respuesta);

        Labor labor = laborConLote();
        assertSame(respuesta, servicio.crearLaborCosechaConConfirmacion(labor, usuario));
        assertEquals(Labor.TipoLabor.COSECHA, labor.getTipoLabor());
        assertTrue(labor.getActivo());
        assertEquals(usuario, labor.getUsuario());
    }

    @Test
    void confirmarCosechaConvierteToneladasYUsaElRendimientoDeSoja() {
        Plot lote = lote(EstadoLote.LISTO_PARA_COSECHA);
        lote.setCultivoActual("Soja");
        lote.setAreaHectareas(new BigDecimal("2"));
        Labor labor = laborConLote();
        labor.setId(9L);
        labor.setLote(lote);
        labor.setDescripcion("cosechado 2.5 toneladas");
        labor.setFechaInicio(LocalDate.of(2026, 3, 1));
        labor.setFechaFin(LocalDate.of(2026, 3, 10));
        when(laborRepository.findById(9L)).thenReturn(Optional.of(labor));
        ConfirmacionCambioEstado confirmacion = new ConfirmacionCambioEstado();
        confirmacion.setConfirmado(true);

        servicio.finalizarLaborCosecha(9L, confirmacion, usuario());

        assertEquals(new BigDecimal("1250.00"), lote.getRendimientoReal());
        assertEquals(new BigDecimal("3500"), lote.getRendimientoEsperado());
        assertEquals(LocalDate.of(2026, 3, 10), lote.getFechaCosechaReal());
        assertEquals(Labor.EstadoLabor.COMPLETADA, labor.getEstado());
        assertEquals(LocalDate.of(2026, 3, 1), labor.getFechaRealizacion());
        verify(plotRepository).save(lote);
        verify(estadoLoteUpdater).recalcularEstado(5L);
    }

    @Test
    void rechazarCosechaLaCancelaSinCalcularRendimiento() {
        Plot lote = lote(EstadoLote.LISTO_PARA_COSECHA);
        Labor labor = laborConLote();
        labor.setId(9L);
        labor.setLote(lote);
        when(laborRepository.findById(9L)).thenReturn(Optional.of(labor));
        ConfirmacionCambioEstado confirmacion = new ConfirmacionCambioEstado();
        confirmacion.setConfirmado(false);

        servicio.finalizarLaborCosecha(9L, confirmacion, usuario());

        assertEquals(Labor.EstadoLabor.CANCELADA, labor.getEstado());
        assertEquals("Cancelada por el usuario - cambio de estado no confirmado", labor.getObservaciones());
        assertNull(lote.getRendimientoReal());
        verify(plotRepository, never()).save(any());
        verify(estadoLoteUpdater).recalcularEstado(5L);
    }

    @Test
    void reporteSinPermisoNoCalculaCantidad() {
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote(EstadoLote.COSECHADO)));
        when(laborQueryService.tieneAccesoAlLote(any(), any())).thenReturn(false);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.generarReporteCosecha(5L, usuario()));

        assertEquals("No tiene permisos para acceder a este lote", error.getMessage());
    }

    @Test
    void reporteLeeKilosQuintalesYElPrimerNumero() {
        assertEquals(new BigDecimal("1500"), cantidadDe("obtenido 1500 kg"));
        assertEquals(new BigDecimal("300"), cantidadDe("producido 3 quintales"));
        assertEquals(new BigDecimal("42"), cantidadDe("total 42 sacos"));
    }

    @Test
    void listadoOmiteLoteSinCosechaYNoCortaElResto() {
        User usuario = usuario();
        Plot sinFecha = lote(EstadoLote.SEMBRADO);
        sinFecha.setId(1L);
        Plot sinLabor = lote(EstadoLote.COSECHADO);
        sinLabor.setId(2L);
        sinLabor.setFechaCosechaReal(LocalDate.of(2026, 4, 1));
        Plot conCosecha = lote(EstadoLote.COSECHADO);
        conCosecha.setId(5L);
        conCosecha.setFechaCosechaReal(LocalDate.of(2026, 4, 2));
        conCosecha.setCultivoActual("Soja");
        conCosecha.setRendimientoEsperado(new BigDecimal("100"));
        conCosecha.setRendimientoReal(new BigDecimal("80"));
        when(plotRepository.findByUserIdOrParentUserId(7L)).thenReturn(List.of(sinFecha, sinLabor, conCosecha));
        when(plotRepository.findById(2L)).thenReturn(Optional.of(sinLabor));
        when(plotRepository.findById(5L)).thenReturn(Optional.of(conCosecha));
        when(laborQueryService.tieneAccesoAlLote(any(), eq(usuario))).thenReturn(true);
        when(laborRepository.findByLoteAndTipoLaborOrderByFechaInicioDesc(sinLabor, Labor.TipoLabor.COSECHA))
                .thenReturn(List.of());
        Labor cosecha = new Labor();
        cosecha.setDescripcion("obtenido 1500 kg");
        when(laborRepository.findByLoteAndTipoLaborOrderByFechaInicioDesc(conCosecha, Labor.TipoLabor.COSECHA))
                .thenReturn(List.of(cosecha));

        List<ReporteCosechaDTO> reportes = servicio.generarReportesCosechaPorUsuario(usuario);

        assertEquals(1, reportes.size());
        assertEquals(new BigDecimal("1500"), reportes.get(0).getCantidadObtenida());
        assertEquals(new BigDecimal("80.0000"), reportes.get(0).getPorcentajeCumplimiento());
        verify(laborRepository, never()).findByLoteAndTipoLaborOrderByFechaInicioDesc(sinFecha, Labor.TipoLabor.COSECHA);
    }

    @Test
    void estadisticaAgrupaElCumplimientoDeSoja() {
        User usuario = usuario();
        Plot lote = lote(EstadoLote.COSECHADO);
        lote.setFechaCosechaReal(LocalDate.of(2026, 4, 2));
        lote.setCultivoActual("Soja");
        lote.setRendimientoEsperado(new BigDecimal("100"));
        lote.setRendimientoReal(new BigDecimal("80"));
        when(plotRepository.findByUserIdOrParentUserId(7L)).thenReturn(List.of(lote));
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(any(), eq(usuario))).thenReturn(true);
        Labor cosecha = new Labor();
        cosecha.setDescripcion("obtenido 10 kg");
        when(laborRepository.findByLoteAndTipoLaborOrderByFechaInicioDesc(lote, Labor.TipoLabor.COSECHA))
                .thenReturn(List.of(cosecha));

        Map<String, Object> estadisticas = servicio.obtenerEstadisticasCosechaPorCultivo(usuario);

        @SuppressWarnings("unchecked")
        Map<String, Object> soja = (Map<String, Object>) estadisticas.get("Soja");
        assertEquals(1, soja.get("totalCosechas"));
        assertEquals(new BigDecimal("80.00"), soja.get("rendimientoPromedio"));
        assertEquals(new BigDecimal("80.00"), soja.get("cumplimientoPromedio"));
        assertEquals(0L, soja.get("excelentes"));
        assertEquals(1L, soja.get("buenos"));
        assertEquals(0L, soja.get("regulares"));
    }

    private BigDecimal cantidadDe(String descripcion) {
        Plot lote = lote(EstadoLote.COSECHADO);
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(any(), any())).thenReturn(true);
        Labor cosecha = new Labor();
        cosecha.setDescripcion(descripcion);
        when(laborRepository.findByLoteAndTipoLaborOrderByFechaInicioDesc(lote, Labor.TipoLabor.COSECHA))
                .thenReturn(List.of(cosecha));
        return servicio.generarReporteCosecha(5L, usuario()).getCantidadObtenida();
    }

    private Plot lote(EstadoLote estado) {
        Plot lote = new Plot();
        lote.setId(5L);
        lote.setNombre("Norte");
        lote.setEstado(estado);
        return lote;
    }

    private Labor laborConLote() {
        Labor labor = new Labor();
        Plot referencia = new Plot();
        referencia.setId(5L);
        labor.setLote(referencia);
        labor.setFechaInicio(LocalDate.of(2026, 3, 1));
        return labor;
    }

    private User usuario() {
        User usuario = new User();
        usuario.setId(7L);
        return usuario;
    }
}
