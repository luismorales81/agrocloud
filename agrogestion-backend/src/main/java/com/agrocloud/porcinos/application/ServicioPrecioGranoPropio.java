package com.agrocloud.porcinos.application;

import com.agrocloud.core.application.port.ConsultaCultivoParaPorcinos;
import com.agrocloud.core.application.port.ConsultaEmpresa;
import com.agrocloud.core.application.port.ConsultaInventarioGrano;
import com.agrocloud.core.application.port.PrecioGranoPropio;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.InventarioGrano;
import com.agrocloud.porcinos.domain.DatosEconomicosPorcino;
import com.agrocloud.porcinos.domain.DatosEconomicosPorcino.MetodoImputacionCosto;
import com.agrocloud.porcinos.infrastructure.DatosEconomicosPorcinoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Valúa el grano propio por kilo según el método de la empresa.
 */
@Service
public class ServicioPrecioGranoPropio implements PrecioGranoPropio {

    private static final BigDecimal KILOS_POR_TONELADA = new BigDecimal("1000");
    private static final BigDecimal KILOS_POR_QUINTAL = new BigDecimal("100");

    private final ConsultaEmpresa consultaEmpresa;
    private final DatosEconomicosPorcinoRepository datosEconomicos;
    private final ConsultaInventarioGrano consultaInventarioGrano;
    private final ConsultaCultivoParaPorcinos consultaCultivo;

    public ServicioPrecioGranoPropio(
            ConsultaEmpresa consultaEmpresa,
            DatosEconomicosPorcinoRepository datosEconomicos,
            ConsultaInventarioGrano consultaInventarioGrano,
            ConsultaCultivoParaPorcinos consultaCultivo) {
        this.consultaEmpresa = consultaEmpresa;
        this.datosEconomicos = datosEconomicos;
        this.consultaInventarioGrano = consultaInventarioGrano;
        this.consultaCultivo = consultaCultivo;
    }

    @Override
    public Optional<BigDecimal> porKilo(Long idCultivo, Long idEmpresa) {
        if (idCultivo == null || idEmpresa == null) {
            return Optional.empty();
        }
        Optional<Empresa> empresa = consultaEmpresa.porId(idEmpresa);
        if (empresa.isEmpty()) {
            return Optional.empty();
        }
        DatosEconomicosPorcino datos = datosEconomicos.findByEmpresa(empresa.get()).orElse(null);
        MetodoImputacionCosto metodo = datos == null ? null : datos.getMetodoImputacionCostoCultivo();
        if (metodo == null || metodo == MetodoImputacionCosto.PROMEDIO_PONDERADO) {
            return promedioPonderadoPorKilo(idCultivo);
        }
        if (metodo == MetodoImputacionCosto.PRECIO_MANUAL) {
            return precioDeCultivoPorKilo(idCultivo);
        }
        if (metodo == MetodoImputacionCosto.PRECIO_MERCADO) {
            return precioDeCultivoPorKilo(idCultivo);
        }
        return Optional.empty();
    }

    private Optional<BigDecimal> precioDeCultivoPorKilo(Long idCultivo) {
        return consultaCultivo.precioPorTonelada(idCultivo)
                .filter(precio -> precio.compareTo(BigDecimal.ZERO) > 0)
                .map(precio -> precio.divide(KILOS_POR_TONELADA, 4, RoundingMode.HALF_UP));
    }

    private Optional<BigDecimal> promedioPonderadoPorKilo(Long idCultivo) {
        BigDecimal dinero = BigDecimal.ZERO;
        BigDecimal kilos = BigDecimal.ZERO;
        for (InventarioGrano inventario : consultaInventarioGrano.porCultivoMasReciente(idCultivo)) {
            if (!"DISPONIBLE".equals(inventario.getEstado())) {
                continue;
            }
            if (inventario.getCantidadDisponible() == null
                    || inventario.getCantidadDisponible().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (inventario.getCostoUnitario() == null
                    || inventario.getCostoUnitario().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal kilosPorUnidad = kilosPorUnidad(inventario.getUnidadMedida());
            if (kilosPorUnidad == null) {
                continue;
            }
            dinero = dinero.add(inventario.getCantidadDisponible().multiply(inventario.getCostoUnitario()));
            kilos = kilos.add(inventario.getCantidadDisponible().multiply(kilosPorUnidad));
        }
        if (kilos.compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }
        return Optional.of(dinero.divide(kilos, 4, RoundingMode.HALF_UP));
    }

    private static BigDecimal kilosPorUnidad(String unidad) {
        if (unidad == null) {
            return null;
        }
        return switch (unidad.trim().toLowerCase()) {
            case "kg", "kilo", "kilos", "kilogramo", "kilogramos" -> BigDecimal.ONE;
            case "ton", "t", "tn", "tonelada", "toneladas" -> KILOS_POR_TONELADA;
            case "qq", "quintal", "quintales" -> KILOS_POR_QUINTAL;
            default -> null;
        };
    }
}
