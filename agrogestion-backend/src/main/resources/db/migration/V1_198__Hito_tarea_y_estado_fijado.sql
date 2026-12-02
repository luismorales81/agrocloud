-- Hito de avance por tarea y estado de lote fijado a mano.
-- La unicidad de la tarea pasa al nombre, para permitir dos labores del mismo tipo en un estado.

UPDATE cultivo_tareas_por_estado t
INNER JOIN (
    SELECT estado_id, nombre_tarea, MIN(id) AS id_conservar
    FROM cultivo_tareas_por_estado
    GROUP BY estado_id, nombre_tarea
    HAVING COUNT(*) > 1
) duplicada
    ON t.estado_id = duplicada.estado_id
   AND t.nombre_tarea = duplicada.nombre_tarea
   AND t.id <> duplicada.id_conservar
SET t.nombre_tarea = CONCAT(LEFT(t.nombre_tarea, 80), ' ', t.id);

SET @existe_hito := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cultivo_tareas_por_estado'
      AND COLUMN_NAME = 'es_hito'
);
SET @sql_hito := IF(
    @existe_hito = 0,
    'ALTER TABLE cultivo_tareas_por_estado ADD COLUMN es_hito TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''Completarla puede abrir la transicion del estado''',
    'SELECT 1'
);
PREPARE stmt_hito FROM @sql_hito;
EXECUTE stmt_hito;
DEALLOCATE PREPARE stmt_hito;

SET @existe_uk_vieja := (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cultivo_tareas_por_estado'
      AND INDEX_NAME = 'uk_estado_tarea'
);
SET @sql_drop_uk := IF(
    @existe_uk_vieja > 0,
    'ALTER TABLE cultivo_tareas_por_estado DROP INDEX uk_estado_tarea',
    'SELECT 1'
);
PREPARE stmt_drop_uk FROM @sql_drop_uk;
EXECUTE stmt_drop_uk;
DEALLOCATE PREPARE stmt_drop_uk;

SET @existe_uk_nueva := (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cultivo_tareas_por_estado'
      AND INDEX_NAME = 'uk_estado_nombre_tarea'
);
SET @sql_uk := IF(
    @existe_uk_nueva = 0,
    'ALTER TABLE cultivo_tareas_por_estado ADD UNIQUE KEY uk_estado_nombre_tarea (estado_id, nombre_tarea)',
    'SELECT 1'
);
PREPARE stmt_uk FROM @sql_uk;
EXECUTE stmt_uk;
DEALLOCATE PREPARE stmt_uk;

SET @existe_fijado := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cultivo_lotes'
      AND COLUMN_NAME = 'estado_fijado_manualmente'
);
SET @sql_fijado := IF(
    @existe_fijado = 0,
    'ALTER TABLE cultivo_lotes ADD COLUMN estado_fijado_manualmente TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''El recalculo no pisa el estado hasta un evento posterior''',
    'SELECT 1'
);
PREPARE stmt_fijado FROM @sql_fijado;
EXECUTE stmt_fijado;
DEALLOCATE PREPARE stmt_fijado;
