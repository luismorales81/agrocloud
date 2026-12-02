package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.domain.TipoCultivo;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.ConfirmacionCambioEstado;
import com.agrocloud.dto.RespuestaCambioEstado;
import com.agrocloud.model.enums.EstadoLote;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * Fija el alta y la confirmación de siembra a través de {@link LaborService}.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceSiembraCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private PlotRepository plotRepository;

    @Mock
    private CultivoRepository cultivoRepository;

    @Mock
    private EstadoLoteService estadoLoteService;

    @Mock
    private EstadoLoteUpdater estadoLoteUpdater;

    @Mock
    private TareasDisponiblesLabor tareasDisponiblesLabor;

    @InjectMocks
    private LaborService servicio;

    private SiembraLabor siembra;

    @BeforeEach
    void enlazarSiembra() {
        SolapamientoLabor solapamiento = new SolapamientoLabor(laborRepository);
        siembra = new SiembraLabor(laborRepository, plotRepository, cultivoRepository, estadoLoteService,
                estadoLoteUpdater, solapamiento, tareasDisponiblesLabor);
        ReflectionTestUtils.setField(servicio, "solapamientoLabor", solapamiento);
        ReflectionTestUtils.setField(servicio, "siembraLabor", siembra);
    }

    @Test
    void loteQueNoPuedeSembrarNoGuardaLaLabor() {
        Plot lote = lote(EstadoLote.COSECHADO);
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.crearLaborSiembraConConfirmacion(laborConLote(), usuario()));

        assertTrue(error.getMessage().contains("no está disponible para siembra"));
        verify(laborRepository, never()).save(any());
    }

    @Test
    void loteDisponibleGuardaSiembraYProponeEstadoSembrado() {
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote(EstadoLote.DISPONIBLE)));
        when(laborRepository.findLaboresActivasSolapadas(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(4L);
            return guardada;
        });
        RespuestaCambioEstado respuesta = new RespuestaCambioEstado();
        User usuario = usuario();
        when(estadoLoteService.proponerCambioEstado(eq(5L), eq(EstadoLote.SEMBRADO),
                eq("Siembra realizada - Labor ID: 4"), eq(usuario))).thenReturn(respuesta);

        Labor labor = laborConLote();
        assertSame(respuesta, servicio.crearLaborSiembraConConfirmacion(labor, usuario));
        assertEquals(Labor.TipoLabor.SIEMBRA, labor.getTipoLabor());
        assertTrue(labor.getActivo());
        assertEquals(usuario, labor.getUsuario());
    }

    @Test
    void confirmarSiembraTomaMaizDeLaDescripcionYSuma120Dias() {
        Plot lote = lote(EstadoLote.DISPONIBLE);
        Labor labor = laborConLote();
        labor.setId(4L);
        labor.setLote(lote);
        labor.setDescripcion("Siembra de maiz");
        labor.setFechaInicio(LocalDate.of(2026, 5, 1));
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        ConfirmacionCambioEstado confirmacion = new ConfirmacionCambioEstado();
        confirmacion.setConfirmado(true);

        servicio.confirmarLaborSiembra(4L, confirmacion, usuario());

        assertEquals("Maíz", lote.getCultivoActual());
        assertEquals(LocalDate.of(2026, 5, 1), lote.getFechaSiembra());
        assertEquals(LocalDate.of(2026, 8, 29), lote.getFechaCosechaEsperada());
        assertEquals(Labor.EstadoLabor.COMPLETADA, labor.getEstado());
        assertEquals(LocalDate.of(2026, 5, 1), labor.getFechaRealizacion());
        verify(plotRepository).save(lote);
        verify(estadoLoteUpdater).recalcularEstado(5L);
    }

    @Test
    void confirmarSiembraAsociaElCultivoDeLaMismaEmpresa() {
        Empresa empresa = new Empresa();
        empresa.setId(3L);
        Field campo = new Field();
        campo.setEmpresa(empresa);
        Plot lote = lote(EstadoLote.DISPONIBLE);
        lote.setCampo(campo);
        Cultivo cultivo = new Cultivo();
        cultivo.setNombre("Soja");
        cultivo.setEmpresa(empresa);
        TipoCultivo tipo = new TipoCultivo();
        when(cultivoRepository.findByNombreContaining("Soja")).thenReturn(List.of(cultivo));
        when(tareasDisponiblesLabor.resolverTipoCultivoParaCultivo(cultivo)).thenReturn(Optional.of(tipo));
        Labor labor = laborConLote();
        labor.setId(4L);
        labor.setLote(lote);
        labor.setDescripcion("siembra de soja");
        labor.setFechaInicio(LocalDate.of(2026, 5, 1));
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        ConfirmacionCambioEstado confirmacion = new ConfirmacionCambioEstado();
        confirmacion.setConfirmado(true);

        servicio.confirmarLaborSiembra(4L, confirmacion, usuario());

        assertEquals("Soja", lote.getCultivoActual());
        assertSame(cultivo, lote.getCultivo());
        assertSame(tipo, lote.getTipoCultivo());
    }

    @Test
    void rechazarSiembraLaCancelaSinTocarElCultivo() {
        Plot lote = lote(EstadoLote.DISPONIBLE);
        Labor labor = laborConLote();
        labor.setId(4L);
        labor.setLote(lote);
        labor.setDescripcion("siembra de trigo");
        when(laborRepository.findById(4L)).thenReturn(Optional.of(labor));
        ConfirmacionCambioEstado confirmacion = new ConfirmacionCambioEstado();
        confirmacion.setConfirmado(false);

        servicio.confirmarLaborSiembra(4L, confirmacion, usuario());

        assertEquals(Labor.EstadoLabor.CANCELADA, labor.getEstado());
        assertEquals("Cancelada por el usuario - cambio de estado no confirmado", labor.getObservaciones());
        assertNull(lote.getCultivoActual());
        verify(plotRepository, never()).save(any());
        verify(estadoLoteUpdater).recalcularEstado(5L);
    }

    @Test
    void asignarCultivoCopiaNombreFechaYDejaDeEstarLiberado() {
        Plot lote = lote(EstadoLote.DISPONIBLE);
        Cultivo cultivo = new Cultivo();
        cultivo.setNombre("Trigo");
        Labor labor = laborConLote();
        labor.setFechaInicio(LocalDate.of(2026, 6, 2));
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(cultivoRepository.findById(8L)).thenReturn(Optional.of(cultivo));
        when(tareasDisponiblesLabor.resolverTipoCultivoParaCultivo(cultivo)).thenReturn(Optional.empty());

        siembra.asignarCultivoAlLotePorSiembra(5L, 8L, labor);

        assertSame(cultivo, lote.getCultivo());
        assertEquals("Trigo", lote.getCultivoActual());
        assertEquals(LocalDate.of(2026, 6, 2), lote.getFechaSiembra());
        assertFalse(lote.getLiberadoParaSiembra());
        verify(plotRepository).save(lote);
        verify(estadoLoteUpdater).recalcularEstado(5L);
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
        labor.setFechaInicio(LocalDate.of(2026, 5, 1));
        return labor;
    }

    private User usuario() {
        User usuario = new User();
        usuario.setId(7L);
        return usuario;
    }
}
