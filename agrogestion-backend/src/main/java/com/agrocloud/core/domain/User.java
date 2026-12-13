package com.agrocloud.core.domain;
import com.agrocloud.core.domain.Empresa;

import com.agrocloud.model.enums.RolEmpresa;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Entidad que representa un usuario del sistema.
 * Implementa UserDetails para integración con Spring Security.
 * 
 * @author AgroGestion Team
 * @version 1.0.0
 */
@Entity
@Table(name = "usuarios")
@EntityListeners(AuditingEntityListener.class)
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre de usuario debe tener entre 3 y 50 caracteres")
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El formato del email no es válido")
    @Size(max = 100, message = "El email no puede exceder 100 caracteres")
    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    @Column(name = "password", nullable = false)
    private String password;

    @Size(max = 50, message = "El nombre no puede exceder 50 caracteres")
    @Column(name = "first_name", length = 50)
    private String firstName;

    @Size(max = 50, message = "El apellido no puede exceder 50 caracteres")
    @Column(name = "last_name", length = 50)
    private String lastName;

    @Size(max = 20, message = "El teléfono no puede exceder 20 caracteres")
    @Column(name = "phone", length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoUsuario estado = EstadoUsuario.ACTIVO;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Column(name = "email_verified", nullable = false)
    private Boolean emailVerified = false;

    @Column(name = "verification_token", length = 255)
    private String verificationToken;

    @Column(name = "verification_token_expiry")
    private LocalDateTime verificationTokenExpiry;

    /** Nombre pedido en el alta, hasta crear el establecimiento al confirmar el correo. */
    @Column(name = "nombre_establecimiento_solicitado", length = 200)
    private String nombreEstablecimientoSolicitado;

    /** Códigos de módulo elegidos en el alta, separados por coma. Máximo dos. */
    @Column(name = "modulos_solicitados", length = 80)
    private String modulosSolicitados;

    @Column(name = "reset_password_token", length = 255)
    private String resetPasswordToken;

    @Column(name = "reset_password_token_expiry")
    private LocalDateTime resetPasswordTokenExpiry;

    /** Los JWT emitidos antes de este instante dejan de servir (cambio de contraseña). */
    @Column(name = "sesion_invalidada_en")
    private LocalDateTime sesionInvalidadaEn;

    // Campos EULA
    @Column(name = "eula_aceptado", nullable = false)
    private Boolean eulaAceptado = false;

    @Column(name = "eula_fecha_aceptacion")
    private LocalDateTime eulaFechaAceptacion;

    @Column(name = "eula_ip_address", length = 45)
    private String eulaIpAddress;

    @Column(name = "eula_user_agent", length = 500)
    private String eulaUserAgent;

    @Column(name = "eula_version", length = 20)
    private String eulaVersion;

    @Column(name = "eula_pdf_path", length = 500)
    private String eulaPdfPath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creado_por_id")
    @JsonIgnore
    private User creadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_user_id")
    @JsonIgnore
    private User parentUser;

    @CreatedDate
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @LastModifiedDate
    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    // Relación con UserCompanyRole (tabla intermedia) - Sistema antiguo
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<UserCompanyRole> userCompanyRoles = new ArrayList<>();
    
    // Relación con UsuarioEmpresa (nueva tabla multiempresa) - Sistema nuevo
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<UsuarioEmpresa> usuarioEmpresas = new ArrayList<>();

    // Relación con UserRole (nuevo sistema de roles)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<UserRole> userRoles = new ArrayList<>();

    // Constructors
    public User() {}

    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.activo = true;
    }

    // Implementación de UserDetails para Spring Security
    // @JsonIgnore: No serializar autoridades en JSON (solo para Spring Security)
    @Override
    @JsonIgnore
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<String> authorities = new HashSet<>();
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            for (UsuarioEmpresa ue : usuarioEmpresas) {
                if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO) {
                    com.agrocloud.model.enums.RolEmpresa rol = ue.getRol();
                    if (rol != null) {
                        // Agregar el rol como autoridad
                        authorities.add("ROLE_" + rol.name());
                    }
                }
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            for (UserCompanyRole ucr : userCompanyRoles) {
                Role role = ucr.getRol();
                if (role != null) {
                    // Agregar el rol como autoridad
                    authorities.add("ROLE_" + role.getNombre());
                    
                    // Agregar permisos del rol
                    if (role.getRolePermissions() != null) {
                        for (RolePermission rp : role.getRolePermissions()) {
                            Permission permiso = rp.getPermiso();
                            if (permiso != null && permiso.getNombre() != null) {
                                authorities.add(permiso.getNombre());
                            }
                        }
                    }
                }
            }
        }
        
        return authorities.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    // @JsonIgnore: No serializar contraseña en JSON (seguridad)
    @Override
    @JsonIgnore
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email; // Para el login usamos email como username
    }
    
    // Getter para el campo username real
    public String getActualUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    // Métodos de utilidad
    public boolean hasRoleInCompany(String roleName, Long companyId) {
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            boolean encontradoEnNuevo = usuarioEmpresas.stream()
                    .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                    .anyMatch(ue -> {
                        RolEmpresa rol = ue.getRol();
                        if (rol == null) return false;
                        RolEmpresa rolActualizado = rol.getRolActualizado();
                        return (rolActualizado != null && rolActualizado.name().equals(roleName)) ||
                               (rol != null && rol.name().equals(roleName));
                    });
            if (encontradoEnNuevo) return true;
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            return userCompanyRoles.stream()
                    .anyMatch(ucr -> {
                        Role role = ucr.getRol();
                        Empresa empresa = ucr.getEmpresa();
                        return role != null && role.getNombre().equals(roleName) && 
                               empresa != null && empresa.getId().equals(companyId);
                    });
        }
        
        return false;
    }

    @JsonIgnore
    public List<Empresa> getCompanies() {
        List<Empresa> empresas = new ArrayList<>();
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            for (UsuarioEmpresa ue : usuarioEmpresas) {
                if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO) {
                    Empresa empresa = ue.getEmpresa();
                    if (empresa != null && !empresas.contains(empresa)) {
                        empresas.add(empresa);
                    }
                }
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            for (UserCompanyRole ucr : userCompanyRoles) {
                Empresa empresa = ucr.getEmpresa();
                if (empresa != null && !empresas.contains(empresa)) {
                    empresas.add(empresa);
                }
            }
        }
        
        return empresas;
    }

    @JsonIgnore
    public List<Role> getRolesInCompany(Long companyId) {
        List<Role> roles = new ArrayList<>();
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            for (UsuarioEmpresa ue : usuarioEmpresas) {
                if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO) {
                    Empresa empresa = ue.getEmpresa();
                    if (empresa != null && empresa.getId().equals(companyId)) {
                        // Nota: El sistema nuevo usa RolEmpresa (enum), no Role (entidad)
                        // Este método es para compatibilidad con el sistema antiguo
                    }
                }
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            for (UserCompanyRole ucr : userCompanyRoles) {
                Empresa empresa = ucr.getEmpresa();
                if (empresa != null && empresa.getId().equals(companyId)) {
                    Role role = ucr.getRol();
                    if (role != null && !roles.contains(role)) {
                        roles.add(role);
                    }
                }
            }
        }
        
        return roles;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
        this.sesionInvalidadaEn = LocalDateTime.now();
    }

    public LocalDateTime getSesionInvalidadaEn() {
        return sesionInvalidadaEn;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public List<UserCompanyRole> getUserCompanyRoles() {
        return userCompanyRoles;
    }

    public void setUserCompanyRoles(List<UserCompanyRole> userCompanyRoles) {
        this.userCompanyRoles = userCompanyRoles;
    }
    
    public List<UsuarioEmpresa> getUsuarioEmpresas() {
        return usuarioEmpresas;
    }
    
    public void setUsuarioEmpresas(List<UsuarioEmpresa> usuarioEmpresas) {
        this.usuarioEmpresas = usuarioEmpresas;
    }

    public List<UserRole> getUserRoles() {
        return userRoles;
    }

    public void setUserRoles(List<UserRole> userRoles) {
        this.userRoles = userRoles;
    }

    // Getters y Setters para los nuevos campos
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public EstadoUsuario getEstado() {
        return estado;
    }

    public void setEstado(EstadoUsuario estado) {
        this.estado = estado;
    }

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(Boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getVerificationToken() {
        return verificationToken;
    }

    public void setVerificationToken(String verificationToken) {
        this.verificationToken = verificationToken;
    }

    public LocalDateTime getVerificationTokenExpiry() {
        return verificationTokenExpiry;
    }

    public void setVerificationTokenExpiry(LocalDateTime verificationTokenExpiry) {
        this.verificationTokenExpiry = verificationTokenExpiry;
    }

    public String getNombreEstablecimientoSolicitado() {
        return nombreEstablecimientoSolicitado;
    }

    public void setNombreEstablecimientoSolicitado(String nombreEstablecimientoSolicitado) {
        this.nombreEstablecimientoSolicitado = nombreEstablecimientoSolicitado;
    }

    public String getModulosSolicitados() {
        return modulosSolicitados;
    }

    public void setModulosSolicitados(String modulosSolicitados) {
        this.modulosSolicitados = modulosSolicitados;
    }

    public String getResetPasswordToken() {
        return resetPasswordToken;
    }

    public void setResetPasswordToken(String resetPasswordToken) {
        this.resetPasswordToken = resetPasswordToken;
    }

    public LocalDateTime getResetPasswordTokenExpiry() {
        return resetPasswordTokenExpiry;
    }

    public void setResetPasswordTokenExpiry(LocalDateTime resetPasswordTokenExpiry) {
        this.resetPasswordTokenExpiry = resetPasswordTokenExpiry;
    }

    // Getters y Setters para campos EULA
    public Boolean getEulaAceptado() {
        return eulaAceptado;
    }

    public void setEulaAceptado(Boolean eulaAceptado) {
        this.eulaAceptado = eulaAceptado;
    }

    public LocalDateTime getEulaFechaAceptacion() {
        return eulaFechaAceptacion;
    }

    public void setEulaFechaAceptacion(LocalDateTime eulaFechaAceptacion) {
        this.eulaFechaAceptacion = eulaFechaAceptacion;
    }

    public String getEulaIpAddress() {
        return eulaIpAddress;
    }

    public void setEulaIpAddress(String eulaIpAddress) {
        this.eulaIpAddress = eulaIpAddress;
    }

    public String getEulaUserAgent() {
        return eulaUserAgent;
    }

    public void setEulaUserAgent(String eulaUserAgent) {
        this.eulaUserAgent = eulaUserAgent;
    }

    public String getEulaVersion() {
        return eulaVersion;
    }

    public void setEulaVersion(String eulaVersion) {
        this.eulaVersion = eulaVersion;
    }

    public String getEulaPdfPath() {
        return eulaPdfPath;
    }

    public void setEulaPdfPath(String eulaPdfPath) {
        this.eulaPdfPath = eulaPdfPath;
    }

    public User getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(User creadoPor) {
        this.creadoPor = creadoPor;
    }

    public User getParentUser() {
        return parentUser;
    }

    public void setParentUser(User parentUser) {
        this.parentUser = parentUser;
    }

    // Métodos de compatibilidad con el código existente
    @JsonIgnore
    public Set<Role> getRoles() {
        Set<Role> roles = new HashSet<>();
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        // Nota: El sistema nuevo usa RolEmpresa (enum), no Role (entidad)
        // Este método es para compatibilidad con el sistema antiguo
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        // IMPORTANTE: No usar isEmpty() para evitar LazyInitializationException
        if (userCompanyRoles != null) {
            try {
                for (UserCompanyRole ucr : userCompanyRoles) {
                    Role role = ucr.getRol();
                    if (role != null && !roles.contains(role)) {
                        roles.add(role);
                    }
                }
            } catch (org.hibernate.LazyInitializationException e) {
                // Si falla, simplemente retornar el set vacío
                System.out.println("⚠️ [User.getRoles] LazyInitializationException: " + e.getMessage());
            }
        }
        
        return roles;
    }

    @JsonIgnore
    public boolean isAdmin() {
        System.out.println("🔍 [User.isAdmin] Verificando si usuario " + email + " es admin");
        System.out.println("🔍 [User.isAdmin] usuarioEmpresas es null: " + (usuarioEmpresas == null));
        System.out.println("🔍 [User.isAdmin] userCompanyRoles es null: " + (userCompanyRoles == null));
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null) {
            try {
                int size = usuarioEmpresas.size();
                System.out.println("🔍 [User.isAdmin] usuarioEmpresas.size() = " + size);
                
                boolean esAdmin = usuarioEmpresas.stream()
                        .peek(ue -> {
                            System.out.println("🔍 [User.isAdmin] UsuarioEmpresa - Estado: " + ue.getEstado() + ", Rol: " + ue.getRol());
                        })
                        .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                        .peek(ue -> {
                            System.out.println("🔍 [User.isAdmin] UsuarioEmpresa ACTIVO encontrado - Rol: " + ue.getRol());
                        })
                        .anyMatch(ue -> {
                            RolEmpresa rol = ue.getRol();
                            if (rol == null) {
                                System.out.println("⚠️ [User.isAdmin] Rol es null en UsuarioEmpresa");
                                return false;
                            }
                            RolEmpresa rolActualizado = rol.getRolActualizado();
                            System.out.println("🔍 [User.isAdmin] Rol original: " + rol + ", Rol actualizado: " + rolActualizado);
                            boolean esAdminEmpresa = rolActualizado == RolEmpresa.ADMINISTRADOR || 
                                   rolActualizado == RolEmpresa.SUPERADMIN;
                            System.out.println("🔍 [User.isAdmin] esAdminEmpresa: " + esAdminEmpresa);
                            return esAdminEmpresa;
                        });
                if (esAdmin) {
                    System.out.println("✅ [User.isAdmin] Usuario es ADMINISTRADOR (sistema nuevo)");
                    return true;
                } else {
                    System.out.println("❌ [User.isAdmin] Usuario NO es ADMINISTRADOR (sistema nuevo)");
                }
            } catch (org.hibernate.LazyInitializationException e) {
                System.err.println("⚠️ [User.isAdmin] LazyInitializationException en usuarioEmpresas: " + e.getMessage());
                e.printStackTrace();
            } catch (Exception e) {
                System.err.println("⚠️ [User.isAdmin] Error inesperado al verificar usuarioEmpresas: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null) {
            try {
                int size = userCompanyRoles.size();
                System.out.println("🔍 [User.isAdmin] userCompanyRoles.size() = " + size);
                
                boolean esAdmin = userCompanyRoles.stream()
                        .anyMatch(ucr -> {
                            Role role = ucr.getRol();
                            if (role == null) {
                                System.out.println("⚠️ [User.isAdmin] Role es null en UserCompanyRole");
                                return false;
                            }
                            System.out.println("🔍 [User.isAdmin] UserCompanyRole - Rol nombre: " + role.getNombre());
                            boolean esAdminLegacy = "ADMINISTRADOR".equals(role.getNombre()) || 
                                   "SUPERADMIN".equals(role.getNombre());
                            System.out.println("🔍 [User.isAdmin] esAdminLegacy: " + esAdminLegacy);
                            return esAdminLegacy;
                        });
                if (esAdmin) {
                    System.out.println("✅ [User.isAdmin] Usuario es ADMINISTRADOR (sistema legacy)");
                    return true;
                } else {
                    System.out.println("❌ [User.isAdmin] Usuario NO es ADMINISTRADOR (sistema legacy)");
                }
            } catch (org.hibernate.LazyInitializationException e) {
                System.err.println("⚠️ [User.isAdmin] LazyInitializationException en userCompanyRoles: " + e.getMessage());
                e.printStackTrace();
            } catch (Exception e) {
                System.err.println("⚠️ [User.isAdmin] Error inesperado al verificar userCompanyRoles: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        System.out.println("❌ [User.isAdmin] Usuario NO es ADMINISTRADOR (retornando false)");
        return false;
    }

    @JsonIgnore
    public boolean isSuperAdmin() {
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null) {
            try {
                boolean esSuperAdmin = usuarioEmpresas.stream()
                        .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                        .anyMatch(ue -> {
                            RolEmpresa rol = ue.getRol();
                            if (rol == null) return false;
                            RolEmpresa rolActualizado = rol.getRolActualizado();
                            return rolActualizado == RolEmpresa.SUPERADMIN;
                        });
                if (esSuperAdmin) return true;
            } catch (org.hibernate.LazyInitializationException e) {
                System.out.println("⚠️ [User.isSuperAdmin] LazyInitializationException en usuarioEmpresas: " + e.getMessage());
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null) {
            try {
                return userCompanyRoles.stream()
                        .anyMatch(ucr -> {
                            Role role = ucr.getRol();
                            return role != null && "SUPERADMIN".equals(role.getNombre());
                        });
            } catch (org.hibernate.LazyInitializationException e) {
                System.out.println("⚠️ [User.isSuperAdmin] LazyInitializationException en userCompanyRoles: " + e.getMessage());
            }
        }
        
        return false;
    }

    @JsonIgnore
    public boolean canAccessUser(User targetUser) {
        // Un usuario puede acceder a otro si es admin o si es el mismo usuario
        return isAdmin() || this.getId().equals(targetUser.getId());
    }

    @JsonIgnore
    public Empresa getEmpresa() {
        // Retorna la primera empresa del usuario (para compatibilidad)
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            for (UsuarioEmpresa ue : usuarioEmpresas) {
                if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO) {
                    Empresa empresa = ue.getEmpresa();
                    if (empresa != null) {
                        return empresa;
                    }
                }
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            for (UserCompanyRole ucr : userCompanyRoles) {
                Empresa empresa = ucr.getEmpresa();
                if (empresa != null) {
                    return empresa;
                }
            }
        }
        
        return null;
    }

    public LocalDateTime getCreatedAt() {
        return fechaCreacion;
    }

    public LocalDateTime getUpdatedAt() {
        return fechaActualizacion;
    }

    // Métodos adicionales requeridos por el código existente
    public void setRoles(Set<Role> roles) {
        System.out.println("🔧 [User.setRoles] Actualizando roles del usuario (sin empresa específica)");
        System.out.println("🔧 [User.setRoles] Roles a establecer: " + roles);
        
        Empresa empresaParaRol = null;
        
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            for (UsuarioEmpresa ue : usuarioEmpresas) {
                if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO) {
                    empresaParaRol = ue.getEmpresa();
                    System.out.println("📍 [User.setRoles] Usando empresa existente (sistema nuevo): " + (empresaParaRol != null ? empresaParaRol.getId() : "null"));
                    if (empresaParaRol != null) {
                        setRolesConEmpresa(roles, empresaParaRol);
                        return;
                    }
                }
            }
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            for (UserCompanyRole ucr : userCompanyRoles) {
                Empresa empresa = ucr.getEmpresa();
                if (empresa != null) {
                    empresaParaRol = empresa;
                    System.out.println("📍 [User.setRoles] Usando empresa existente (sistema antiguo): " + empresaParaRol.getId());
                    setRolesConEmpresa(roles, empresaParaRol);
                    return;
                }
            }
        }
        
        System.out.println("⚠️ [User.setRoles] No se puede asignar rol sin empresa. El usuario debe estar asociado a al menos una empresa.");
    }
    
    /**
     * Método sobrecargado para asignar roles con una empresa específica
     */
    public void setRolesConEmpresa(Set<Role> roles, Empresa empresa) {
        System.out.println("🔧 [User.setRolesConEmpresa] Actualizando roles del usuario");
        System.out.println("🔧 [User.setRolesConEmpresa] Roles a establecer: " + roles);
        System.out.println("🔧 [User.setRolesConEmpresa] Empresa: " + (empresa != null ? empresa.getId() : "null"));
        
        if (empresa == null) {
            System.out.println("⚠️ [User.setRolesConEmpresa] Empresa es null, no se pueden asignar roles");
            return;
        }
        
        // Limpiar roles existentes para esta empresa en el sistema antiguo
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            userCompanyRoles.removeIf(ucr -> {
                Empresa emp = ucr.getEmpresa();
                return emp != null && emp.equals(empresa);
            });
            System.out.println("🗑️ [User.setRolesConEmpresa] Roles anteriores eliminados para empresa: " + empresa.getId());
        }
        
        // Agregar nuevos roles (solo en el sistema antiguo)
        if (roles != null) {
            for (Role role : roles) {
                UserCompanyRole ucr = new UserCompanyRole();
                ucr.setUsuario(this);
                ucr.setRol(role);
                ucr.setEmpresa(empresa);
                ucr.setActivo(true);
                ucr.setFechaCreacion(LocalDateTime.now());
                ucr.setFechaActualizacion(LocalDateTime.now());
                userCompanyRoles.add(ucr);
                System.out.println("➕ [User.setRolesConEmpresa] Agregado rol: " + role.getNombre() + " para empresa: " + empresa.getId());
            }
        }
        
        System.out.println("✅ [User.setRolesConEmpresa] Total userCompanyRoles: " + (userCompanyRoles != null ? userCompanyRoles.size() : 0));
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.fechaActualizacion = updatedAt;
    }

    public List<User> getChildUsers() {
        // Retorna usuarios hijos (para compatibilidad)
        return new ArrayList<>();
    }

    public boolean perteneceAEmpresa(Long empresaId) {
        if (empresaId == null) {
            return false;
        }
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            boolean encontradoEnNuevo = usuarioEmpresas.stream()
                    .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                    .anyMatch(ue -> ue.getEmpresa() != null && empresaId.equals(ue.getEmpresa().getId()));
            if (encontradoEnNuevo) {
                return true;
            }
        }

        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            return userCompanyRoles.stream()
                    .anyMatch(ucr -> ucr.getEmpresa() != null && empresaId.equals(ucr.getEmpresa().getId()));
        }

        return false;
    }

    public boolean esAdministradorEmpresa(Long empresaId) {
        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas)
        if (usuarioEmpresas != null && !usuarioEmpresas.isEmpty()) {
            boolean esAdmin = usuarioEmpresas.stream()
                    .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                    .anyMatch(ue -> {
                        Empresa empresa = ue.getEmpresa();
                        if (empresa == null || !empresa.getId().equals(empresaId)) return false;
                        RolEmpresa rol = ue.getRol();
                        if (rol == null) return false;
                        RolEmpresa rolActualizado = rol.getRolActualizado();
                        return rolActualizado == RolEmpresa.ADMINISTRADOR || 
                               rolActualizado == RolEmpresa.SUPERADMIN;
                    });
            if (esAdmin) return true;
        }
        
        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles)
        if (userCompanyRoles != null && !userCompanyRoles.isEmpty()) {
            return userCompanyRoles.stream()
                    .anyMatch(ucr -> {
                        Empresa empresa = ucr.getEmpresa();
                        Role role = ucr.getRol();
                        return empresa != null && empresa.getId().equals(empresaId) && 
                               role != null && role.getNombre().equals("ADMINISTRADOR");
                    });
        }
        
        return false;
    }
    
    /**
     * Verifica si el usuario tiene un rol específico en su empresa actual
     * Busca en ambos sistemas: el nuevo (usuario_empresas) y el antiguo (usuarios_empresas_roles)
     */
    public boolean tieneRolEnEmpresa(com.agrocloud.model.enums.RolEmpresa rolBuscado) {
        String nombreRolBuscado = rolBuscado.name();

        // PRIMERO: Buscar en el sistema nuevo (tabla usuario_empresas con enum RolEmpresa)
        if (usuarioEmpresas != null) {
            try {
                boolean encontradoEnNuevo = usuarioEmpresas.stream()
                        .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                        .anyMatch(ue -> {
                            com.agrocloud.model.enums.RolEmpresa rolActual = ue.getRol();
                            if (rolActual == null) {
                                return false;
                            }
                            com.agrocloud.model.enums.RolEmpresa rolActualizado = rolActual.getRolActualizado();
                            return rolActualizado == rolBuscado || rolActualizado.name().equals(nombreRolBuscado);
                        });
                if (encontradoEnNuevo) {
                    return true;
                }
            } catch (org.hibernate.LazyInitializationException e) {
                // Usuario detached: no se puede evaluar usuarioEmpresas fuera de sesión
            }
        }

        // SEGUNDO: Buscar en el sistema antiguo (tabla usuarios_empresas_roles con tabla roles)
        if (userCompanyRoles != null) {
            try {
                return userCompanyRoles.stream()
                        .anyMatch(ucr -> {
                            Role role = ucr.getRol();
                            if (role == null || role.getNombre() == null) {
                                return false;
                            }
                            String nombreRolActual = role.getNombre();
                            if ("PRODUCTOR".equals(nombreRolActual) ||
                                    "ASESOR".equals(nombreRolActual) ||
                                    "TECNICO".equals(nombreRolActual)) {
                                return "JEFE_CAMPO".equals(nombreRolBuscado);
                            } else if ("CONTADOR".equals(nombreRolActual)) {
                                return "JEFE_FINANCIERO".equals(nombreRolBuscado);
                            } else if ("LECTURA".equals(nombreRolActual)) {
                                return "CONSULTOR_EXTERNO".equals(nombreRolBuscado);
                            }
                            return nombreRolActual.equals(nombreRolBuscado);
                        });
            } catch (org.hibernate.LazyInitializationException e) {
                // Usuario detached: no se puede evaluar userCompanyRoles fuera de sesión
            }
        }

        return false;
    }

    /**
     * Mismo criterio que {@link #tieneRolEnEmpresa(RolEmpresa)}, limitado a una empresa.
     * Si el id es nulo, no concede el rol.
     */
    public boolean tieneRolEnEmpresa(RolEmpresa rolBuscado, Long empresaId) {
        if (rolBuscado == null || empresaId == null) {
            return false;
        }
        String nombreRolBuscado = rolBuscado.name();
        if (usuarioEmpresas != null) {
            try {
                boolean encontrado = usuarioEmpresas.stream()
                        .filter(ue -> ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO)
                        .filter(ue -> ue.getEmpresa() != null && empresaId.equals(ue.getEmpresa().getId()))
                        .anyMatch(ue -> {
                            RolEmpresa rolActual = ue.getRol();
                            if (rolActual == null) {
                                return false;
                            }
                            RolEmpresa rolActualizado = rolActual.getRolActualizado();
                            return rolActualizado == rolBuscado || rolActualizado.name().equals(nombreRolBuscado);
                        });
                if (encontrado) {
                    return true;
                }
            } catch (org.hibernate.LazyInitializationException e) {
                // Usuario detached: no se puede evaluar usuarioEmpresas fuera de sesión
            }
        }
        if (userCompanyRoles != null) {
            try {
                return userCompanyRoles.stream()
                        .filter(ucr -> ucr.getEmpresa() != null && empresaId.equals(ucr.getEmpresa().getId()))
                        .anyMatch(ucr -> {
                            Role role = ucr.getRol();
                            if (role == null || role.getNombre() == null) {
                                return false;
                            }
                            String nombreRolActual = role.getNombre();
                            if ("PRODUCTOR".equals(nombreRolActual) ||
                                    "ASESOR".equals(nombreRolActual) ||
                                    "TECNICO".equals(nombreRolActual)) {
                                return "JEFE_CAMPO".equals(nombreRolBuscado);
                            } else if ("CONTADOR".equals(nombreRolActual)) {
                                return "JEFE_FINANCIERO".equals(nombreRolBuscado);
                            } else if ("LECTURA".equals(nombreRolActual)) {
                                return "CONSULTOR_EXTERNO".equals(nombreRolBuscado);
                            }
                            return nombreRolActual.equals(nombreRolBuscado);
                        });
            } catch (org.hibernate.LazyInitializationException e) {
                // Usuario detached: no se puede evaluar userCompanyRoles fuera de sesión
            }
        }
        return false;
    }

    /**
     * Ve los datos de toda una empresa solo si en esa empresa es administrador,
     * jefe de campo, operario o consultor.
     */
    public boolean veDatosDeTodaLaEmpresa(Long empresaId) {
        return esAdministradorEmpresa(empresaId)
                || tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, empresaId)
                || tieneRolEnEmpresa(RolEmpresa.OPERARIO, empresaId)
                || tieneRolEnEmpresa(RolEmpresa.CONSULTOR_EXTERNO, empresaId);
    }

    public void setEmpresa(Empresa empresa) {
        // Este método no se implementa completamente ya que las empresas se manejan a través de UserCompanyRole
        // Se mantiene para compatibilidad con el código existente
    }

    // Métodos faltantes para los tests
    public void setNombreUsuario(String nombreUsuario) {
        this.username = nombreUsuario;
    }
    
    public void setNombre(String nombre) {
        this.firstName = nombre;
    }
    
    public void setApellido(String apellido) {
        this.lastName = apellido;
    }
    
    public String getNombreUsuario() {
        return this.username;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", activo=" + activo +
                ", fechaCreacion=" + fechaCreacion +
                '}';
    }
}
