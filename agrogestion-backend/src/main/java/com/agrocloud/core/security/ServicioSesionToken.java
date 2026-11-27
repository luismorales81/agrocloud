package com.agrocloud.core.security;

import com.agrocloud.core.domain.TokenAccesoRevocado;
import com.agrocloud.core.domain.TokenRefresco;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.infrastructure.TokenAccesoRevocadoRepository;
import com.agrocloud.core.infrastructure.TokenRefrescoRepository;
import com.agrocloud.core.infrastructure.UserRepository;
import com.agrocloud.exception.ReutilizacionTokenRefrescoException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Emite y rota refresh opacos, y registra access tokens revocados por jti.
 */
@Service
public class ServicioSesionToken {

    public record RotacionRefresco(String tokenNuevo, String email) {
    }

    private final TokenRefrescoRepository tokenRefrescoRepository;
    private final TokenAccesoRevocadoRepository tokenAccesoRevocadoRepository;
    private final UserRepository userRepository;
    private final SecureRandom aleatorio = new SecureRandom();
    private final long vigenciaRefrescoMs;
    private final TransactionTemplate transaccionIndependiente;

    public ServicioSesionToken(TokenRefrescoRepository tokenRefrescoRepository,
                               TokenAccesoRevocadoRepository tokenAccesoRevocadoRepository,
                               @Qualifier("userRepositoryCore") UserRepository userRepository,
                               PlatformTransactionManager administradorTransacciones,
                               @Value("${jwt.refresh-token.expiration:604800000}") long vigenciaRefrescoMs) {
        this.tokenRefrescoRepository = tokenRefrescoRepository;
        this.tokenAccesoRevocadoRepository = tokenAccesoRevocadoRepository;
        this.userRepository = userRepository;
        this.vigenciaRefrescoMs = vigenciaRefrescoMs;
        this.transaccionIndependiente = new TransactionTemplate(administradorTransacciones);
        this.transaccionIndependiente.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public String emitirRefresco(Long usuarioId) {
        return guardarNuevo(usuarioId, UUID.randomUUID().toString());
    }

    /**
     * Rota el refresh. Si el valor ya estaba revocado, invalida toda la familia.
     */
    @Transactional
    public RotacionRefresco rotar(String tokenCrudo) {
        TokenRefresco actual = buscar(tokenCrudo).orElseThrow(ReutilizacionTokenRefrescoException::new);
        if (actual.isRevocado() || actual.getExpiraEn().isBefore(LocalDateTime.now())) {
            transaccionIndependiente.executeWithoutResult(estado ->
                    tokenRefrescoRepository.revocarFamilia(actual.getFamilia()));
            throw new ReutilizacionTokenRefrescoException();
        }
        User usuario = userRepository.findById(actual.getUsuarioId())
                .orElseThrow(ReutilizacionTokenRefrescoException::new);
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            transaccionIndependiente.executeWithoutResult(estado ->
                    tokenRefrescoRepository.revocarFamilia(actual.getFamilia()));
            throw new ReutilizacionTokenRefrescoException();
        }
        actual.setRevocado(true);
        tokenRefrescoRepository.save(actual);
        String nuevo = guardarNuevo(actual.getUsuarioId(), actual.getFamilia());
        return new RotacionRefresco(nuevo, usuario.getEmail());
    }

    @Transactional
    public void revocarFamiliaDelToken(String tokenCrudo) {
        if (tokenCrudo == null || tokenCrudo.isBlank()) {
            return;
        }
        buscar(tokenCrudo).ifPresent(token -> tokenRefrescoRepository.revocarFamilia(token.getFamilia()));
    }

    @Transactional
    public void revocarPorUsuario(Long usuarioId) {
        if (usuarioId != null) {
            tokenRefrescoRepository.revocarPorUsuario(usuarioId);
        }
    }

    @Transactional
    public void revocarAcceso(String jti, Date expira) {
        if (jti == null || jti.isBlank() || expira == null) {
            return;
        }
        tokenAccesoRevocadoRepository.borrarVencidos(LocalDateTime.now());
        if (!tokenAccesoRevocadoRepository.existsById(jti)) {
            LocalDateTime vence = LocalDateTime.ofInstant(expira.toInstant(), ZoneId.systemDefault());
            tokenAccesoRevocadoRepository.save(new TokenAccesoRevocado(jti, vence));
        }
    }

    @Transactional(readOnly = true)
    public boolean accesoRevocado(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        return tokenAccesoRevocadoRepository.findById(jti)
                .filter(registro -> registro.getExpiraEn().isAfter(LocalDateTime.now()))
                .isPresent();
    }

    private String guardarNuevo(Long usuarioId, String familia) {
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String crudo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TokenRefresco token = new TokenRefresco();
        token.setFamilia(familia);
        token.setHashToken(hash(crudo));
        token.setUsuarioId(usuarioId);
        token.setExpiraEn(LocalDateTime.now().plusSeconds(Math.max(1, vigenciaRefrescoMs / 1000)));
        token.setRevocado(false);
        token.setCreadoEn(LocalDateTime.now());
        tokenRefrescoRepository.save(token);
        return crudo;
    }

    private Optional<TokenRefresco> buscar(String tokenCrudo) {
        if (tokenCrudo == null || tokenCrudo.isBlank()) {
            return Optional.empty();
        }
        return tokenRefrescoRepository.findByHashToken(hash(tokenCrudo));
    }

    static String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible");
        }
    }
}
