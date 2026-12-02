package com.agrocloud.core.application;

import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.infrastructure.IngresoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorRegistroIngresoTest {

    @Mock
    private IngresoRepository repositorio;

    @InjectMocks
    private AdaptadorRegistroIngreso adaptador;

    @Test
    void guardar_delegaElAlta() {
        Ingreso ingreso = new Ingreso();
        when(repositorio.save(ingreso)).thenReturn(ingreso);

        assertSame(ingreso, adaptador.guardar(ingreso));
    }
}
