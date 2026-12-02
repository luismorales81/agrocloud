package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija el calendario, el filtro de estado, las labores de un lote y el conteo.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceConsultaCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private PlotRepository plotRepository;

    @InjectMocks
    private LaborService servicio;

    private LaborQueryService consulta;

    @BeforeEach
    void enlazarConsulta() {
        consulta = spy(new LaborQueryService());
        ReflectionTestUtils.setField(consulta, "laborRepository", laborRepository);
        ReflectionTestUtils.setField(consulta, "plotRepository", plotRepository);
        ReflectionTestUtils.setField(servicio, "laborQueryService", consulta);
    }

    @Test
    void calendarioSinLotesNoConsulta() {
        User usuario = new User();
        doReturn(List.of()).when(consulta).getLoteIdsByUser(usuario);

        assertTrue(servicio.getLaboresCalendarioPorRango(usuario, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)).isEmpty());

        verify(laborRepository, never()).findActivasCalendarioByLoteIdInAndFechaInicioBetween(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void calendarioConsultaElRangoDeLosLotesAccesibles() {
        User usuario = new User();
        Labor labor = new Labor();
        doReturn(List.of(9L)).when(consulta).getLoteIdsByUser(usuario);
        when(laborRepository.findActivasCalendarioByLoteIdInAndFechaInicioBetween(
                List.of(9L), LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)))
                .thenReturn(List.of(labor));

        assertEquals(List.of(labor), servicio.getLaboresCalendarioPorRango(
                usuario, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)));
    }

    @Test
    void sinFiltrosTraeLasLaboresDeLosLotes() {
        User usuario = new User();
        doReturn(List.of(9L)).when(consulta).getLoteIdsByUser(usuario);
        Labor labor = new Labor();
        when(laborRepository.findByLoteIdInWithFetch(List.of(9L))).thenReturn(List.of(labor));

        assertEquals(List.of(labor), servicio.getLaboresConFiltros(usuario, null, null, null, null, null));
    }

    @Test
    void realizadaSignificaCompletada() {
        User usuario = new User();
        doReturn(List.of(9L)).when(consulta).getLoteIdsByUser(usuario);
        when(laborRepository.findActivasFiltradasByLoteIdIn(
                List.of(9L), null, Labor.EstadoLabor.COMPLETADA, false, null, null, null))
                .thenReturn(List.of());

        assertTrue(servicio.getLaboresConFiltros(usuario, null, null, null, "  realizada  ", false).isEmpty());
    }

    @Test
    void vencidasNoFiltraPorEstadoYSiPorFecha() {
        User usuario = new User();
        doReturn(List.of(9L)).when(consulta).getLoteIdsByUser(usuario);
        when(laborRepository.findActivasFiltradasByLoteIdIn(
                List.of(9L), null, null, true, null, null, null))
                .thenReturn(List.of());

        assertTrue(servicio.getLaboresConFiltros(usuario, null, null, null, "vencidas", true).isEmpty());
    }

    @Test
    void estadoDesconocidoSinOtrosFiltrosTraeTodas() {
        User usuario = new User();
        doReturn(List.of(9L)).when(consulta).getLoteIdsByUser(usuario);
        when(laborRepository.findByLoteIdInWithFetch(List.of(9L))).thenReturn(List.of());

        assertTrue(servicio.getLaboresConFiltros(usuario, null, null, null, "desconocido", false).isEmpty());
    }

    @Test
    void loteInexistenteNoDevuelveLabores() {
        when(plotRepository.findById(9L)).thenReturn(Optional.empty());

        assertTrue(servicio.getLaboresByLote(9L, new User()).isEmpty());

        verify(laborRepository, never()).findByLoteIdOrderByFechaInicioDesc(9L);
    }

    @Test
    void elDuenoDelLoteVeSusLabores() {
        User usuario = new User();
        usuario.setId(7L);
        Plot lote = new Plot();
        lote.setId(9L);
        lote.setUser(usuario);
        Labor labor = new Labor();
        when(plotRepository.findById(9L)).thenReturn(Optional.of(lote));
        when(laborRepository.findByLoteIdOrderByFechaInicioDesc(9L)).thenReturn(List.of(labor));

        assertEquals(List.of(labor), servicio.getLaboresByLote(9L, usuario));
    }

    @Test
    void sinLotesAccesiblesElConteoEsCero() {
        User usuario = new User();
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of());

        assertEquals(0, servicio.contarLaboresPorUsuario(usuario));

        verify(laborRepository, never()).countByLoteIdIn(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void elConteoUsaLosLotesAccesibles() {
        User usuario = new User();
        Plot lote = new Plot();
        lote.setId(9L);
        when(plotRepository.findAccessibleByUser(usuario)).thenReturn(List.of(lote));
        when(laborRepository.countByLoteIdIn(List.of(9L))).thenReturn(3L);

        assertEquals(3L, servicio.contarLaboresPorUsuario(usuario));
    }
}
