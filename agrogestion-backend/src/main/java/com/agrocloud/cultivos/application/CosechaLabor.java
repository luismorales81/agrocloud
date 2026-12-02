package com.agrocloud.cultivos.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.LaborRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.dto.ConfirmacionCambioEstado;
import com.agrocloud.dto.ReporteCosechaDTO;
import com.agrocloud.dto.RespuestaCambioEstado;
import com.agrocloud.model.enums.EstadoLote;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Alta, cierre, rendimiento y reporte de una cosecha. La firma pública sigue en {@link LaborService}.
 */
@Service
public class CosechaLabor {

    private final LaborRepository laborRepository;
    private final PlotRepository plotRepository;
    private final EstadoLoteService estadoLoteService;
    private final EstadoLoteUpdater estadoLoteUpdater;
    private final LaborQueryService laborQueryService;
    private final SolapamientoLabor solapamientoLabor;

    public CosechaLabor(
            LaborRepository laborRepository,
            PlotRepository plotRepository,
            EstadoLoteService estadoLoteService,
            EstadoLoteUpdater estadoLoteUpdater,
            LaborQueryService laborQueryService,
            SolapamientoLabor solapamientoLabor) {
        this.laborRepository = laborRepository;
        this.plotRepository = plotRepository;
        this.estadoLoteService = estadoLoteService;
        this.estadoLoteUpdater = estadoLoteUpdater;
        this.laborQueryService = laborQueryService;
        this.solapamientoLabor = solapamientoLabor;
    }

    public RespuestaCambioEstado crearLaborCosechaConConfirmacion(Labor labor, User usuario) {
        if (labor.getLote() == null) {
            throw new RuntimeException("La labor debe estar asociada a un lote");
        }

        Plot lote = plotRepository.findById(labor.getLote().getId())
            .orElseThrow(() -> new RuntimeException("Lote no encontrado"));

        if (!lote.puedeCosechar()) {
            throw new IllegalStateException(
                "El lote " + lote.getNombre() + " no está listo para cosecha. " +
                "Estado actual: " + lote.getEstado().getDescripcion()
            );
        }

        labor.setUsuario(usuario);
        labor.setActivo(true);
        labor.setTipoLabor(Labor.TipoLabor.COSECHA);

        solapamientoLabor.validarSolapamientoT1(labor.getLote().getId(), Labor.TipoLabor.COSECHA, labor.getFechaInicio(), labor.getFechaFin(), null);

        Labor laborGuardada = laborRepository.save(labor);

        return estadoLoteService.proponerCambioEstado(
            lote.getId(),
            EstadoLote.COSECHADO,
            "Cosecha realizada - Labor ID: " + laborGuardada.getId(),
            usuario
        );
    }

    public void finalizarLaborCosecha(Long laborId, ConfirmacionCambioEstado confirmacion, User usuario) {
        Labor labor = laborRepository.findById(laborId)
            .orElseThrow(() -> new RuntimeException("Labor no encontrada"));
        if (confirmacion.isConfirmado()) {
            crearRegistroCosecha(labor.getLote(), labor);
            labor.setEstado(Labor.EstadoLabor.COMPLETADA);
            labor.setFechaRealizacion(labor.getFechaInicio() != null ? labor.getFechaInicio() : LocalDate.now());
            laborRepository.save(labor);
        } else {
            labor.setEstado(Labor.EstadoLabor.CANCELADA);
            labor.setObservaciones("Cancelada por el usuario - cambio de estado no confirmado");
            laborRepository.save(labor);
        }
        if (labor.getLote() != null) {
            estadoLoteUpdater.recalcularEstado(labor.getLote().getId());
        }
    }

    private void crearRegistroCosecha(Plot lote, Labor labor) {
        lote.setFechaCosechaReal(labor.getFechaFin() != null ? labor.getFechaFin() : labor.getFechaInicio());
        calcularRendimientoCosecha(lote, labor);
        plotRepository.save(lote);
    }

    private void calcularRendimientoCosecha(Plot lote, Labor labor) {
        String cultivoActual = lote.getCultivoActual();
        BigDecimal areaHectareas = lote.getAreaHectareas();

        if (areaHectareas == null || areaHectareas.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("⚠️ [LaborService] No se puede calcular rendimiento: área del lote no válida");
            return;
        }

        BigDecimal cantidadObtenida = extraerCantidadCosechada(labor.getDescripcion());

        if (cantidadObtenida == null) {
            System.out.println("⚠️ [LaborService] No se pudo extraer cantidad cosechada de la descripción");
            return;
        }

        BigDecimal rendimientoEsperado = lote.getRendimientoEsperado();
        if (rendimientoEsperado == null) {
            rendimientoEsperado = obtenerRendimientoEsperadoPorCultivo(cultivoActual);
        }

        BigDecimal rendimientoReal = cantidadObtenida.divide(areaHectareas, 2, RoundingMode.HALF_UP);

        lote.setRendimientoEsperado(rendimientoEsperado);
        lote.setRendimientoReal(rendimientoReal);

        BigDecimal porcentajeCumplimiento = BigDecimal.ZERO;
        if (rendimientoEsperado != null && rendimientoEsperado.compareTo(BigDecimal.ZERO) > 0) {
            porcentajeCumplimiento = rendimientoReal.divide(rendimientoEsperado, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
        }

        System.out.println("📊 [LaborService] Cálculo de rendimiento:");
        System.out.println("   Cultivo: " + cultivoActual);
        System.out.println("   Área: " + areaHectareas + " ha");
        System.out.println("   Cantidad obtenida: " + cantidadObtenida + " kg");
        System.out.println("   Rendimiento real: " + rendimientoReal + " kg/ha");
        System.out.println("   Rendimiento esperado: " + rendimientoEsperado + " kg/ha");
        System.out.println("   Cumplimiento: " + porcentajeCumplimiento + "%");
    }

    private BigDecimal extraerCantidadCosechada(String descripcion) {
        if (descripcion == null || descripcion.isEmpty()) {
            return null;
        }

        String descripcionLower = descripcion.toLowerCase();

        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
            "(?:cosechado|obtenido|recolectado|producido)\\s+(\\d+(?:\\.\\d+)?)\\s*(kg|toneladas?|t|quintales?|q)"
        );

        java.util.regex.Matcher matcher = pattern.matcher(descripcionLower);
        if (matcher.find()) {
            BigDecimal cantidad = new BigDecimal(matcher.group(1));
            String unidad = matcher.group(2).toLowerCase();

            switch (unidad) {
                case "toneladas":
                case "tonelada":
                case "t":
                    cantidad = cantidad.multiply(new BigDecimal("1000"));
                    break;
                case "quintales":
                case "quintal":
                case "q":
                    cantidad = cantidad.multiply(new BigDecimal("100"));
                    break;
                case "kg":
                default:
                    break;
            }

            return cantidad;
        }

        pattern = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)");
        matcher = pattern.matcher(descripcion);
        if (matcher.find()) {
            return new BigDecimal(matcher.group(1));
        }

        return null;
    }

    private BigDecimal obtenerRendimientoEsperadoPorCultivo(String cultivo) {
        if (cultivo == null) {
            return new BigDecimal("3000");
        }

        String cultivoLower = cultivo.toLowerCase();

        if (cultivoLower.contains("maíz") || cultivoLower.contains("maiz")) {
            return new BigDecimal("8000");
        } else if (cultivoLower.contains("soja")) {
            return new BigDecimal("3500");
        } else if (cultivoLower.contains("trigo")) {
            return new BigDecimal("4000");
        } else if (cultivoLower.contains("girasol")) {
            return new BigDecimal("2500");
        } else if (cultivoLower.contains("sorgo")) {
            return new BigDecimal("6000");
        } else {
            return new BigDecimal("3000");
        }
    }

    public ReporteCosechaDTO generarReporteCosecha(Long loteId, User usuario) {
        Plot lote = plotRepository.findById(loteId)
            .orElseThrow(() -> new RuntimeException("Lote no encontrado"));

        if (!laborQueryService.tieneAccesoAlLote(lote, usuario)) {
            throw new RuntimeException("No tiene permisos para acceder a este lote");
        }

        List<Labor> laboresCosecha = laborRepository.findByLoteAndTipoLaborOrderByFechaInicioDesc(
            lote, Labor.TipoLabor.COSECHA
        );

        if (laboresCosecha.isEmpty()) {
            throw new RuntimeException("No se encontraron labores de cosecha para este lote");
        }

        Labor laborCosecha = laboresCosecha.get(0);

        BigDecimal cantidadObtenida = extraerCantidadCosechada(laborCosecha.getDescripcion());
        BigDecimal cantidadEsperada = null;

        if (lote.getRendimientoEsperado() != null && lote.getAreaHectareas() != null) {
            cantidadEsperada = lote.getRendimientoEsperado().multiply(lote.getAreaHectareas());
        }

        return new ReporteCosechaDTO(
            lote.getId(),
            lote.getNombre(),
            lote.getCultivoActual(),
            lote.getFechaSiembra(),
            lote.getFechaCosechaReal(),
            lote.getAreaHectareas(),
            cantidadEsperada,
            cantidadObtenida,
            "kg",
            lote.getRendimientoEsperado(),
            lote.getRendimientoReal(),
            lote.getRendimientoReal() != null && lote.getRendimientoEsperado() != null &&
            lote.getRendimientoEsperado().compareTo(BigDecimal.ZERO) > 0 ?
                lote.getRendimientoReal().divide(lote.getRendimientoEsperado(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100")) : null,
            lote.getEstado() != null ? lote.getEstado().getDescripcion() : "Sin estado",
            laborCosecha.getObservaciones()
        );
    }

    public List<ReporteCosechaDTO> generarReportesCosechaPorUsuario(User usuario) {
        List<Plot> lotes = plotRepository.findByUserIdOrParentUserId(usuario.getId());

        return lotes.stream()
            .filter(lote -> (lote.getTipoUso() == null || lote.getTipoUso() == Plot.TipoUsoLote.CULTIVO))
            .filter(lote -> lote.getFechaCosechaReal() != null)
            .map(lote -> {
                try {
                    return generarReporteCosecha(lote.getId(), usuario);
                } catch (Exception e) {
                    System.out.println("⚠️ [LaborService] Error generando reporte para lote " + lote.getId() + ": " + e.getMessage());
                    return null;
                }
            })
            .filter(reporte -> reporte != null)
            .collect(Collectors.toList());
    }

    public Map<String, Object> obtenerEstadisticasCosechaPorCultivo(User usuario) {
        List<ReporteCosechaDTO> reportes = generarReportesCosechaPorUsuario(usuario);

        Map<String, Object> estadisticas = new java.util.HashMap<>();
        Map<String, List<ReporteCosechaDTO>> reportesPorCultivo = reportes.stream()
            .collect(Collectors.groupingBy(ReporteCosechaDTO::getCultivoActual));

        for (Map.Entry<String, List<ReporteCosechaDTO>> entry : reportesPorCultivo.entrySet()) {
            String cultivo = entry.getKey();
            List<ReporteCosechaDTO> reportesCultivo = entry.getValue();

            Map<String, Object> statsCultivo = new java.util.HashMap<>();
            statsCultivo.put("totalCosechas", reportesCultivo.size());

            BigDecimal rendimientoPromedio = reportesCultivo.stream()
                .map(ReporteCosechaDTO::getRendimientoReal)
                .filter(r -> r != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(reportesCultivo.size()), 2, RoundingMode.HALF_UP);

            BigDecimal cumplimientoPromedio = reportesCultivo.stream()
                .map(ReporteCosechaDTO::getPorcentajeCumplimiento)
                .filter(c -> c != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(reportesCultivo.size()), 2, RoundingMode.HALF_UP);

            statsCultivo.put("rendimientoPromedio", rendimientoPromedio);
            statsCultivo.put("cumplimientoPromedio", cumplimientoPromedio);

            long excelentes = reportesCultivo.stream().mapToLong(r -> r.isSobreCumplimiento() ? 1 : 0).sum();
            long buenos = reportesCultivo.stream().mapToLong(r -> r.isCumplimientoSatisfactorio() && !r.isSobreCumplimiento() ? 1 : 0).sum();
            long regulares = reportesCultivo.stream().mapToLong(r -> r.isSubCumplimiento() ? 1 : 0).sum();

            statsCultivo.put("excelentes", excelentes);
            statsCultivo.put("buenos", buenos);
            statsCultivo.put("regulares", regulares);

            estadisticas.put(cultivo, statsCultivo);
        }

        return estadisticas;
    }
}
