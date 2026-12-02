package com.agrocloud.cultivos.application;

import com.agrocloud.dto.LaborDetalladoDTO;
import com.agrocloud.dto.FiltrosLaboresDTO;
import com.agrocloud.dto.LaborMaquinariaDTO;
import com.agrocloud.dto.LaborManoObraDTO;
import com.agrocloud.dto.LaborInsumoDTO;
import com.agrocloud.dto.RespuestaCambioEstado;
import com.agrocloud.dto.ConfirmacionCambioEstado;
import com.agrocloud.dto.ReporteCosechaDTO;
import com.agrocloud.dto.ActualizarLaborParcialRequest;
import com.agrocloud.dto.CrearLaborRequest;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.Role;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.cultivos.domain.DosisAgroquimico;
import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.domain.TipoCultivo;
import com.agrocloud.model.enums.TipoMaquinaria;
import com.agrocloud.model.enums.EstadoLote;
import com.agrocloud.model.enums.Rol;
import com.agrocloud.model.enums.RolEmpresa;
import com.agrocloud.model.enums.TipoAplicacion;
import com.agrocloud.model.enums.FormaAplicacion;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.core.application.port.ConsultaInsumo;
import com.agrocloud.cultivos.infrastructure.DosisAgroquimicoRepository;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.core.application.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service("laborServicioCultivos")
@Transactional
public class LaborService {

    @Autowired
    private LaborRepository laborRepository;

    @Autowired
    private PlotRepository plotRepository;
    
    @Autowired
    private LaborMaquinariaRepository laborMaquinariaRepository;
    
    @Autowired
    private LaborManoObraRepository laborManoObraRepository;
    
    @Autowired
    private LaborInsumoRepository laborInsumoRepository;
    
    @Autowired
    private ConsultaInsumo consultaInsumo;
    
    @Autowired
    private DosisAgroquimicoRepository dosisAgroquimicoRepository;
    
    @Autowired
    @Qualifier("inventarioServiceCultivos")
    private InventarioService inventarioService;
    
    @Autowired
    @Qualifier("transicionEstadoServiceCultivos")
    private TransicionEstadoService transicionEstadoService;

    @Autowired
    private UserService userService;

    @Autowired
    private EstadoLoteService estadoLoteService;

    @Autowired
    private EstadoLoteUpdater estadoLoteUpdater;

    @Autowired
    private CultivoRepository cultivoRepository;

    @Autowired
    private LaborQueryService laborQueryService;

    @Autowired
    private TareasDisponiblesLabor tareasDisponiblesLabor;

    @Autowired
    private CostoLabor costoLabor;

    @Autowired
    private AnulacionLabor anulacionLabor;

    @Autowired
    private SolapamientoLabor solapamientoLabor;

    @Autowired
    private CosechaLabor cosechaLabor;

    @Autowired
    private SiembraLabor siembraLabor;

    @Autowired
    private AltaLabor altaLabor;

    @Autowired
    private EdicionLabor edicionLabor;

    @Autowired
    private BajaLabor bajaLabor;

    @Autowired
    private ListadoLabor listadoLabor;

    @Autowired
    private RecursosLabor recursosLabor;

    @Autowired
    @Qualifier("campanaContextServiceCore")
    private com.agrocloud.core.application.CampanaContextService campanaContextService;

    /**
     * Obtener todas las labores accesibles por el usuario.
     * Delega en LaborQueryService.
     */
    @Transactional(readOnly = true)
    public List<Labor> getLaboresByUser(User user) {
        return laborQueryService.getLaboresByUser(user);
    }

    /**
     * Labores activas del calendario filtradas por rango de fechas en BD.
     */
    @Transactional(readOnly = true)
    public List<Labor> getLaboresCalendarioPorRango(User user, LocalDate desde, LocalDate hasta) {
        return laborQueryService.getLaboresCalendarioPorRango(user, desde, hasta);
    }

    /**
     * Obtener labor por ID verificando permisos.
     * Delega en LaborQueryService.
     */
    public Optional<Labor> getLaborById(Long id, User user) {
        return laborQueryService.getLaborById(id, user);
    }

    /**
     * Validación T1: no permitir dos labores SIEMBRA ni dos COSECHA solapadas en el mismo lote.
     * Solapamiento: [fechaInicio, fechaFin] ∩ [existente] ≠ ∅.
     * Expuesto para SiembraService al crear labores internamente.
     */
    public void validarSolapamientoT1(Long loteId, Labor.TipoLabor tipo, LocalDate fechaInicio, LocalDate fechaFin, Long laborIdExcluir) {
        solapamientoLabor.validarSolapamientoT1(loteId, tipo, fechaInicio, fechaFin, laborIdExcluir);
    }

    public Labor crearLabor(Labor labor, User usuario) {
        return altaLabor.crearLabor(labor, usuario);
    }

    public Labor crearLaborDesdeRequest(CrearLaborRequest request, User usuario) {
        return altaLabor.crearLaborDesdeRequest(request, usuario);
    }
    /**
     * Crear labor de siembra con confirmación de cambio de estado
     */
    public RespuestaCambioEstado crearLaborSiembraConConfirmacion(Labor labor, User usuario) {
        return siembraLabor.crearLaborSiembraConConfirmacion(labor, usuario);
    }
    
    /**
     * Crear labor de cosecha con confirmación de cambio de estado
     */
    public RespuestaCambioEstado crearLaborCosechaConConfirmacion(Labor labor, User usuario) {
        return cosechaLabor.crearLaborCosechaConConfirmacion(labor, usuario);
    }
    
    /**
     * Confirmar labor de siembra y actualizar estado del lote
     */
    public void confirmarLaborSiembra(Long laborId, ConfirmacionCambioEstado confirmacion, User usuario) {
        siembraLabor.confirmarLaborSiembra(laborId, confirmacion, usuario);
    }
    
    /**
     * Finaliza una labor de cosecha existente (completada o cancelada) y recalcula el estado del lote.
     * Para el flujo completo con historial e inventario, usar {@link SiembraService#ejecutarCosecha}.
     */
    public void finalizarLaborCosecha(Long laborId, ConfirmacionCambioEstado confirmacion, User usuario) {
        cosechaLabor.finalizarLaborCosecha(laborId, confirmacion, usuario);
    }
    
    public Labor actualizarLabor(Long id, Labor laborData, User usuario) {
        return edicionLabor.actualizarLabor(id, laborData, usuario);
    }

    public Labor actualizarLaborDesdeRequest(Long id, CrearLaborRequest request, User usuario) {
        return edicionLabor.actualizarLaborDesdeRequest(id, request, usuario);
    }

    public Labor actualizarParcialLabor(Long id, ActualizarLaborParcialRequest request, User usuario) {
        return edicionLabor.actualizarParcialLabor(id, request, usuario);
    }
    /**
     * Listar labores del usuario con filtros (spec SDD): fecha_desde, fecha_hasta, lote_id, estado, overdue.
     */
    @Transactional(readOnly = true)
    public List<Labor> getLaboresConFiltros(User user, LocalDate fechaDesde, LocalDate fechaHasta,
                                            Long loteId, String estado, Boolean soloVencidas) {
        return laborQueryService.getLaboresConFiltros(user, fechaDesde, fechaHasta, loteId, estado, soloVencidas);
    }

    /**
     * Listar labores del usuario con filtros, devolviendo siempre DTO (contrato unificado).
     * GET /api/labores devuelve siempre List&lt;LaborDetalladoDTO&gt; con o sin filtros.
     * Usa carga batch para evitar N+1.
     */
    @Transactional(readOnly = true)
    public List<LaborDetalladoDTO> getLaboresDetalladasConFiltros(User user, LocalDate fechaDesde, LocalDate fechaHasta,
                                                                  Long loteId, String estado, Boolean soloVencidas) {
        List<Labor> labores = getLaboresConFiltros(user, fechaDesde, fechaHasta, loteId, estado, soloVencidas);
        return listadoLabor.detallar(labores);
    }

    /**
     * Eliminar labor según su estado.
     * 
     * PLANIFICADA: Se cancela y restauran los insumos automáticamente
     * EN_PROGRESO/COMPLETADA: Requiere anulación formal con justificación
     */
    public void eliminarLabor(Long id, User usuario) {
        bajaLabor.eliminarLabor(id, usuario);
    }

    /**
     * Anular una labor ejecutada (EN_PROGRESO o COMPLETADA).
     * Requiere permisos de ADMINISTRADOR y justificación obligatoria.
     * 
     * @param id ID de la labor
     * @param justificacion Motivo de la anulación (obligatorio)
     * @param restaurarInsumos Si true, restaura los insumos al inventario
     * @param usuario Usuario que realiza la anulación (debe ser ADMINISTRADOR)
     */
    public void anularLabor(Long id, String justificacion, boolean restaurarInsumos, User usuario) {
        anulacionLabor.anularLabor(id, justificacion, restaurarInsumos, usuario);
    }

    /**
     * Obtener labores por lote
     */
    public List<Labor> getLaboresByLote(Long loteId, User usuario) {
        return laborQueryService.getLaboresByLote(loteId, usuario);
    }

    /**
     * Contar labores por usuario
     */
    public long contarLaboresPorUsuario(User usuario) {
        return laborQueryService.contarLaboresPorUsuario(usuario);
    }
    
    /**
     * Obtener todas las labores accesibles por el usuario con costos detallados.
     * Usa carga batch para evitar N+1.
     */
    @Transactional(readOnly = true)
    public List<LaborDetalladoDTO> getLaboresDetalladasByUser(User user) {
        List<Labor> labores = getLaboresByUser(user);
        return listadoLabor.detallar(labores);
    }

    /**
     * Obtener labores detalladas paginadas. Paginación a nivel JPA (IDs primero, luego fetch).
     * Evita N+1 y explosión cartesiana. countQuery sin JOIN FETCH.
     */
    @Transactional(readOnly = true)
    public Page<LaborDetalladoDTO> getLaboresDetalladasPaginadas(User user, Pageable pageable) {
        return listadoLabor.paginar(user, pageable);
    }

    /**
     * Labores detalladas paginadas con filtros opcionales en BD.
     */
    @Transactional(readOnly = true)
    public Page<LaborDetalladoDTO> getLaboresDetalladasPaginadas(User user, Pageable pageable, FiltrosLaboresDTO filtros) {
        return listadoLabor.paginar(user, pageable, filtros);
    }

    /**
     * Obtener labor detallada por ID verificando permisos
     */
    public Optional<LaborDetalladoDTO> getLaborDetalladaById(Long id, User user) {
        Optional<Labor> laborOpt = getLaborById(id, user);
        
        if (laborOpt.isPresent()) {
            Labor labor = laborOpt.get();
            return Optional.of(listadoLabor.detallarUna(labor));
        }
        
        return Optional.empty();
    }
    
    /**
     * Agregar maquinaria a una labor
     */
    public LaborMaquinaria agregarMaquinaria(Long laborId, LaborMaquinaria maquinaria, User user) {
        return recursosLabor.agregarMaquinaria(laborId, maquinaria, user);
    }

    /**
     * Agregar mano de obra a una labor
     */
    public LaborManoObra agregarManoObra(Long laborId, LaborManoObra manoObra, User user) {
        return recursosLabor.agregarManoObra(laborId, manoObra, user);
    }

    /**
     * Eliminar labor lógicamente (con validación de acceso)
     */
    public boolean deleteLabor(Long id, User user) {
        return bajaLabor.deleteLabor(id, user);
    }

    /**
     * Eliminar labor físicamente (solo para administradores)
     */
    public boolean deleteLaborFisicamente(Long id, User user) {
        return bajaLabor.deleteLaborFisicamente(id, user);
    }
    
    public ReporteCosechaDTO generarReporteCosecha(Long loteId, User usuario) {
        return cosechaLabor.generarReporteCosecha(loteId, usuario);
    }

    public List<ReporteCosechaDTO> generarReportesCosechaPorUsuario(User usuario) {
        return cosechaLabor.generarReportesCosechaPorUsuario(usuario);
    }

    public Map<String, Object> obtenerEstadisticasCosechaPorCultivo(User usuario) {
        return cosechaLabor.obtenerEstadisticasCosechaPorCultivo(usuario);
    }

    public List<String> getTareasDisponiblesPorEstado(EstadoLote estadoEnum, Long tipoCultivoId, Long empresaId) {
        return tareasDisponiblesLabor.getTareasDisponiblesPorEstado(estadoEnum, tipoCultivoId, empresaId);
    }

    public Optional<TipoCultivo> resolverTipoCultivoParaCultivo(Cultivo cultivo) {
        return tareasDisponiblesLabor.resolverTipoCultivoParaCultivo(cultivo);
    }

    public Map<String, Object> getTareasDisponiblesPorLote(Long loteId, Long empresaId) {
        return tareasDisponiblesLabor.getTareasDisponiblesPorLote(loteId, empresaId);
    }

    public List<String> getTareasDisponiblesPorEstado(EstadoLote estado) {
        return tareasDisponiblesLabor.getTareasDisponiblesPorEstado(estado);
    }

    public boolean validarTareaParaEstado(EstadoLote estado, String tipoTarea) {
        return tareasDisponiblesLabor.validarTareaParaEstado(estado, tipoTarea);
    }

    public Map<String, Object> getInfoTareasDisponibles(EstadoLote estado) {
        return tareasDisponiblesLabor.getInfoTareasDisponibles(estado);
    }

    public BigDecimal calcularCostoTotalLabor(Long laborId) {
        return costoLabor.calcularCostoTotalLabor(laborId);
    }

    public Map<String, BigDecimal> calcularDesgloseCostosLabor(Long laborId) {
        return costoLabor.calcularDesgloseCostosLabor(laborId);
    }

    public Labor actualizarCostoTotalLabor(Long laborId) {
        return costoLabor.actualizarCostoTotalLabor(laborId);
    }

}
