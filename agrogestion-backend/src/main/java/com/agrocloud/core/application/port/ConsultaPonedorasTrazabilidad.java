package com.agrocloud.core.application.port;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasConsumo;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasEventoSanitario;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasMuerte;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasPostura;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasVentaHuevos;

import java.util.List;
import java.util.Optional;

/**
 * Lecturas de ponedoras que usa el expediente de trazabilidad.
 */
public interface ConsultaPonedorasTrazabilidad {

    Optional<AvicolaPonedorasGalpon> galponPorIdYEmpresa(Long id, Long idEmpresa);

    List<AvicolaPonedorasPostura> posturasPorGalpon(Long idGalpon, Long idEmpresa);

    List<AvicolaPonedorasConsumo> consumosPorGalpon(Long idGalpon, Long idEmpresa);

    List<AvicolaPonedorasMuerte> muertesPorGalpon(Long idGalpon, Long idEmpresa);

    List<AvicolaPonedorasEventoSanitario> sanidadPorGalpon(Long idGalpon, Long idEmpresa);

    List<AvicolaPonedorasVentaHuevos> ventasPorGalpon(Long idGalpon, Long idEmpresa);
}
