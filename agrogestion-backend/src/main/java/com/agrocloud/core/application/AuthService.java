package com.agrocloud.core.application;

import com.agrocloud.dto.CreateUserRequest;
import com.agrocloud.dto.LoginRequest;
import com.agrocloud.dto.LoginResponse;
import com.agrocloud.dto.UserDto;
import com.agrocloud.exception.CorreoNoVerificadoException;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.Module;
import com.agrocloud.core.domain.Role;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.domain.UserCompanyRole;
import com.agrocloud.core.domain.UserRole;
import com.agrocloud.core.domain.UsuarioEmpresa;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import com.agrocloud.core.infrastructure.ModuleRepository;
import com.agrocloud.core.infrastructure.RoleRepository;
import com.agrocloud.core.infrastructure.UserRepository;
import com.agrocloud.core.infrastructure.UsuarioEmpresaRepository;
import com.agrocloud.core.security.ServicioSesionToken;
import com.agrocloud.model.enums.EstadoEmpresa;
import com.agrocloud.model.enums.EstadoUsuarioEmpresa;
import com.agrocloud.model.enums.ModuloSistema;
import com.agrocloud.model.enums.RolEmpresa;
import com.agrocloud.core.application.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service("authServiceCore")
@Transactional
public class AuthService implements UserDetailsService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private static final long HORAS_VIGENCIA_VERIFICACION = 24L;

    static final int MESES_PRUEBA_GRATUITA = 4;

    private static final List<String> MODULOS_ALTA_GRATUITA = List.of(
            ModuloSistema.CULTIVOS.getCodigo(),
            ModuloSistema.PORCINOS.getCodigo(),
            ModuloSistema.AVICOLA_CRIANZA.getCodigo(),
            ModuloSistema.AVICOLA_HUEVOS.getCodigo(),
            ModuloSistema.FEEDLOT.getCodigo(),
            ModuloSistema.LECHERIA.getCodigo());

    @Autowired
    @Qualifier("userRepositoryCore")
    private UserRepository userRepository;

    @Autowired
    @Qualifier("roleRepositoryCore")
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    @Qualifier("jwtServiceCore")
    private JwtService jwtService;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    @Qualifier("emailServiceCore")
    private EmailService emailService;

    @Autowired
    @Qualifier("permissionServiceCore")
    private PermissionService permissionService;

    @Autowired
    @Qualifier("userServiceCore")
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EmpresaContextService empresaContextService;

    @Autowired
    @Qualifier("empresaRepositoryCore")
    private EmpresaRepository empresaRepository;

    @Autowired
    private ServicioSesionToken servicioSesionToken;

    @Autowired
    @Qualifier("empresaServiceCore")
    private EmpresaService empresaService;

    @Autowired
    @Qualifier("usuarioEmpresaRepositoryCore")
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private CompanyModuleService companyModuleService;

    public LoginResponse login(LoginRequest loginRequest) {
        logger.info("Intentando login para usuario: {}", loginRequest.getEmail());

        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    loginRequest.getEmail(),
                    loginRequest.getPassword()
                )
            );

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

            if (!user.getActivo()) {
                logger.warn("Usuario inactivo: {}", loginRequest.getEmail());
                throw new RuntimeException("Usuario inactivo");
            }

            if (!Boolean.TRUE.equals(user.getEmailVerified())) {
                logger.warn("Correo sin confirmar para usuario: {}", loginRequest.getEmail());
                throw new CorreoNoVerificadoException();
            }

            if (user.getEulaAceptado() == null || !user.getEulaAceptado()) {
                logger.warn("Usuario sin EULA aceptado: {}", loginRequest.getEmail());
                String ticket = jwtService.generarTicketAlcance(user.getEmail(), "eula", 600_000L);
                throw new com.agrocloud.exception.EulaNoAceptadoException(
                    "Debe aceptar el EULA antes de acceder al sistema. Por favor, acepte los términos y condiciones.",
                    ticket);
            }

            String token = jwtService.generateToken(userDetails);
            UserDto userDto = convertToDto(user);
            logger.info("Login exitoso para usuario: {}", user.getEmail());

            return new LoginResponse(token, jwtService.getExpirationTimeInSeconds(), userDto);

        } catch (com.agrocloud.exception.EulaNoAceptadoException e) {
            throw e;
        } catch (org.springframework.security.authentication.BadCredentialsException e) {
            logger.warn("Credenciales incorrectas para usuario: {}", loginRequest.getEmail());
            throw e;
        } catch (org.springframework.security.core.userdetails.UsernameNotFoundException e) {
            logger.warn("Credenciales incorrectas para usuario: {}", loginRequest.getEmail());
            throw new org.springframework.security.authentication.BadCredentialsException("Credenciales incorrectas");
        } catch (RuntimeException e) {
            if (e.getMessage() != null && e.getMessage().contains("Usuario inactivo")) {
                throw e;
            }
            logger.error("Error inesperado en login para usuario {}: {}", loginRequest.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Error interno del servidor", e);
        } catch (Exception e) {
            logger.error("Error no controlado en login para usuario {}: {}", loginRequest.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Error interno del servidor", e);
        }
    }

    /**
     * Registro público: asigna siempre el rol USUARIO_REGISTRADO. Ignora cualquier roleId del cliente.
     */
    public UserDto registrarUsuarioPublico(com.agrocloud.dto.RegistroPublicoSolicitud solicitud) {
        logger.info("Registro público de usuario: {}", solicitud.getEmail());
        validarClaveRegistro(solicitud.getPassword());
        String modulosElegidos = normalizarModulos(solicitud.getModulos());

        String email = solicitud.getEmail().trim();
        if (userRepository.existsByEmail(email)) {
            logger.info("Registro público para un email que ya existe; se responde igual que un alta nueva");
            return null;
        }

        Role role = roleRepository.findByNombre("USUARIO_REGISTRADO")
                .orElseThrow(() -> new RuntimeException("Rol USUARIO_REGISTRADO no configurado en el sistema"));

        User user = new User();
        user.setUsername(email);
        user.setFirstName(solicitud.getName().trim());
        user.setLastName("");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(solicitud.getPassword()));
        user.setActivo(true);
        user.setEmailVerified(false);
        user.setVerificationToken(UUID.randomUUID().toString());
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(HORAS_VIGENCIA_VERIFICACION));
        user.setNombreEstablecimientoSolicitado(normalizarNombreEstablecimiento(solicitud.getNombreEstablecimiento()));
        user.setModulosSolicitados(modulosElegidos);
        user.getUserRoles().add(new UserRole(user, role));

        User savedUser = userRepository.save(user);
        try {
            emailService.sendVerificationEmail(savedUser.getEmail(), savedUser.getVerificationToken());
        } catch (Exception correo) {
            logger.error("No se pudo enviar el correo de verificación a {}: {}", savedUser.getEmail(), correo.getMessage());
        }
        logger.info("Usuario registrado; pendiente de confirmar el correo: {}", savedUser.getEmail());
        return convertToDto(savedUser);
    }

    public UserDto createUser(CreateUserRequest request) {
        logger.info("Creando nuevo usuario: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("El email ya está registrado");
        }

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new RuntimeException("Rol no encontrado"));

        if ("SUPERADMIN".equals(role.getNombre())) {
            throw new RuntimeException("No se puede asignar el rol SUPERADMIN mediante este endpoint");
        }

        User user = new User();
        user.setUsername(request.getEmail());
        user.setFirstName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActivo(true);
        user.setEmailVerified(true);
        user.getRoles().add(role);

        User savedUser = userRepository.save(user);
        logger.info("Usuario creado exitosamente: {}", savedUser.getEmail());
        return convertToDto(savedUser);
    }

    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return convertToDto(user);
    }

    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return convertToDto(user);
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<UserDto> getUsersWithFilters(String name, String email, String roleName, Boolean active) {
        return userRepository.findUsersWithFilters(name, email, active).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public UserDto updateUser(Long id, CreateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!user.getEmail().equals(request.getEmail()) &&
            userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("El email ya está registrado");
        }

        user.setFirstName(request.getName());
        user.setEmail(request.getEmail());

        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
            servicioSesionToken.revocarPorUsuario(user.getId());
            return convertToDto(user);
        }

        User savedUser = userRepository.save(user);
        return convertToDto(savedUser);
    }

    public UserDto toggleUserStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        user.setActivo(!user.getActivo());
        User savedUser = userRepository.save(user);
        return convertToDto(savedUser);
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("Usuario no encontrado");
        }
        userRepository.deleteById(id);
    }

    public boolean verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Token de verificación inválido");
        }

        User user = userRepository.findByVerificationToken(token.trim())
                .orElseThrow(() -> new RuntimeException("Token de verificación inválido"));

        if (user.getVerificationTokenExpiry() == null
                || user.getVerificationTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Token de verificación inválido");
        }

        asegurarEstablecimientoPropio(user);

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        user.setNombreEstablecimientoSolicitado(null);
        user.setModulosSolicitados(null);
        userRepository.save(user);

        logger.info("Email verificado para usuario: {}", user.getEmail());
        return true;
    }

    public void reenviarVerificacion(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        User user = userRepository.findByEmail(email.trim()).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getActivo()) || Boolean.TRUE.equals(user.getEmailVerified())) {
            return;
        }
        user.setVerificationToken(UUID.randomUUID().toString());
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(HORAS_VIGENCIA_VERIFICACION));
        userRepository.save(user);
        emailService.sendVerificationEmail(user.getEmail(), user.getVerificationToken());
    }

    public boolean sesionSigueVigente(String email, Date emitidoEn) {
        if (emitidoEn == null) {
            return false;
        }
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return false;
        }
        if (user.getSesionInvalidadaEn() == null) {
            return true;
        }
        java.time.temporal.ChronoUnit segundo = java.time.temporal.ChronoUnit.SECONDS;
        java.time.Instant emitido = emitidoEn.toInstant().truncatedTo(segundo);
        java.time.Instant corte = user.getSesionInvalidadaEn()
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .truncatedTo(segundo);
        // DATETIME de MySQL redondea al segundo: un token emitido en ese mismo segundo sigue vigente.
        return !emitido.plusSeconds(1).isBefore(corte);
    }

    public void requestPasswordReset(String email) {
        logger.info("Solicitando reset de contraseña para: {}", email);

        User user = userRepository.findByEmail(email).orElse(null);

        if (user != null && user.getActivo()) {
            String resetToken = generateResetToken();
            LocalDateTime expiryTime = LocalDateTime.now().plusHours(24);

            user.setResetPasswordToken(resetToken);
            user.setResetPasswordTokenExpiry(expiryTime);
            userRepository.save(user);

            try {
                emailService.sendPasswordResetEmail(email, resetToken);
                logger.info("Token de reset generado y email enviado para: {}", email);
            } catch (Exception e) {
                logger.error("Error enviando email de recupero para: {}", email, e);
            }
        } else {
            if (user == null) {
                logger.warn("Intento de recupero de contraseña para email inexistente: {}", email);
            } else {
                logger.warn("Intento de recupero de contraseña para usuario inactivo: {}", email);
            }
            try {
                Thread.sleep(100 + (long)(Math.random() * 200));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        logger.info("Procesamiento de recupero de contraseña completado para: {} (sin revelar resultado)", email);
    }

    public void resetPassword(String token, String newPassword) {
        logger.info("Reseteando contraseña con token de un solo uso");
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        }

        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new RuntimeException("Token de reset inválido"));

        if (user.getResetPasswordTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Token de reset expirado");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setResetPasswordTokenExpiry(null);
        userRepository.save(user);
        servicioSesionToken.revocarPorUsuario(user.getId());

        logger.info("Contraseña reseteada exitosamente para usuario: {}", user.getEmail());
    }

    public void changePassword(String userEmail, String currentPassword, String newPassword) {
        logger.info("Cambiando contraseña para usuario: {}", userEmail);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new RuntimeException("Contraseña actual incorrecta");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        servicioSesionToken.revocarPorUsuario(user.getId());

        logger.info("Contraseña cambiada exitosamente para usuario: {}", userEmail);
    }

    public Map<String, Object> getUserStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalUsers", userRepository.count());
        stats.put("activeUsers", userRepository.count());
        stats.put("unverifiedUsers", 0L);

        Map<String, Long> roleStats = new HashMap<>();
        roleStats.put("ADMINISTRADOR", userRepository.count());
        stats.put("usersByRole", roleStats);

        return stats;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userService.findByEmailWithAllRelationsCombined(email);

        if (user == null) {
            throw new UsernameNotFoundException("Usuario no encontrado: " + email);
        }

        String roleName = "Sin rol";
        List<String> authorities = new ArrayList<>();

        try {
            if (user.getUsuarioEmpresas() != null && !user.getUsuarioEmpresas().isEmpty()) {
                for (com.agrocloud.core.domain.UsuarioEmpresa ue : user.getUsuarioEmpresas()) {
                    if (ue.getEstado() == com.agrocloud.model.enums.EstadoUsuarioEmpresa.ACTIVO && ue.getRol() != null) {
                        com.agrocloud.model.enums.RolEmpresa rol = ue.getRol();
                        String rolNombre = rol.name();
                        roleName = rolNombre;
                        authorities.add("ROLE_" + rolNombre);

                        if (rolNombre.equals("ADMINISTRADOR")) {
                            authorities.add("ROLE_ADMINISTRADOR");
                        }
                        if (rolNombre.equals("SUPERADMIN")) {
                            authorities.add("ROLE_SUPERADMIN");
                        }

                        System.out.println("🔍 [AuthService] Rol encontrado en usuario_empresas: " + rolNombre + " para usuario: " + email);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ [AuthService] Error al obtener roles del sistema nuevo: " + e.getMessage());
        }

        if ("Sin rol".equals(roleName)) {
            try {
                Set<Role> roles = user.getRoles();
                if (roles != null && !roles.isEmpty()) {
                    Role role = roles.iterator().next();
                    if (role != null && role.getNombre() != null) {
                        roleName = role.getNombre();
                        authorities.addAll(roles.stream()
                            .map(r -> "ROLE_" + r.getNombre())
                            .collect(Collectors.toList()));

                        System.out.println("🔍 [AuthService] Rol encontrado en sistema legacy: " + roleName + " para usuario: " + email);
                    }
                }
            } catch (Exception e) {
                System.err.println("⚠️ [AuthService] Error al obtener roles del sistema legacy: " + e.getMessage());
            }
        }

        Set<String> permissions = permissionService.getPermissionsByRole(roleName);
        authorities.addAll(permissions);

        System.out.println("🔍 [AuthService] Autoridades asignadas para " + email + ": " + authorities);

        return construirDetalles(user, authorities);
    }

    /**
     * Sin cabecera conserva el usuario ya cargado. Con {@code X-Company-Id} válida,
     * las autoridades son las de esa empresa. El superadmin conserva las suyas.
     */
    public UserDetails detallesParaCabecera(String email, String cabecera, UserDetails base) {
        if (cabecera == null || cabecera.isBlank()) {
            return base;
        }
        long empresaId;
        try {
            empresaId = Long.parseLong(cabecera.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Identificador de empresa inválido en la cabecera X-Company-Id");
        }
        User user = userService.findByEmailWithAllRelationsCombined(email);
        if (user == null) {
            throw new UsernameNotFoundException("Usuario no encontrado: " + email);
        }
        if (user.isSuperAdmin()) {
            if (!empresaRepository.existsById(empresaId)) {
                throw new IllegalStateException("La empresa del contexto no existe");
            }
            return base;
        }
        if (!empresaContextService.usuarioPuedeAccederAEmpresa(user.getId(), empresaId)) {
            throw new IllegalStateException("El usuario no pertenece a la empresa del contexto");
        }
        String roleName = nombreRolEnEmpresa(user, empresaId);
        List<String> authorities = new ArrayList<>();
        if (!"Sin rol".equals(roleName)) {
            authorities.add("ROLE_" + roleName);
            if ("ADMINISTRADOR".equals(roleName)) {
                authorities.add("ROLE_ADMINISTRADOR");
            }
            if ("SUPERADMIN".equals(roleName)) {
                authorities.add("ROLE_SUPERADMIN");
            }
        }
        authorities.addAll(permissionService.getPermissionsByRole(roleName));
        return construirDetalles(user, authorities);
    }

    private UserDetails construirDetalles(User user, List<String> authorities) {
        if (authorities.isEmpty()) {
            authorities.add("ROLE_AUTENTICADO");
        }
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .disabled(!user.getActivo())
                .accountExpired(false)
                .credentialsExpired(false)
                .accountLocked(false)
                .authorities(authorities.toArray(new String[0]))
                .build();
    }

    private String nombreRolEnEmpresa(User user, Long empresaId) {
        if (user.getUsuarioEmpresas() != null) {
            for (UsuarioEmpresa ue : user.getUsuarioEmpresas()) {
                if (ue.getEstado() == EstadoUsuarioEmpresa.ACTIVO
                        && ue.getRol() != null
                        && ue.getEmpresa() != null
                        && empresaId.equals(ue.getEmpresa().getId())) {
                    return ue.getRol().name();
                }
            }
        }
        if (user.getUserCompanyRoles() != null) {
            for (UserCompanyRole ucr : user.getUserCompanyRoles()) {
                Empresa empresa = ucr.getEmpresa();
                Role role = ucr.getRol();
                if (empresa != null && empresaId.equals(empresa.getId()) && role != null && role.getNombre() != null) {
                    return role.getNombre();
                }
            }
        }
        return "Sin rol";
    }

    private void validarClaveRegistro(String clave) {
        if (clave == null || !clave.matches("^(?=.*[A-Za-zÁÉÍÓÚÜáéíóúüÑñ])(?=.*\\d).{8,72}$")) {
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 72 caracteres, una letra y un número");
        }
    }

    private String normalizarNombreEstablecimiento(String nombre) {
        if (nombre == null) {
            return null;
        }
        String limpio = nombre.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private void asegurarEstablecimientoPropio(User user) {
        if (usuarioEmpresaRepository.existsByUsuario(user)) {
            return;
        }

        String pedido = normalizarNombreEstablecimiento(user.getNombreEstablecimientoSolicitado());
        String nombre = pedido != null ? pedido : "Establecimiento de " + user.getFirstName();

        LocalDate inicioPrueba = LocalDate.now();
        Empresa empresa = new Empresa();
        empresa.setNombre(nombre);
        empresa.setEstado(EstadoEmpresa.TRIAL);
        empresa.setActivo(true);
        empresa.setFechaInicioTrial(inicioPrueba);
        empresa.setFechaFinTrial(inicioPrueba.plusMonths(MESES_PRUEBA_GRATUITA));
        if (user.getEmail() != null && empresaRepository.findByEmailContacto(user.getEmail()).isEmpty()) {
            empresa.setEmailContacto(user.getEmail());
        }

        Empresa guardada = empresaService.crearEmpresa(empresa, user);
        UsuarioEmpresa vinculo = new UsuarioEmpresa(user, guardada, RolEmpresa.ADMINISTRADOR);
        vinculo.setCreadoPor(user);
        usuarioEmpresaRepository.save(vinculo);
        habilitarModulosPlataforma(guardada.getId(), modulosPedidos(user.getModulosSolicitados()));
    }

    private String normalizarModulos(List<String> pedidos) {
        if (pedidos == null || pedidos.isEmpty()) {
            throw new IllegalArgumentException("Elegí al menos un módulo");
        }
        java.util.LinkedHashSet<String> unicos = new java.util.LinkedHashSet<>();
        for (String pedido : pedidos) {
            ModuloSistema modulo = ModuloSistema.desdeCodigo(pedido).orElse(null);
            if (modulo == null || !MODULOS_ALTA_GRATUITA.contains(modulo.getCodigo())) {
                throw new IllegalArgumentException("Elegí módulos del alta gratuita");
            }
            unicos.add(modulo.getCodigo());
        }
        if (unicos.size() > 2) {
            throw new IllegalArgumentException("En el acceso gratuito podés elegir hasta 2 módulos");
        }
        return String.join(",", unicos);
    }

    private List<String> modulosPedidos(String guardado) {
        if (guardado == null || guardado.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(guardado.split(","))
                .map(String::trim)
                .filter(codigo -> !codigo.isEmpty())
                .toList();
    }

    private void habilitarModulosPlataforma(Long empresaId, List<String> codigos) {
        for (String codigo : codigos) {
            try {
                Module modulo = moduleRepository.findByCode(codigo).orElse(null);
                if (modulo == null || !Boolean.TRUE.equals(modulo.getActive())) {
                    logger.warn("Módulo {} no disponible; se omite en el alta", codigo);
                    continue;
                }
                companyModuleService.enableModuleForCompany(empresaId, modulo.getId());
            } catch (Exception e) {
                logger.warn("No se pudo habilitar el módulo {} para la empresa {}: {}", codigo, empresaId, e.getMessage());
            }
        }
    }

    private UserDto convertToDto(User user) {
        String roleName = "Sin rol";

        try {
            String sql = "SELECT rol FROM usuario_empresas WHERE usuario_id = ? AND estado = 'ACTIVO' LIMIT 1";
            List<String> roles = jdbcTemplate.queryForList(sql, String.class, user.getId());
            if (!roles.isEmpty()) {
                roleName = roles.get(0);
            }
        } catch (Exception e) {
            logger.warn("Error consultando roles del usuario: {}", e.getMessage());
        }

        if ("Sin rol".equals(roleName) && !user.getRoles().isEmpty()) {
            roleName = user.getRoles().iterator().next().getNombre();
        }

        Set<String> permissions = permissionService.getPermissionsByRole(roleName);

        return new UserDto(
            user.getId(),
            user.getUsername(),
            user.getFirstName() + " " + user.getLastName(),
            user.getEmail(),
            roleName,
            permissions,
            user.getActivo(),
            true,
            null,
            user.getCreatedAt()
        );
    }

    @SuppressWarnings("unused")
    private String generateVerificationToken() {
        return UUID.randomUUID().toString();
    }

    private String generateResetToken() {
        return UUID.randomUUID().toString();
    }
}
