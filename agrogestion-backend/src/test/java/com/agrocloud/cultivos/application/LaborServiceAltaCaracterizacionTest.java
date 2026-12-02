package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaInsumo;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.cultivos.domain.DosisAgroquimico;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.DosisAgroquimicoRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.CrearLaborRequest;
import com.agrocloud.model.enums.TipoMaquinaria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija permisos, dosis, stock y costo del alta a través de {@link LaborService}.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceAltaCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private PlotRepository plotRepository;

    @Mock
    private LaborMaquinariaRepository laborMaquinariaRepository;

    @Mock
    private LaborManoObraRepository laborManoObraRepository;

    @Mock
    private LaborInsumoRepository laborInsumoRepository;

    @Mock
    private ConsultaInsumo consultaInsumo;

    @Mock
    private DosisAgroquimicoRepository dosisAgroquimicoRepository;

    @Mock
    private InventarioService inventarioService;

    @Mock
    private TransicionEstadoService transicionEstadoService;

    @Mock
    private CultivoRepository cultivoRepository;

    @Mock
    private LaborQueryService laborQueryService;

    @Mock
    private EstadoLoteUpdater estadoLoteUpdater;

    @Mock
    private CicloCultivoService cicloCultivoService;

    @Mock
    private SiembraLabor siembraLabor;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarAlta() {
        SolapamientoLabor solapamiento = new SolapamientoLabor(laborRepository);
        AltaLabor alta = new AltaLabor(
                laborRepository, plotRepository, laborMaquinariaRepository, laborManoObraRepository,
                laborInsumoRepository, consultaInsumo, dosisAgroquimicoRepository, inventarioService,
                transicionEstadoService, cultivoRepository, laborQueryService, estadoLoteUpdater,
                cicloCultivoService, solapamiento, siembraLabor);
        ReflectionTestUtils.setField(servicio, "solapamientoLabor", solapamiento);
        ReflectionTestUtils.setField(servicio, "altaLabor", alta);
    }

    @Test
    void sinPermisoNoGuardaLaLabor() {
        Plot lote = lote();
        User usuario = usuario();
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(lote, usuario)).thenReturn(false);
        Labor labor = new Labor();
        labor.setLote(lote);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.crearLabor(labor, usuario));

        assertEquals("No tiene permisos para crear labores en este lote", error.getMessage());
        verify(laborRepository, never()).save(any());
    }

    @Test
    void copiaElCicloActivoDelLote() {
        Plot lote = lote();
        lote.setCicloActivoId(12L);
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(any(), any())).thenReturn(true);
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        Labor labor = new Labor();
        labor.setLote(lote);

        Labor guardada = servicio.crearLabor(labor, usuario());

        assertEquals(12L, guardada.getCicloCultivoId());
        verify(cicloCultivoService, never()).obtenerCicloActivo(any());
        verify(estadoLoteUpdater).recalcularEstado(5L);
    }

    @Test
    void tipoInvalidoNoGuarda() {
        CrearLaborRequest pedido = new CrearLaborRequest();
        pedido.setTipoLabor("NO_EXISTE");

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.crearLaborDesdeRequest(pedido, usuario()));

        assertEquals("Tipo de labor inválido: NO_EXISTE", error.getMessage());
        verify(laborRepository, never()).save(any());
    }

    @Test
    void maquinariaConProveedorEsAlquiladaYSinProveedorEsPropia() {
        CrearLaborRequest pedido = new CrearLaborRequest();
        pedido.setTipoLabor("RIEGO");
        pedido.setMaquinariaAsignada(List.of(
                Map.of("descripcion", "Tractor", "proveedor", "Juan", "costo", "15.5"),
                Map.of("descripcion", "Rastra")));
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(3L);
            return guardada;
        });
        when(laborInsumoRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborMaquinariaRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborMaquinariaRepository.save(any(LaborMaquinaria.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        servicio.crearLaborDesdeRequest(pedido, usuario());

        ArgumentCaptor<LaborMaquinaria> capturada = ArgumentCaptor.forClass(LaborMaquinaria.class);
        verify(laborMaquinariaRepository, org.mockito.Mockito.times(2)).save(capturada.capture());
        assertEquals(TipoMaquinaria.ALQUILADA, capturada.getAllValues().get(0).getTipoMaquinaria());
        assertEquals(new BigDecimal("15.5"), capturada.getAllValues().get(0).getCosto());
        assertEquals(TipoMaquinaria.PROPIA, capturada.getAllValues().get(1).getTipoMaquinaria());
        assertEquals(BigDecimal.ZERO, capturada.getAllValues().get(1).getCosto());
    }

    @Test
    void dosisFueraDelVeintePorCientoRechazaElInsumo() {
        Plot lote = lote();
        lote.setAreaHectareas(new BigDecimal("10"));
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(any(), any())).thenReturn(true);
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(3L);
            return guardada;
        });
        Insumo insumo = mock(Insumo.class);
        when(insumo.esAgroquimico()).thenReturn(true);
        when(insumo.getNombre()).thenReturn("Glifosato");
        when(consultaInsumo.porId(9L)).thenReturn(Optional.of(insumo));
        DosisAgroquimico dosis = new DosisAgroquimico();
        dosis.setDosisRecomendadaPorHa(1.0);
        when(dosisAgroquimicoRepository.findByInsumoIdAndActivoTrue(9L)).thenReturn(List.of(dosis));
        CrearLaborRequest pedido = pedidoConLote();
        pedido.setInsumosUsados(List.of(Map.of("insumo_id", "9", "cantidad_usada", "13")));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.crearLaborDesdeRequest(pedido, usuario()));

        assertTrue(error.getMessage().contains("excede el límite permitido (±20%)"));
        verify(inventarioService, never()).actualizarInventarioLabor(any(), any(), any(), any());
    }

    @Test
    void conStockDescuentaYSumaElCostoDelInsumo() {
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(3L);
            return guardada;
        });
        Insumo insumo = mock(Insumo.class);
        when(insumo.esAgroquimico()).thenReturn(false);
        when(insumo.getNombre()).thenReturn("Urea");
        when(insumo.getPrecioUnitario()).thenReturn(new BigDecimal("4"));
        when(insumo.getStockActual()).thenReturn(new BigDecimal("10"));
        when(consultaInsumo.porId(9L)).thenReturn(Optional.of(insumo));
        List<LaborInsumo> guardados = new ArrayList<>();
        when(laborInsumoRepository.save(any(LaborInsumo.class))).thenAnswer(invocacion -> {
            LaborInsumo linea = invocacion.getArgument(0);
            guardados.add(linea);
            return linea;
        });
        when(laborInsumoRepository.findByLaborId(3L)).thenAnswer(invocacion -> List.copyOf(guardados));
        when(laborMaquinariaRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborId(3L)).thenReturn(List.of());
        CrearLaborRequest pedido = new CrearLaborRequest();
        pedido.setTipoLabor("FERTILIZACION");
        pedido.setInsumosUsados(List.of(Map.of("insumo_id", "9", "cantidad_usada", "2")));

        Labor guardada = servicio.crearLaborDesdeRequest(pedido, usuario());

        assertEquals(0, guardados.get(0).getCostoTotal().compareTo(new BigDecimal("8")));
        assertEquals(0, guardada.getCostoTotal().compareTo(new BigDecimal("8")));
        verify(inventarioService).actualizarInventarioLabor(eq(3L), eq(List.of(guardados.get(0))), eq(null), any());
    }

    @Test
    void sinStockNoDescuenta() {
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(3L);
            return guardada;
        });
        Insumo insumo = mock(Insumo.class);
        when(insumo.esAgroquimico()).thenReturn(false);
        when(insumo.getNombre()).thenReturn("Urea");
        when(insumo.getPrecioUnitario()).thenReturn(new BigDecimal("4"));
        when(insumo.getStockActual()).thenReturn(new BigDecimal("1"));
        when(consultaInsumo.porId(9L)).thenReturn(Optional.of(insumo));
        when(laborInsumoRepository.save(any(LaborInsumo.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(laborInsumoRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborMaquinariaRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborId(3L)).thenReturn(List.of());
        CrearLaborRequest pedido = new CrearLaborRequest();
        pedido.setTipoLabor("FERTILIZACION");
        pedido.setInsumosUsados(List.of(Map.of("insumo_id", "9", "cantidad_usada", "5")));

        servicio.crearLaborDesdeRequest(pedido, usuario());

        verify(laborInsumoRepository).save(any(LaborInsumo.class));
        verify(inventarioService, never()).actualizarInventarioLabor(any(), any(), any(), any());
    }

    @Test
    void siembraConCultivoAsignaElCultivoAlLote() {
        Plot lote = lote();
        when(plotRepository.findById(5L)).thenReturn(Optional.of(lote));
        when(laborQueryService.tieneAccesoAlLote(any(), any())).thenReturn(true);
        when(laborRepository.findLaboresActivasSolapadas(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(laborRepository.save(any(Labor.class))).thenAnswer(invocacion -> {
            Labor guardada = invocacion.getArgument(0);
            guardada.setId(3L);
            return guardada;
        });
        when(laborInsumoRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborMaquinariaRepository.findByLaborId(3L)).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborId(3L)).thenReturn(List.of());
        CrearLaborRequest pedido = pedidoConLote();
        pedido.setTipoLabor("SIEMBRA");
        pedido.setCultivoId(8L);
        pedido.setFechaInicio("2026-05-01");

        Labor guardada = servicio.crearLaborDesdeRequest(pedido, usuario());

        verify(siembraLabor).asignarCultivoAlLotePorSiembra(5L, 8L, guardada);
    }

    private Plot lote() {
        Plot lote = new Plot();
        lote.setId(5L);
        lote.setNombre("Norte");
        return lote;
    }

    private CrearLaborRequest pedidoConLote() {
        CrearLaborRequest pedido = new CrearLaborRequest();
        pedido.setTipoLabor("FERTILIZACION");
        pedido.setLote(Map.of("id", 5));
        return pedido;
    }

    private User usuario() {
        User usuario = new User();
        usuario.setId(7L);
        return usuario;
    }
}
