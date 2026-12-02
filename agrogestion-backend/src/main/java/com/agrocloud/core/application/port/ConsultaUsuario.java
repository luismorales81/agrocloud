package com.agrocloud.core.application.port;

import com.agrocloud.core.domain.User;

import java.util.Optional;

/**
 * Lectura de un usuario por identificador.
 */
public interface ConsultaUsuario {

    Optional<User> porId(Long id);
}
