package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.security.ServicioSeguridadContexto;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.model.enums.RolEmpresa;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Anulación de una labor ejecutada. La firma pública sigue en {@link LaborService}.
 */
@Service
public class AnulacionLabor {

    private final LaborRepository laborRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final InventarioService inventarioService;
    private final ServicioSeguridadContexto servicioSeguridadContexto;
    private final LaborQueryService laborQueryService;
    private final EstadoLoteUpdater estadoLoteUpdater;

    public AnulacionLabor(
            LaborRepository laborRepository,
            LaborInsumoRepository laborInsumoRepository,
            InventarioService inventarioService,
            ServicioSeguridadContexto servicioSeguridadContexto,
            LaborQueryService laborQueryService,
            EstadoLoteUpdater estadoLoteUpdater) {
        this.laborRepository = laborRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.inventarioService = inventarioService;
        this.servicioSeguridadContexto = servicioSeguridadContexto;
        this.laborQueryService = laborQueryService;
        this.estadoLoteUpdater = estadoLoteUpdater;
    }

    public void anularLabor(Long id, String justificacion, boolean restaurarInsumos, User usuario) {
        Labor labor = laborRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada con ID: " + id));

        if (!labor.getActivo()) {
            throw new RuntimeException("La labor ya está eliminada o anulada");
        }

        Long empresaId = empresaParaPermiso(usuario);
        if (!usuario.isSuperAdmin() &&
            !usuario.esAdministradorEmpresa(empresaId) &&
            !usuario.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO, empresaId)) {
            throw new RuntimeException("Solo los ADMINISTRADORES y JEFE_CAMPO pueden anular labores ejecutadas");
        }

        if (labor.getLote() != null && !laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)) {
            throw new RuntimeException("No tiene permisos para anular esta labor");
        }

        if (justificacion == null || justificacion.trim().isEmpty()) {
            throw new RuntimeException("La justificación es obligatoria para anular una labor");
        }

        if (justificacion.length() > 1000) {
            throw new RuntimeException("La justificación no puede exceder 1000 caracteres");
        }

        System.out.println("Anulando labor ID: " + id + " por: " + usuario.getEmail());

        List<LaborInsumo> insumosLabor = laborInsumoRepository.findByLaborId(id);

        if (restaurarInsumos && !insumosLabor.isEmpty()) {
            inventarioService.restaurarInventarioLabor(
                insumosLabor,
                usuario,
                "Anulación de labor: " + justificacion
            );
            System.out.println("Restaurados " + insumosLabor.size() + " insumos al inventario por anulación");
        }

        labor.setEstado(Labor.EstadoLabor.ANULADA);
        labor.setActivo(false);
        labor.setMotivoAnulacion(justificacion);
        labor.setFechaAnulacion(java.time.LocalDateTime.now());
        labor.setUsuarioAnulacion(usuario);

        laborRepository.save(labor);
        if (labor.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
        }
        System.out.println("Labor anulada exitosamente. Insumos restaurados: " + restaurarInsumos);
    }

    private Long empresaParaPermiso(User usuario) {
        java.util.Optional<Long> cabecera = servicioSeguridadContexto.idEmpresaDeCabecera();
        if (cabecera.isPresent()) {
            return cabecera.get();
        }
        return usuario.getEmpresa() != null ? usuario.getEmpresa().getId() : null;
    }
}
