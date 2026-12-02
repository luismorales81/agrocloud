package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.port.ConsultaCultivoParaPorcinos;
import com.agrocloud.core.application.port.ConsultaEmpresa;
import com.agrocloud.core.application.port.ConsultaInventarioGrano;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.InventarioGrano;
import com.agrocloud.porcinos.domain.DatosEconomicosPorcino;
import com.agrocloud.porcinos.domain.DatosEconomicosPorcino.MetodoImputacionCosto;
import com.agrocloud.porcinos.infrastructure.DatosEconomicosPorcinoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioPrecioGranoPropioTest {

    @Mock
    private ConsultaEmpresa consultaEmpresa;

    @Mock
    private DatosEconomicosPorcinoRepository datosEconomicos;

    @Mock
    private ConsultaInventarioGrano consultaInventarioGrano;

    @Mock
    private ConsultaCultivoParaPorcinos consultaCultivo;

    private ServicioPrecioGranoPropio servicio;
    private Empresa empresa;

    @BeforeEach
    void preparar() {
        servicio = new ServicioPrecioGranoPropio(
                consultaEmpresa, datosEconomicos, consultaInventarioGrano, consultaCultivo);
        empresa = mock(Empresa.class);
    }

    @Test
    void sinCultivoOSinEmpresa_quedaVacio() {
        assertTrue(servicio.porKilo(null, 3L).isEmpty());
        assertTrue(servicio.porKilo(8L, null).isEmpty());
    }

    @Test
    void promedioEnKilos_usaElCostoDeLaPartida() {
        metodo(null);
        InventarioGrano inventario = partida("DISPONIBLE", "10", "50", "kg");
        when(consultaInventarioGrano.porCultivoMasReciente(8L)).thenReturn(List.of(inventario));

        assertEquals(new BigDecimal("50.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void promedioEnToneladas_convierteAKilo() {
        metodo(MetodoImputacionCosto.PROMEDIO_PONDERADO);
        InventarioGrano inventario = partida("DISPONIBLE", "2", "200000", "ton");
        when(consultaInventarioGrano.porCultivoMasReciente(8L)).thenReturn(List.of(inventario));

        assertEquals(new BigDecimal("200.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void promedioEnQuintales_convierteAKilo() {
        metodo(MetodoImputacionCosto.PROMEDIO_PONDERADO);
        InventarioGrano inventario = partida("DISPONIBLE", "10", "5000", "qq");
        when(consultaInventarioGrano.porCultivoMasReciente(8L)).thenReturn(List.of(inventario));

        assertEquals(new BigDecimal("50.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void unidadDesconocida_noEntraEnElPromedio() {
        metodo(MetodoImputacionCosto.PROMEDIO_PONDERADO);
        InventarioGrano bolsa = partida("DISPONIBLE", "100", "1", "bolsa");
        InventarioGrano kilos = partida("DISPONIBLE", "4", "80", "kg");
        when(consultaInventarioGrano.porCultivoMasReciente(8L)).thenReturn(List.of(bolsa, kilos));

        assertEquals(new BigDecimal("80.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void sinPartidasUtilizables_quedaVacio() {
        metodo(MetodoImputacionCosto.PROMEDIO_PONDERADO);
        InventarioGrano inventario = partida("RESERVADO", "10", "50", "kg");
        when(consultaInventarioGrano.porCultivoMasReciente(8L)).thenReturn(List.of(inventario));

        assertTrue(servicio.porKilo(8L, 3L).isEmpty());
    }

    @Test
    void mercado_usaElPrecioPorToneladaDelCultivo() {
        metodo(MetodoImputacionCosto.PRECIO_MERCADO);
        when(consultaCultivo.precioPorTonelada(8L)).thenReturn(Optional.of(new BigDecimal("180000")));

        assertEquals(new BigDecimal("180.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void mercadoSinPrecioDeCultivo_quedaVacio() {
        metodo(MetodoImputacionCosto.PRECIO_MERCADO);
        when(consultaCultivo.precioPorTonelada(8L)).thenReturn(Optional.empty());

        assertTrue(servicio.porKilo(8L, 3L).isEmpty());
    }

    @Test
    void manual_usaElPrecioDelCultivoAunqueHayaUnPrecioGlobal() {
        metodo(MetodoImputacionCosto.PRECIO_MANUAL);
        when(consultaCultivo.precioPorTonelada(8L)).thenReturn(Optional.of(new BigDecimal("150000")));

        assertEquals(new BigDecimal("150.0000"), servicio.porKilo(8L, 3L).orElseThrow());
    }

    @Test
    void manualSinPrecioDelCultivo_quedaVacio() {
        metodo(MetodoImputacionCosto.PRECIO_MANUAL);
        when(consultaCultivo.precioPorTonelada(8L)).thenReturn(Optional.empty());

        assertTrue(servicio.porKilo(8L, 3L).isEmpty());
    }

    private DatosEconomicosPorcino metodo(MetodoImputacionCosto metodo) {
        when(consultaEmpresa.porId(3L)).thenReturn(Optional.of(empresa));
        DatosEconomicosPorcino datos = mock(DatosEconomicosPorcino.class);
        when(datosEconomicos.findByEmpresa(empresa)).thenReturn(Optional.of(datos));
        when(datos.getMetodoImputacionCostoCultivo()).thenReturn(metodo);
        return datos;
    }

    private static InventarioGrano partida(String estado, String cantidad, String costo, String unidad) {
        InventarioGrano inventario = mock(InventarioGrano.class);
        when(inventario.getEstado()).thenReturn(estado);
        lenient().when(inventario.getCantidadDisponible()).thenReturn(new BigDecimal(cantidad));
        lenient().when(inventario.getCostoUnitario()).thenReturn(new BigDecimal(costo));
        lenient().when(inventario.getUnidadMedida()).thenReturn(unidad);
        return inventario;
    }
}
