package com.agrocloud.avicola.huevos.application;

import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoConsumo;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoEventoSanitario;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoLote;
import com.agrocloud.avicola.huevos.model.entity.AvicolaHuevoProduccionDiaria;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoConsumoRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoEventoSanitarioRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoLoteRepository;
import com.agrocloud.avicola.huevos.repository.AvicolaHuevoProduccionDiariaRepository;
import com.agrocloud.core.application.port.ConsultaHuevosTrazabilidad;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee huevos para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaHuevosTrazabilidad implements ConsultaHuevosTrazabilidad {

    private final AvicolaHuevoLoteRepository lotes;
    private final AvicolaHuevoProduccionDiariaRepository produccion;
    private final AvicolaHuevoConsumoRepository consumos;
    private final AvicolaHuevoEventoSanitarioRepository sanidad;

    public AdaptadorConsultaHuevosTrazabilidad(
            AvicolaHuevoLoteRepository lotes,
            AvicolaHuevoProduccionDiariaRepository produccion,
            AvicolaHuevoConsumoRepository consumos,
            AvicolaHuevoEventoSanitarioRepository sanidad) {
        this.lotes = lotes;
        this.produccion = produccion;
        this.consumos = consumos;
        this.sanidad = sanidad;
    }

    @Override
    public Optional<AvicolaHuevoLote> lotePorIdYEmpresa(Long id, Long idEmpresa) {
        return lotes.buscarPorIdYEmpresaId(id, idEmpresa);
    }

    @Override
    public List<AvicolaHuevoProduccionDiaria> produccionPorLote(Long idLote, Long idEmpresa) {
        return produccion.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaHuevoConsumo> consumosPorLote(Long idLote, Long idEmpresa) {
        return consumos.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaHuevoEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa) {
        return sanidad.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }
}
