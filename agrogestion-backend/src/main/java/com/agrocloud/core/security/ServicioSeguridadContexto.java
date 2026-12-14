package com.agrocloud.core.security;

import com.agrocloud.core.application.EmpresaContextService;
import com.agrocloud.core.application.UserService;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import com.agrocloud.exception.PruebaVencidaException;
import com.agrocloud.model.enums.EstadoEmpresa;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

/**
 * Acceso al contexto de seguridad: empresa y usuario actualmente autenticados.
 */
@Service
public class ServicioSeguridadContexto {

    private final UserService userService;
    private final EmpresaContextService empresaContextService;
    private final EmpresaRepository empresaRepository;

    public ServicioSeguridadContexto(UserService userService,
                                     EmpresaContextService empresaContextService,
                                     EmpresaRepository empresaRepository) {
        this.userService = userService;
        this.empresaContextService = empresaContextService;
        this.empresaRepository = empresaRepository;
    }

    /**
     * Empresa del contexto HTTP: si existe la cabecera {@code X-Company-Id} y el usuario puede acceder
     * (o es superadmin), se usa; si no, la primera empresa activa del usuario.
     */
    @Transactional(readOnly = true)
    public Long obtenerEmpresaIdActual() {
        Optional<Long> empresaCabecera = idEmpresaDeCabecera();
        if (empresaCabecera.isPresent()) {
            return empresaCabecera.get();
        }
        User usuario = requerirUsuarioActual();
        Empresa empresa = empresaContextService
                .obtenerEmpresaPrincipalDelUsuario(usuario.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario no tiene una empresa asignada"));
        exigirPruebaVigente(empresa, usuario);
        return empresa.getId();
    }

    /**
     * Id de {@code X-Company-Id} cuando la cabecera viene y el usuario puede usarla.
     * Vacío si no hay petición o no hay cabecera, también sin sesión. Una cabecera inválida se rechaza.
     */
    @Transactional(readOnly = true)
    public Optional<Long> idEmpresaDeCabecera() {
        ServletRequestAttributes atributos = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (atributos == null) {
            return Optional.empty();
        }
        HttpServletRequest solicitud = atributos.getRequest();
        String cabeceraEmpresa = solicitud.getHeader("X-Company-Id");
        if (cabeceraEmpresa == null || cabeceraEmpresa.isBlank()) {
            return Optional.empty();
        }
        User usuario = requerirUsuarioActual();
        try {
            long empresaCabecera = Long.parseLong(cabeceraEmpresa.trim());
            if (usuario.isSuperAdmin()) {
                if (!empresaRepository.existsById(empresaCabecera)) {
                    throw new IllegalStateException("La empresa del contexto no existe");
                }
                return Optional.of(empresaCabecera);
            }
            if (!empresaContextService.usuarioPuedeAccederAEmpresa(usuario.getId(), empresaCabecera)) {
                throw new IllegalStateException("El usuario no pertenece a la empresa del contexto");
            }
            Empresa empresa = empresaRepository.findById(empresaCabecera)
                    .orElseThrow(() -> new IllegalStateException("La empresa del contexto no existe"));
            exigirPruebaVigente(empresa, usuario);
            return Optional.of(empresaCabecera);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Identificador de empresa inválido en la cabecera X-Company-Id");
        }
    }

    /**
     * Misma empresa que {@link #obtenerEmpresaIdActual()}, ya cargada.
     */
    @Transactional(readOnly = true)
    public Empresa obtenerEmpresaActual() {
        Long empresaId = obtenerEmpresaIdActual();
        return empresaRepository.findById(empresaId)
                .orElseThrow(() -> new IllegalStateException("La empresa del contexto no existe"));
    }

    /**
     * Empresa sobre la que se puede operar. Si el cliente no envía id, se usa el contexto.
     * Un id distinto solo es válido para el superadmin y si la empresa existe.
     */
    @Transactional(readOnly = true)
    public Long resolverEmpresaPermitida(Long empresaIdSolicitada) {
        Long empresaContexto = obtenerEmpresaIdActual();
        if (empresaIdSolicitada == null || empresaIdSolicitada.equals(empresaContexto)) {
            return empresaContexto;
        }
        User usuario = requerirUsuarioActual();
        if (usuario.isSuperAdmin() && empresaRepository.existsById(empresaIdSolicitada)) {
            return empresaIdSolicitada;
        }
        throw new IllegalArgumentException("No puede operar sobre otra empresa");
    }

    @Transactional(readOnly = true)
    public Long obtenerUsuarioIdActual() {
        return requerirUsuarioActual().getId();
    }

    private void exigirPruebaVigente(Empresa empresa, User usuario) {
        if (usuario.isSuperAdmin()) {
            return;
        }
        if (empresa.getEstado() == EstadoEmpresa.TRIAL && !empresa.isTrialActivo()) {
            throw new PruebaVencidaException();
        }
    }

    private User requerirUsuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }
        String email = autenticacion.getName();
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }
        try {
            User usuario = userService.findByEmailWithAllRelations(email);
            if (usuario == null) {
                throw new IllegalStateException("Usuario no encontrado");
            }
            return usuario;
        } catch (RuntimeException e) {
            throw new IllegalStateException("Usuario no encontrado o sesión inválida");
        }
    }
}
