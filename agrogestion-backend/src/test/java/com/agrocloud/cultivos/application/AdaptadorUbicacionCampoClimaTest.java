package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorUbicacionCampoClimaTest {

    @Mock
    private FieldRepository repositorioCampos;

    @Test
    void punto_campoConDosVertices_devuelveElCentroYElNombre() {
        Field campo = new Field();
        campo.setNombre("Loma");
        campo.setCoordenadas("[{\"lat\":-28.0,\"lng\":-64.0},{\"lat\":-28.2,\"lng\":-64.2}]");
        when(repositorioCampos.findById(5L)).thenReturn(Optional.of(campo));
        AdaptadorUbicacionCampoClima adaptador = new AdaptadorUbicacionCampoClima(repositorioCampos, new ObjectMapper());

        var punto = adaptador.punto(5L);

        assertTrue(punto.isPresent());
        assertEquals("Loma", punto.get().nombre());
        assertEquals(-28.1, punto.get().latitud(), 0.0001);
        assertEquals(-64.1, punto.get().longitud(), 0.0001);
    }

    @Test
    void punto_campoAusente_esVacio() {
        when(repositorioCampos.findById(5L)).thenReturn(Optional.empty());
        AdaptadorUbicacionCampoClima adaptador = new AdaptadorUbicacionCampoClima(repositorioCampos, new ObjectMapper());

        assertTrue(adaptador.punto(5L).isEmpty());
    }
}
