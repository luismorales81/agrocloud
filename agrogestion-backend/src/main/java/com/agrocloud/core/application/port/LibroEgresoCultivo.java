package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Egreso;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Alta y lecturas de egresos que usa el módulo de cultivos.
 */
public interface LibroEgresoCultivo {

    Egreso guardar(Egreso egreso);

    List<Egreso> porUsuarioEntreFechas(Long idUsuario, LocalDate desde, LocalDate hasta);

    List<Egreso> porLoteEntreFechas(Long idLote, LocalDate desde, LocalDate hasta);

    List<Egreso> porTipoYUsuario(Egreso.TipoEgreso tipo, Long idUsuario);

    BigDecimal totalPorUsuarioYFecha(Long idUsuario, LocalDate desde, LocalDate hasta);

    BigDecimal totalPorLoteYFecha(Long idLote, LocalDate desde, LocalDate hasta);
}
