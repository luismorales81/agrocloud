package com.agrocloud.core.infrastructure;

import com.agrocloud.core.domain.TokenAccesoRevocado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface TokenAccesoRevocadoRepository extends JpaRepository<TokenAccesoRevocado, String> {

    @Modifying
    @Query("DELETE FROM TokenAccesoRevocado t WHERE t.expiraEn < :ahora")
    int borrarVencidos(@Param("ahora") LocalDateTime ahora);
}
