package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.model.enums.RolEmpresa;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Baja lógica y física de una labor. Las firmas públicas siguen en {@link LaborService}.
 */
@Service
public class BajaLabor {

    private final LaborRepository laborRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final InventarioService inventarioService;
    private final LaborQueryService laborQueryService;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final PlotRepository plotRepository;

    public BajaLabor(
            LaborRepository laborRepository,
            LaborInsumoRepository laborInsumoRepository,
            InventarioService inventarioService,
            LaborQueryService laborQueryService,
            EstadoLoteUpdater estadoLoteUpdater,
            PlotRepository plotRepository) {
        this.laborRepository = laborRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.inventarioService = inventarioService;
        this.laborQueryService = laborQueryService;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.plotRepository = plotRepository;
    }

    /**
     * Eliminar labor según su estado.
     *
     * PLANIFICADA: Se cancela y restauran los insumos automáticamente
     * EN_PROGRESO/COMPLETADA: Requiere anulación formal con justificación
     */
    public void eliminarLabor(Long id, User usuario) {
        Labor labor = laborRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada con ID: " + id));

        // Verificar si la labor ya está inactiva
        if (!labor.getActivo()) {
            throw new RuntimeException("La labor ya está eliminada");
        }

        // Verificar permisos sobre el lote
        if (labor.getLote() != null && !laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)) {
            throw new RuntimeException("No tiene permisos para eliminar esta labor. Usuario: " + usuario.getEmail() + ", Lote: " + labor.getLote().getId());
        }

        // Si es OPERARIO, solo puede eliminar sus propias labores
        if (usuario.tieneRolEnEmpresa(RolEmpresa.OPERARIO)) {
            String nombreUsuario = usuario.getFirstName() + " " + usuario.getLastName();
            String responsableLabor = labor.getResponsable();

            if (responsableLabor == null || !responsableLabor.equalsIgnoreCase(nombreUsuario)) {
                throw new RuntimeException("Los operarios solo pueden eliminar sus propias labores");
            }
        }

        // Caso 1: Labor PLANIFICADA → Cancelar y restaurar insumos automáticamente
        if (labor.isPlanificada()) {
            System.out.println("Cancelando labor planificada ID: " + id);

            // Obtener insumos de la labor
            List<LaborInsumo> insumosLabor = laborInsumoRepository.findByLaborId(id);

            // Restaurar insumos al inventario
            if (!insumosLabor.isEmpty()) {
                inventarioService.restaurarInventarioLabor(
                    insumosLabor,
                    usuario,
                    "Cancelación de labor planificada"
                );
                System.out.println("Restaurados " + insumosLabor.size() + " insumos al inventario");
            }

            // Marcar como cancelada
            labor.setEstado(Labor.EstadoLabor.CANCELADA);
            labor.setActivo(false);
            laborRepository.save(labor);
            if (labor.getLote() != null) {
                estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
            }
            System.out.println("Labor cancelada exitosamente");
        }
        // Caso 2: Labor EN_PROGRESO o COMPLETADA → Requiere anulación formal
        else if (labor.requiereAnulacionFormal()) {
            throw new RuntimeException(
                "Esta labor está " + labor.getEstado() + " y requiere anulación formal. " +
                "Use el proceso de anulación con justificación (solo ADMINISTRADOR)."
            );
        }
        // Caso 3: Ya está CANCELADA o ANULADA
        else {
            labor.setActivo(false);
            laborRepository.save(labor);
            if (labor.getLote() != null) {
                estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
            }
        }
    }

    /**
     * Eliminar labor lógicamente (con validación de acceso)
     */
    public boolean deleteLabor(Long id, User user) {
        Optional<Labor> laborOpt = laborRepository.findById(id);

        if (laborOpt.isPresent()) {
            Labor labor = laborOpt.get();

            // Verificar acceso al lote de la labor
            if (!tieneAccesoALabor(labor, user)) {
                System.err.println("[LABOR_SERVICE] Usuario no tiene acceso al lote de la labor");
                return false;
            }

            // Si es OPERARIO, solo puede eliminar sus propias labores
            if (user.tieneRolEnEmpresa(RolEmpresa.OPERARIO)) {
                String nombreUsuario = user.getFirstName() + " " + user.getLastName();
                String responsableLabor = labor.getResponsable();

                System.out.println("[LABOR_SERVICE] Validando permiso para OPERARIO:");
                System.out.println("[LABOR_SERVICE] - Usuario: " + nombreUsuario);
                System.out.println("[LABOR_SERVICE] - Responsable labor: " + responsableLabor);

                if (responsableLabor == null || !responsableLabor.equalsIgnoreCase(nombreUsuario)) {
                    System.err.println("[LABOR_SERVICE] OPERARIO no puede eliminar labores de otros");
                    throw new RuntimeException("Los operarios solo pueden eliminar sus propias labores");
                }
            }

            // I3: solo desactivar si estado es CANCELADA o ANULADA
            if (labor.getEstado() != Labor.EstadoLabor.CANCELADA && labor.getEstado() != Labor.EstadoLabor.ANULADA) {
                throw new IllegalStateException("Cannot deactivate labor unless it is CANCELADA or ANULADA");
            }
            labor.setActivo(false);
            laborRepository.save(labor);
            if (labor.getLote() != null) {
                estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
            }
            System.out.println("[LABOR_SERVICE] Labor eliminada exitosamente por: " + user.getEmail());
            return true;
        }
        return false;
    }

    /**
     * Eliminar labor físicamente (solo para administradores)
     */
    public boolean deleteLaborFisicamente(Long id, User user) {
        if (!user.isAdmin()) {
            return false;
        }
        Optional<Labor> laborOpt = laborRepository.findById(id);
        if (laborOpt.isPresent()) {
            Long loteId = laborOpt.get().getLote() != null ? laborOpt.get().getLote().getId() : null;
            laborRepository.delete(laborOpt.get());
            if (loteId != null) {
                estadoLoteUpdater.recalcularEstado(loteId);
            }
            return true;
        }
        return false;
    }

    /**
     * Verificar si el usuario tiene acceso a una labor
     */
    private boolean tieneAccesoALabor(Labor labor, User user) {
        // Obtener todos los lotes accesibles por el usuario
        List<Plot> lotesUsuario = plotRepository.findAccessibleByUser(user);

        // Verificar si el lote de la labor está en la lista de lotes accesibles
        return lotesUsuario.stream()
            .anyMatch(lote -> lote.getId().equals(labor.getLote().getId()));
    }
}
