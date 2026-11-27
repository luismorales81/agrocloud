package com.agrocloud.core.infrastructure;

import com.agrocloud.core.domain.TokenRefresco;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TokenRefrescoRepository extends JpaRepository<TokenRefresco, Long> {

    Optional<TokenRefresco> findByHashToken(String hashToken);

    @Modifying
    @Query("UPDATE TokenRefresco t SET t.revocado = true WHERE t.familia = :familia AND t.revocado = false")
    int revocarFamilia(@Param("familia") String familia);

    @Modifying
    @Query("UPDATE TokenRefresco t SET t.revocado = true WHERE t.usuarioId = :usuarioId AND t.revocado = false")
    int revocarPorUsuario(@Param("usuarioId") Long usuarioId);
}
