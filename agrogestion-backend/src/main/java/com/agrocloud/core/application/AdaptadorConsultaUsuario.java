package com.agrocloud.core.application;

import com.agrocloud.core.application.port.ConsultaUsuario;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Lee un usuario sin que el chat abra el repositorio.
 */
@Service
public class AdaptadorConsultaUsuario implements ConsultaUsuario {

    private final UserRepository repositorio;

    public AdaptadorConsultaUsuario(@Qualifier("userRepositoryCore") UserRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<User> porId(Long id) {
        return repositorio.findById(id);
    }
}
