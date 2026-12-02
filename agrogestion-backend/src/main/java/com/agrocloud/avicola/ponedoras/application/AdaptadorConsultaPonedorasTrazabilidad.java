package com.agrocloud.avicola.ponedoras.application;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasConsumo;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasEventoSanitario;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasMuerte;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasPostura;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasVentaHuevos;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasConsumoRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasEventoSanitarioRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasGalponRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasMuerteRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasPosturaRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasVentaHuevosRepository;
import com.agrocloud.core.application.port.ConsultaPonedorasTrazabilidad;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee ponedoras para el expediente sin que trazabilidad abra los repositorios.
 */
@Service
public class AdaptadorConsultaPonedorasTrazabilidad implements ConsultaPonedorasTrazabilidad {

    private final AvicolaPonedorasGalponRepository galpones;
    private final AvicolaPonedorasPosturaRepository posturas;
    private final AvicolaPonedorasConsumoRepository consumos;
    private final AvicolaPonedorasMuerteRepository muertes;
    private final AvicolaPonedorasEventoSanitarioRepository sanidad;
    private final AvicolaPonedorasVentaHuevosRepository ventas;

    public AdaptadorConsultaPonedorasTrazabilidad(
            AvicolaPonedorasGalponRepository galpones,
            AvicolaPonedorasPosturaRepository posturas,
            AvicolaPonedorasConsumoRepository consumos,
            AvicolaPonedorasMuerteRepository muertes,
            AvicolaPonedorasEventoSanitarioRepository sanidad,
            AvicolaPonedorasVentaHuevosRepository ventas) {
        this.galpones = galpones;
        this.posturas = posturas;
        this.consumos = consumos;
        this.muertes = muertes;
        this.sanidad = sanidad;
        this.ventas = ventas;
    }

    @Override
    public Optional<AvicolaPonedorasGalpon> galponPorIdYEmpresa(Long id, Long idEmpresa) {
        return galpones.buscarPorIdYEmpresaId(id, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasPostura> posturasPorGalpon(Long idGalpon, Long idEmpresa) {
        return posturas.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasConsumo> consumosPorGalpon(Long idGalpon, Long idEmpresa) {
        return consumos.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasMuerte> muertesPorGalpon(Long idGalpon, Long idEmpresa) {
        return muertes.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasEventoSanitario> sanidadPorGalpon(Long idGalpon, Long idEmpresa) {
        return sanidad.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }

    @Override
    public List<AvicolaPonedorasVentaHuevos> ventasPorGalpon(Long idGalpon, Long idEmpresa) {
        return ventas.buscarPorGalponIdYEmpresaId(idGalpon, idEmpresa);
    }
}
