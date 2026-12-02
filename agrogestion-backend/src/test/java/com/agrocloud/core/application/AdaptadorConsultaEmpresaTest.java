package com.agrocloud.core.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaEmpresaTest {

    @Mock
    private EmpresaRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaEmpresa adaptador;

    @Test
    void porId_delegaLaMismaConsulta() {
        Empresa empresa = new Empresa();
        when(repositorio.findById(6L)).thenReturn(Optional.of(empresa));

        assertSame(empresa, adaptador.porId(6L).orElseThrow());
    }

    @Test
    void activas_delegaLaMismaConsulta() {
        List<Empresa> empresas = List.of(new Empresa());
        when(repositorio.findByActivoTrue()).thenReturn(empresas);

        assertSame(empresas, adaptador.activas());
    }
}
