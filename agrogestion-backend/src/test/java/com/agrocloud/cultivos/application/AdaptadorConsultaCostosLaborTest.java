package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.dto.DetalleBalanceDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaCostosLaborTest {

    @Mock
    private LaborRepository repositorioLabores;

    @InjectMocks
    private AdaptadorConsultaCostosLabor adaptador;

    @Test
    void costosPorUsuario_sinCosto_noEntra() {
        LocalDate inicio = LocalDate.of(2026, 1, 1);
        LocalDate fin = LocalDate.of(2026, 1, 31);
        Labor sinCosto = new Labor();
        when(repositorioLabores.findByUsuarioIdAndFechaInicioBetween(3L, inicio, fin))
                .thenReturn(List.of(sinCosto));

        assertTrue(adaptador.costosPorUsuario(3L, inicio, fin).isEmpty());
    }

    @Test
    void costosPorLote_sinDescripcion_armaElConceptoConElLote() {
        LocalDate inicio = LocalDate.of(2026, 3, 1);
        LocalDate fin = LocalDate.of(2026, 3, 31);
        Plot lote = new Plot();
        lote.setNombre("Norte");
        Labor labor = new Labor();
        labor.setTipoLabor(Labor.TipoLabor.SIEMBRA);
        labor.setFechaInicio(LocalDate.of(2026, 3, 4));
        labor.setCostoTotal(new BigDecimal("1500.50"));
        labor.setDescripcion("  ");
        labor.setLote(lote);
        when(repositorioLabores.findByLoteIdAndFechaInicioBetween(9L, inicio, fin))
                .thenReturn(List.of(labor));

        DetalleBalanceDTO detalle = adaptador.costosPorLote(9L, inicio, fin).get(0);

        assertEquals("COSTO", detalle.getTipo());
        assertEquals("SIEMBRA en lote Norte", detalle.getConcepto());
        assertEquals(new BigDecimal("1500.50"), detalle.getMonto());
        assertEquals("LABOR - SIEMBRA", detalle.getCategoria());
        assertEquals("Norte", detalle.getLote());
        assertEquals("  ", detalle.getDescripcion());
    }
}
