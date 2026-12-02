package com.agrocloud.core.application;

import com.agrocloud.core.application.port.LibroEgresoCultivo;
import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.infrastructure.EgresoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Delega el libro de egresos sin que cultivos abra el repositorio.
 */
@Service
public class AdaptadorLibroEgresoCultivo implements LibroEgresoCultivo {

    private final EgresoRepository repositorio;

    public AdaptadorLibroEgresoCultivo(@Qualifier("egresoRepositoryCore") EgresoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Egreso guardar(Egreso egreso) {
        return repositorio.save(egreso);
    }

    @Override
    public List<Egreso> porUsuarioEntreFechas(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return repositorio.findByUserIdAndFechaBetweenOrderByFechaDesc(idUsuario, desde, hasta);
    }

    @Override
    public List<Egreso> porLoteEntreFechas(Long idLote, LocalDate desde, LocalDate hasta) {
        return repositorio.findByLoteIdAndFechaBetweenOrderByFechaDesc(idLote, desde, hasta);
    }

    @Override
    public List<Egreso> porTipoYUsuario(Egreso.TipoEgreso tipo, Long idUsuario) {
        return repositorio.findByTipoAndUserIdOrderByFechaDesc(tipo, idUsuario);
    }

    @Override
    public BigDecimal totalPorUsuarioYFecha(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return repositorio.calcularTotalEgresosPorUsuarioYFecha(idUsuario, desde, hasta);
    }

    @Override
    public BigDecimal totalPorLoteYFecha(Long idLote, LocalDate desde, LocalDate hasta) {
        return repositorio.calcularTotalEgresosPorLoteYFecha(idLote, desde, hasta);
    }
}
