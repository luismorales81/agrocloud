package com.agrocloud.core.application;

import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.Module;
import com.agrocloud.core.domain.Role;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.domain.UsuarioEmpresa;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import com.agrocloud.core.infrastructure.ModuleRepository;
import com.agrocloud.core.infrastructure.RoleRepository;
import com.agrocloud.core.infrastructure.UserRepository;
import com.agrocloud.core.infrastructure.UsuarioEmpresaRepository;
import com.agrocloud.dto.RegistroPublicoSolicitud;
import com.agrocloud.model.enums.EstadoEmpresa;
import com.agrocloud.model.enums.RolEmpresa;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistroPublicoTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private PermissionService permissionService;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private EmpresaService empresaService;

    @Mock
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private CompanyModuleService companyModuleService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void prepararModulos() {
        lenient().when(moduleRepository.findByCode(anyString())).thenAnswer(invocacion -> {
            Module modulo = new Module();
            modulo.setId(1L);
            modulo.setCode(invocacion.getArgument(0));
            modulo.setActive(true);
            return Optional.of(modulo);
        });
    }

    @Test
    void altaDeCorreoExistenteNoEnviaOtroCorreo() {
        when(userRepository.existsByEmail("ana@campo.test")).thenReturn(true);

        RegistroPublicoSolicitud solicitud = solicitud("Ana", "ana@campo.test", "Campo1abc", null);

        assertNull(authService.registrarUsuarioPublico(solicitud));
        verify(emailService, never()).sendVerificationEmail(anyString(), anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void altaNuevaDejaElCorreoSinConfirmarYElEnlacePorVencer() {
        when(userRepository.existsByEmail("ana@campo.test")).thenReturn(false);
        Role rol = new Role();
        rol.setNombre("USUARIO_REGISTRADO");
        when(roleRepository.findByNombre("USUARIO_REGISTRADO")).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("Campo1abc")).thenReturn("hash");
        when(permissionService.getPermissionsByRole(anyString())).thenReturn(Set.of());
        when(userRepository.save(any(User.class))).thenAnswer(invocacion -> {
            User guardado = invocacion.getArgument(0);
            guardado.setId(9L);
            return guardado;
        });

        authService.registrarUsuarioPublico(solicitud("Ana", "ana@campo.test", "Campo1abc", "La Esperanza"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User guardado = captor.getValue();
        assertEquals(Boolean.FALSE, guardado.getEmailVerified());
        assertEquals("La Esperanza", guardado.getNombreEstablecimientoSolicitado());
        assertTrue(guardado.getVerificationTokenExpiry().isAfter(LocalDateTime.now().plusHours(23)));
        assertEquals(1, guardado.getUserRoles().size());
        verify(emailService).sendVerificationEmail(eq("ana@campo.test"), anyString());
    }

    @Test
    void enlaceVencidoNoCreaEstablecimiento() {
        User usuario = usuarioPendiente("tok-viejo", LocalDateTime.now().minusHours(1));
        when(userRepository.findByVerificationToken("tok-viejo")).thenReturn(Optional.of(usuario));

        assertThrows(RuntimeException.class, () -> authService.verifyEmail("tok-viejo"));
        verify(empresaService, never()).crearEmpresa(any(), any());
    }

    @Test
    void confirmarCreaEstablecimientoPropioYNoLoRepite() {
        User usuario = usuarioPendiente("tok-ok", LocalDateTime.now().plusHours(2));
        usuario.setNombreEstablecimientoSolicitado("La Esperanza");
        when(userRepository.findByVerificationToken("tok-ok"))
                .thenReturn(Optional.of(usuario))
                .thenReturn(Optional.empty());
        when(usuarioEmpresaRepository.existsByUsuario(usuario)).thenReturn(false);
        when(empresaRepository.findByEmailContacto("ana@campo.test")).thenReturn(Optional.empty());
        when(empresaService.crearEmpresa(any(Empresa.class), eq(usuario))).thenAnswer(invocacion -> {
            Empresa empresa = invocacion.getArgument(0);
            empresa.setId(44L);
            return empresa;
        });

        assertTrue(authService.verifyEmail("tok-ok"));
        assertThrows(RuntimeException.class, () -> authService.verifyEmail("tok-ok"));

        ArgumentCaptor<Empresa> empresaCaptor = ArgumentCaptor.forClass(Empresa.class);
        verify(empresaService, times(1)).crearEmpresa(empresaCaptor.capture(), eq(usuario));
        assertEquals("La Esperanza", empresaCaptor.getValue().getNombre());
        assertEquals(EstadoEmpresa.ACTIVO, empresaCaptor.getValue().getEstado());
        assertEquals("ana@campo.test", empresaCaptor.getValue().getEmailContacto());

        ArgumentCaptor<UsuarioEmpresa> vinculoCaptor = ArgumentCaptor.forClass(UsuarioEmpresa.class);
        verify(usuarioEmpresaRepository).save(vinculoCaptor.capture());
        assertEquals(RolEmpresa.ADMINISTRADOR, vinculoCaptor.getValue().getRol());
        verify(companyModuleService, times(6)).enableModuleForCompany(eq(44L), anyLong());
        assertEquals(Boolean.TRUE, usuario.getEmailVerified());
        assertNull(usuario.getVerificationToken());
    }

    @Test
    void siElCorreoDeContactoYaExisteElEstablecimientoSeCreaIgual() {
        User usuario = usuarioPendiente("tok-mail", LocalDateTime.now().plusHours(2));
        when(userRepository.findByVerificationToken("tok-mail")).thenReturn(Optional.of(usuario));
        when(usuarioEmpresaRepository.existsByUsuario(usuario)).thenReturn(false);
        when(empresaRepository.findByEmailContacto("ana@campo.test")).thenReturn(Optional.of(new Empresa()));
        when(empresaService.crearEmpresa(any(Empresa.class), eq(usuario))).thenAnswer(invocacion -> {
            Empresa empresa = invocacion.getArgument(0);
            empresa.setId(45L);
            return empresa;
        });

        authService.verifyEmail("tok-mail");

        ArgumentCaptor<Empresa> empresaCaptor = ArgumentCaptor.forClass(Empresa.class);
        verify(empresaService).crearEmpresa(empresaCaptor.capture(), eq(usuario));
        assertEquals("Establecimiento de Ana", empresaCaptor.getValue().getNombre());
        assertNull(empresaCaptor.getValue().getEmailContacto());
    }

    private RegistroPublicoSolicitud solicitud(String nombre, String email, String clave, String establecimiento) {
        RegistroPublicoSolicitud solicitud = new RegistroPublicoSolicitud();
        solicitud.setName(nombre);
        solicitud.setEmail(email);
        solicitud.setPassword(clave);
        solicitud.setNombreEstablecimiento(establecimiento);
        return solicitud;
    }

    private User usuarioPendiente(String token, LocalDateTime vencimiento) {
        User usuario = new User();
        usuario.setId(9L);
        usuario.setFirstName("Ana");
        usuario.setEmail("ana@campo.test");
        usuario.setEmailVerified(false);
        usuario.setVerificationToken(token);
        usuario.setVerificationTokenExpiry(vencimiento);
        return usuario;
    }
}
