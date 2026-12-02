package com.agrocloud.core.application;

import com.agrocloud.core.domain.Recordatorio;
import com.agrocloud.core.infrastructure.RecordatorioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorRegistroRecordatorioTest {

    @Mock
    private RecordatorioRepository repositorio;

    @InjectMocks
    private AdaptadorRegistroRecordatorio adaptador;

    @Test
    void guardar_delegaElAlta() {
        Recordatorio recordatorio = mock(Recordatorio.class);
        when(repositorio.save(recordatorio)).thenReturn(recordatorio);

        assertSame(recordatorio, adaptador.guardar(recordatorio));
    }

    @Test
    void porcinosPorRango_delegaLaMismaConsulta() {
        LocalDate desde = LocalDate.of(2026, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 31);
        List<Recordatorio> recordatorios = List.of(mock(Recordatorio.class));
        when(repositorio.findRecordatoriosPorcinosPorRango(desde, hasta)).thenReturn(recordatorios);

        assertSame(recordatorios, adaptador.porcinosPorRango(desde, hasta));
    }
}
