package com.agrocloud.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Access token dado de baja antes de su vencimiento natural.
 */
@Entity
@Table(name = "token_acceso_revocado")
public class TokenAccesoRevocado {

    @Id
    @Column(length = 36)
    private String jti;

    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    public TokenAccesoRevocado() {
    }

    public TokenAccesoRevocado(String jti, LocalDateTime expiraEn) {
        this.jti = jti;
        this.expiraEn = expiraEn;
    }

    public String getJti() {
        return jti;
    }

    public LocalDateTime getExpiraEn() {
        return expiraEn;
    }
}
