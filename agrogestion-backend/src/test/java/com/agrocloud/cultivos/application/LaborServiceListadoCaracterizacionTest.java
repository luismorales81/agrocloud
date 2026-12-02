package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.dto.FiltrosLaboresDTO;
import com.agrocloud.dto.LaborDetalladoDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fija el armado del listado detallado: costos, orden de página y búsqueda recortada.
 */
@ExtendWith(MockitoExtension.class)
class LaborServiceListadoCaracterizacionTest {

    @Mock
    private LaborRepository laborRepository;

    @Mock
    private LaborMaquinariaRepository laborMaquinariaRepository;

    @Mock
    private LaborManoObraRepository laborManoObraRepository;

    @Mock
    private LaborInsumoRepository laborInsumoRepository;

    @Mock
    private LaborQueryService laborQueryService;

    @InjectMocks
    private LaborService servicio;

    @BeforeEach
    void enlazarListado() {
        ReflectionTestUtils.setField(servicio, "listadoLabor", new ListadoLabor(
                laborRepository, laborMaquinariaRepository, laborManoObraRepository,
                laborInsumoRepository, laborQueryService));
    }

    @Test
    void listaVaciaNoConsultaLasLineas() {
        User usuario = org.mockito.Mockito.mock(User.class);
        when(laborQueryService.getLaboresByUser(usuario)).thenReturn(List.of());

        assertTrue(servicio.getLaboresDetalladasByUser(usuario).isEmpty());

        verify(laborMaquinariaRepository, never()).findByLaborIdIn(any());
    }

    @Test
    void sumaCostosYMarcaVencida() {
        Labor labor = new Labor();
        labor.setId(4L);
        labor.setTipoLabor(Labor.TipoLabor.RIEGO);
        labor.setDescripcion("Riego del lote");
        labor.setEstado(Labor.EstadoLabor.PLANIFICADA);
        labor.setFechaInicio(LocalDate.now().minusDays(2));
        labor.setCostoTotal(new BigDecimal("99"));
        labor.setActivo(true);
        Plot lote = new Plot();
        lote.setId(9L);
        lote.setNombre("Norte");
        lote.setAreaHectareas(new BigDecimal("12.5"));
        lote.setCultivoActual("Maíz");
        Field campo = new Field();
        campo.setNombre("La Estancia");
        lote.setCampo(campo);
        labor.setLote(lote);
        User dueno = new User();
        dueno.setId(7L);
        labor.setUsuario(dueno);

        LaborMaquinaria maquinaria = new LaborMaquinaria();
        maquinaria.setLabor(labor);
        maquinaria.setCosto(new BigDecimal("3"));
        LaborManoObra mano = new LaborManoObra();
        mano.setLabor(labor);
        mano.setCostoTotal(new BigDecimal("5"));
        mano.setHorasTrabajo(new BigDecimal("2"));
        LaborManoObra manoSinHoras = new LaborManoObra();
        manoSinHoras.setLabor(labor);
        manoSinHoras.setCostoTotal(new BigDecimal("1"));
        Insumo insumo = new Insumo();
        insumo.setId(8L);
        insumo.setNombre("Urea");
        insumo.setTipo(Insumo.TipoInsumo.FERTILIZANTE);
        LaborInsumo linea = new LaborInsumo();
        linea.setLabor(labor);
        linea.setInsumo(insumo);
        linea.setCostoTotal(new BigDecimal("8"));

        User usuario = org.mockito.Mockito.mock(User.class);
        when(laborQueryService.getLaboresByUser(usuario)).thenReturn(List.of(labor));
        when(laborMaquinariaRepository.findByLaborIdIn(List.of(4L))).thenReturn(List.of(maquinaria));
        when(laborManoObraRepository.findByLaborIdIn(List.of(4L))).thenReturn(List.of(mano, manoSinHoras));
        when(laborInsumoRepository.findByLaborIdInWithInsumo(List.of(4L))).thenReturn(List.of(linea));

        LaborDetalladoDTO dto = servicio.getLaboresDetalladasByUser(usuario).get(0);

        assertEquals("RIEGO", dto.getTipo());
        assertEquals(0, dto.getCostoBase().compareTo(new BigDecimal("8")));
        assertEquals(0, dto.getCostoMaquinaria().compareTo(new BigDecimal("3")));
        assertEquals(0, dto.getCostoManoObra().compareTo(new BigDecimal("6")));
        assertEquals(0, dto.getCostoInsumos().compareTo(new BigDecimal("8")));
        assertEquals(0, dto.getHorasTrabajo().compareTo(new BigDecimal("2")));
        assertEquals("Norte", dto.getLoteNombre());
        assertEquals("La Estancia", dto.getLoteCampo());
        assertEquals("PROPIA", dto.getMaquinarias().get(0).getTipo());
        assertEquals("FERTILIZANTE", dto.getInsumosUsados().get(0).getInsumoTipo());
        assertTrue(dto.getOverdue());
    }

    @Test
    void sinLotesLaPaginaQuedaVacia() {
        User usuario = org.mockito.Mockito.mock(User.class);
        when(laborQueryService.getLoteIdsByUser(usuario)).thenReturn(List.of());

        Page<LaborDetalladoDTO> pagina = servicio.getLaboresDetalladasPaginadas(usuario, PageRequest.of(0, 10));

        assertTrue(pagina.getContent().isEmpty());
        assertEquals(0, pagina.getTotalElements());
        verify(laborRepository, never()).findLaborIdsByLoteIdIn(any(), any());
    }

    @Test
    void laPaginaRespetaElOrdenDeLosIdentificadores() {
        User usuario = org.mockito.Mockito.mock(User.class);
        Pageable pagina = PageRequest.of(0, 10);
        when(laborQueryService.getLoteIdsByUser(usuario)).thenReturn(List.of(9L));
        when(laborRepository.findLaborIdsByLoteIdIn(List.of(9L), pagina))
                .thenReturn(new PageImpl<>(List.of(2L, 1L), pagina, 2));
        Labor segunda = new Labor();
        segunda.setId(2L);
        segunda.setEstado(Labor.EstadoLabor.PLANIFICADA);
        Labor primera = new Labor();
        primera.setId(1L);
        primera.setEstado(Labor.EstadoLabor.PLANIFICADA);
        when(laborRepository.findByIdInWithFetch(List.of(2L, 1L)))
                .thenReturn(new java.util.ArrayList<>(List.of(primera, segunda)));
        when(laborMaquinariaRepository.findByLaborIdIn(any())).thenReturn(List.of());
        when(laborManoObraRepository.findByLaborIdIn(any())).thenReturn(List.of());
        when(laborInsumoRepository.findByLaborIdInWithInsumo(any())).thenReturn(List.of());

        Page<LaborDetalladoDTO> resultado = servicio.getLaboresDetalladasPaginadas(usuario, pagina);

        assertEquals(2L, resultado.getContent().get(0).getId());
        assertEquals(1L, resultado.getContent().get(1).getId());
    }

    @Test
    void laBusquedaSeRecortaAntesDeConsultar() {
        User usuario = org.mockito.Mockito.mock(User.class);
        Pageable pagina = PageRequest.of(0, 10);
        when(laborQueryService.getLoteIdsByUser(usuario)).thenReturn(List.of(9L));
        when(laborRepository.findLaborIdsFiltradasByLoteIdIn(
                eq(List.of(9L)), eq(3L), eq(Labor.EstadoLabor.PLANIFICADA), eq(true), eq("riego"), eq(pagina)))
                .thenReturn(new PageImpl<>(List.of(), pagina, 4));
        FiltrosLaboresDTO filtros = new FiltrosLaboresDTO(3L, Labor.EstadoLabor.PLANIFICADA, true, "  riego  ");

        Page<LaborDetalladoDTO> resultado = servicio.getLaboresDetalladasPaginadas(usuario, pagina, filtros);

        assertTrue(resultado.getContent().isEmpty());
        assertEquals(4, resultado.getTotalElements());
    }

    @Test
    void sinPermisoNoDevuelveElDetalle() {
        User usuario = org.mockito.Mockito.mock(User.class);
        when(laborQueryService.getLaborById(4L, usuario)).thenReturn(Optional.empty());

        assertFalse(servicio.getLaborDetalladaById(4L, usuario).isPresent());
    }
}
