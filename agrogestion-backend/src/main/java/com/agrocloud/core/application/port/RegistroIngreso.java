package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Ingreso;

/**
 * Alta de un ingreso del libro.
 */
public interface RegistroIngreso {

    Ingreso guardar(Ingreso ingreso);
}
