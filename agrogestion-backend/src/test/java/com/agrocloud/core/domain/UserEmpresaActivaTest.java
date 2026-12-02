package com.agrocloud.core.domain;

import com.agrocloud.model.enums.EstadoUsuarioEmpresa;
import com.agrocloud.model.enums.RolEmpresa;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserEmpresaActivaTest {

    @Test
    void veDatosDeTodaLaEmpresa_soloSiElRolEsDeEsaEmpresa() {
        User usuario = new User();
        usuario.setUsuarioEmpresas(List.of(
                vinculo(1L, RolEmpresa.OPERARIO),
                vinculo(2L, RolEmpresa.JEFE_CAMPO)));

        assertTrue(usuario.veDatosDeTodaLaEmpresa(1L));
        assertTrue(usuario.veDatosDeTodaLaEmpresa(2L));
        assertFalse(usuario.veDatosDeTodaLaEmpresa(3L));
        assertFalse(usuario.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, 1L));
        assertTrue(usuario.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, 2L));
    }

    private UsuarioEmpresa vinculo(Long empresaId, RolEmpresa rol) {
        Empresa empresa = new Empresa();
        empresa.setId(empresaId);
        UsuarioEmpresa vinculo = new UsuarioEmpresa();
        vinculo.setEmpresa(empresa);
        vinculo.setRol(rol);
        vinculo.setEstado(EstadoUsuarioEmpresa.ACTIVO);
        return vinculo;
    }
}
