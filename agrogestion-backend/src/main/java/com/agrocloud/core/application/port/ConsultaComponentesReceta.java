package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;

import java.util.List;

/**
 * Ingredientes persistidos de una receta. La implementación vive en inventario.
 */
public interface ConsultaComponentesReceta {

    List<ComponenteInsumoCompuesto> deReceta(InsumoCompuesto receta);
}
