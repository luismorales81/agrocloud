package com.agrocloud.avicola.crianza.application;

import com.agrocloud.avicola.crianza.model.entity.AvicolaConsumo;
import com.agrocloud.avicola.crianza.model.entity.AvicolaEventoSanitario;
import com.agrocloud.avicola.crianza.model.entity.AvicolaLote;
import com.agrocloud.avicola.crianza.model.entity.AvicolaMuerte;
import com.agrocloud.avicola.crianza.model.entity.AvicolaPesada;
import com.agrocloud.avicola.crianza.model.entity.AvicolaVenta;
import com.agrocloud.avicola.crianza.repository.AvicolaConsumoRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaEventoSanitarioRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaLoteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaMuerteRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaPesadaRepository;
import com.agrocloud.avicola.crianza.repository.AvicolaVentaRepository;
import com.agrocloud.core.application.port.ConsultaCrianzaTrazabilidad;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee crianza para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaCrianzaTrazabilidad implements ConsultaCrianzaTrazabilidad {

    private final AvicolaLoteRepository lotes;
    private final AvicolaPesadaRepository pesadas;
    private final AvicolaConsumoRepository consumos;
    private final AvicolaEventoSanitarioRepository sanidad;
    private final AvicolaMuerteRepository muertes;
    private final AvicolaVentaRepository ventas;

    public AdaptadorConsultaCrianzaTrazabilidad(
            AvicolaLoteRepository lotes,
            AvicolaPesadaRepository pesadas,
            AvicolaConsumoRepository consumos,
            AvicolaEventoSanitarioRepository sanidad,
            AvicolaMuerteRepository muertes,
            AvicolaVentaRepository ventas) {
        this.lotes = lotes;
        this.pesadas = pesadas;
        this.consumos = consumos;
        this.sanidad = sanidad;
        this.muertes = muertes;
        this.ventas = ventas;
    }

    @Override
    public Optional<AvicolaLote> lotePorIdYEmpresa(Long id, Long idEmpresa) {
        return lotes.buscarPorIdYEmpresaId(id, idEmpresa);
    }

    @Override
    public List<AvicolaPesada> pesadasPorLote(Long idLote, Long idEmpresa) {
        return pesadas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaConsumo> consumosPorLote(Long idLote, Long idEmpresa) {
        return consumos.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaEventoSanitario> sanidadPorLote(Long idLote, Long idEmpresa) {
        return sanidad.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaMuerte> muertesPorLote(Long idLote, Long idEmpresa) {
        return muertes.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }

    @Override
    public List<AvicolaVenta> ventasPorLote(Long idLote, Long idEmpresa) {
        return ventas.listarPorLoteIdYEmpresaId(idLote, idEmpresa);
    }
}
