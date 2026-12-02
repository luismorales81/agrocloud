package com.agrocloud.cultivos.application;

import com.agrocloud.core.application.port.ConsultaInsumo;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.cultivos.domain.DosisAgroquimico;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.DosisAgroquimicoRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.CrearLaborRequest;
import com.agrocloud.model.enums.FormaAplicacion;
import com.agrocloud.model.enums.TipoAplicacion;
import com.agrocloud.model.enums.TipoMaquinaria;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Alta de una labor, con dosis, stock y costo. La firma pública sigue en {@link LaborService}.
 */
@Service
public class AltaLabor {

    private final LaborRepository laborRepository;
    private final PlotRepository plotRepository;
    private final LaborMaquinariaRepository laborMaquinariaRepository;
    private final LaborManoObraRepository laborManoObraRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final ConsultaInsumo consultaInsumo;
    private final DosisAgroquimicoRepository dosisAgroquimicoRepository;
    private final InventarioService inventarioService;
    private final TransicionEstadoService transicionEstadoService;
    private final CultivoRepository cultivoRepository;
    private final LaborQueryService laborQueryService;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final CicloCultivoService cicloCultivoService;
    private final SolapamientoLabor solapamientoLabor;
    private final SiembraLabor siembraLabor;

    public AltaLabor(
            LaborRepository laborRepository,
            PlotRepository plotRepository,
            LaborMaquinariaRepository laborMaquinariaRepository,
            LaborManoObraRepository laborManoObraRepository,
            LaborInsumoRepository laborInsumoRepository,
            ConsultaInsumo consultaInsumo,
            DosisAgroquimicoRepository dosisAgroquimicoRepository,
            @Qualifier("inventarioServiceCultivos") InventarioService inventarioService,
            @Qualifier("transicionEstadoServiceCultivos") TransicionEstadoService transicionEstadoService,
            CultivoRepository cultivoRepository,
            LaborQueryService laborQueryService,
            EstadoLoteUpdater estadoLoteUpdater,
            @Qualifier("cicloCultivoServiceCultivos") CicloCultivoService cicloCultivoService,
            SolapamientoLabor solapamientoLabor,
            SiembraLabor siembraLabor) {
        this.laborRepository = laborRepository;
        this.plotRepository = plotRepository;
        this.laborMaquinariaRepository = laborMaquinariaRepository;
        this.laborManoObraRepository = laborManoObraRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.consultaInsumo = consultaInsumo;
        this.dosisAgroquimicoRepository = dosisAgroquimicoRepository;
        this.inventarioService = inventarioService;
        this.transicionEstadoService = transicionEstadoService;
        this.cultivoRepository = cultivoRepository;
        this.laborQueryService = laborQueryService;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.cicloCultivoService = cicloCultivoService;
        this.solapamientoLabor = solapamientoLabor;
        this.siembraLabor = siembraLabor;
    }
    /**
     * Crear nueva labor
     */
    public Labor crearLabor(Labor labor, User usuario) {
        // Log para debug
        System.out.println("=== CREAR LABOR DEBUG ===");
        System.out.println("Tipo Labor: " + labor.getTipoLabor());
        System.out.println("Descripcion: " + labor.getDescripcion());
        System.out.println("Maquinaria asignada: " + labor.getMaquinariaAsignada());
        System.out.println("Mano de obra: " + labor.getManoObra());
        System.out.println("Insumos usados: " + labor.getInsumosUsados());
        
        // Verificar que el usuario tenga acceso al lote
        if (labor.getLote() != null) {
            Plot lote = plotRepository.findById(labor.getLote().getId()).orElse(null);
            if (lote == null || !laborQueryService.tieneAccesoAlLote(lote, usuario)) {
                throw new RuntimeException("No tiene permisos para crear labores en este lote");
            }
            asignarCicloCultivoSiCorresponde(labor, lote);
        }
        
        labor.setUsuario(usuario);
        labor.setActivo(true);

        if (labor.getLote() != null && (labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA || labor.getTipoLabor() == Labor.TipoLabor.COSECHA)) {
            solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), labor.getTipoLabor(), labor.getFechaInicio(), labor.getFechaFin(), null);
        }
        
        // Guardar la labor primero para obtener el ID
        Labor laborGuardada = laborRepository.save(labor);
        
        // Evaluar y aplicar transiciones automáticas de estado
        if (labor.getLote() != null && laborGuardada.getEstado() == Labor.EstadoLabor.COMPLETADA) {
            transicionEstadoService.evaluarYAplicarTransicion(labor.getLote(), laborGuardada);
        }
        
        // Procesar insumos usados si existen
        if (labor.getInsumosUsados() != null && !labor.getInsumosUsados().isEmpty()) {
            // TODO: Implementar procesamiento de insumos usados
            // Por ahora solo guardamos la labor básica
        }
        
        // Procesar maquinaria asignada si existe
        if (labor.getMaquinariaAsignada() != null && !labor.getMaquinariaAsignada().isEmpty()) {
            System.out.println("Procesando " + labor.getMaquinariaAsignada().size() + " elementos de maquinaria");
            for (Object maqData : labor.getMaquinariaAsignada()) {
                System.out.println("Tipo de maqData: " + maqData.getClass().getName());
                System.out.println("Contenido de maqData: " + maqData);
                if (maqData instanceof Map<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> maq = (Map<String, Object>) maqData;
                    System.out.println("Mapeando maquinaria: " + maq);
                    LaborMaquinaria laborMaq = new LaborMaquinaria();
                    laborMaq.setLabor(laborGuardada);
                    laborMaq.setDescripcion(maq.get("descripcion") != null ? maq.get("descripcion").toString() : "");
                    
                    // Determinar el tipo de maquinaria basado en el proveedor
                    String proveedor = maq.get("proveedor") != null ? maq.get("proveedor").toString() : null;
                    if (proveedor != null && !proveedor.trim().isEmpty()) {
                        laborMaq.setTipoMaquinaria(TipoMaquinaria.ALQUILADA);
                    } else {
                        laborMaq.setTipoMaquinaria(TipoMaquinaria.PROPIA);
                    }
                    
                    laborMaq.setProveedor(proveedor);
                    laborMaq.setCosto(maq.get("costo") != null ? 
                        BigDecimal.valueOf(Double.parseDouble(maq.get("costo").toString())) : 
                        BigDecimal.ZERO);
                    laborMaq.setObservaciones(maq.get("observaciones") != null ? maq.get("observaciones").toString() : null);
                    laborMaquinariaRepository.save(laborMaq);
                }
            }
        }
        
        // Procesar mano de obra si existe
        if (labor.getManoObra() != null && !labor.getManoObra().isEmpty()) {
            System.out.println("Procesando " + labor.getManoObra().size() + " elementos de mano de obra");
            for (Object moData : labor.getManoObra()) {
                System.out.println("Tipo de moData: " + moData.getClass().getName());
                System.out.println("Contenido de moData: " + moData);
                if (moData instanceof Map<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> mo = (Map<String, Object>) moData;
                    System.out.println("Mapeando mano de obra: " + mo);
                    LaborManoObra laborMo = new LaborManoObra();
                    laborMo.setLabor(laborGuardada);
                    laborMo.setDescripcion(mo.get("descripcion") != null ? mo.get("descripcion").toString() : "");
                    laborMo.setCantidadPersonas(mo.get("cantidad_personas") != null ? Integer.parseInt(mo.get("cantidad_personas").toString()) : 1);
                    laborMo.setProveedor(mo.get("proveedor") != null ? mo.get("proveedor").toString() : null);
                    laborMo.setCostoTotal(mo.get("costo_total") != null ? 
                        BigDecimal.valueOf(Double.parseDouble(mo.get("costo_total").toString())) : 
                        BigDecimal.ZERO);
                    laborMo.setHorasTrabajo(mo.get("horas_trabajo") != null ? 
                        BigDecimal.valueOf(Double.parseDouble(mo.get("horas_trabajo").toString())) : 
                        null);
                    laborMo.setObservaciones(mo.get("observaciones") != null ? mo.get("observaciones").toString() : null);
                    laborManoObraRepository.save(laborMo);
                }
            }
        }
        if (laborGuardada.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(laborGuardada.getLote().getId());
        }
        return laborGuardada;
    }

    /**
     * Crear nueva labor desde request del frontend
     */
    public Labor crearLaborDesdeRequest(CrearLaborRequest request, User usuario) {
        System.out.println("=== CREAR LABOR DESDE REQUEST ===");
        System.out.println("Request: " + request);
        
        // Crear objeto Labor básico
        Labor labor = new Labor();
        
        // Mapear campos básicos
        if (request.getTipoLabor() != null) {
            try {
                labor.setTipoLabor(Labor.TipoLabor.valueOf(request.getTipoLabor()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Tipo de labor inválido: " + request.getTipoLabor());
            }
        }
        
        labor.setDescripcion(request.getDescripcion());
        
        // Mapear fechas
        if (request.getFechaInicio() != null) {
            labor.setFechaInicio(LocalDate.parse(request.getFechaInicio()));
        }
        if (request.getFechaFin() != null) {
            labor.setFechaFin(LocalDate.parse(request.getFechaFin()));
        }
        
        // Mapear estado
        if (request.getEstado() != null) {
            try {
                labor.setEstado(Labor.EstadoLabor.valueOf(request.getEstado()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Estado de labor inválido: " + request.getEstado());
            }
        }
        
        labor.setResponsable(request.getResponsable());
        
        // Establecer costo total, si es null usar BigDecimal.ZERO
        if (request.getCostoTotal() != null) {
            labor.setCostoTotal(request.getCostoTotal());
        } else {
            labor.setCostoTotal(BigDecimal.ZERO);
        }
        
        // Mapear lote
        if (request.getLote() != null && request.getLote().get("id") != null) {
            Long loteId = Long.valueOf(request.getLote().get("id").toString());
            Plot lote = plotRepository.findById(loteId).orElse(null);
            if (lote == null) {
                throw new RuntimeException("Lote no encontrado con ID: " + loteId);
            }
            if (!laborQueryService.tieneAccesoAlLote(lote, usuario)) {
                throw new RuntimeException("No tiene permisos para crear labores en este lote");
            }
            labor.setLote(lote);
            asignarCicloCultivoSiCorresponde(labor, lote);
        }
        if (request.getCultivoId() != null) {
            labor.setCultivo(cultivoRepository.findById(request.getCultivoId()).orElse(null));
        }
        labor.setUsuario(usuario);
        labor.setActivo(true);

        if (labor.getLote() != null && (labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA || labor.getTipoLabor() == Labor.TipoLabor.COSECHA)) {
            solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), labor.getTipoLabor(), labor.getFechaInicio(), labor.getFechaFin(), null);
        }
        
        // Guardar la labor primero para obtener el ID
        Labor laborGuardada = laborRepository.save(labor);
        
        // Si es labor de SIEMBRA y se envió cultivoId, asignar cultivo y tipo de cultivo al lote
        if (labor.getLote() != null && labor.getTipoLabor() == Labor.TipoLabor.SIEMBRA && request.getCultivoId() != null) {
            siembraLabor.asignarCultivoAlLotePorSiembra(laborGuardada.getLote().getId(), request.getCultivoId(), laborGuardada);
        }
        
        // Spec SDD: Calendario deriva solo de labores; no se crean recordatorios por labor.
        
        // Evaluar y aplicar transiciones automáticas de estado
        if (labor.getLote() != null && laborGuardada.getEstado() == Labor.EstadoLabor.COMPLETADA) {
            transicionEstadoService.evaluarYAplicarTransicion(labor.getLote(), laborGuardada);
        }
        
        // Procesar insumos usados
        if (request.getInsumosUsados() != null && !request.getInsumosUsados().isEmpty()) {
            System.out.println("Procesando " + request.getInsumosUsados().size() + " insumos");
            
            // Obtener hectáreas del lote
            BigDecimal hectareas = BigDecimal.ZERO;
            if (laborGuardada.getLote() != null) {
                Plot lote = plotRepository.findById(laborGuardada.getLote().getId())
                    .orElse(null);
                if (lote != null && lote.getAreaHectareas() != null) {
                    hectareas = lote.getAreaHectareas();
                    System.out.println("Hectáreas del lote: " + hectareas);
                }
            }
            
            List<LaborInsumo> insumosGuardados = new ArrayList<>();
            List<String> advertenciasStock = new ArrayList<>();
            
            for (Map<String, Object> insumoData : request.getInsumosUsados()) {
                System.out.println("Procesando insumo: " + insumoData);
                
                try {
                    // Obtener ID del insumo
                    final Long insumoId;
                    if (insumoData.get("insumo_id") != null) {
                        insumoId = Long.parseLong(insumoData.get("insumo_id").toString());
                    } else if (insumoData.get("id") != null) {
                        insumoId = Long.parseLong(insumoData.get("id").toString());
                    } else {
                        System.err.println("⚠️ Insumo sin ID, omitiendo");
                        continue;
                    }
                    
                    // Buscar el insumo
                    Insumo insumo = consultaInsumo.porId(insumoId)
                        .orElseThrow(() -> new RuntimeException("Insumo no encontrado con ID: " + insumoId));
                    
                    // Obtener cantidad usada del request
                    BigDecimal cantidadUsada = BigDecimal.ZERO;
                    if (insumoData.get("cantidad_usada") != null) {
                        cantidadUsada = BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad_usada").toString()));
                    } else if (insumoData.get("cantidad") != null) {
                        cantidadUsada = BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad").toString()));
                    }
                    
                    BigDecimal cantidadPlanificada = cantidadUsada;
                    if (insumoData.get("cantidad_planificada") != null) {
                        cantidadPlanificada = BigDecimal.valueOf(Double.parseDouble(insumoData.get("cantidad_planificada").toString()));
                    }
                    
                    // Verificar si es agroquímico
                    if (insumo.esAgroquimico() && hectareas.compareTo(BigDecimal.ZERO) > 0) {
                        System.out.println("🦠 Detectado agroquímico: " + insumo.getNombre());
                        
                        // Buscar tipoAplicacion y formaAplicacion del request (si están presentes)
                        TipoAplicacion tipoAplicacion = null;
                        FormaAplicacion formaAplicacion = null;
                        
                        if (insumoData.get("tipo_aplicacion") != null) {
                            try {
                                tipoAplicacion = TipoAplicacion.valueOf(insumoData.get("tipo_aplicacion").toString());
                            } catch (IllegalArgumentException e) {
                                System.err.println("⚠️ Tipo de aplicación inválido: " + insumoData.get("tipo_aplicacion"));
                            }
                        }
                        
                        if (insumoData.get("forma_aplicacion") != null) {
                            try {
                                formaAplicacion = FormaAplicacion.valueOf(insumoData.get("forma_aplicacion").toString());
                            } catch (IllegalArgumentException e) {
                                System.err.println("⚠️ Forma de aplicación inválida: " + insumoData.get("forma_aplicacion"));
                            }
                        }
                        
                        // Buscar configuración de dosis
                        DosisAgroquimico dosis = null;
                        if (tipoAplicacion != null && formaAplicacion != null) {
                            dosis = dosisAgroquimicoRepository
                                .findByInsumoIdAndTipoAplicacionAndFormaAplicacionAndActivoTrue(
                                    insumoId, tipoAplicacion, formaAplicacion)
                                .orElse(null);
                        }
                        
                        // Si no se encontró dosis específica, buscar la primera disponible
                        if (dosis == null) {
                            List<DosisAgroquimico> dosisDisponibles = dosisAgroquimicoRepository
                                .findByInsumoIdAndActivoTrue(insumoId);
                            if (!dosisDisponibles.isEmpty()) {
                                dosis = dosisDisponibles.get(0);
                                System.out.println("📋 Usando primera dosis disponible: " + 
                                    dosis.getTipoAplicacion() + " - " + dosis.getFormaAplicacion());
                            }
                        }
                        
                        // Calcular cantidad necesaria basada en dosis recomendada
                        if (dosis != null && dosis.getDosisRecomendadaPorHa() != null) {
                            BigDecimal dosisRecomendada = BigDecimal.valueOf(dosis.getDosisRecomendadaPorHa());
                            BigDecimal cantidadNecesaria = hectareas.multiply(dosisRecomendada);
                            
                            System.out.println("📊 Cálculo de dosis:");
                            System.out.println("  - Hectáreas: " + hectareas);
                            System.out.println("  - Dosis recomendada por ha: " + dosisRecomendada);
                            System.out.println("  - Cantidad necesaria: " + cantidadNecesaria);
                            System.out.println("  - Cantidad especificada por usuario: " + cantidadUsada);
                            
                            // Validar variación ±20%
                            BigDecimal variacionPorcentual = cantidadUsada
                                .subtract(cantidadNecesaria)
                                .divide(cantidadNecesaria, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100));
                            
                            BigDecimal variacionAbsoluta = variacionPorcentual.abs();
                            BigDecimal limiteVariacion = BigDecimal.valueOf(20);
                            
                            System.out.println("  - Variación: " + variacionPorcentual + "%");
                            
                            if (variacionAbsoluta.compareTo(limiteVariacion) > 0) {
                                throw new RuntimeException(
                                    "La dosis especificada (" + cantidadUsada + ") excede el límite permitido (±20%) de la dosis recomendada (" + 
                                    cantidadNecesaria + "). Variación: " + variacionPorcentual.abs() + "%"
                                );
                            }
                            
                            // Si el usuario no especificó cantidad, usar la calculada
                            if (cantidadUsada.compareTo(BigDecimal.ZERO) == 0) {
                                cantidadUsada = cantidadNecesaria;
                                cantidadPlanificada = cantidadNecesaria;
                                System.out.println("✅ Usando cantidad calculada automáticamente: " + cantidadUsada);
                            }
                        }
                        
                        // Verificar stock suficiente
                        if (insumo.getStockActual().compareTo(cantidadUsada) < 0) {
                            BigDecimal faltante = cantidadUsada.subtract(insumo.getStockActual());
                            String advertencia = String.format(
                                "⚠️ Stock insuficiente para %s. Disponible: %s %s, Requerido: %s %s, Faltante: %s %s",
                                insumo.getNombre(),
                                insumo.getStockActual(),
                                insumo.getUnidadMedida(),
                                cantidadUsada,
                                insumo.getUnidadMedida(),
                                faltante,
                                insumo.getUnidadMedida()
                            );
                            advertenciasStock.add(advertencia);
                            System.err.println(advertencia);
                            // No rechazamos, solo advertimos para que el usuario decida
                        }
                    }
                    
                    // Crear LaborInsumo
                    LaborInsumo laborInsumo = new LaborInsumo();
                    laborInsumo.setLabor(laborGuardada);
                    laborInsumo.setInsumo(insumo);
                    laborInsumo.setCantidadUsada(cantidadUsada);
                    laborInsumo.setCantidadPlanificada(cantidadPlanificada);
                    
                    // Obtener costo unitario
                    BigDecimal costoUnitario = insumo.getPrecioUnitario() != null ? insumo.getPrecioUnitario() : BigDecimal.ZERO;
                    if (insumoData.get("costo_unitario") != null) {
                        costoUnitario = BigDecimal.valueOf(Double.parseDouble(insumoData.get("costo_unitario").toString()));
                    } else if (insumoData.get("precio_unitario") != null) {
                        costoUnitario = BigDecimal.valueOf(Double.parseDouble(insumoData.get("precio_unitario").toString()));
                    }
                    
                    laborInsumo.setCostoUnitario(costoUnitario);
                    laborInsumo.setCostoTotal(cantidadUsada.multiply(costoUnitario));
                    laborInsumo.setObservaciones(insumoData.get("observaciones") != null ? 
                        insumoData.get("observaciones").toString() : null);
                    
                    // Guardar LaborInsumo
                    laborInsumo = laborInsumoRepository.save(laborInsumo);
                    insumosGuardados.add(laborInsumo);
                    
                    // Actualizar inventario (descontar stock) - solo si hay suficiente stock
                    if (insumo.getStockActual().compareTo(cantidadUsada) >= 0) {
                        inventarioService.actualizarInventarioLabor(
                            laborGuardada.getId(), 
                            List.of(laborInsumo), 
                            null, 
                            usuario
                        );
                    }
                    
                    System.out.println("✅ Insumo procesado exitosamente: " + insumo.getNombre());
                    
                } catch (Exception e) {
                    System.err.println("❌ Error al procesar insumo: " + e.getMessage());
                    e.printStackTrace();
                    // Cualquier excepción implica rollback de la transacción; no continuar
                    // o el flush posterior (ej. al guardar mano de obra) provoca
                    // AssertionFailure por entidades inconsistentes (ej. MovimientoInventario con id nulo)
                    throw new RuntimeException("Error al procesar insumo: " + e.getMessage(), e);
                }
            }
            
            // Si hay advertencias de stock, registrarlas pero no rechazar la creación
            // El frontend puede decidir si continuar o no
            if (!advertenciasStock.isEmpty()) {
                String mensajeAdvertencias = "Problemas de stock detectados:\n" + 
                    String.join("\n", advertenciasStock);
                System.err.println("⚠️ " + mensajeAdvertencias);
                // Registrar en observaciones de la labor o log
                // Las advertencias se pueden recuperar del frontend si es necesario
            }
        }
        
        // Procesar maquinaria asignada
        if (request.getMaquinariaAsignada() != null && !request.getMaquinariaAsignada().isEmpty()) {
            System.out.println("Procesando " + request.getMaquinariaAsignada().size() + " elementos de maquinaria");
            for (Map<String, Object> maqData : request.getMaquinariaAsignada()) {
                System.out.println("Procesando maquinaria: " + maqData);
                LaborMaquinaria laborMaq = new LaborMaquinaria();
                laborMaq.setLabor(laborGuardada);
                laborMaq.setDescripcion(maqData.get("descripcion") != null ? maqData.get("descripcion").toString() : "");
                
                // Determinar el tipo de maquinaria basado en el proveedor
                String proveedor = maqData.get("proveedor") != null ? maqData.get("proveedor").toString() : null;
                if (proveedor != null && !proveedor.trim().isEmpty()) {
                    laborMaq.setTipoMaquinaria(TipoMaquinaria.ALQUILADA);
                } else {
                    laborMaq.setTipoMaquinaria(TipoMaquinaria.PROPIA);
                }
                
                laborMaq.setProveedor(proveedor);
                laborMaq.setCosto(maqData.get("costo") != null ? 
                    BigDecimal.valueOf(Double.parseDouble(maqData.get("costo").toString())) : 
                    BigDecimal.ZERO);
                laborMaq.setObservaciones(maqData.get("observaciones") != null ? maqData.get("observaciones").toString() : null);
                laborMaquinariaRepository.save(laborMaq);
            }
        }
        
        // Procesar mano de obra
        if (request.getManoObra() != null && !request.getManoObra().isEmpty()) {
            System.out.println("Procesando " + request.getManoObra().size() + " elementos de mano de obra");
            for (Map<String, Object> moData : request.getManoObra()) {
                System.out.println("Procesando mano de obra: " + moData);
                LaborManoObra laborMo = new LaborManoObra();
                laborMo.setLabor(laborGuardada);
                laborMo.setDescripcion(moData.get("descripcion") != null ? moData.get("descripcion").toString() : "");
                laborMo.setCantidadPersonas(moData.get("cantidad_personas") != null ? 
                    Integer.valueOf(moData.get("cantidad_personas").toString()) : 1);
                laborMo.setProveedor(moData.get("proveedor") != null ? moData.get("proveedor").toString() : null);
                laborMo.setCostoTotal(moData.get("costo_total") != null ? 
                    BigDecimal.valueOf(Double.parseDouble(moData.get("costo_total").toString())) : 
                    BigDecimal.ZERO);
                laborMo.setHorasTrabajo(moData.get("horas_trabajo") != null ? 
                    BigDecimal.valueOf(Double.parseDouble(moData.get("horas_trabajo").toString())) : 
                    null);
                laborMo.setObservaciones(moData.get("observaciones") != null ? moData.get("observaciones").toString() : null);
                laborManoObraRepository.save(laborMo);
            }
        }
        
        // Recalcular costo total sumando todos los componentes
        BigDecimal costoTotal = BigDecimal.ZERO;
        
        // Sumar costo de insumos
        List<LaborInsumo> insumosLabor = laborInsumoRepository.findByLaborId(laborGuardada.getId());
        for (LaborInsumo li : insumosLabor) {
            if (li.getCostoTotal() != null) {
                costoTotal = costoTotal.add(li.getCostoTotal());
            }
        }
        
        // Sumar costo de maquinaria
        List<LaborMaquinaria> maquinariasLabor = laborMaquinariaRepository.findByLaborId(laborGuardada.getId());
        for (LaborMaquinaria lm : maquinariasLabor) {
            if (lm.getCosto() != null) {
                costoTotal = costoTotal.add(lm.getCosto());
            }
        }
        
        // Sumar costo de mano de obra
        List<LaborManoObra> manoObraLabor = laborManoObraRepository.findByLaborId(laborGuardada.getId());
        for (LaborManoObra lmo : manoObraLabor) {
            if (lmo.getCostoTotal() != null) {
                costoTotal = costoTotal.add(lmo.getCostoTotal());
            }
        }
        
        // Establecer costo total en la labor y actualizar
        laborGuardada.setCostoTotal(costoTotal);
        laborGuardada = laborRepository.save(laborGuardada);
        if (laborGuardada.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(laborGuardada.getLote().getId());
        }
        System.out.println("💰 Costo total calculado para labor ID " + laborGuardada.getId() + ": $" + costoTotal);
        return laborGuardada;
    }

    private void asignarCicloCultivoSiCorresponde(Labor labor, Plot lote) {
        if (lote == null || labor.getCicloCultivoId() != null) {
            return;
        }
        if (lote.getCicloActivoId() != null) {
            labor.setCicloCultivoId(lote.getCicloActivoId());
            return;
        }
        cicloCultivoService.obtenerCicloActivo(lote.getId())
                .ifPresent(c -> labor.setCicloCultivoId(c.getId()));
    }
}
