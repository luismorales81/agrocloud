package com.agrocloud.core.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.model.enums.EstadoEmpresa;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VigenciaPruebaTest {

    @Test
    void elDiaDeFinSigueVigente() {
        Empresa empresa = empresaEnPrueba(LocalDate.now());
        assertTrue(empresa.isTrialActivo());
        assertTrue(empresa.isActiva());
    }

    @Test
    void elDiaSiguienteAlFinNoOpera() {
        Empresa empresa = empresaEnPrueba(LocalDate.now().minusDays(1));
        assertFalse(empresa.isTrialActivo());
        assertFalse(empresa.isActiva());
    }

    @Test
    void cuentaActivaDeAdministradorNoSeCortaPorLaFecha() {
        Empresa empresa = new Empresa();
        empresa.setActivo(true);
        empresa.setEstado(EstadoEmpresa.ACTIVO);
        empresa.setFechaInicioTrial(LocalDate.now().minusYears(1));
        empresa.setFechaFinTrial(LocalDate.now().minusMonths(8));
        assertTrue(empresa.isActiva());
    }

    private Empresa empresaEnPrueba(LocalDate fin) {
        Empresa empresa = new Empresa();
        empresa.setActivo(true);
        empresa.setEstado(EstadoEmpresa.TRIAL);
        empresa.setFechaInicioTrial(fin.minusMonths(AuthService.MESES_PRUEBA_GRATUITA));
        empresa.setFechaFinTrial(fin);
        return empresa;
    }
}
