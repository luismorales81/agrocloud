-- Refresh opaco (solo hash) y access tokens revocados por jti.
-- No altera tablas existentes.

CREATE TABLE IF NOT EXISTS token_refresco (
    id BIGINT NOT NULL AUTO_INCREMENT,
    familia VARCHAR(36) NOT NULL,
    hash_token CHAR(64) NOT NULL,
    usuario_id BIGINT NOT NULL,
    expira_en DATETIME NOT NULL,
    revocado TINYINT(1) NOT NULL DEFAULT 0,
    creado_en DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_token_refresco_hash (hash_token),
    KEY idx_token_refresco_familia (familia),
    KEY idx_token_refresco_usuario (usuario_id),
    CONSTRAINT fk_token_refresco_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE TABLE IF NOT EXISTS token_acceso_revocado (
    jti VARCHAR(36) NOT NULL,
    expira_en DATETIME NOT NULL,
    PRIMARY KEY (jti)
);
