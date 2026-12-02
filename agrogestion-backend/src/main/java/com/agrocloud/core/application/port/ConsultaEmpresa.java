package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Empresa;

import java.util.List;
import java.util.Optional;

/**
 * Lectura de empresas.
 */
public interface ConsultaEmpresa {

    Optional<Empresa> porId(Long id);

    List<Empresa> activas();
}
