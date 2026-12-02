package com.agrocloud.core.application;

import com.agrocloud.core.application.port.ConsultaLibroChat;
import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.infrastructure.EgresoRepository;
import com.agrocloud.core.infrastructure.IngresoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Lee el libro sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaLibroChat implements ConsultaLibroChat {

    private final IngresoRepository ingresos;
    private final EgresoRepository egresos;

    public AdaptadorConsultaLibroChat(
            @Qualifier("ingresoRepositoryCore") IngresoRepository ingresos,
            @Qualifier("egresoRepositoryCore") EgresoRepository egresos) {
        this.ingresos = ingresos;
        this.egresos = egresos;
    }

    @Override
    public BigDecimal totalIngresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta) {
        return ingresos.calcularTotalIngresosPorCampanaYFecha(idCampana, desde, hasta);
    }

    @Override
    public BigDecimal totalIngresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return ingresos.calcularTotalIngresosPorUsuarioYFecha(idUsuario, desde, hasta);
    }

    @Override
    public BigDecimal totalEgresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta) {
        return egresos.calcularTotalEgresosPorCampanaYFecha(idCampana, desde, hasta);
    }

    @Override
    public BigDecimal totalEgresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return egresos.calcularTotalEgresosPorUsuarioYFecha(idUsuario, desde, hasta);
    }

    @Override
    public List<Ingreso> ingresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta) {
        return ingresos.findByCampanaIdAndFechaBetweenOrderByFechaDesc(idCampana, desde, hasta);
    }

    @Override
    public List<Ingreso> ingresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return ingresos.findByUserIdAndFechaBetweenOrderByFechaDesc(idUsuario, desde, hasta);
    }

    @Override
    public List<Egreso> egresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta) {
        return egresos.findByCampanaIdAndFechaBetweenOrderByFechaDesc(idCampana, desde, hasta);
    }

    @Override
    public List<Egreso> egresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta) {
        return egresos.findByUserIdAndFechaBetweenOrderByFechaDesc(idUsuario, desde, hasta);
    }
}
