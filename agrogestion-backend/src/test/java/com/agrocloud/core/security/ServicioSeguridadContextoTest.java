package com.agrocloud.core.security;

import com.agrocloud.core.application.EmpresaContextService;
import com.agrocloud.core.application.UserService;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import com.agrocloud.exception.PruebaVencidaException;
import com.agrocloud.model.enums.EstadoEmpresa;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioSeguridadContextoTest {

    @Mock
    private UserService userService;

    @Mock
    private EmpresaContextService empresaContextService;

    @Mock
    private EmpresaRepository empresaRepository;

    @InjectMocks
    private ServicioSeguridadContexto servicio;

    @BeforeEach
    void prepararSesion() {
        User usuario = new User();
        usuario.setId(5L);
        when(userService.findByEmailWithAllRelations("ana@agro.test")).thenReturn(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "ana@agro.test", "clave", java.util.List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        MockHttpServletRequest solicitud = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(solicitud));

        Empresa empresa = empresaActiva(9L);
        lenient().when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(5L)).thenReturn(Optional.of(empresa));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void sinIdSolicitado_usaLaEmpresaDelContexto() {
        assertEquals(9L, servicio.resolverEmpresaPermitida(null));
        assertTrue(servicio.idEmpresaDeCabecera().isEmpty());
    }

    @Test
    void idDeLaPropiaEmpresa_seAcepta() {
        assertEquals(9L, servicio.resolverEmpresaPermitida(9L));
    }

    @Test
    void idDeOtraEmpresa_seRechaza() {
        assertThrows(IllegalArgumentException.class, () -> servicio.resolverEmpresaPermitida(99L));
    }

    @Test
    void conCabecera_obtenerEmpresaActual_devuelveEsaEmpresa() {
        MockHttpServletRequest solicitud = new MockHttpServletRequest();
        solicitud.addHeader("X-Company-Id", "12");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(solicitud));
        when(empresaContextService.usuarioPuedeAccederAEmpresa(5L, 12L)).thenReturn(true);
        when(empresaRepository.findById(12L)).thenReturn(Optional.of(empresaActiva(12L)));

        assertEquals(12L, servicio.obtenerEmpresaActual().getId());
        assertEquals(Optional.of(12L), servicio.idEmpresaDeCabecera());
    }

    @Test
    void superadmin_puedeIndicarOtraEmpresaExistente() {
        when(userService.findByEmailWithAllRelations("ana@agro.test")).thenReturn(superadminConRol());
        when(empresaRepository.existsById(99L)).thenReturn(true);

        assertEquals(99L, servicio.resolverEmpresaPermitida(99L));
    }

    @Test
    void pruebaVencidaNoDejaOperar() {
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(5L)).thenReturn(Optional.of(empresaVencida(44L)));

        assertThrows(PruebaVencidaException.class, () -> servicio.obtenerEmpresaIdActual());
    }

    @Test
    void superadminSigueOperandoUnaPruebaVencida() {
        when(userService.findByEmailWithAllRelations("ana@agro.test")).thenReturn(superadminConRol());
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(5L)).thenReturn(Optional.of(empresaVencida(44L)));

        assertEquals(44L, servicio.obtenerEmpresaIdActual());
    }

    @Test
    void cuentaActivaDeAdministradorSigueOperando() {
        Empresa empresa = empresaActiva(7L);
        empresa.setFechaFinTrial(LocalDate.now().minusMonths(8));
        when(empresaContextService.obtenerEmpresaPrincipalDelUsuario(5L)).thenReturn(Optional.of(empresa));

        assertEquals(7L, servicio.obtenerEmpresaIdActual());
    }

    private Empresa empresaActiva(long id) {
        Empresa empresa = new Empresa();
        empresa.setId(id);
        empresa.setActivo(true);
        empresa.setEstado(EstadoEmpresa.ACTIVO);
        return empresa;
    }

    private Empresa empresaVencida(long id) {
        Empresa empresa = new Empresa();
        empresa.setId(id);
        empresa.setActivo(true);
        empresa.setEstado(EstadoEmpresa.TRIAL);
        empresa.setFechaFinTrial(LocalDate.now().minusDays(1));
        return empresa;
    }

    private User superadminConRol() {
        User usuario = new User() {
            @Override
            public boolean isSuperAdmin() {
                return true;
            }
        };
        usuario.setId(5L);
        return usuario;
    }
}
