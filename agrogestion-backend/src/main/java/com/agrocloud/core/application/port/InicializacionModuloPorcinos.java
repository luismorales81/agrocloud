package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Empresa;

/**
 * Datos iniciales del módulo porcinos al habilitarlo por primera vez.
 */
public interface InicializacionModuloPorcinos {

    void inicializarDatosPorDefecto(Empresa empresa);
}
