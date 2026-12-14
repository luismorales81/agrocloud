-- Cuentas gratuitas ya activas: 4 meses desde el día en que corre esta migración.
-- No toca establecimientos cuyo creador no es USUARIO_REGISTRADO
-- (administrador, superadmin o sin creador).

UPDATE empresas e
INNER JOIN usuarios u ON u.id = e.creado_por
INNER JOIN user_roles ur ON ur.user_id = u.id
INNER JOIN roles r ON r.id = ur.role_id
SET e.estado = 'TRIAL',
    e.activo = TRUE,
    e.fecha_inicio_trial = CURRENT_DATE,
    e.fecha_fin_trial = DATE_ADD(CURRENT_DATE, INTERVAL 4 MONTH)
WHERE e.estado = 'ACTIVO'
  AND r.nombre = 'USUARIO_REGISTRADO'
  AND NOT EXISTS (
    SELECT 1
    FROM user_roles ur_admin
    INNER JOIN roles r_admin ON r_admin.id = ur_admin.role_id
    WHERE ur_admin.user_id = u.id
      AND r_admin.nombre = 'SUPERADMIN'
  );
