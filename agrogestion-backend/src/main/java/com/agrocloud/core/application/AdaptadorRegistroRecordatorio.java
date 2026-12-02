package com.agrocloud.core.application;

import com.agrocloud.core.application.port.RegistroRecordatorio;
import com.agrocloud.core.domain.Recordatorio;
import com.agrocloud.core.infrastructure.RecordatorioRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Delega el alta y la consulta de recordatorios porcinos.
 */
@Service
public class AdaptadorRegistroRecordatorio implements RegistroRecordatorio {

    private final RecordatorioRepository repositorio;

    public AdaptadorRegistroRecordatorio(RecordatorioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Recordatorio guardar(Recordatorio recordatorio) {
        return repositorio.save(recordatorio);
    }

    @Override
    public List<Recordatorio> porcinosPorRango(LocalDate fechaInicio, LocalDate fechaFin) {
        return repositorio.findRecordatoriosPorcinosPorRango(fechaInicio, fechaFin);
    }
}
