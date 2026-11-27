package com.agrocloud.controller;

import com.agrocloud.config.CampanaRequestContext;
import com.agrocloud.core.application.CampanaContextService;
import com.agrocloud.core.application.UserService;
import com.agrocloud.core.application.port.VinculoLoteLibro;
import com.agrocloud.core.domain.Campana;
import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.security.ServicioSeguridadContexto;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.EgresoRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.cultivos.application.EgresoService;
import com.agrocloud.dto.CrearEgresoRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Controlador para la gestión de egresos.
 * 
 * @author AgroGestion Team
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/egresos")
public class EgresoController {

    @Autowired
    @Qualifier("egresoRepositoryCore")
        private EgresoRepository egresoRepository;

    @Autowired
    @Qualifier("userServiceCore")
    private UserService userService;

    @Autowired
    private VinculoLoteLibro vinculoLoteLibro;

    @Autowired
    @Qualifier("egresoServiceCultivos")
    private EgresoService egresoService;

    @Autowired
    private ServicioSeguridadContexto servicioSeguridadContexto;

    @Autowired
    @Qualifier("plotRepositoryCultivos")
    private PlotRepository plotRepository;

    @Autowired
    @Qualifier("campanaContextServiceCore")
    private CampanaContextService campanaContextService;

    private Optional<User> obtenerUsuario(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(userService.findByEmailWithAllRelations(userDetails.getUsername()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Obtiene todos los egresos del usuario autenticado.
     */
    @GetMapping
    public ResponseEntity<List<Egreso>> obtenerEgresos(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            Long campanaId = CampanaRequestContext.getCampanaId();
            if (campanaId != null) {
                try {
                    Campana campana = campanaContextService.resolverCampanaActiva(
                            servicioSeguridadContexto.obtenerEmpresaIdActual());
                    return ResponseEntity.ok(egresoRepository.findByCampanaIdAndFechaBetweenOrderByFechaDesc(
                            campana.getId(), campana.getFechaInicio(), campana.getFechaFin()));
                } catch (Exception ignored) {
                    // fallback por usuario
                }
            }
            List<Egreso> egresos = egresoRepository.findByUserIdAndFechaBetweenOrderByFechaDesc(
                    usuario.get().getId(), LocalDate.now().minusYears(1), LocalDate.now());
            return ResponseEntity.ok(egresos);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Obtiene un egreso por ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Egreso> obtenerEgresoPorId(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            Optional<Egreso> egreso = egresoRepository.findById(id);
            
            if (egreso.isPresent() && egreso.get().getUser().getId().equals(usuario.get().getId())) {
                return ResponseEntity.ok(egreso.get());
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Crea un nuevo egreso.
     */
    @PostMapping
    public ResponseEntity<Egreso> crearEgreso(@Valid @RequestBody Egreso egreso, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            egreso.setUser(usuario.get());

            // Si se especifica un lote, validar que existe
            if (egreso.getLote() != null && egreso.getLote().getId() != null
                    && !vinculoLoteLibro.asignarEnEgresoSiExiste(egreso, egreso.getLote().getId())) {
                return ResponseEntity.badRequest().build();
            }

            if (egreso.getTipo() == Egreso.TipoEgreso.INSUMO || egreso.getTipo() == Egreso.TipoEgreso.INSUMOS) {
                return ResponseEntity.badRequest().build();
            }

            Egreso egresoGuardado = egresoRepository.save(egreso);
            return ResponseEntity.status(HttpStatus.CREATED).body(egresoGuardado);
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Crea un nuevo egreso con integración automática.
     */
    @PostMapping("/integrado")
    public ResponseEntity<Egreso> crearEgresoIntegrado(@Valid @RequestBody CrearEgresoRequest request, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            request.setUserId(usuario.get().getId());
            
            Egreso egreso = egresoService.crearEgreso(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(egreso);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Actualiza un egreso existente.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Egreso> actualizarEgreso(@PathVariable Long id, @Valid @RequestBody Egreso egresoActualizado, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            Optional<Egreso> egresoExistente = egresoRepository.findById(id);
            
            if (!egresoExistente.isPresent() || !egresoExistente.get().getUser().getId().equals(usuario.get().getId())) {
                return ResponseEntity.notFound().build();
            }

            Egreso egreso = egresoExistente.get();
            
            egreso.setConcepto(egresoActualizado.getConcepto());
            egreso.setTipo(egresoActualizado.getTipo());
            egreso.setReferenciaId(egresoActualizado.getReferenciaId());

            egreso.setFecha(egresoActualizado.getFecha());
            egreso.setCostoTotal(egresoActualizado.getCostoTotal());

            egreso.setCantidad(egresoActualizado.getCantidad());


            egreso.setObservaciones(egresoActualizado.getObservaciones());

            // Actualizar lote si se especifica
            if (egresoActualizado.getLote() != null && egresoActualizado.getLote().getId() != null) {
                vinculoLoteLibro.asignarEnEgresoSiExiste(egreso, egresoActualizado.getLote().getId());
            }

            // Actualizar referencia si se especifica
            if (egresoActualizado.getReferenciaId() != null) {
                egreso.setReferenciaId(egresoActualizado.getReferenciaId());
            }

            Egreso egresoActualizadoGuardado = egresoRepository.save(egreso);
            return ResponseEntity.ok(egresoActualizadoGuardado);
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Elimina un egreso.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarEgreso(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            Optional<Egreso> egreso = egresoRepository.findById(id);
            
            if (!egreso.isPresent() || !egreso.get().getUser().getId().equals(usuario.get().getId())) {
                return ResponseEntity.notFound().build();
            }

            egresoRepository.deleteById(id);
            return ResponseEntity.noContent().build();
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Obtiene egresos por rango de fechas.
     */
    @GetMapping("/por-fechas")
    public ResponseEntity<List<Egreso>> obtenerEgresosPorFechas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            List<Egreso> egresos = egresoRepository.findByUserIdAndFechaBetweenOrderByFechaDesc(
                    usuario.get().getId(), fechaInicio, fechaFin);
            return ResponseEntity.ok(egresos);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Obtiene egresos por tipo.
     */
    @GetMapping("/por-tipo/{tipoEgreso}")
    public ResponseEntity<List<Egreso>> obtenerEgresosPorTipo(
            @PathVariable Egreso.TipoEgreso tipoEgreso,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            List<Egreso> egresos = egresoRepository.findByTipoAndUserIdOrderByFechaDesc(
                    tipoEgreso, usuario.get().getId());
            return ResponseEntity.ok(egresos);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Obtiene egresos por lote.
     */
    @GetMapping("/por-lote/{loteId}")
    public ResponseEntity<List<Egreso>> obtenerEgresosPorLote(
            @PathVariable Long loteId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            Long empresaId = servicioSeguridadContexto.obtenerEmpresaIdActual();
            if (!plotRepository.existeEnEmpresa(loteId, empresaId)) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(egresoRepository.listarPorLoteUsuarioYEmpresa(
                    loteId, fechaInicio, fechaFin, usuario.get().getId(), empresaId));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Obtiene el total de egresos por usuario y rango de fechas.
     */
    @GetMapping("/total")
    public ResponseEntity<BigDecimal> obtenerTotalEgresos(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Optional<User> usuario = obtenerUsuario(userDetails);
            if (usuario.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            BigDecimal total = egresoRepository.calcularTotalEgresosPorUsuarioYFecha(
                    usuario.get().getId(), fechaInicio, fechaFin);
            return ResponseEntity.ok(total);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
