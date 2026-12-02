package com.agrocloud.core.application.port;

import com.agrocloud.core.inventory.domain.InventarioGrano;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas y alta de inventario de grano sin abrir el repositorio.
 */
public interface ConsultaInventarioGrano {

    List<InventarioGrano> porCultivoMasReciente(Long idCultivo);

    Optional<InventarioGrano> porId(Long id);

    Optional<InventarioGrano> porCosecha(Long idCosecha);

    List<InventarioGrano> porUsuarioMasReciente(Long idUsuario);

    List<InventarioGrano> porUsuarioYEstadoMasReciente(Long idUsuario, String estado);

    InventarioGrano guardar(InventarioGrano inventario);
}
