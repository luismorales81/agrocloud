package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;

import java.math.BigDecimal;

/**
 * Descuenta los ingredientes de una receta al prepararla.
 * La implementación vive en porcinos.
 */
public interface DescuentoIngredientesReceta {

    void descontarIngredientesReceta(InsumoCompuesto receta, BigDecimal cantidadPreparada, User usuario);
}
