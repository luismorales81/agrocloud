package com.agrocloud.exception;

/**
 * El establecimiento gratuito superó los 4 meses. Los datos siguen guardados.
 */
public class PruebaVencidaException extends RuntimeException {

    public PruebaVencidaException() {
        super("La prueba gratuita de 4 meses terminó. Tus datos siguen guardados. Escribinos para seguir usando AgroCloud.");
    }
}
