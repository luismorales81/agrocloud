package com.agrocloud.core.application;

import com.agrocloud.core.application.port.RegistroIngreso;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.infrastructure.IngresoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * Guarda un ingreso sin que cultivos abra el repositorio.
 */
@Service
public class AdaptadorRegistroIngreso implements RegistroIngreso {

    private final IngresoRepository repositorio;

    public AdaptadorRegistroIngreso(@Qualifier("ingresoRepositoryCore") IngresoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Ingreso guardar(Ingreso ingreso) {
        return repositorio.save(ingreso);
    }
}
