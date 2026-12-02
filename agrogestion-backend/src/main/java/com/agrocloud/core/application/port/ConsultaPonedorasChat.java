package com.agrocloud.core.application.port;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasAmbienteDiario;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasPostura;

import java.time.LocalDate;
import java.util.List;

/**
 * Lecturas de ponedoras que el chat usa sin abrir los repositorios.
 */
public interface ConsultaPonedorasChat {

    List<AvicolaPonedorasGalpon> galponesPorEmpresa(Long idEmpresa);

    List<AvicolaPonedorasPostura> posturasPorGalpon(Long idGalpon, Long idEmpresa);

    List<AvicolaPonedorasAmbienteDiario> ambientePorGalponYFechas(
            Long idGalpon, Long idEmpresa, LocalDate desde, LocalDate hasta);
}
