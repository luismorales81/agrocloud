package com.agrocloud.avicola.ponedoras.application;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasAmbienteDiario;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasPostura;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasAmbienteDiarioRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasGalponRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasPosturaRepository;
import com.agrocloud.core.application.port.ConsultaPonedorasChat;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Lee ponedoras sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaPonedorasChat implements ConsultaPonedorasChat {

    private final AvicolaPonedorasGalponRepository galpones;
    private final AvicolaPonedorasPosturaRepository posturas;
    private final AvicolaPonedorasAmbienteDiarioRepository ambiente;

    public AdaptadorConsultaPonedorasChat(
            AvicolaPonedorasGalponRepository galpones,
            AvicolaPonedorasPosturaRepository posturas,
            AvicolaPonedorasAmbienteDiarioRepository ambiente) {
        this.galpones = galpones;
        this.posturas = posturas;
        this.ambiente = ambiente;
    }

    @Override
    public List<AvicolaPonedorasGalpon> galponesPorEmpresa(Long idEmpresa) {
        return galpones.buscarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasPostura> posturasPorGalpon(Long idGalpon, Long idEmpresa) {
        return posturas.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasAmbienteDiario> ambientePorGalponYFechas(
            Long idGalpon, Long idEmpresa, LocalDate desde, LocalDate hasta) {
        return ambiente.listarPorGalponYFechas(idGalpon, idEmpresa, desde, hasta);
    }
}
