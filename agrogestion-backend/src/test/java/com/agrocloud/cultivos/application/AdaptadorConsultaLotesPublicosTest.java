package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.PlotDTO;
import com.agrocloud.model.enums.EstadoLote;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaLotesPublicosTest {

    @Mock
    private PlotRepository repositorioLotes;

    @InjectMocks
    private AdaptadorConsultaLotesPublicos adaptador;

    @Test
    void activos_armaElMismoDto() {
        Plot lote = new Plot();
        lote.setId(4L);
        lote.setNombre("Norte");
        lote.setDescripcion("Bajo");
        lote.setAreaHectareas(new BigDecimal("12.5"));
        lote.setEstado(EstadoLote.DISPONIBLE);
        lote.setTipoSuelo("Arcilloso");
        lote.setActivo(true);
        Field campo = new Field();
        campo.setId(8L);
        lote.setCampo(campo);
        User usuario = new User();
        usuario.setId(2L);
        lote.setUser(usuario);
        when(repositorioLotes.findByActivoTrue()).thenReturn(List.of(lote));

        List<PlotDTO> dtos = adaptador.activos();

        assertEquals(1, dtos.size());
        assertEquals(4L, dtos.get(0).getId());
        assertEquals("Norte", dtos.get(0).getNombre());
        assertEquals("DISPONIBLE", dtos.get(0).getEstado());
        assertEquals(8L, dtos.get(0).getCampoId());
        assertEquals(2L, dtos.get(0).getUserId());
    }
}
