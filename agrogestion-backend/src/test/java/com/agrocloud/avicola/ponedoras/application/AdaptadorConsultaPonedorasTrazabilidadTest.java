package com.agrocloud.avicola.ponedoras.application;

import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasConsumo;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasEventoSanitario;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasGalpon;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasMuerte;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasPostura;
import com.agrocloud.avicola.ponedoras.model.entity.AvicolaPonedorasVentaHuevos;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasConsumoRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasEventoSanitarioRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasGalponRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasMuerteRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasPosturaRepository;
import com.agrocloud.avicola.ponedoras.repository.AvicolaPonedorasVentaHuevosRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaPonedorasTrazabilidadTest {

    @Mock private AvicolaPonedorasGalponRepository galpones;
    @Mock private AvicolaPonedorasPosturaRepository posturas;
    @Mock private AvicolaPonedorasConsumoRepository consumos;
    @Mock private AvicolaPonedorasMuerteRepository muertes;
    @Mock private AvicolaPonedorasEventoSanitarioRepository sanidad;
    @Mock private AvicolaPonedorasVentaHuevosRepository ventas;
    @InjectMocks private AdaptadorConsultaPonedorasTrazabilidad adaptador;

    @Test
    void delegaLasMismasConsultas() {
        AvicolaPonedorasGalpon galpon = mock(AvicolaPonedorasGalpon.class);
        AvicolaPonedorasPostura postura = mock(AvicolaPonedorasPostura.class);
        AvicolaPonedorasConsumo consumo = mock(AvicolaPonedorasConsumo.class);
        AvicolaPonedorasMuerte muerte = mock(AvicolaPonedorasMuerte.class);
        AvicolaPonedorasEventoSanitario evento = mock(AvicolaPonedorasEventoSanitario.class);
        AvicolaPonedorasVentaHuevos venta = mock(AvicolaPonedorasVentaHuevos.class);
        when(galpones.buscarPorIdYEmpresaId(1L, 2L)).thenReturn(Optional.of(galpon));
        when(posturas.buscarPorGalponIdYEmpresaId(1L, 2L)).thenReturn(List.of(postura));
        when(consumos.buscarPorGalponIdYEmpresaId(1L, 2L)).thenReturn(List.of(consumo));
        when(muertes.buscarPorGalponIdYEmpresaId(1L, 2L)).thenReturn(List.of(muerte));
        when(sanidad.buscarPorGalponIdYEmpresaId(1L, 2L)).thenReturn(List.of(evento));
        when(ventas.buscarPorGalponIdYEmpresaId(1L, 2L)).thenReturn(List.of(venta));

        assertSame(galpon, adaptador.galponPorIdYEmpresa(1L, 2L).orElseThrow());
        assertSame(postura, adaptador.posturasPorGalpon(1L, 2L).get(0));
        assertSame(consumo, adaptador.consumosPorGalpon(1L, 2L).get(0));
        assertSame(muerte, adaptador.muertesPorGalpon(1L, 2L).get(0));
        assertSame(evento, adaptador.sanidadPorGalpon(1L, 2L).get(0));
        assertSame(venta, adaptador.ventasPorGalpon(1L, 2L).get(0));
    }
}
