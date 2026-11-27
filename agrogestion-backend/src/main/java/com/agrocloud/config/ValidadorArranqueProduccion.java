package com.agrocloud.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Impide que el perfil de producción arranque con base embebida o secretos ausentes.
 * No registra los valores.
 */
@Component
@Profile("prod")
public class ValidadorArranqueProduccion implements ApplicationRunner {

    private final String urlBase;
    private final String usuarioBase;
    private final String claveBase;
    private final String secretoJwt;

    public ValidadorArranqueProduccion(
            @Value("${spring.datasource.url:}") String urlBase,
            @Value("${spring.datasource.username:}") String usuarioBase,
            @Value("${spring.datasource.password:}") String claveBase,
            @Value("${jwt.secret:}") String secretoJwt) {
        this.urlBase = urlBase;
        this.usuarioBase = usuarioBase;
        this.claveBase = claveBase;
        this.secretoJwt = secretoJwt;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (enBlanco(urlBase) || enBlanco(usuarioBase) || enBlanco(claveBase) || enBlanco(secretoJwt)) {
            throw new IllegalStateException(
                    "Perfil prod incompleto: definí DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD y JWT_SECRET");
        }
        String url = urlBase.toLowerCase();
        if (url.contains("jdbc:h2") || url.contains(":h2:")) {
            throw new IllegalStateException("Perfil prod no puede usar H2");
        }
        if (secretoJwt.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes");
        }
    }

    private static boolean enBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
