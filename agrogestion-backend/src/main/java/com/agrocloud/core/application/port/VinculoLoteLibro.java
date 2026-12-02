package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;

/**
 * Vincula una línea del libro con un lote de cultivos.
 * Si el lote no existe, lanza {@link IllegalArgumentException} con el mensaje "El lote no existe".
 */
public interface VinculoLoteLibro {

    void vincularEnEgreso(Egreso egreso, Long idLote);

    void vincularEnIngreso(Ingreso ingreso, Long idLote);

    /**
     * Asigna el lote persistido. Si no existe, el egreso no cambia y devuelve falso.
     */
    boolean asignarEnEgresoSiExiste(Egreso egreso, Long idLote);

    /**
     * Verdadero solo si el lote existe y el usuario del lote es el indicado.
     * No modifica el ingreso.
     */
    boolean loteEsDelUsuario(Long idLote, Long idUsuario);
}
