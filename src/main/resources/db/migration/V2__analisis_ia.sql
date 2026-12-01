-- ============================================================
-- Módulo 3: Inteligencia Artificial Generativa (OpenAI)
-- Guarda el historial de análisis y sugerencias generadas.
-- ============================================================

CREATE TABLE IF NOT EXISTS analisis_ia (
    id BIGSERIAL PRIMARY KEY,
    incidencia_id BIGINT REFERENCES incidencia (id) ON DELETE CASCADE,
    categoria_sugerida_id BIGINT REFERENCES categoria (id) ON DELETE SET NULL,
    categoria_sugerida VARCHAR(120) NOT NULL,
    prioridad_sugerida VARCHAR(20) NOT NULL,
    resumen TEXT NOT NULL,
    causa_probable TEXT,
    recomendacion TEXT NOT NULL,
    pasos_recomendados TEXT,
    confianza DOUBLE PRECISION,
    modelo VARCHAR(80) NOT NULL,
    origen VARCHAR(20) NOT NULL,
    tokens_entrada INTEGER,
    tokens_salida INTEGER,
    latencia_ms INTEGER,
    advertencia TEXT,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_analisis_ia_incidencia
    ON analisis_ia (incidencia_id, fecha_creacion DESC);

COMMENT ON TABLE analisis_ia IS
    'Historial de análisis generados por el módulo de IA (OpenAI o clasificador local).';
COMMENT ON COLUMN analisis_ia.origen IS
    'OPENAI = modelo generativo; HEURISTICO = clasificador local de respaldo.';
