package com.agrocloud.cultivos.application;

import com.agrocloud.cultivos.domain.EstadoLoteConfig;
import com.agrocloud.cultivos.domain.Labor;
import com.agrocloud.cultivos.domain.ModoAvanceEstado;
import com.agrocloud.cultivos.domain.TareaPorEstadoConfig;
import com.agrocloud.cultivos.domain.TransicionEstadoConfig;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResolutorAvanceEstadoTest {

    @Test
    void riegoRepetidoNoCumpleUnHitoDeSiembra() {
        TareaPorEstadoConfig hito = hito("SIEMBRA", "Siembra");
        Labor riego = laborCompletada(Labor.TipoLabor.RIEGO, LocalDate.now());
        boolean cumplido = ResolutorAvanceEstado.hitosDelEstadoCumplidos(
                List.of(hito), List.of(riego, riego), LocalDate.now().minusDays(10));
        assertThat(cumplido).isFalse();
    }

    @Test
    void hitoCompletadoEnElCicloAbreLaTransicion() {
        EstadoLoteConfig sembrado = estado(1L, "Sembrado", 1, ModoAvanceEstado.TAREAS);
        EstadoLoteConfig crecimiento = estado(2L, "Crecimiento", 2, ModoAvanceEstado.TIEMPO);
        TransicionEstadoConfig transicion = new TransicionEstadoConfig(sembrado, crecimiento);
        TareaPorEstadoConfig hito = hito("SIEMBRA", "Siembra");
        Labor siembra = laborCompletada(Labor.TipoLabor.SIEMBRA, LocalDate.now().minusDays(3));
        LocalDate fechaSiembra = LocalDate.now().minusDays(3);

        assertThat(ResolutorAvanceEstado.hitosDelEstadoCumplidos(List.of(hito), List.of(siembra), fechaSiembra)).isTrue();
        EstadoLoteConfig destino = ResolutorAvanceEstado.aplicarHito(
                ModoAvanceEstado.TAREAS, sembrado, List.of(transicion), true);
        assertThat(destino.getNombre()).isEqualTo("Crecimiento");
    }

    @Test
    void laborDeUnCicloAnteriorNoCuentaComoHito() {
        TareaPorEstadoConfig hito = hito("FERTILIZACION", "Fertilización de base");
        Labor vieja = laborCompletada(Labor.TipoLabor.FERTILIZACION, LocalDate.now().minusDays(400));
        boolean cumplido = ResolutorAvanceEstado.hitosDelEstadoCumplidos(
                List.of(hito), List.of(vieja), LocalDate.now().minusDays(20));
        assertThat(cumplido).isFalse();
    }

    @Test
    void tareaObligatoriaQueNoEsHitoNoAbreTransicion() {
        TareaPorEstadoConfig obligatoria = new TareaPorEstadoConfig();
        obligatoria.setTipoLabor("RIEGO");
        obligatoria.setNombreTarea("Riego");
        obligatoria.setEsObligatoria(true);
        obligatoria.setEsHito(false);
        Labor riego = laborCompletada(Labor.TipoLabor.RIEGO, LocalDate.now());
        assertThat(ResolutorAvanceEstado.hitosDelEstadoCumplidos(
                List.of(obligatoria), List.of(riego), LocalDate.now().minusDays(5))).isFalse();
    }

    @Test
    void estadoFijadoSeConservaSiNoHayEventoPosterior() {
        LocalDateTime fijacion = LocalDateTime.now();
        boolean posterior = ResolutorAvanceEstado.hayEventoPosterior(
                fijacion, LocalDate.now().minusDays(10), LocalDate.now().minusDays(1));
        assertThat(posterior).isFalse();
    }

    @Test
    void cosechaPosteriorPisaElEstadoFijado() {
        LocalDateTime fijacion = LocalDateTime.now().minusDays(2);
        boolean posterior = ResolutorAvanceEstado.hayEventoPosterior(
                fijacion, null, LocalDate.now());
        assertThat(posterior).isTrue();
    }

    @Test
    void modoTareasNoAplicaDias() {
        EstadoLoteConfig sembrado = estado(1L, "Sembrado", 1, ModoAvanceEstado.TAREAS);
        EstadoLoteConfig floracion = estado(2L, "Floración", 2, ModoAvanceEstado.TIEMPO);
        floracion.setDiasMinimos(45);
        EstadoLoteConfig resultado = ResolutorAvanceEstado.aplicarTiempo(
                ModoAvanceEstado.TAREAS, sembrado, List.of(sembrado, floracion), 80, true);
        assertThat(resultado.getNombre()).isEqualTo("Sembrado");
    }

    @Test
    void modoTiempoAplicaDiasMinimos() {
        EstadoLoteConfig sembrado = estado(1L, "Sembrado", 1, ModoAvanceEstado.TIEMPO);
        EstadoLoteConfig floracion = estado(2L, "Floración", 2, ModoAvanceEstado.TIEMPO);
        floracion.setDiasMinimos(45);
        EstadoLoteConfig resultado = ResolutorAvanceEstado.aplicarTiempo(
                ModoAvanceEstado.TIEMPO, sembrado, List.of(sembrado, floracion), 50, true);
        assertThat(resultado.getNombre()).isEqualTo("Floración");
    }

    private static EstadoLoteConfig estado(Long id, String nombre, int orden, ModoAvanceEstado modo) {
        EstadoLoteConfig estado = new EstadoLoteConfig();
        estado.setId(id);
        estado.setNombre(nombre);
        estado.setOrden(orden);
        estado.setModoAvance(modo);
        return estado;
    }

    private static TareaPorEstadoConfig hito(String tipo, String nombre) {
        TareaPorEstadoConfig tarea = new TareaPorEstadoConfig();
        tarea.setTipoLabor(tipo);
        tarea.setNombreTarea(nombre);
        tarea.setEsHito(true);
        return tarea;
    }

    private static Labor laborCompletada(Labor.TipoLabor tipo, LocalDate fecha) {
        Labor labor = new Labor();
        labor.setTipoLabor(tipo);
        labor.setEstado(Labor.EstadoLabor.COMPLETADA);
        labor.setActivo(true);
        labor.setFechaRealizacion(fecha);
        labor.setFechaInicio(fecha);
        return labor;
    }
}
