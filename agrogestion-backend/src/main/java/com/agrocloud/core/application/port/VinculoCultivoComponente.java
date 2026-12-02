package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.ComponenteInsumoCompuesto;

/**
 * Sustituye el cultivo del componente por la fila persistida, si existe.
 * Si no hay fila, el componente conserva la referencia que ya tenía.
 */
public interface VinculoCultivoComponente {

    void reemplazarPorPersistidoSiExiste(ComponenteInsumoCompuesto componente, Long idCultivo);
}
