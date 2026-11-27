package com.agrocloud.exception;

/**
 * Se presentó un refresh que ya había sido rotado o revocado.
 */
public class ReutilizacionTokenRefrescoException extends RuntimeException {

    public ReutilizacionTokenRefrescoException() {
        super("El refresh ya no es válido");
    }
}
