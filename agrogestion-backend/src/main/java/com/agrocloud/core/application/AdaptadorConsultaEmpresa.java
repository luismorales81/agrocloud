package com.agrocloud.core.application;

import com.agrocloud.core.application.port.ConsultaEmpresa;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Lee una empresa sin que el chat abra el repositorio.
 */
@Service
public class AdaptadorConsultaEmpresa implements ConsultaEmpresa {

    private final EmpresaRepository repositorio;

    public AdaptadorConsultaEmpresa(
            @Qualifier("empresaRepositoryCore") EmpresaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Empresa> porId(Long id) {
        return repositorio.findById(id);
    }

    @Override
    public List<Empresa> activas() {
        return repositorio.findByActivoTrue();
    }
}
