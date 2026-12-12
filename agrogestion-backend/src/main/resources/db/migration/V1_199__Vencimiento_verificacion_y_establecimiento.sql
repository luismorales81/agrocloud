-- El enlace de confirmación vence. El nombre del establecimiento se guarda
-- hasta que la persona abre el correo y se crea su empresa.

ALTER TABLE usuarios
    ADD COLUMN verification_token_expiry DATETIME NULL,
    ADD COLUMN nombre_establecimiento_solicitado VARCHAR(200) NULL;
