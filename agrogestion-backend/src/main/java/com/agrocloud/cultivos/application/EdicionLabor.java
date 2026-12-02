package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaInsumo;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.ActualizarLaborParcialRequest;
import com.agrocloud.dto.CrearLaborRequest;
import com.agrocloud.model.enums.TipoMaquinaria;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Edición de una labor. La firma pública sigue en {@link LaborService}.
 */
@Service
public class EdicionLabor {

    private final LaborRepository laborRepository;
    private final PlotRepository plotRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final LaborMaquinariaRepository laborMaquinariaRepository;
    private final LaborManoObraRepository laborManoObraRepository;
    private final ConsultaInsumo consultaInsumo;
    private final InventarioService inventarioService;
    private final TransicionEstadoService transicionEstadoService;
    private final CultivoRepository cultivoRepository;
    private final LaborQueryService laborQueryService;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final SolapamientoLabor solapamientoLabor;

    public EdicionLabor(
            LaborRepository laborRepository,
            PlotRepository plotRepository,
            LaborInsumoRepository laborInsumoRepository,
            LaborMaquinariaRepository laborMaquinariaRepository,
            LaborManoObraRepository laborManoObraRepository,
            ConsultaInsumo consultaInsumo,
            @Qualifier("inventarioServiceCultivos") InventarioService inventarioService,
            @Qualifier("transicionEstadoServiceCultivos") TransicionEstadoService transicionEstadoService,
            CultivoRepository cultivoRepository,
            LaborQueryService laborQueryService,
            EstadoLoteUpdater estadoLoteUpdater,
            SolapamientoLabor solapamientoLabor) {
        this.laborRepository = laborRepository;
        this.plotRepository = plotRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.laborMaquinariaRepository = laborMaquinariaRepository;
        this.laborManoObraRepository = laborManoObraRepository;
        this.consultaInsumo = consultaInsumo;
        this.inventarioService = inventarioService;
        this.transicionEstadoService = transicionEstadoService;
        this.cultivoRepository = cultivoRepository;
        this.laborQueryService = laborQueryService;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.solapamientoLabor = solapamientoLabor;
    }
    /**
     * Única autoridad para transiciones de estado (spec SDD).
     * Valida matriz de transiciones, aplica invariantes I1–I4 y efectos laterales.
     * Lanza IllegalStateException en transición inválida.
     */
    private void aplicarTransicionDeEstado(Labor labor, Labor.EstadoLabor nuevoEstado, LocalDate fechaRealizacion) {
        if (labor == null || nuevoEstado == null) {
            return;
        }
        if (Boolean.FALSE.equals(labor.getActivo())) {
            throw new IllegalStateException("No se puede cambiar el estado de una labor eliminada");
        }
        Labor.EstadoLabor actual = labor.getEstado();
        if (actual == nuevoEstado) {
            return;
        }
        // Transiciones permitidas (spec)
        boolean permitida = false;
        if (actual == Labor.EstadoLabor.PLANIFICADA) {
            permitida = nuevoEstado == Labor.EstadoLabor.EN_PROGRESO
                || nuevoEstado == Labor.EstadoLabor.COMPLETADA
                || nuevoEstado == Labor.EstadoLabor.CANCELADA;
        } else if (actual == Labor.EstadoLabor.EN_PROGRESO) {
            permitida = nuevoEstado == Labor.EstadoLabor.COMPLETADA
                || nuevoEstado == Labor.EstadoLabor.CANCELADA;
        } else if (actual == Labor.EstadoLabor.CANCELADA) {
            permitida = nuevoEstado == Labor.EstadoLabor.PLANIFICADA;
        }
        if (!permitida) {
            throw new IllegalStateException("Transición no permitida: " + actual + " → " + nuevoEstado);
        }
        // Efectos: COMPLETADA exige fechaRealizacion (I1) y no anterior a fechaInicio (I4)
        if (nuevoEstado == Labor.EstadoLabor.COMPLETADA) {
            LocalDate fecha = fechaRealizacion != null ? fechaRealizacion : LocalDate.now();
            if (labor.getFechaInicio() != null && fecha.isBefore(labor.getFechaInicio())) {
                throw new IllegalStateException("fechaRealizacion no puede ser anterior a fechaInicio");
            }
            labor.setFechaRealizacion(fecha);
        }
        // I2: al pasar a PLANIFICADA, fechaRealizacion debe ser null
        if (nuevoEstado == Labor.EstadoLabor.PLANIFICADA) {
            labor.setFechaRealizacion(null);
        }
        labor.setEstado(nuevoEstado);
        // Efecto lateral: transición de estado del lote al completar
        if (nuevoEstado == Labor.EstadoLabor.COMPLETADA && labor.getLote() != null) {
            Plot lote = plotRepository.findById(labor.getLote().getId()).orElse(null);
            if (lote != null) {
                transicionEstadoService.evaluarYAplicarTransicion(lote, labor);
            }
        }
    }

    /**
     * Actualizar labor existente.
     * Cualquier cambio de estado se delega en aplicarTransicionDeEstado (spec SDD).
     */
    public Labor actualizarLabor(Long id, Labor laborData, User usuario) {
        Labor labor = laborRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));
        
        if (labor.getLote() != null && !laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)) {
            throw new RuntimeException("No tiene permisos para modificar esta labor");
        }

        Labor.EstadoLabor estadoDeseado = laborData.getEstado();
        boolean cambioEstado = estadoDeseado != null && !estadoDeseado.equals(labor.getEstado());

        if (cambioEstado) {
            aplicarTransicionDeEstado(labor, estadoDeseado, laborData.getFechaRealizacion());
        } else {
            // Sin cambio de estado: actualizar solo campos no-estado; I5 para fechaInicio
            if (laborData.getFechaInicio() != null && !laborData.getFechaInicio().equals(labor.getFechaInicio())) {
                if (labor.getEstado() != Labor.EstadoLabor.PLANIFICADA) {
                    throw new IllegalStateException("Solo se puede reprogramar una labor en estado PLANIFICADA");
                }
                labor.setFechaInicio(laborData.getFechaInicio());
            }
            if (labor.getEstado() == Labor.EstadoLabor.COMPLETADA && laborData.getFechaRealizacion() != null) {
                if (labor.getFechaInicio() != null && laborData.getFechaRealizacion().isBefore(labor.getFechaInicio())) {
                    throw new IllegalStateException("fechaRealizacion no puede ser anterior a fechaInicio");
                }
                labor.setFechaRealizacion(laborData.getFechaRealizacion());
            }
        }

        labor.setTipoLabor(laborData.getTipoLabor());
        labor.setDescripcion(laborData.getDescripcion());
        if (laborData.getFechaInicio() != null) {
            if (!laborData.getFechaInicio().equals(labor.getFechaInicio()) && labor.getEstado() != Labor.EstadoLabor.PLANIFICADA) {
                throw new IllegalStateException("Solo se puede reprogramar una labor en estado PLANIFICADA");
            }
            labor.setFechaInicio(laborData.getFechaInicio());
        }
        labor.setFechaFin(laborData.getFechaFin());
        labor.setCostoTotal(laborData.getCostoTotal());
        labor.setObservaciones(laborData.getObservaciones());
        labor.setLote(laborData.getLote());

        if (labor.getLote() != null && (labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA || labor.getTipoLabor() == Labor.TipoLabor.COSECHA)) {
            solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), labor.getTipoLabor(), labor.getFechaInicio(), labor.getFechaFin(), labor.getId());
        }
        Labor guardada = laborRepository.save(labor);
        if (guardada.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(guardada.getLote().getId());
        }
        return guardada;
    }

    /**
     * Actualiza una labor existente usando el mismo payload que el create (insumos, maquinaria, mano de obra).
     * Restaura inventario de insumos previos, elimina hijos, actualiza cabecera y vuelve a crear hijos desde el request.
     */
    @Transactional
    public Labor actualizarLaborDesdeRequest(Long id, CrearLaborRequest request, User usuario) {
        Labor labor = laborRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));
        if (labor.getLote() != null && !laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)) {
            throw new RuntimeException("No tiene permisos para modificar esta labor");
        }
        if (!Boolean.TRUE.equals(labor.getActivo())) {
            throw new RuntimeException("No se puede actualizar una labor eliminada");
        }

        // Restaurar inventario de insumos actuales antes de borrarlos
        List<LaborInsumo> insumosExistentes = laborInsumoRepository.findByLaborId(id);
        if (!insumosExistentes.isEmpty()) {
            inventarioService.restaurarInventarioLabor(insumosExistentes, usuario, "Edición de labor");
        }
        laborInsumoRepository.deleteByLaborId(id);
        laborMaquinariaRepository.deleteByLabor(labor);
        laborManoObraRepository.deleteByLabor(labor);

        // Actualizar campos principales desde el request
        if (request.getTipoLabor() != null) {
            try {
                labor.setTipoLabor(Labor.TipoLabor.valueOf(request.getTipoLabor()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Tipo de labor inválido: " + request.getTipoLabor());
            }
        }
        labor.setDescripcion(request.getDescripcion());
        if (request.getFechaInicio() != null) labor.setFechaInicio(LocalDate.parse(request.getFechaInicio()));
        if (request.getFechaFin() != null) labor.setFechaFin(LocalDate.parse(request.getFechaFin()));
        if (request.getEstado() != null) {
            try {
                Labor.EstadoLabor nuevoEstado = Labor.EstadoLabor.valueOf(request.getEstado());
                if (!nuevoEstado.equals(labor.getEstado())) {
                    aplicarTransicionDeEstado(labor, nuevoEstado, null);
                }
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Estado de labor inválido: " + request.getEstado());
            }
        }
        labor.setResponsable(request.getResponsable());
        labor.setCostoTotal(request.getCostoTotal() != null ? request.getCostoTotal() : BigDecimal.ZERO);
        if (request.getLote() != null && request.getLote().get("id") != null) {
            Long loteId = Long.valueOf(request.getLote().get("id").toString());
            Plot lote = plotRepository.findById(loteId).orElse(null);
            if (lote != null && laborQueryService.tieneAccesoAlLote(lote, usuario)) labor.setLote(lote);
        }
        if (request.getCultivoId() != null) {
            labor.setCultivo(cultivoRepository.findById(request.getCultivoId()).orElse(null));
        }
        if (labor.getLote() != null && (labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA || labor.getTipoLabor() == Labor.TipoLabor.COSECHA)) {
            solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), labor.getTipoLabor(), labor.getFechaInicio(), labor.getFechaFin(), labor.getId());
        }
        Labor laborGuardada = laborRepository.save(labor);

        // Procesar insumos, maquinaria y mano de obra (misma lógica que crear)
        if (request.getInsumosUsados() != null && !request.getInsumosUsados().isEmpty()) {
            BigDecimal hectareas = BigDecimal.ZERO;
            if (laborGuardada.getLote() != null) {
                Plot lote = plotRepository.findById(laborGuardada.getLote().getId()).orElse(null);
                if (lote != null && lote.getAreaHectareas() != null) hectareas = lote.getAreaHectareas();
            }
            for (Map<String, Object> insumoData : request.getInsumosUsados()) {
                try {
                    Long insumoId = insumoData.get("insumo_id") != null ? Long.parseLong(insumoData.get("insumo_id").toString())
                        : insumoData.get("id") != null ? Long.parseLong(insumoData.get("id").toString()) : null;
                    if (insumoId == null) continue;
                    Insumo insumo = consultaInsumo.porId(insumoId).orElseThrow(() -> new RuntimeException("Insumo no encontrado: " + insumoId));
                    BigDecimal cantidadUsada = insumoData.get("cantidad_usada") != null ? BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad_usada").toString()))
                        : insumoData.get("cantidad") != null ? BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad").toString())) : BigDecimal.ZERO;
                    BigDecimal cantidadPlanificada = insumoData.get("cantidad_planificada") != null ? BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad_planificada").toString())) : cantidadUsada;
                    LaborInsumo li = new LaborInsumo();
                    li.setLabor(laborGuardada);
                    li.setInsumo(insumo);
                    li.setCantidadUsada(cantidadUsada);
                    li.setCantidadPlanificada(cantidadPlanificada);
                    BigDecimal costoUnitario = insumo.getPrecioUnitario() != null ? insumo.getPrecioUnitario() : BigDecimal.ZERO;
                    if (insumoData.get("costo_unitario") != null) costoUnitario = BigDecimal.valueOf(Double.parseDouble(insumoData.get("costo_unitario").toString()));
                    else if (insumoData.get("precio_unitario") != null) costoUnitario = BigDecimal.valueOf(Double.parseDouble(insumoData.get("precio_unitario").toString()));
                    li.setCostoUnitario(costoUnitario);
                    li.setCostoTotal(cantidadUsada.multiply(costoUnitario));
                    li.setObservaciones(insumoData.get("observaciones") != null ? insumoData.get("observaciones").toString() : null);
                    li = laborInsumoRepository.save(li);
                    if (insumo.getStockActual() != null && insumo.getStockActual().compareTo(cantidadUsada) >= 0) {
                        inventarioService.actualizarInventarioLabor(laborGuardada.getId(), List.of(li), null, usuario);
                    }
                } catch (Exception e) {
                    throw new RuntimeException("Error al procesar insumo: " + e.getMessage(), e);
                }
            }
        }
        if (request.getMaquinariaAsignada() != null && !request.getMaquinariaAsignada().isEmpty()) {
            for (Map<String, Object> maqData : request.getMaquinariaAsignada()) {
                LaborMaquinaria laborMaq = new LaborMaquinaria();
                laborMaq.setLabor(laborGuardada);
                laborMaq.setDescripcion(maqData.get("descripcion") != null ? maqData.get("descripcion").toString() : "");
                String proveedor = maqData.get("proveedor") != null ? maqData.get("proveedor").toString() : null;
                laborMaq.setTipoMaquinaria(proveedor != null && !proveedor.trim().isEmpty() ? TipoMaquinaria.ALQUILADA : TipoMaquinaria.PROPIA);
                laborMaq.setProveedor(proveedor);
                laborMaq.setCosto(maqData.get("costo") != null ? BigDecimal.valueOf(Double.parseDouble(maqData.get("costo").toString())) : BigDecimal.ZERO);
                laborMaq.setObservaciones(maqData.get("observaciones") != null ? maqData.get("observaciones").toString() : null);
                laborMaquinariaRepository.save(laborMaq);
            }
        }
        if (request.getManoObra() != null && !request.getManoObra().isEmpty()) {
            for (Map<String, Object> moData : request.getManoObra()) {
                LaborManoObra laborMo = new LaborManoObra();
                laborMo.setLabor(laborGuardada);
                laborMo.setDescripcion(moData.get("descripcion") != null ? moData.get("descripcion").toString() : "");
                laborMo.setCantidadPersonas(moData.get("cantidad_personas") != null ? Integer.valueOf(moData.get("cantidad_personas").toString()) : 1);
                laborMo.setProveedor(moData.get("proveedor") != null ? moData.get("proveedor").toString() : null);
                laborMo.setCostoTotal(moData.get("costo_total") != null ? BigDecimal.valueOf(Double.parseDouble(moData.get("costo_total").toString())) : BigDecimal.ZERO);
                laborMo.setHorasTrabajo(moData.get("horas_trabajo") != null ? BigDecimal.valueOf(Double.parseDouble(moData.get("horas_trabajo").toString())) : null);
                laborMo.setObservaciones(moData.get("observaciones") != null ? moData.get("observaciones").toString() : null);
                laborManoObraRepository.save(laborMo);
            }
        }
        BigDecimal costoTotal = laborInsumoRepository.findByLaborId(laborGuardada.getId()).stream().map(LaborInsumo::getCostoTotal).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        costoTotal = laborMaquinariaRepository.findByLaborId(laborGuardada.getId()).stream().map(LaborMaquinaria::getCosto).filter(Objects::nonNull).reduce(costoTotal, BigDecimal::add);
        costoTotal = laborManoObraRepository.findByLaborId(laborGuardada.getId()).stream().map(LaborManoObra::getCostoTotal).filter(Objects::nonNull).reduce(costoTotal, BigDecimal::add);
        laborGuardada.setCostoTotal(costoTotal);
        laborGuardada = laborRepository.save(laborGuardada);
        if (laborGuardada.getLote() != null) estadoLoteUpdater.recalcularEstado(laborGuardada.getLote().getId());
        return laborGuardada;
    }

    /**
     * Actualización parcial (PATCH) con máquina de estados (spec SDD).
     * Todas las transiciones de estado se delegan en aplicarTransicionDeEstado.
     * I5: solo se puede cambiar fecha_planificada si estado = PLANIFICADA.
     */
    public Labor actualizarParcialLabor(Long id, ActualizarLaborParcialRequest request, User usuario) {
        Labor labor = laborRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));
        if (labor.getLote() != null && !laborQueryService.tieneAccesoAlLote(labor.getLote(), usuario)) {
            throw new RuntimeException("No tiene permisos para modificar esta labor");
        }
        if (!labor.getActivo()) {
            throw new RuntimeException("No se puede actualizar una labor eliminada");
        }

        if (request.getEstado() != null && !request.getEstado().isBlank()) {
            Labor.EstadoLabor nuevoEstado;
            String estadoReq = request.getEstado().trim().toUpperCase();
            if ("REALIZADA".equals(estadoReq)) {
                nuevoEstado = Labor.EstadoLabor.COMPLETADA;
            } else {
                try {
                    nuevoEstado = Labor.EstadoLabor.valueOf(estadoReq);
                } catch (IllegalArgumentException e) {
                    throw new RuntimeException("Estado inválido: " + request.getEstado());
                }
            }
            aplicarTransicionDeEstado(labor, nuevoEstado, request.getFechaRealizacion());
        }

        if (request.getFechaPlanificada() != null) {
            if (labor.getEstado() != Labor.EstadoLabor.PLANIFICADA) {
                throw new IllegalStateException("Solo se puede reprogramar una labor en estado PLANIFICADA");
            }
            labor.setFechaInicio(request.getFechaPlanificada());
        }

        if (request.getFechaRealizacion() != null && labor.getEstado() == Labor.EstadoLabor.COMPLETADA) {
            if (labor.getFechaInicio() != null && request.getFechaRealizacion().isBefore(labor.getFechaInicio())) {
                throw new IllegalStateException("fechaRealizacion no puede ser anterior a fechaInicio");
            }
            labor.setFechaRealizacion(request.getFechaRealizacion());
        }

        if (request.getObservaciones() != null) {
            labor.setObservaciones(request.getObservaciones());
        }

        if (labor.getLote() != null && (labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA || labor.getTipoLabor() == Labor.TipoLabor.COSECHA)) {
            solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), labor.getTipoLabor(), labor.getFechaInicio(), labor.getFechaFin(), labor.getId());
        }
        Labor guardada = laborRepository.save(labor);
        if (guardada.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(guardada.getLote().getId());
        }
        return guardada;
    }

}
