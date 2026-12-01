-- ============================================================
-- Módulo 4: Automatización RPA
-- Almacena las alertas y notificaciones generadas por el bot
-- de seguimiento de incidencias.
-- ============================================================

CREATE TABLE IF NOT EXISTS notificacion (
    id BIGSERIAL PRIMARY KEY,
    incidencia_id BIGINT NOT NULL REFERENCES incidencia (id) ON DELETE CASCADE,
    destinatario_id BIGINT REFERENCES usuario (id) ON DELETE SET NULL,
    tipo VARCHAR(30) NOT NULL,
    canal VARCHAR(20) NOT NULL DEFAULT 'SISTEMA',
    mensaje TEXT NOT NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notificacion_incidencia
    ON notificacion (incidencia_id, fecha_creacion DESC);

CREATE INDEX IF NOT EXISTS idx_notificacion_destinatario
    ON notificacion (destinatario_id, leida);

COMMENT ON TABLE notificacion IS
    'Alertas y comunicaciones generadas por el bot RPA o por el sistema.';
COMMENT ON COLUMN notificacion.tipo IS
    'VENCIMIENTO, PENDIENTE, RECORDATORIO o REPORTE.';
COMMENT ON COLUMN notificacion.canal IS
    'SISTEMA (registro en la plataforma) o EMAIL (notificación enviada por correo).';
