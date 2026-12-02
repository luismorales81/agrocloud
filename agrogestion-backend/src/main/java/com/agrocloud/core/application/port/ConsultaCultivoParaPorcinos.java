package com.agrocloud.core.application.port;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Lectura mínima de un cultivo para el módulo porcinos.
 * La implementación vive en cultivos. Porcinos no abre {@code CultivoRepository}.
 */
public interface ConsultaCultivoParaPorcinos {

    /**
     * @param idCultivo identificador del cultivo; nulo se trata como ausente
     * @return nombre persistido, o vacío si no existe o no tiene nombre
     */
    Optional<String> obtenerNombre(Long idCultivo);

    /**
     * @param idCultivo identificador del cultivo; nulo devuelve falso
     * @return verdadero solo si hay una fila con ese id
     */
    boolean existe(Long idCultivo);

    /**
     * @param idCultivo identificador del cultivo; nulo se trata como ausente
     * @return precio por tonelada cargado en el cultivo, o vacío si no existe o no tiene precio
     */
    Optional<BigDecimal> precioPorTonelada(Long idCultivo);
}
