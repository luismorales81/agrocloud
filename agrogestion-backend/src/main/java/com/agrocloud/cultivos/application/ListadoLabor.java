package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.LaborInsumo;
import com.agrocloud.cultivos.domain.LaborManoObra;
import com.agrocloud.cultivos.domain.LaborMaquinaria;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborInsumoRepository;
import com.agrocloud.cultivos.infrastructure.LaborManoObraRepository;
import com.agrocloud.cultivos.infrastructure.LaborMaquinariaRepository;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.dto.FiltrosLaboresDTO;
import com.agrocloud.dto.LaborDetalladoDTO;
import com.agrocloud.dto.LaborInsumoDTO;
import com.agrocloud.dto.LaborManoObraDTO;
import com.agrocloud.dto.LaborMaquinariaDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Arma el listado detallado de labores. Las firmas públicas siguen en {@link LaborService}.
 */
@Service
public class ListadoLabor {

    private final LaborRepository laborRepository;
    private final LaborMaquinariaRepository laborMaquinariaRepository;
    private final LaborManoObraRepository laborManoObraRepository;
    private final LaborInsumoRepository laborInsumoRepository;
    private final LaborQueryService laborQueryService;

    public ListadoLabor(
            LaborRepository laborRepository,
            LaborMaquinariaRepository laborMaquinariaRepository,
            LaborManoObraRepository laborManoObraRepository,
            LaborInsumoRepository laborInsumoRepository,
            LaborQueryService laborQueryService) {
        this.laborRepository = laborRepository;
        this.laborMaquinariaRepository = laborMaquinariaRepository;
        this.laborManoObraRepository = laborManoObraRepository;
        this.laborInsumoRepository = laborInsumoRepository;
        this.laborQueryService = laborQueryService;
    }

    public List<LaborDetalladoDTO> detallar(List<Labor> labores) {
        return convertirLaboresADetalladoDTOBatch(labores);
    }

    public LaborDetalladoDTO detallarUna(Labor labor) {
        return convertirADetalladoDTO(labor);
    }

    /**
     * Obtener labores detalladas paginadas. Paginación a nivel JPA (IDs primero, luego fetch).
     * Evita N+1 y explosión cartesiana. countQuery sin JOIN FETCH.
     */
    public Page<LaborDetalladoDTO> paginar(User user, Pageable pageable) {
        return paginar(user, pageable, null);
    }

    /**
     * Labores detalladas paginadas con filtros opcionales en BD.
     */
    public Page<LaborDetalladoDTO> paginar(User user, Pageable pageable, FiltrosLaboresDTO filtros) {
        List<Long> loteIds = laborQueryService.getLoteIdsByUser(user);
        if (loteIds.isEmpty()) {
            return new PageImpl<>(new ArrayList<>(), pageable, 0);
        }
        Page<Long> paginaIds;
        if (filtros != null && filtros.tieneFiltros()) {
            String busqueda = filtros.getBusqueda() != null && !filtros.getBusqueda().isBlank()
                    ? filtros.getBusqueda().trim() : null;
            paginaIds = laborRepository.findLaborIdsFiltradasByLoteIdIn(
                    loteIds,
                    filtros.getLoteId(),
                    filtros.getEstado(),
                    Boolean.TRUE.equals(filtros.getSoloVencidas()),
                    busqueda,
                    pageable);
        } else {
            paginaIds = laborRepository.findLaborIdsByLoteIdIn(loteIds, pageable);
        }
        List<Long> ids = paginaIds.getContent();
        if (ids.isEmpty()) {
            return new PageImpl<>(new ArrayList<>(), pageable, paginaIds.getTotalElements());
        }
        List<Labor> labores = laborRepository.findByIdInWithFetch(ids);
        Map<Long, Integer> ordenPorId = new java.util.HashMap<>();
        for (int i = 0; i < ids.size(); i++) {
            ordenPorId.put(ids.get(i), i);
        }
        labores.sort((a, b) -> Integer.compare(
                ordenPorId.getOrDefault(a.getId(), Integer.MAX_VALUE),
                ordenPorId.getOrDefault(b.getId(), Integer.MAX_VALUE)));
        List<LaborDetalladoDTO> dtos = convertirLaboresADetalladoDTOBatch(labores);
        return new PageImpl<>(dtos, pageable, paginaIds.getTotalElements());
    }

    /**
     * Conversión batch: evita N+1 cargando maquinarias, mano de obra e insumos en 3 queries.
     */
    private List<LaborDetalladoDTO> convertirLaboresADetalladoDTOBatch(List<Labor> labores) {
        if (labores == null || labores.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> laborIds = labores.stream().map(Labor::getId).collect(Collectors.toList());

        List<LaborMaquinaria> todasMaquinarias = laborMaquinariaRepository.findByLaborIdIn(laborIds);
        List<LaborManoObra> todaManoObra = laborManoObraRepository.findByLaborIdIn(laborIds);
        List<LaborInsumo> todosInsumos = laborInsumoRepository.findByLaborIdInWithInsumo(laborIds);

        Map<Long, List<LaborMaquinaria>> maqPorLabor = todasMaquinarias.stream()
                .collect(Collectors.groupingBy(lm -> lm.getLabor().getId()));
        Map<Long, List<LaborManoObra>> moPorLabor = todaManoObra.stream()
                .collect(Collectors.groupingBy(lmo -> lmo.getLabor().getId()));
        Map<Long, List<LaborInsumo>> insPorLabor = todosInsumos.stream()
                .collect(Collectors.groupingBy(li -> li.getLabor().getId()));

        return labores.stream()
                .map(l -> convertirADetalladoDTOConMapas(
                        l,
                        maqPorLabor.getOrDefault(l.getId(), new ArrayList<>()),
                        moPorLabor.getOrDefault(l.getId(), new ArrayList<>()),
                        insPorLabor.getOrDefault(l.getId(), new ArrayList<>())))
                .collect(Collectors.toList());
    }

    /**
     * Convertir entidad Labor a LaborDetalladoDTO usando colecciones pre-cargadas (batch).
     */
    private LaborDetalladoDTO convertirADetalladoDTOConMapas(Labor labor,
            List<LaborMaquinaria> maquinarias, List<LaborManoObra> manoObra, List<LaborInsumo> insumos) {

        // Calcular costos totales
        BigDecimal costoMaquinaria = maquinarias.stream()
            .map(LaborMaquinaria::getCosto)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoManoObra = manoObra.stream()
            .map(LaborManoObra::getCostoTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal costoInsumos = insumos.stream()
            .map(LaborInsumo::getCostoTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calcular horas totales (solo de mano de obra, ya que maquinaria no tiene horas)
        BigDecimal horasTotales = manoObra.stream()
            .map(LaborManoObra::getHorasTrabajo)
            .filter(horas -> horas != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Convertir a DTOs
        List<LaborMaquinariaDTO> maquinariasDTO = maquinarias.stream()
            .map(this::convertirMaquinariaADTO)
            .collect(Collectors.toList());

        List<LaborManoObraDTO> manoObraDTO = manoObra.stream()
            .map(this::convertirManoObraADTO)
            .collect(Collectors.toList());

        List<LaborInsumoDTO> insumosDTO = insumos.stream()
            .map(this::convertirInsumoADTO)
            .collect(Collectors.toList());

        LaborDetalladoDTO dto = new LaborDetalladoDTO(
            labor.getId(),
            labor.getTipoLabor() != null ? labor.getTipoLabor().toString() : null,
            labor.getDescripcion(), // Usar descripcion en lugar de nombre
            labor.getDescripcion(),
            labor.getFechaInicio(),
            labor.getFechaFin(),
            labor.getEstado() != null ? labor.getEstado().toString() : null,
            costoInsumos, // costoBase = insumos (no el total, para no duplicar en tabla)
            labor.getObservaciones(),
            labor.getLote() != null ? labor.getLote().getId() : null,
            labor.getLote() != null ? labor.getLote().getNombre() : null,
            labor.getResponsable(), // responsable - obtener de la entidad
            horasTotales, // horasTrabajo - calculadas de mano de obra
            labor.getCostoTotal(),
            null, // progreso - no existe en la entidad
            labor.getFechaCreacion(),
            labor.getFechaActualizacion(),
            labor.getActivo(),
            null, // empresaId - no existe en la entidad
            labor.getUsuario() != null ? labor.getUsuario().getId() : null,
            costoMaquinaria,
            costoManoObra,
            costoInsumos,
            maquinariasDTO,
            manoObraDTO,
            insumosDTO
        );

        // Spec SDD: campos derivados
        dto.setFechaRealizacion(labor.getFechaRealizacion());
        dto.setCultivoId(labor.getCultivo() != null ? labor.getCultivo().getId() : null);
        dto.setOverdue(labor.isVencida());

        // Agregar información adicional del lote
        if (labor.getLote() != null) {
            Plot lote = labor.getLote();
            dto.setLoteSuperficie(lote.getAreaHectareas());
            dto.setLoteCultivo(lote.getCultivoActual());
            if (lote.getCampo() != null) {
                dto.setLoteCampo(lote.getCampo().getNombre());
            }
        }

        return dto;
    }

    /**
     * Convertir una sola Labor a DTO (para getLaborDetalladaById).
     * Reutiliza la lógica batch con lista de un elemento.
     */
    private LaborDetalladoDTO convertirADetalladoDTO(Labor labor) {
        List<LaborDetalladoDTO> dtos = convertirLaboresADetalladoDTOBatch(List.of(labor));
        return dtos.isEmpty() ? null : dtos.get(0);
    }

    /**
     * Convertir LaborMaquinaria a DTO
     */
    private LaborMaquinariaDTO convertirMaquinariaADTO(LaborMaquinaria maquinaria) {
        return new LaborMaquinariaDTO(
            maquinaria.getIdLaborMaquinaria(),
            maquinaria.getLabor().getId(),
            maquinaria.getTipoMaquinaria() != null ? maquinaria.getTipoMaquinaria().toString() : "PROPIA",
            maquinaria.getDescripcion(),
            maquinaria.getProveedor(),
            maquinaria.getCosto(),
            null, // horas_uso eliminado
            null, // kilometros_recorridos eliminado
            maquinaria.getObservaciones(),
            maquinaria.getCreatedAt(),
            maquinaria.getUpdatedAt()
        );
    }

    /**
     * Convertir LaborManoObra a DTO
     */
    private LaborManoObraDTO convertirManoObraADTO(LaborManoObra manoObra) {
        return new LaborManoObraDTO(
            manoObra.getIdLaborManoObra(),
            manoObra.getLabor().getId(),
            manoObra.getDescripcion(),
            manoObra.getCantidadPersonas(),
            manoObra.getProveedor(),
            manoObra.getCostoTotal(),
            manoObra.getHorasTrabajo(),
            null, // costo_por_hora eliminado
            manoObra.getObservaciones(),
            manoObra.getCreatedAt(),
            manoObra.getUpdatedAt()
        );
    }

    /**
     * Convertir LaborInsumo a DTO
     */
    private LaborInsumoDTO convertirInsumoADTO(LaborInsumo laborInsumo) {
        return new LaborInsumoDTO(
            laborInsumo.getIdLaborInsumo(),
            laborInsumo.getLabor().getId(),
            laborInsumo.getInsumo().getId(),
            laborInsumo.getInsumo().getNombre(),
            laborInsumo.getInsumo().getTipo().name(),
            laborInsumo.getCantidadUsada(),
            laborInsumo.getCantidadPlanificada(),
            laborInsumo.getCostoUnitario(),
            laborInsumo.getCostoTotal(),
            laborInsumo.getObservaciones(),
            laborInsumo.getCreatedAt(),
            laborInsumo.getUpdatedAt()
        );
    }
}
