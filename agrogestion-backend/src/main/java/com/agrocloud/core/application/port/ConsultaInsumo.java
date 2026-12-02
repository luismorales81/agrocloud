package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Lecturas y persistencia de insumos que otros módulos necesitan sin abrir el repositorio.
 */
public interface ConsultaInsumo {

    Optional<Insumo> porId(Long id);

    long contarTodos();

    long contarPorUsuario(Long idUsuario);

    List<Insumo> porUsuario(Long idUsuario);

    List<Insumo> todos();

    List<Insumo> todosConUsuario();

    Optional<Insumo> porIdConUsuario(Long id);

    Insumo guardarConUsuario(Insumo insumo);

    List<Insumo> activosPorEmpresa(Long idEmpresa);

    List<Object[]> filasPorEmpresa(Long idEmpresa);

    List<Insumo> activos();

    List<Insumo> accesiblesPorUsuario(User usuario);

    List<Insumo> stockBajoPorUsuario(Long idUsuario);

    List<Insumo> proximosAVencerPorUsuario(Long idUsuario, LocalDate fechaLimite);

    boolean existe(Long id);

    Optional<Insumo> porIdConEmpresa(Long id);

    Insumo guardar(Insumo insumo);

    void eliminar(Insumo insumo);

    void eliminarPorId(Long id);
}
