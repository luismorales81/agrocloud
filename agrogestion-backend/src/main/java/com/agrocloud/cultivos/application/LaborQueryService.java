package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.Role;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.model.enums.Rol;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.core.application.UserService;
import com.agrocloud.core.security.ServicioSeguridadContexto;
import com.agrocloud.config.CampanaRequestContext;
import com.agrocloud.core.application.CampanaContextService;
import com.agrocloud.cultivos.domain.CicloCultivo;
import com.agrocloud.cultivos.infrastructure.CicloCultivoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Servicio de solo lectura y verificación de acceso para labores.
 * Reduce la complejidad de LaborService delegando consultas y permisos.
 */
@Service("laborQueryServiceCultivos")
public class LaborQueryService {

    @Autowired
    private LaborRepository laborRepository;

    @Autowired
    private PlotRepository plotRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ServicioSeguridadContexto servicioSeguridadContexto;

    @Autowired
    @Qualifier("campanaContextServiceCore")
    private CampanaContextService campanaContextService;

    @Autowired
    @Qualifier("cicloCultivoRepositoryCultivos")
    private CicloCultivoRepository cicloCultivoRepository;

    /**
     * Obtiene los IDs de lotes accesibles por el usuario.
     */
    public List<Long> getLoteIdsByUser(User user) {
        if (user == null) {
            return new ArrayList<>();
        }
        List<Plot> lotesUsuario;
        if (user.isSuperAdmin()) {
            lotesUsuario = plotRepository.findAll().stream()
                    .filter(plot -> {
                        Boolean activo = plot.getActivo();
                        return activo != null && activo;
                    })
                    .toList();
        } else if (user.veDatosDeTodaLaEmpresa(idEmpresaParaListar(user))) {
            Long empresaId = idEmpresaParaListar(user);
            if (empresaId == null) {
                return new ArrayList<>();
            }
            List<User> todosUsuarios = userService.findAll();
            List<User> usuariosEmpresa = todosUsuarios.stream()
                    .filter(u -> u.perteneceAEmpresa(empresaId))
                    .collect(Collectors.toList());
            lotesUsuario = new ArrayList<>();
            for (User userEmpresa : usuariosEmpresa) {
                List<Plot> lotesUsuarioEmpresa = plotRepository.findByUserIdAndActivoTrue(userEmpresa.getId());
                if (lotesUsuarioEmpresa != null) {
                    lotesUsuario.addAll(lotesUsuarioEmpresa);
                }
            }
        } else {
            lotesUsuario = plotRepository.findByUserIdAndActivoTrue(user.getId());
            if (lotesUsuario == null) {
                lotesUsuario = new ArrayList<>();
            }
            List<User> usuariosDependientes = userService.findByParentUserId(user.getId());
            if (usuariosDependientes != null && !usuariosDependientes.isEmpty()) {
                for (User dependiente : usuariosDependientes) {
                    List<Plot> lotesDependiente = plotRepository.findByUserIdAndActivoTrue(dependiente.getId());
                    if (lotesDependiente != null) {
                        lotesUsuario.addAll(lotesDependiente);
                    }
                }
            }
        }
        List<Long> loteIds = lotesUsuario.stream()
                .map(Plot::getId)
                .toList();
        return loteIds.isEmpty() ? new ArrayList<>() : loteIds;
    }

    /**
     * Verifica si el usuario tiene acceso al lote.
     */
    public boolean tieneAccesoAlLote(Plot lote, User usuario) {
        if (usuario == null || lote == null) {
            return false;
        }
        if (lote.getUser() != null && lote.getUser().getId().equals(usuario.getId())) {
            return true;
        }
        if (lote.getUser() != null && lote.getUser().getParentUser() != null &&
                lote.getUser().getParentUser().getId().equals(usuario.getId())) {
            return true;
        }
        if (perteneceAMismaEmpresa(usuario, lote)) {
            Rol rolUsuario = obtenerRolUsuario(usuario);
            return tienePermisoParaLabores(rolUsuario);
        }
        return false;
    }

    @Transactional(readOnly = true)
    public List<Labor> getLaboresByUser(User user) {
        try {
            List<Long> loteIds = getLoteIdsByUser(user);
            if (loteIds.isEmpty()) {
                return new ArrayList<>();
            }
            Long campanaHeader = CampanaRequestContext.getCampanaId();
            if (campanaHeader != null) {
                List<Long> cicloIds = cicloCultivoRepository.findByCampanaIdOrderByFechaSiembraDesc(campanaHeader)
                        .stream().map(CicloCultivo::getId).toList();
                if (!cicloIds.isEmpty()) {
                    return laborRepository.findByLoteIdInAndCicloCultivoIdIn(loteIds, cicloIds);
                }
            }
            return laborRepository.findByLoteIdInWithFetch(loteIds);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * Obtiene labor por ID verificando permisos.
     */
    public Optional<Labor> getLaborById(Long id, User user) {
        Optional<Labor> labor = laborRepository.findById(id);
        if (labor.isPresent()) {
            Labor laborEntity = labor.get();
            Plot lote = laborEntity.getLote();
            if (lote != null && tieneAccesoAlLote(lote, user)) {
                return labor;
            }
        }
        return Optional.empty();
    }

    private boolean perteneceAMismaEmpresa(User usuario, Plot lote) {
        Long empresaUsuarioId = idEmpresaParaListar(usuario);
        if (empresaUsuarioId != null) {
            Long empresaLote = obtenerEmpresaDelLote(lote);
            return empresaUsuarioId.equals(empresaLote);
        }
        return true;
    }

    private Long idEmpresaParaListar(User user) {
        java.util.Optional<Long> cabecera = servicioSeguridadContexto.idEmpresaDeCabecera();
        if (cabecera.isPresent()) {
            return cabecera.get();
        }
        return user.getEmpresa() != null ? user.getEmpresa().getId() : null;
    }

    private Long obtenerEmpresaDelLote(Plot lote) {
        if (lote.getUser() != null) {
            Empresa empresa = lote.getUser().getEmpresa();
            if (empresa != null) {
                return empresa.getId();
            }
        }
        return 1L;
    }

    private Rol obtenerRolUsuario(User usuario) {
        if (usuario == null) {
            return Rol.PRODUCTOR;
        }
        try {
            Set<Role> roles = usuario.getRoles();
            if (roles != null && !roles.isEmpty()) {
                Role role = roles.iterator().next();
                if (role != null && role.getNombre() != null) {
                    try {
                        return Rol.valueOf(role.getNombre());
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (usuario.getRoles() != null && !usuario.getRoles().isEmpty()) {
            Role role = usuario.getRoles().iterator().next();
            if (role != null && role.getNombre() != null) {
                try {
                    return Rol.valueOf(role.getNombre());
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return Rol.PRODUCTOR;
    }

    private boolean tienePermisoParaLabores(Rol rol) {
        switch (rol) {
            case SUPERADMIN:
            case ADMINISTRADOR:
            case PRODUCTOR:
            case TECNICO:
            case ASESOR:
            case OPERARIO:
                return true;
            case INVITADO:
                return false;
            default:
                return false;
        }
    }

    /**
     * Labores activas del calendario filtradas por rango de fechas en BD.
     */
    public List<Labor> getLaboresCalendarioPorRango(User user, LocalDate desde, LocalDate hasta) {
        List<Long> loteIds = getLoteIdsByUser(user);
        if (loteIds.isEmpty()) {
            return List.of();
        }
        return laborRepository.findActivasCalendarioByLoteIdInAndFechaInicioBetween(loteIds, desde, hasta);
    }

    /**
     * Listar labores del usuario con filtros (spec SDD): fecha_desde, fecha_hasta, lote_id, estado, overdue.
     */
    public List<Labor> getLaboresConFiltros(User user, LocalDate fechaDesde, LocalDate fechaHasta,
                                            Long loteId, String estado, Boolean soloVencidas) {
        List<Long> loteIds = getLoteIdsByUser(user);
        if (loteIds.isEmpty()) {
            return List.of();
        }
        Labor.EstadoLabor estadoEnum = mapearEstadoFiltro(estado);
        boolean vencidas = Boolean.TRUE.equals(soloVencidas);
        if (loteId == null && estadoEnum == null && !vencidas && fechaDesde == null && fechaHasta == null) {
            return laborRepository.findByLoteIdInWithFetch(loteIds);
        }
        return laborRepository.findActivasFiltradasByLoteIdIn(
                loteIds, loteId, estadoEnum, vencidas, fechaDesde, fechaHasta, null);
    }

    /**
     * Obtener labores por lote
     */
    public List<Labor> getLaboresByLote(Long loteId, User usuario) {
        Optional<Plot> lote = plotRepository.findById(loteId);

        if (lote.isPresent() && tieneAccesoAlLote(lote.get(), usuario)) {
            return laborRepository.findByLoteIdOrderByFechaInicioDesc(loteId);
        }

        return List.of();
    }

    /**
     * Contar labores por usuario
     */
    public long contarLaboresPorUsuario(User usuario) {
        List<Plot> lotesUsuario = plotRepository.findAccessibleByUser(usuario);

        List<Long> loteIds = lotesUsuario.stream()
            .map(Plot::getId)
            .toList();

        if (loteIds.isEmpty()) {
            return 0;
        }

        return laborRepository.countByLoteIdIn(loteIds);
    }

    private Labor.EstadoLabor mapearEstadoFiltro(String estado) {
        if (estado == null || estado.isBlank() || "vencidas".equalsIgnoreCase(estado.trim())) {
            return null;
        }
        if ("REALIZADA".equalsIgnoreCase(estado.trim())) {
            return Labor.EstadoLabor.COMPLETADA;
        }
        try {
            return Labor.EstadoLabor.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return switch (estado.trim().toLowerCase()) {
                case "planificada" -> Labor.EstadoLabor.PLANIFICADA;
                case "en_progreso" -> Labor.EstadoLabor.EN_PROGRESO;
                case "completada", "realizada" -> Labor.EstadoLabor.COMPLETADA;
                case "cancelada" -> Labor.EstadoLabor.CANCELADA;
                case "anulada" -> Labor.EstadoLabor.ANULADA;
                default -> null;
            };
        }
    }
}
