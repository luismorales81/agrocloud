package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.Recordatorio;

import java.time.LocalDate;
import java.util.List;

/**
 * Alta y lectura de recordatorios que usan otros módulos.
 */
public interface RegistroRecordatorio {

    Recordatorio guardar(Recordatorio recordatorio);

    List<Recordatorio> porcinosPorRango(LocalDate fechaInicio, LocalDate fechaFin);
}
