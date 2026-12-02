package com.agrocloud.core.application;

import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.infrastructure.EgresoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorLibroEgresoCultivoTest {

    @Mock
    private EgresoRepository repositorio;

    @InjectMocks
    private AdaptadorLibroEgresoCultivo adaptador;

    @Test
    void guardar_delegaElAlta() {
        Egreso egreso = new Egreso();
        when(repositorio.save(egreso)).thenReturn(egreso);

        assertSame(egreso, adaptador.guardar(egreso));
    }

    @Test
    void porUsuarioEntreFechas_delegaLaMismaConsulta() {
        LocalDate desde = LocalDate.of(2025, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 1);
        List<Egreso> egresos = List.of(new Egreso());
        when(repositorio.findByUserIdAndFechaBetweenOrderByFechaDesc(4L, desde, hasta)).thenReturn(egresos);

        assertSame(egresos, adaptador.porUsuarioEntreFechas(4L, desde, hasta));
    }

    @Test
    void porLoteEntreFechas_delegaLaMismaConsulta() {
        LocalDate desde = LocalDate.of(2025, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 1);
        List<Egreso> egresos = List.of(new Egreso());
        when(repositorio.findByLoteIdAndFechaBetweenOrderByFechaDesc(9L, desde, hasta)).thenReturn(egresos);

        assertSame(egresos, adaptador.porLoteEntreFechas(9L, desde, hasta));
    }

    @Test
    void porTipoYUsuario_delegaLaMismaConsulta() {
        List<Egreso> egresos = List.of(new Egreso());
        when(repositorio.findByTipoAndUserIdOrderByFechaDesc(Egreso.TipoEgreso.INSUMO, 4L)).thenReturn(egresos);

        assertSame(egresos, adaptador.porTipoYUsuario(Egreso.TipoEgreso.INSUMO, 4L));
    }

    @Test
    void totalPorUsuarioYFecha_delegaLaMismaConsulta() {
        LocalDate desde = LocalDate.of(2025, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 1);
        BigDecimal total = new BigDecimal("12.50");
        when(repositorio.calcularTotalEgresosPorUsuarioYFecha(4L, desde, hasta)).thenReturn(total);

        assertSame(total, adaptador.totalPorUsuarioYFecha(4L, desde, hasta));
    }

    @Test
    void totalPorLoteYFecha_delegaLaMismaConsulta() {
        LocalDate desde = LocalDate.of(2025, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 1);
        BigDecimal total = new BigDecimal("8.00");
        when(repositorio.calcularTotalEgresosPorLoteYFecha(9L, desde, hasta)).thenReturn(total);

        assertSame(total, adaptador.totalPorLoteYFecha(9L, desde, hasta));
    }
}
