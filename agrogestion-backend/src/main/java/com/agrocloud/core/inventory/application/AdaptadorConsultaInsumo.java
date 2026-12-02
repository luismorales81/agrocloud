package com.agrocloud.core.inventory.application;

import com.agrocloud.core.application.port.ConsultaInsumo;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.core.inventory.infrastructure.InsumoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Lee un insumo sin que porcinos abra el repositorio.
 */
@Service
public class AdaptadorConsultaInsumo implements ConsultaInsumo {

    private final InsumoRepository repositorio;

    public AdaptadorConsultaInsumo(
            @Qualifier("insumoRepositoryInventario") InsumoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Insumo> porId(Long id) {
        return repositorio.findById(id);
    }

    @Override
    public long contarTodos() {
        return repositorio.count();
    }

    @Override
    public long contarPorUsuario(Long idUsuario) {
        return repositorio.countByUserId(idUsuario);
    }

    @Override
    public List<Insumo> porUsuario(Long idUsuario) {
        return repositorio.findByUserId(idUsuario);
    }

    @Override
    public List<Insumo> todos() {
        return repositorio.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Insumo> todosConUsuario() {
        return repositorio.listarTodosConUsuario();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Insumo> porIdConUsuario(Long id) {
        return repositorio.buscarPorIdConUsuario(id);
    }

    @Override
    public List<Insumo> activosPorEmpresa(Long idEmpresa) {
        return repositorio.findByEmpresaIdAndActivoTrue(idEmpresa);
    }

    @Override
    public List<Object[]> filasPorEmpresa(Long idEmpresa) {
        return repositorio.listarFilasPorEmpresa(idEmpresa);
    }

    @Override
    public List<Insumo> activos() {
        return repositorio.findByActivoTrue();
    }

    @Override
    public List<Insumo> accesiblesPorUsuario(User usuario) {
        return repositorio.findAccessibleByUser(usuario);
    }

    @Override
    public List<Insumo> stockBajoPorUsuario(Long idUsuario) {
        return repositorio.findStockBajoByUserId(idUsuario);
    }

    @Override
    public List<Insumo> proximosAVencerPorUsuario(Long idUsuario, LocalDate fechaLimite) {
        return repositorio.findProximosAVencerByUserId(idUsuario, fechaLimite);
    }

    @Override
    public boolean existe(Long id) {
        return repositorio.existsById(id);
    }

    @Override
    public Optional<Insumo> porIdConEmpresa(Long id) {
        return repositorio.buscarPorIdConEmpresa(id);
    }

    @Override
    public Insumo guardar(Insumo insumo) {
        return repositorio.save(insumo);
    }

    @Override
    @Transactional
    public Insumo guardarConUsuario(Insumo insumo) {
        Insumo guardado = repositorio.save(insumo);
        if (guardado.getUser() != null) {
            guardado.getUser().getUsername();
        }
        return guardado;
    }

    @Override
    public void eliminar(Insumo insumo) {
        repositorio.delete(insumo);
    }

    @Override
    public void eliminarPorId(Long id) {
        repositorio.deleteById(id);
    }
}
