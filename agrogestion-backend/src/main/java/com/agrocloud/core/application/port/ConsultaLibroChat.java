package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Totales y movimientos del libro que el chat resume sin abrir los repositorios.
 */
public interface ConsultaLibroChat {

    BigDecimal totalIngresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta);

    BigDecimal totalIngresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta);

    BigDecimal totalEgresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta);

    BigDecimal totalEgresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta);

    List<Ingreso> ingresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta);

    List<Ingreso> ingresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta);

    List<Egreso> egresosPorCampana(Long idCampana, LocalDate desde, LocalDate hasta);

    List<Egreso> egresosPorUsuario(Long idUsuario, LocalDate desde, LocalDate hasta);
}
