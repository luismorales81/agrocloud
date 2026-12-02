package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.inventory.domain.InsumoCompuesto;

import java.util.Optional;

/**
 * Lecturas de insumo compuesto que porcinos necesita sin abrir el repositorio.
 */
public interface ConsultaInsumoCompuesto {

    Optional<InsumoCompuesto> porId(Long id);

    Optional<InsumoCompuesto> activoPorEmpresaYNombre(Empresa empresa, String nombre);
}
