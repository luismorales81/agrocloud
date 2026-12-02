package com.agrocloud.core.application.port;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Precio por kilo de un grano propio para valuar una ración.
 * Vacío significa que no hay precio y la ración no debe completarse.
 */
public interface PrecioGranoPropio {

    Optional<BigDecimal> porKilo(Long idCultivo, Long idEmpresa);
}
