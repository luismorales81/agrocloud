package com.agrocloud.lecheria.application;

import com.agrocloud.lecheria.model.entity.LecheriaAnimal;
import com.agrocloud.lecheria.repository.LecheriaAnimalRepository;
import com.agrocloud.lecheria.repository.LecheriaEventoSanitarioRepository;
import com.agrocloud.lecheria.repository.LecheriaRegistroOrdeneRepository;
import com.agrocloud.lecheria.repository.LecheriaVentaLecheRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaLecheriaChatTest {

    @Mock
    private LecheriaAnimalRepository animales;
    @Mock
    private LecheriaRegistroOrdeneRepository ordenes;
    @Mock
    private LecheriaEventoSanitarioRepository eventos;
    @Mock
    private LecheriaVentaLecheRepository ventas;
    @InjectMocks
    private AdaptadorConsultaLecheriaChat adaptador;

    @Test
    void animalesPorEmpresa_delegaLaMismaConsulta() {
        LecheriaAnimal animal = mock(LecheriaAnimal.class);
        when(animales.listarPorEmpresaId(4L)).thenReturn(List.of(animal));

        assertSame(animal, adaptador.animalesPorEmpresa(4L).get(0));
    }
}
