package com.agrocloud.core.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaUsuarioTest {

    @Mock
    private UserRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaUsuario adaptador;

    @Test
    void porId_delegaLaMismaConsulta() {
        User usuario = new User();
        when(repositorio.findById(8L)).thenReturn(Optional.of(usuario));

        assertSame(usuario, adaptador.porId(8L).orElseThrow());
    }
}
