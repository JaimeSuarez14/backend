-- ============================================================
-- Esquema inicial del Sistema de Gestión de Incidencias TI
-- Módulos 1 y 2: usuarios, roles, categorías, incidencias,
-- asignaciones e historial.
--
-- La migración es idempotente para poder aplicarse también sobre
-- bases de datos creadas manualmente antes de incorporar Flyway.
-- ============================================================

CREATE TABLE IF NOT EXISTS rol (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS usuario (
    id BIGSERIAL PRIMARY KEY,
    rol_id BIGINT NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    correo VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_actualizacion TIMESTAMPTZ,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES rol (id)
);

CREATE TABLE IF NOT EXISTS categoria (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS incidencia (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    titulo VARCHAR(150) NOT NULL,
    descripcion TEXT NOT NULL,
    usuario_id BIGINT NOT NULL,
    categoria_id BIGINT,
    prioridad VARCHAR(20) NOT NULL DEFAULT 'MEDIA',
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_actualizacion TIMESTAMPTZ,
    fecha_limite TIMESTAMPTZ,
    fecha_resolucion TIMESTAMPTZ,
    CONSTRAINT fk_incidencia_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_incidencia_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id)
);

CREATE TABLE IF NOT EXISTS asignacion (
    id BIGSERIAL PRIMARY KEY,
    incidencia_id BIGINT NOT NULL,
    tecnico_id BIGINT NOT NULL,
    fecha_asignacion TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_fin TIMESTAMPTZ,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    observacion VARCHAR(500),
    CONSTRAINT fk_asignacion_incidencia FOREIGN KEY (incidencia_id) REFERENCES incidencia (id) ON DELETE CASCADE,
    CONSTRAINT fk_asignacion_tecnico FOREIGN KEY (tecnico_id) REFERENCES usuario (id)
);

CREATE TABLE IF NOT EXISTS historial_incidencia (
    id BIGSERIAL PRIMARY KEY,
    incidencia_id BIGINT NOT NULL,
    usuario_id BIGINT,
    estado_anterior VARCHAR(20),
    estado_nuevo VARCHAR(20),
    actor_tipo VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
    comentario TEXT,
    fecha TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_historial_incidencia FOREIGN KEY (incidencia_id) REFERENCES incidencia (id) ON DELETE CASCADE,
    CONSTRAINT fk_historial_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE INDEX IF NOT EXISTS idx_incidencia_estado ON incidencia (estado);
CREATE INDEX IF NOT EXISTS idx_incidencia_usuario ON incidencia (usuario_id);
CREATE INDEX IF NOT EXISTS idx_incidencia_categoria ON incidencia (categoria_id);
CREATE INDEX IF NOT EXISTS idx_incidencia_fecha_limite ON incidencia (fecha_limite);
CREATE INDEX IF NOT EXISTS idx_asignacion_incidencia_activo ON asignacion (incidencia_id, activo);
CREATE INDEX IF NOT EXISTS idx_historial_incidencia_fecha ON historial_incidencia (incidencia_id, fecha DESC);

-- ============================================================
-- Datos base
-- ============================================================

INSERT INTO rol (nombre, descripcion)
SELECT v.nombre, v.descripcion
FROM (VALUES
    ('EMPLEADO', 'Registra incidencias y consulta el estado de sus solicitudes'),
    ('TECNICO', 'Atiende incidencias, cambia estados y registra diagnósticos'),
    ('ADMIN', 'Administra usuarios, categorías, asignaciones y clasificación de la IA'),
    ('BOT', 'Cuenta de servicio para el bot de automatización RPA')
) AS v(nombre, descripcion)
WHERE NOT EXISTS (SELECT 1 FROM rol r WHERE r.nombre = v.nombre);

INSERT INTO categoria (nombre, descripcion)
SELECT v.nombre, v.descripcion
FROM (VALUES
    ('Red y conectividad', 'Internet, wifi, VPN, DNS, cableado y equipos de red'),
    ('Hardware y equipos', 'Computadoras, laptops, monitores, periféricos y mantenimiento'),
    ('Software y aplicaciones', 'Errores de aplicaciones, instalación, licencias y rendimiento'),
    ('Accesos y credenciales', 'Contraseñas, bloqueo de cuentas, permisos y autenticación'),
    ('Correo electrónico', 'Buzones, envío/recepción, adjuntos y configuración de correo'),
    ('Impresoras', 'Impresión, escaneo, consumibles y controladores'),
    ('Seguridad informática', 'Malware, phishing, accesos no autorizados y fuga de datos'),
    ('Servidores e infraestructura', 'Servidores, bases de datos, respaldos y servicios en la nube')
) AS v(nombre, descripcion)
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.nombre = v.nombre);

COMMENT ON TABLE incidencia IS 'Solicitudes tecnológicas registradas por los trabajadores.';
COMMENT ON TABLE asignacion IS 'Historial de técnicos asignados a cada incidencia.';
COMMENT ON TABLE historial_incidencia IS 'Bitácora de cambios y acciones realizadas sobre una incidencia.';
COMMENT ON COLUMN historial_incidencia.actor_tipo IS 'USUARIO, BOT o SISTEMA.';
