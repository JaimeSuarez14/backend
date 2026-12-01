-- ============================================================
-- Compatibilidad con la tabla notificacion de versiones anteriores.
--
-- Algunas bases creadas antes de Flyway tienen una tabla
-- notificacion con columnas distintas (usuario_id, titulo,
-- fecha_lectura) y restricciones CHECK que no corresponden al
-- modelo actual del bot RPA.
--
-- Esta migración se ejecuta antes de V3. Si la tabla es la
-- versión antigua:
--   * si está vacía, se elimina para que V3 la cree correcta;
--   * si tiene datos, se conserva como notificacion_legacy
--     para revisión manual y V3 crea la tabla nueva.
-- ============================================================

DO $$
DECLARE
    filas BIGINT;
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = 'public'
          AND table_name = 'notificacion'
    ) AND NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'notificacion'
          AND column_name = 'destinatario_id'
    ) THEN
        SELECT count(*) INTO filas FROM notificacion;

        IF filas = 0 THEN
            DROP TABLE notificacion;
        ELSE
            IF EXISTS (
                SELECT 1
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'notificacion_legacy'
            ) THEN
                RAISE EXCEPTION
                    'La tabla notificacion tiene datos y ya existe notificacion_legacy. Resuelva la migración manualmente.';
            END IF;

            ALTER TABLE notificacion RENAME TO notificacion_legacy;

            COMMENT ON TABLE notificacion_legacy IS
                'Respaldo de la tabla notificacion anterior a la migración V3. Revisar y eliminar manualmente.';
        END IF;
    END IF;
END $$;
