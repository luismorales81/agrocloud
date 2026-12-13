-- Módulos elegidos en el alta gratuita, hasta confirmar el correo.
-- Como máximo dos códigos separados por coma.

ALTER TABLE usuarios
    ADD COLUMN modulos_solicitados VARCHAR(80) NULL;
