package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.Cultivo;
import com.agrocloud.cultivos.domain.EstadoLoteConfig;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.domain.TareaPorEstadoConfig;
import com.agrocloud.cultivos.domain.TipoCultivo;
import com.agrocloud.cultivos.infrastructure.CultivoRepository;
import com.agrocloud.cultivos.infrastructure.EstadoLoteConfigRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.cultivos.infrastructure.TareaPorEstadoConfigRepository;
import com.agrocloud.model.enums.EstadoLote;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tareas que el estado del lote admite. La firma pública sigue en {@link LaborService}.
 */
@Service
public class TareasDisponiblesLabor {

    private final ConfiguracionEstadosService configuracionEstadosService;
    private final TareaPorEstadoConfigRepository tareaPorEstadoConfigRepository;
    private final PlotRepository plotRepository;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final CultivoRepository cultivoRepository;
    private final EstadoLoteConfigRepository estadoLoteConfigRepository;

    public TareasDisponiblesLabor(
            ConfiguracionEstadosService configuracionEstadosService,
            TareaPorEstadoConfigRepository tareaPorEstadoConfigRepository,
            PlotRepository plotRepository,
            EstadoLoteUpdater estadoLoteUpdater,
            CultivoRepository cultivoRepository,
            EstadoLoteConfigRepository estadoLoteConfigRepository) {
        this.configuracionEstadosService = configuracionEstadosService;
        this.tareaPorEstadoConfigRepository = tareaPorEstadoConfigRepository;
        this.plotRepository = plotRepository;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.cultivoRepository = cultivoRepository;
        this.estadoLoteConfigRepository = estadoLoteConfigRepository;
    }

    /**
     * Obtiene las tareas disponibles según el estado del lote usando configuración
     * Si hay configuración personalizada, la usa; si no, devuelve lista vacía (no hay configuración)
     * Solo usa el método tradicional si explícitamente no hay cultivo asignado
     */
    public List<String> getTareasDisponiblesPorEstado(EstadoLote estadoEnum, Long tipoCultivoId, Long empresaId) {
        if (tipoCultivoId != null && empresaId != null) {
            try {
                List<EstadoLoteConfig> estadosConfig = configuracionEstadosService.obtenerEstadosPorTipoCultivo(tipoCultivoId, empresaId);

                if (estadosConfig == null || estadosConfig.isEmpty()) {
                    System.out.println("⚠️ [LaborService] No hay configuración de estados para tipoCultivoId: " + tipoCultivoId);
                    return new ArrayList<>();
                }

                String enumNombreNorm = (estadoEnum.name().replace("_", " ")).toLowerCase().replace(" ", "");
                Optional<EstadoLoteConfig> estadoConfigOpt = estadosConfig.stream()
                    .filter(e -> {
                        if (e.getNombre() == null) return false;
                        String configNorm = e.getNombre().toLowerCase().replace(" ", "");
                        if (e.getNombre().equalsIgnoreCase(estadoEnum.name())
                            || e.getNombre().equalsIgnoreCase(estadoEnum.getDescripcion())
                            || configNorm.equals(enumNombreNorm)) {
                            return true;
                        }
                        if (estadoEnum == EstadoLote.EN_CRECIMIENTO) {
                            return configNorm.contains("crecimiento") || configNorm.contains("establecimiento") || configNorm.contains("rebrote");
                        }
                        if (estadoEnum == EstadoLote.COSECHADO) {
                            return configNorm.contains("rebrote") || configNorm.contains("cosechado") || configNorm.contains("levantado") || configNorm.contains("dormancia");
                        }
                        return false;
                    })
                    .findFirst();

                if (estadoConfigOpt.isPresent()) {
                    EstadoLoteConfig estadoConfig = estadoConfigOpt.get();
                    List<TareaPorEstadoConfig> tareasConfig = tareaPorEstadoConfigRepository
                        .findTareasDisponiblesPorEstado(estadoConfig.getId(), empresaId);

                    if (tareasConfig != null && !tareasConfig.isEmpty()) {
                        return tareasConfig.stream()
                            .map(TareaPorEstadoConfig::getTipoLabor)
                            .distinct()
                            .map(String::toLowerCase)
                            .collect(Collectors.toList());
                    } else {
                        System.out.println("⚠️ [LaborService] No hay tareas configuradas para el estado: " + estadoConfig.getNombre());
                        return new ArrayList<>();
                    }
                } else {
                    System.out.println("⚠️ [LaborService] No se encontró estado configurado que coincida con: " + estadoEnum.name());
                    return new ArrayList<>();
                }
            } catch (Exception e) {
                System.out.println("❌ [LaborService] Error al obtener tareas desde configuración: " + e.getMessage());
                e.printStackTrace();
                return new ArrayList<>();
            }
        }

        if (empresaId != null) {
            try {
                String nombreEstadoPlantillaABuscar = mapEstadoEnumANombrePlantilla(estadoEnum);
                String enumNombreNorm = (estadoEnum.name().replace("_", " ")).toLowerCase().replace(" ", "");
                List<TipoCultivo> plantillas = configuracionEstadosService.obtenerPlantillas();
                for (TipoCultivo tipo : plantillas) {
                    List<EstadoLoteConfig> estadosConfig = configuracionEstadosService.obtenerEstadosPorTipoCultivo(tipo.getId(), null);
                    if (estadosConfig == null || estadosConfig.isEmpty()) continue;
                    Optional<EstadoLoteConfig> estadoConfigOpt = estadosConfig.stream()
                        .filter(e -> e.getNombre() != null && (
                            (nombreEstadoPlantillaABuscar != null && e.getNombre().equalsIgnoreCase(nombreEstadoPlantillaABuscar))
                            || e.getNombre().equalsIgnoreCase(estadoEnum.name())
                            || e.getNombre().equalsIgnoreCase(estadoEnum.getDescripcion())
                            || e.getNombre().toLowerCase().replace(" ", "").equals(enumNombreNorm)))
                        .findFirst();
                    if (estadoConfigOpt.isPresent()) {
                        List<TareaPorEstadoConfig> tareasConfig = tareaPorEstadoConfigRepository
                            .findTareasDisponiblesPorEstado(estadoConfigOpt.get().getId(), empresaId);
                        if (tareasConfig != null && !tareasConfig.isEmpty()) {
                            return tareasConfig.stream()
                                .map(TareaPorEstadoConfig::getTipoLabor)
                                .distinct()
                                .map(String::toLowerCase)
                                .collect(Collectors.toList());
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("❌ [LaborService] Fallback plantilla por estado: " + e.getMessage());
            }
        }
        return new ArrayList<>();
    }

    private String mapEstadoEnumANombrePlantilla(EstadoLote estadoEnum) {
        if (estadoEnum == EstadoLote.EN_PREPARACION) {
            return "Disponible";
        }
        return null;
    }

    private Optional<TipoCultivo> resolverTipoCultivoPorNombre(String nombreDelCultivo) {
        if (nombreDelCultivo == null || nombreDelCultivo.isBlank()) {
            return Optional.empty();
        }
        String busqueda = nombreDelCultivo.trim().toLowerCase();
        List<TipoCultivo> todos = configuracionEstadosService.obtenerTodosLosTiposCultivo();
        Optional<TipoCultivo> exacto = todos.stream()
            .filter(tc -> tc.getNombre() != null && tc.getNombre().trim().equalsIgnoreCase(busqueda))
            .findFirst();
        if (exacto.isPresent()) return exacto;
        Optional<TipoCultivo> porContiene = todos.stream()
            .filter(tc -> {
                if (tc.getNombre() == null) return false;
                String n = tc.getNombre().trim().toLowerCase();
                return n.contains(busqueda) || busqueda.contains(n);
            })
            .findFirst();
        if (porContiene.isPresent()) return porContiene;
        String busquedaSinS = busqueda.endsWith("s") ? busqueda.substring(0, busqueda.length() - 1) : busqueda + "s";
        return todos.stream()
            .filter(tc -> {
                if (tc.getNombre() == null) return false;
                String n = tc.getNombre().trim().toLowerCase();
                String nSinS = n.endsWith("s") ? n.substring(0, n.length() - 1) : n + "s";
                return n.equals(busquedaSinS) || nSinS.equals(busqueda);
            })
            .findFirst();
    }

    public Optional<TipoCultivo> resolverTipoCultivoParaCultivo(Cultivo cultivo) {
        if (cultivo == null) return Optional.empty();
        if (cultivo.getTipo() != null && !cultivo.getTipo().isBlank()) {
            Optional<TipoCultivo> porTipo = resolverTipoCultivoPorNombre(cultivo.getTipo());
            if (porTipo.isPresent()) return porTipo;
        }
        if (cultivo.getNombre() != null && !cultivo.getNombre().isBlank()) {
            return resolverTipoCultivoPorNombre(cultivo.getNombre());
        }
        return Optional.empty();
    }

    public Map<String, Object> getTareasDisponiblesPorLote(Long loteId, Long empresaId) {
        Map<String, Object> resultado = new java.util.HashMap<>();

        Plot lote = plotRepository.findById(loteId)
            .orElseThrow(() -> new RuntimeException("Lote no encontrado"));

        boolean tieneTipoCultivo = lote.getTipoCultivo() != null
                || (lote.getCultivo() != null && (lote.getCultivo().getTipo() != null || lote.getCultivo().getNombre() != null));
        if (tieneTipoCultivo && lote.getEstadoConfigurado() == null && lote.getCampo() != null && lote.getCampo().getEmpresa() != null) {
            estadoLoteUpdater.recalcularEstado(loteId);
            lote = plotRepository.findById(loteId).orElse(lote);
        }

        EstadoLote estadoEnum = lote.getEstado();
        resultado.put("estadoEnum", estadoEnum.name());
        resultado.put("estadoDescripcion", lote.getEstadoConfigurado() != null
                ? lote.getEstadoConfigurado().getNombre() : estadoEnum.getDescripcion());

        boolean tieneCultivo = lote.getCultivo() != null || lote.getCultivoActual() != null;
        resultado.put("tieneCultivo", tieneCultivo);

        Long tipoCultivoId = null;
        String nombreTipoCultivo = null;

        if (lote.getTipoCultivo() != null) {
            tipoCultivoId = lote.getTipoCultivo().getId();
            nombreTipoCultivo = lote.getTipoCultivo().getNombre();
        } else if (lote.getCultivo() != null) {
            Cultivo cultivo = lote.getCultivo();
            String tipoCultivoNombre = cultivo.getTipo();
            Optional<TipoCultivo> tipoCultivoOpt = tipoCultivoNombre != null && !tipoCultivoNombre.isBlank()
                ? resolverTipoCultivoPorNombre(tipoCultivoNombre)
                : Optional.empty();
            if (tipoCultivoOpt.isEmpty() && cultivo.getNombre() != null && !cultivo.getNombre().isBlank()) {
                tipoCultivoOpt = resolverTipoCultivoPorNombre(cultivo.getNombre());
            }
            if (tipoCultivoOpt.isPresent()) {
                tipoCultivoId = tipoCultivoOpt.get().getId();
                nombreTipoCultivo = tipoCultivoOpt.get().getNombre();
            } else {
                nombreTipoCultivo = tipoCultivoNombre != null ? tipoCultivoNombre : cultivo.getNombre();
            }
        } else if (lote.getCultivoActual() != null) {
            List<Cultivo> cultivosEncontrados = cultivoRepository.findByNombreContaining(lote.getCultivoActual());
            if (!cultivosEncontrados.isEmpty()) {
                Cultivo cultivo = cultivosEncontrados.get(0);
                if (cultivo.getTipo() != null) {
                    Optional<TipoCultivo> tipoCultivoOpt = resolverTipoCultivoPorNombre(cultivo.getTipo());
                    if (tipoCultivoOpt.isPresent()) {
                        tipoCultivoId = tipoCultivoOpt.get().getId();
                        nombreTipoCultivo = tipoCultivoOpt.get().getNombre();
                    } else {
                        nombreTipoCultivo = cultivo.getTipo();
                    }
                }
            }
        }

        resultado.put("tipoCultivoId", tipoCultivoId);
        resultado.put("nombreTipoCultivo", nombreTipoCultivo);
        resultado.put("tieneConfiguracion", tipoCultivoId != null);

        if (lote.getEstadoConfigurado() != null) {
            EstadoLoteConfig estadoConfig = lote.getEstadoConfigurado();
            Map<String, Object> estadoConfigMap = new java.util.HashMap<>();
            estadoConfigMap.put("id", estadoConfig.getId());
            estadoConfigMap.put("nombre", estadoConfig.getNombre());
            estadoConfigMap.put("color", estadoConfig.getColor());
            estadoConfigMap.put("icono", estadoConfig.getIcono() != null ? estadoConfig.getIcono() : "");
            resultado.put("estadoConfigurado", estadoConfigMap);

            List<TareaPorEstadoConfig> tareasConfig = tareaPorEstadoConfigRepository
                .findTareasDisponiblesPorEstado(estadoConfig.getId(), empresaId);
            Set<String> tipoLaborVistos = new HashSet<>();
            List<Map<String, Object>> listaTareas = tareasConfig.stream()
                .filter(t -> tipoLaborVistos.add(t.getTipoLabor()))
                .map(t -> {
                    Map<String, Object> tareaMap = new java.util.HashMap<>();
                    tareaMap.put("tipoLabor", t.getTipoLabor());
                    tareaMap.put("nombreTarea", t.getNombreTarea());
                    tareaMap.put("descripcion", t.getDescripcion() != null ? t.getDescripcion() : "");
                    tareaMap.put("esObligatoria", t.getEsObligatoria());
                    return tareaMap;
                })
                .collect(Collectors.toList());

            resultado.put("tareasDetalladas", listaTareas);
            List<String> tareasDesdeConfig = listaTareas.stream()
                .map(t -> (String) t.get("tipoLabor"))
                .map(String::toLowerCase)
                .collect(Collectors.toList());
            resultado.put("tareas", tareasDesdeConfig);
            if (!listaTareas.isEmpty()) {
                resultado.put("requiereConfiguracion", false);
                resultado.remove("mensaje");
            }
        }

        Object tareasObj = resultado.get("tareas");
        boolean sinTareas = tareasObj == null || !(tareasObj instanceof List) || ((List<?>) tareasObj).isEmpty();
        if (sinTareas) {
            List<String> tareas = getTareasDisponiblesPorEstado(estadoEnum, tipoCultivoId, empresaId);
            if (tieneCultivo && tipoCultivoId == null && (tareas == null || tareas.isEmpty()) && empresaId != null) {
                List<EstadoLoteConfig> estadosEmpresa = estadoLoteConfigRepository.findByEmpresaIdAndActivoTrueOrderByOrdenAsc(empresaId);
                String enumNombre = estadoEnum.name();
                String enumDesc = estadoEnum.getDescripcion();
                String enumNorm = enumNombre.replace("_", " ").toLowerCase().replace(" ", "");
                Optional<EstadoLoteConfig> estadoCoincidente = estadosEmpresa.stream()
                    .filter(e -> {
                        if (e.getNombre() == null) return false;
                        String n = e.getNombre().trim();
                        String nNorm = n.toLowerCase().replace(" ", "");
                        return n.equalsIgnoreCase(enumNombre) || n.equalsIgnoreCase(enumDesc)
                            || nNorm.equals(enumNorm) || nNorm.contains(enumNorm) || enumNorm.contains(nNorm);
                    })
                    .findFirst();
                if (estadoCoincidente.isPresent()) {
                    List<TareaPorEstadoConfig> tareasCfg = tareaPorEstadoConfigRepository
                        .findTareasDisponiblesPorEstado(estadoCoincidente.get().getId(), empresaId);
                    if (tareasCfg != null && !tareasCfg.isEmpty()) {
                        tareas = tareasCfg.stream()
                            .map(TareaPorEstadoConfig::getTipoLabor)
                            .distinct()
                            .map(String::toLowerCase)
                            .collect(Collectors.toList());
                        resultado.put("tareas", tareas);
                        resultado.put("requiereConfiguracion", false);
                        resultado.remove("mensaje");
                        Map<String, Object> ec = new java.util.HashMap<>();
                        ec.put("id", estadoCoincidente.get().getId());
                        ec.put("nombre", estadoCoincidente.get().getNombre());
                        resultado.put("estadoConfigurado", ec);
                    }
                }
            }
            if (resultado.get("tareas") == null) resultado.put("tareas", tareas != null ? tareas : new ArrayList<>());
            @SuppressWarnings("unchecked")
            List<String> tareasFinal = (List<String>) resultado.get("tareas");
            boolean yaResueltoPorFallback = Boolean.FALSE.equals(resultado.get("requiereConfiguracion"));
            if (!yaResueltoPorFallback) {
                if (tieneCultivo && tipoCultivoId == null && (tareasFinal == null || tareasFinal.isEmpty())) {
                    resultado.put("mensaje", "El cultivo asignado no tiene un esquema de estados, transiciones y tareas configurado. Configure el esquema para este tipo de cultivo para poder crear labores.");
                    resultado.put("requiereConfiguracion", true);
                } else if (tieneCultivo && tipoCultivoId != null && (tareasFinal == null || tareasFinal.isEmpty())) {
                    resultado.put("mensaje", "No hay tareas configuradas para el estado actual del lote. Puede configurar tareas para este estado en Configuración de Estados.");
                    resultado.put("requiereConfiguracion", false);
                }
            }
        }

        return resultado;
    }

    public List<String> getTareasDisponiblesPorEstado(EstadoLote estado) {
        return getTareasDisponiblesPorEstadoTradicional(estado);
    }

    private List<String> getTareasDisponiblesPorEstadoTradicional(EstadoLote estado) {
        switch (estado) {
            case DISPONIBLE:
                return Arrays.asList("arado", "rastra", "fertilizacion", "monitoreo");

            case PREPARADO:
                return Arrays.asList("siembra", "fertilizacion", "monitoreo");

            case EN_PREPARACION:
                return Arrays.asList("arado", "rastra", "fertilizacion", "monitoreo");

            case SEMBRADO:
                return Arrays.asList("riego", "fertilizacion", "pulverizacion", "monitoreo");

            case EN_CRECIMIENTO:
                return Arrays.asList("riego", "fertilizacion", "pulverizacion", "desmalezado",
                                   "aplicacion_herbicida", "aplicacion_insecticida", "monitoreo");

            case EN_FLORACION:
                return Arrays.asList("riego", "pulverizacion", "aplicacion_insecticida", "monitoreo");

            case EN_FRUTIFICACION:
                return Arrays.asList("riego", "pulverizacion", "aplicacion_insecticida", "monitoreo");

            case LISTO_PARA_COSECHA:
                return Arrays.asList("cosecha", "monitoreo");

            case EN_COSECHA:
                return Arrays.asList("cosecha", "monitoreo");

            case COSECHADO:
                return Arrays.asList("arado", "rastra", "monitoreo");

            case EN_DESCANSO:
                return Arrays.asList("monitoreo");

            case ENFERMO:
                return Arrays.asList("pulverizacion", "aplicacion_herbicida", "aplicacion_insecticida",
                                   "monitoreo", "otro");

            case ABANDONADO:
                return Arrays.asList("monitoreo", "otro");

            default:
                return Arrays.asList("monitoreo", "otro");
        }
    }

    public boolean validarTareaParaEstado(EstadoLote estado, String tipoTarea) {
        List<String> tareasDisponibles = getTareasDisponiblesPorEstado(estado);
        return tareasDisponibles.contains(tipoTarea);
    }

    public Map<String, Object> getInfoTareasDisponibles(EstadoLote estado) {
        List<String> tareas = getTareasDisponiblesPorEstado(estado);

        Map<String, String> tareasConDescripcion = new java.util.HashMap<>();
        tareasConDescripcion.put("arado", "🚜 Preparación profunda del suelo");
        tareasConDescripcion.put("rastra", "🔧 Nivelación y refinamiento del suelo");
        tareasConDescripcion.put("siembra", "🌱 Plantación del cultivo");
        tareasConDescripcion.put("fertilizacion", "🌿 Aplicación de nutrientes");
        tareasConDescripcion.put("riego", "💧 Aplicación de agua");
        tareasConDescripcion.put("pulverizacion", "💨 Aplicación de productos fitosanitarios");
        tareasConDescripcion.put("desmalezado", "🌾 Control manual de malezas");
        tareasConDescripcion.put("aplicacion_herbicida", "🧪 Control químico de malezas");
        tareasConDescripcion.put("aplicacion_insecticida", "🐛 Control de plagas");
        tareasConDescripcion.put("cosecha", "🌾 Recolección del cultivo");
        tareasConDescripcion.put("monitoreo", "👁️ Inspección y seguimiento");
        tareasConDescripcion.put("otro", "📝 Otra actividad");

        Map<String, Object> resultado = new java.util.HashMap<>();
        resultado.put("estado", estado.name());
        resultado.put("tareas", tareas);
        resultado.put("tareasConInfo", tareas.stream()
                .collect(Collectors.toMap(
                    tarea -> tarea,
                    tarea -> tareasConDescripcion.getOrDefault(tarea, "📝 " + tarea)
                )));

        return resultado;
    }
}
