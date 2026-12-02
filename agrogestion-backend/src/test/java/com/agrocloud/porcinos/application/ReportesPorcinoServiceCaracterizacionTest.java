package com.agrocloud.porcinos.application;

import com.agrocloud.config.CampanaRequestContext;
import com.agrocloud.core.application.EmpresaContextService;
import com.agrocloud.core.application.port.ConsultaComponentesReceta;
import com.agrocloud.core.application.port.PrecioGranoPropio;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.porcinos.domain.ConsumoDiarioAutomatico;
import com.agrocloud.porcinos.infrastructure.ConsumoDiarioAutomaticoRepository;
import com.agrocloud.porcinos.infrastructure.DatosEconomicosPorcinoRepository;
import com.agrocloud.porcinos.infrastructure.VentaPorcinoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Fija el costo de alimentación del reporte económico.
 * No extrae nada de {@link ReportesPorcinoService}.
 */
@ExtendWith(MockitoExtension.class)
class ReportesPorcinoServiceCaracterizacionTest {

    @Mock
    private EmpresaContextService empresaContextService;

    @Mock
    private VentaPorcinoRepository ventaPorcinoRepository;

    @Mock
    private DatosEconomicosPorcinoRepository datosEconomicosRepository;

    @Mock
    private ConsumoDiarioAutomaticoRepository consumoDiarioAutomaticoRepository;

    @Mock
    private ConsultaComponentesReceta consultaComponentesReceta;

    @Mock
    private PrecioGranoPropio precioGranoPropio;

    @InjectMocks
    private ReportesPorcinoService servicio;

    private Empresa empresa;

    @BeforeEach
    void preparar() {
        CampanaRequestContext.clear();
        empresa = mock(Empresa.class);
    }

    @AfterEach
    void limpiar() {
        CampanaRequestContext.clear();
    }

    @Test
    void sinEmpresaElReporteEconomicoQuedaVacio() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.empty());

        Map<String, Object> reporte = servicio.generarReporteEconomico(1L, LocalDate.now(), LocalDate.now());

        assertTrue(reporte.isEmpty());
        verifyNoInteractions(consumoDiarioAutomaticoRepository);
    }

    @Test
    void elCostoManualDeLaRacionMandaSobreElCalculadoGuardado() {
        prepararEmpresa();
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setCostoUnitarioManual(new BigDecimal("2.50"));
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        when(consumoDiarioAutomaticoRepository.findByEmpresaAndFechaBetween(empresa, dia(), dia()))
                .thenReturn(List.of(consumo(receta, "10")));

        Map<String, Object> resumen = resumen();

        assertEquals(new BigDecimal("25.00"), resumen.get("Costos Totales"));
    }

    @Test
    void sinCostoManualRecalculaElGranoYNoUsaElCalculadoGuardado() {
        when(empresa.getId()).thenReturn(3L);
        prepararEmpresa();
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setEmpresa(empresa);
        receta.setRendimiento(BigDecimal.ONE);
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        ComponenteInsumoCompuesto grano = new ComponenteInsumoCompuesto();
        grano.setTipoComponente(ComponenteInsumoCompuesto.TipoComponente.GRANO_PROPIO);
        grano.setPorcentaje(new BigDecimal("100"));
        grano.setCultivoId(8L);
        when(consultaComponentesReceta.deReceta(receta)).thenReturn(List.of(grano));
        when(precioGranoPropio.porKilo(8L, 3L)).thenReturn(Optional.of(new BigDecimal("180")));
        when(consumoDiarioAutomaticoRepository.findByEmpresaAndFechaBetween(empresa, dia(), dia()))
                .thenReturn(List.of(consumo(receta, "10")));

        Map<String, Object> resumen = resumen();

        assertEquals(new BigDecimal("1800.00"), resumen.get("Costos Totales"));
    }

    @Test
    void granoSinPrecioNoSumaEseConsumo() {
        when(empresa.getId()).thenReturn(3L);
        prepararEmpresa();
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setEmpresa(empresa);
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        ComponenteInsumoCompuesto grano = new ComponenteInsumoCompuesto();
        grano.setTipoComponente(ComponenteInsumoCompuesto.TipoComponente.GRANO_PROPIO);
        grano.setPorcentaje(new BigDecimal("100"));
        grano.setCultivoId(8L);
        when(consultaComponentesReceta.deReceta(receta)).thenReturn(List.of(grano));
        when(precioGranoPropio.porKilo(8L, 3L)).thenReturn(Optional.empty());
        when(consumoDiarioAutomaticoRepository.findByEmpresaAndFechaBetween(empresa, dia(), dia()))
                .thenReturn(List.of(consumo(receta, "10")));

        Map<String, Object> resumen = resumen();

        assertEquals(new BigDecimal("0.00"), resumen.get("Costos Totales"));
    }

    @Test
    void laCampanaActivaDejaAfueraElConsumoDeOtraCampana() {
        prepararEmpresa();
        CampanaRequestContext.setCampanaId(5L);
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setCostoUnitarioManual(new BigDecimal("2"));
        ConsumoDiarioAutomatico otra = consumo(receta, "10");
        otra.setCampanaId(9L);
        ConsumoDiarioAutomatico esta = consumo(receta, "4");
        esta.setCampanaId(5L);
        when(consumoDiarioAutomaticoRepository.findByEmpresaAndFechaBetween(empresa, dia(), dia()))
                .thenReturn(List.of(otra, esta));

        Map<String, Object> resumen = resumen();

        assertEquals(new BigDecimal("8.00"), resumen.get("Costos Totales"));
    }

    private void prepararEmpresa() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.of(empresa));
        when(ventaPorcinoRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(datosEconomicosRepository.findByEmpresa(empresa)).thenReturn(Optional.empty());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> resumen() {
        Map<String, Object> reporte = servicio.generarReporteEconomico(1L, dia(), dia());
        return (Map<String, Object>) reporte.get("resumen");
    }

    private static ConsumoDiarioAutomatico consumo(InsumoCompuesto receta, String kilos) {
        ConsumoDiarioAutomatico consumo = new ConsumoDiarioAutomatico();
        consumo.setReceta(receta);
        consumo.setCantidadRecetaTotal(new BigDecimal(kilos));
        return consumo;
    }

    private static LocalDate dia() {
        return LocalDate.of(2026, 11, 25);
    }
}
