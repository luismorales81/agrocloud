package com.agrocloud.core.application;

import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.infrastructure.EgresoRepository;
import com.agrocloud.core.infrastructure.IngresoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaLibroChatTest {

    @Mock
    private IngresoRepository ingresos;

    @Mock
    private EgresoRepository egresos;

    @InjectMocks
    private AdaptadorConsultaLibroChat adaptador;

    private final LocalDate desde = LocalDate.of(2026, 1, 1);
    private final LocalDate hasta = LocalDate.of(2026, 3, 31);

    @Test
    void totales_deleganLasMismasConsultas() {
        when(ingresos.calcularTotalIngresosPorCampanaYFecha(3L, desde, hasta)).thenReturn(new BigDecimal("10"));
        when(ingresos.calcularTotalIngresosPorUsuarioYFecha(2L, desde, hasta)).thenReturn(new BigDecimal("8"));
        when(egresos.calcularTotalEgresosPorCampanaYFecha(3L, desde, hasta)).thenReturn(new BigDecimal("4"));
        when(egresos.calcularTotalEgresosPorUsuarioYFecha(2L, desde, hasta)).thenReturn(new BigDecimal("1"));

        assertEquals(new BigDecimal("10"), adaptador.totalIngresosPorCampana(3L, desde, hasta));
        assertEquals(new BigDecimal("8"), adaptador.totalIngresosPorUsuario(2L, desde, hasta));
        assertEquals(new BigDecimal("4"), adaptador.totalEgresosPorCampana(3L, desde, hasta));
        assertEquals(new BigDecimal("1"), adaptador.totalEgresosPorUsuario(2L, desde, hasta));
    }

    @Test
    void movimientos_deleganLasMismasConsultas() {
        Ingreso ingreso = new Ingreso();
        Egreso egreso = new Egreso();
        when(ingresos.findByCampanaIdAndFechaBetweenOrderByFechaDesc(3L, desde, hasta)).thenReturn(List.of(ingreso));
        when(ingresos.findByUserIdAndFechaBetweenOrderByFechaDesc(2L, desde, hasta)).thenReturn(List.of(ingreso));
        when(egresos.findByCampanaIdAndFechaBetweenOrderByFechaDesc(3L, desde, hasta)).thenReturn(List.of(egreso));
        when(egresos.findByUserIdAndFechaBetweenOrderByFechaDesc(2L, desde, hasta)).thenReturn(List.of(egreso));

        assertSame(ingreso, adaptador.ingresosPorCampana(3L, desde, hasta).get(0));
        assertSame(ingreso, adaptador.ingresosPorUsuario(2L, desde, hasta).get(0));
        assertSame(egreso, adaptador.egresosPorCampana(3L, desde, hasta).get(0));
        assertSame(egreso, adaptador.egresosPorUsuario(2L, desde, hasta).get(0));
    }
}
