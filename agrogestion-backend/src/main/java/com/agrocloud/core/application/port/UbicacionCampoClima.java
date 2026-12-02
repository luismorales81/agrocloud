package com.agrocloud.core.application.port;

import java.util.Optional;

/**
 * Punto del campo para consultar el clima. Vacío si el campo no existe o no tiene coordenadas.
 */
public interface UbicacionCampoClima {

    Optional<PuntoCampoClima> punto(Long idCampo);

    record PuntoCampoClima(String nombre, double latitud, double longitud) {
    }
}
