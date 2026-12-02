package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.EmpresaContextService;
import com.agrocloud.core.application.port.ConsultaComponentesReceta;
import com.agrocloud.core.application.port.PrecioGranoPropio;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;
import com.agrocloud.porcinos.domain.ConsumoDiarioAutomatico;
import com.agrocloud.porcinos.domain.DatosEconomicosPorcino;
import com.agrocloud.porcinos.infrastructure.ConsumoDiarioAutomaticoRepository;
import com.agrocloud.porcinos.infrastructure.ConsumoDiarioDetalleRepository;
import com.agrocloud.porcinos.infrastructure.DatosEconomicosPorcinoRepository;
import com.agrocloud.porcinos.infrastructure.DesteteRepository;
import com.agrocloud.porcinos.infrastructure.GestacionRepository;
import com.agrocloud.porcinos.infrastructure.MadreMuerteRepository;
import com.agrocloud.porcinos.infrastructure.MadreRepository;
import com.agrocloud.porcinos.infrastructure.MuerteLechonRepository;
import com.agrocloud.porcinos.infrastructure.MuerteRecriaRepository;
import com.agrocloud.porcinos.infrastructure.PadrilloRepository;
import com.agrocloud.porcinos.infrastructure.ParametrosProductivosPorcinoRepository;
import com.agrocloud.porcinos.infrastructure.PartoRepository;
import com.agrocloud.porcinos.infrastructure.RecriaRepository;
import com.agrocloud.porcinos.infrastructure.ServicioRepository;
import com.agrocloud.porcinos.infrastructure.VentaPorcinoRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Fija el costo de alimentación que entra al margen del tablero.
 * No extrae nada de {@link DashboardPorcinosService}.
 */
@ExtendWith(MockitoExtension.class)
class DashboardPorcinosServiceCaracterizacionTest {

    @Mock
    private EmpresaContextService empresaContextService;
    @Mock
    private MadreRepository madreRepository;
    @Mock
    private PadrilloRepository padrilloRepository;
    @Mock
    private ServicioRepository servicioRepository;
    @Mock
    private GestacionRepository gestacionRepository;
    @Mock
    private PartoRepository partoRepository;
    @Mock
    private DesteteRepository desteteRepository;
    @Mock
    private RecriaRepository recriaRepository;
    @Mock
    private MuerteLechonRepository muerteLechonRepository;
    @Mock
    private MuerteRecriaRepository muerteRecriaRepository;
    @Mock
    private MadreMuerteRepository madreMuerteRepository;
    @Mock
    private ConsumoDiarioAutomaticoRepository consumoDiarioAutomaticoRepository;
    @Mock
    private ConsumoDiarioDetalleRepository consumoDiarioDetalleRepository;
    @Mock
    private VentaPorcinoRepository ventaPorcinoRepository;
    @Mock
    private DatosEconomicosPorcinoRepository datosEconomicosRepository;
    @Mock
    private ParametrosProductivosPorcinoRepository parametrosProductivosRepository;
    @Mock
    private ConsultaComponentesReceta consultaComponentesReceta;
    @Mock
    private PrecioGranoPropio precioGranoPropio;

    @InjectMocks
    private DashboardPorcinosService servicio;

    private Empresa empresa;
    private User usuario;
    private DatosEconomicosPorcino datos;

    @BeforeEach
    void preparar() {
        empresa = mock(Empresa.class);
        usuario = mock(User.class);
        datos = mock(DatosEconomicosPorcino.class);
        when(usuario.getId()).thenReturn(1L);
    }

    @Test
    void sinEmpresaElTableroQuedaVacio() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.empty());

        assertTrue(servicio.obtenerKPIs(usuario).isEmpty());
    }

    @Test
    void elCostoManualEntraAlMargen() {
        prepararPiara();
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setCostoUnitarioManual(new BigDecimal("2.50"));
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        consumo(receta);

        Map<String, Object> kpis = servicio.obtenerKPIs(usuario);

        assertEquals(new BigDecimal("75.00"), kpis.get("margenBrutoEstimado"));
    }

    @Test
    void racionSinPrecioUsaElCostoDeEngordePorKilo() {
        prepararPiara();
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        when(consultaComponentesReceta.deReceta(receta)).thenReturn(List.of());
        when(datos.getCostoEngordeDia()).thenReturn(new BigDecimal("1.25"));
        consumo(receta);

        Map<String, Object> kpis = servicio.obtenerKPIs(usuario);

        assertEquals(new BigDecimal("87.50"), kpis.get("margenBrutoEstimado"));
    }

    @Test
    void granoSinPrecioNoEntraAlMargenNiAlAlimentoPropio() {
        prepararPiara();
        when(empresa.getId()).thenReturn(3L);
        InsumoCompuesto receta = new InsumoCompuesto();
        receta.setEmpresa(empresa);
        receta.setCostoUnitarioCalculado(new BigDecimal("0.30"));
        ComponenteInsumoCompuesto grano = new ComponenteInsumoCompuesto();
        grano.setTipoComponente(ComponenteInsumoCompuesto.TipoComponente.GRANO_PROPIO);
        grano.setPorcentaje(new BigDecimal("100"));
        grano.setCultivoId(8L);
        when(consultaComponentesReceta.deReceta(receta)).thenReturn(List.of(grano));
        when(precioGranoPropio.porKilo(8L, 3L)).thenReturn(Optional.empty());
        consumo(receta);

        Map<String, Object> kpis = servicio.obtenerKPIs(usuario);

        assertEquals(new BigDecimal("100.00"), kpis.get("margenBrutoEstimado"));
        assertEquals(new BigDecimal("0.00"), kpis.get("costoAlimentoPropio"));
    }

    private void prepararPiara() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(1L)).thenReturn(Optional.of(empresa));
        when(madreRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(padrilloRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(servicioRepository.findPendientesControlByEmpresa(empresa)).thenReturn(List.of());
        when(servicioRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(gestacionRepository.findByEmpresaAndActivas(empresa)).thenReturn(List.of());
        when(gestacionRepository.findProximasPartos(eq(empresa), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        when(desteteRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(partoRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(recriaRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(muerteLechonRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(muerteRecriaRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(madreMuerteRepository.findByEmpresaAndActivoTrue(empresa)).thenReturn(List.of());
        when(parametrosProductivosRepository.findByEmpresa(empresa)).thenReturn(Optional.empty());
        when(datosEconomicosRepository.findByEmpresa(empresa)).thenReturn(Optional.of(datos));
        when(ventaPorcinoRepository.sumIngresosByRangoFechas(eq(empresa), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new BigDecimal("100"));
    }

    private void consumo(InsumoCompuesto receta) {
        ConsumoDiarioAutomatico consumo = new ConsumoDiarioAutomatico();
        consumo.setReceta(receta);
        consumo.setCantidadRecetaTotal(new BigDecimal("10"));
        when(consumoDiarioAutomaticoRepository.findByEmpresaAndFechaBetween(
                eq(empresa), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(consumo));
        when(consumoDiarioDetalleRepository.findByConsumoDiarioOrderByTipoComponenteAsc(consumo))
                .thenReturn(List.of());
    }
}
