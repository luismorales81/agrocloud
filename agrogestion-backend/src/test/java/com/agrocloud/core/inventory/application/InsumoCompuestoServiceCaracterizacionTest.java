package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.EmpresaContextService;
import com.agrocloud.core.application.port.PrecioGranoPropio;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.core.inventory.infrastructure.ComponenteInsumoCompuestoRepository;
import com.agrocloud.core.inventory.infrastructure.InsumoCompuestoRepository;
import com.agrocloud.cultivos.domain.Cultivo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija el recálculo del costo al listar una ración.
 * No extrae nada de {@link InsumoCompuestoService}.
 */
@ExtendWith(MockitoExtension.class)
class InsumoCompuestoServiceCaracterizacionTest {

    @Mock
    private InsumoCompuestoRepository insumoCompuestoRepository;

    @Mock
    private ComponenteInsumoCompuestoRepository componenteRepository;

    @Mock
    private EmpresaContextService empresaContextService;

    @Mock
    private PrecioGranoPropio precioGranoPropio;

    @InjectMocks
    private InsumoCompuestoService servicio;

    private User usuario;
    private Empresa empresa;

    @BeforeEach
    void preparar() {
        usuario = mock(User.class);
        empresa = mock(Empresa.class);
        when(usuario.getId()).thenReturn(1L);
    }

    @Test
    void sinEmpresaElListadoQuedaVacio() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.empty());

        assertTrue(servicio.obtenerInsumosCompuestos(usuario).isEmpty());
        verify(insumoCompuestoRepository, never()).findByEmpresaAndActivoTrue(empresa);
    }

    @Test
    void conCostoManualNoRecalcula() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.of(empresa));
        InsumoCompuesto racion = racion();
        racion.setCostoUnitarioManual(new BigDecimal("4"));
        racion.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        when(insumoCompuestoRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of(racion));

        List<InsumoCompuesto> listado = servicio.obtenerInsumosCompuestos(usuario);

        assertEquals(new BigDecimal("0.30"), listado.get(0).getCostoUnitarioCalculado());
        verify(insumoCompuestoRepository, never()).findById(7L);
    }

    @Test
    void granoSinPrecioDejaElCostoCalculadoVacio() {
        when(empresa.getId()).thenReturn(3L);
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.of(empresa));
        InsumoCompuesto racion = racionConGrano();
        racion.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        when(insumoCompuestoRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of(racion));
        when(insumoCompuestoRepository.findById(7L)).thenReturn(Optional.of(racion));
        when(componenteRepository.findByInsumoCompuesto(racion)).thenReturn(racion.getComponentes());
        when(precioGranoPropio.porKilo(8L, 3L)).thenReturn(Optional.empty());

        List<InsumoCompuesto> listado = servicio.obtenerInsumosCompuestos(usuario);

        assertNull(listado.get(0).getCostoUnitarioCalculado());
        verify(insumoCompuestoRepository).save(racion);
    }

    @Test
    void granoConPrecioReemplazaElCostoGuardado() {
        when(empresa.getId()).thenReturn(3L);
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.of(empresa));
        InsumoCompuesto racion = racionConGrano();
        racion.setRendimiento(BigDecimal.ONE);
        racion.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        when(insumoCompuestoRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of(racion));
        when(insumoCompuestoRepository.findById(7L)).thenReturn(Optional.of(racion));
        when(componenteRepository.findByInsumoCompuesto(racion)).thenReturn(racion.getComponentes());
        when(precioGranoPropio.porKilo(8L, 3L)).thenReturn(Optional.of(new BigDecimal("180")));

        List<InsumoCompuesto> listado = servicio.obtenerInsumosCompuestos(usuario);

        assertEquals(new BigDecimal("180.00"), listado.get(0).getCostoUnitarioCalculado());
        verify(insumoCompuestoRepository).save(racion);
    }

    private InsumoCompuesto racion() {
        InsumoCompuesto racion = new InsumoCompuesto();
        racion.setId(7L);
        racion.setEmpresa(empresa);
        return racion;
    }

    private InsumoCompuesto racionConGrano() {
        Cultivo cultivo = new Cultivo();
        cultivo.setId(8L);
        ComponenteInsumoCompuesto grano = new ComponenteInsumoCompuesto();
        grano.setCultivo(cultivo);
        grano.setPorcentaje(new BigDecimal("100"));
        InsumoCompuesto racion = racion();
        racion.setComponentes(List.of(grano));
        return racion;
    }
}
