-- Migraciones idempotentes de compatibilidad para produccion.
-- Se ejecutan antes de JPA validate.

ALTER TABLE IF EXISTS public.inventario_enfermeria_items
    ADD COLUMN IF NOT EXISTS parent_medicamento_id BIGINT NULL;

ALTER TABLE IF EXISTS public.inventario_sala_operaciones
    ADD COLUMN IF NOT EXISTS parent_medicamento_id BIGINT NULL;

ALTER TABLE IF EXISTS public.medicamentos
    DROP CONSTRAINT IF EXISTS medicamentos_tipo_farmacia_check;

ALTER TABLE IF EXISTS public.medicamentos
    ADD CONSTRAINT medicamentos_tipo_farmacia_check
    CHECK (tipo_farmacia IN ('INTERNA', 'PUBLICO', 'ENFERMERIA'));

ALTER TABLE IF EXISTS public.venta_farmacia
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(80) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_venta_farmacia_clinica_idempotency_key
    ON public.venta_farmacia (clinica_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS public.historial_envio_inventario (
    id BIGSERIAL PRIMARY KEY,
    clinica_id BIGINT NOT NULL REFERENCES public.clinicas(id),
    medicamento_padre_id BIGINT NOT NULL,
    medicamento_nombre VARCHAR(180) NOT NULL,
    medicamento_presentacion VARCHAR(120) NULL,
    cantidad INTEGER NOT NULL,
    destino VARCHAR(32) NOT NULL,
    persona_recibe VARCHAR(180) NOT NULL,
    fecha_envio TIMESTAMP NOT NULL DEFAULT now(),
    username_envio VARCHAR(80) NOT NULL
);

ALTER TABLE IF EXISTS public.historial_envio_inventario
    DROP CONSTRAINT IF EXISTS historial_envio_inventario_destino_check;

ALTER TABLE IF EXISTS public.historial_envio_inventario
    ADD CONSTRAINT historial_envio_inventario_destino_check
    CHECK (destino IN (
        'ENFERMERIA',
        'SALA_OPERACIONES',
        'USO_PACIENTE_INTERNO',
        'CARRITO_ROJO'
    ));

CREATE TABLE IF NOT EXISTS public.inventario_requerimiento (
    id BIGSERIAL PRIMARY KEY,
    clinica_id BIGINT NOT NULL REFERENCES public.clinicas(id),
    destino VARCHAR(32) NOT NULL,
    persona_recibe VARCHAR(180) NOT NULL,
    fecha_envio TIMESTAMP NOT NULL DEFAULT now(),
    username_envio VARCHAR(80) NOT NULL,
    cantidad_total INTEGER NOT NULL,
    idempotency_key VARCHAR(36) NOT NULL
);

CREATE TABLE IF NOT EXISTS public.inventario_requerimiento_item (
    id BIGSERIAL PRIMARY KEY,
    requerimiento_id BIGINT NOT NULL
        REFERENCES public.inventario_requerimiento(id) ON DELETE CASCADE,
    medicamento_padre_id BIGINT NOT NULL,
    medicamento_nombre VARCHAR(180) NOT NULL,
    medicamento_presentacion VARCHAR(120) NULL,
    cantidad INTEGER NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_inventario_requerimiento_idempotency
    ON public.inventario_requerimiento (idempotency_key);

CREATE INDEX IF NOT EXISTS ix_inventario_requerimiento_clinica_fecha
    ON public.inventario_requerimiento (clinica_id, fecha_envio DESC, id DESC);

CREATE UNIQUE INDEX IF NOT EXISTS ux_inventario_requerimiento_item_medicamento
    ON public.inventario_requerimiento_item (requerimiento_id, medicamento_padre_id);

CREATE TABLE IF NOT EXISTS public.cm_habitacion_store (
    id BIGINT PRIMARY KEY,
    payload_json TEXT,
    updated_at TIMESTAMP NULL
);

ALTER TABLE IF EXISTS public.gm_resumen_historico
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE IF EXISTS public.venta_farmacia
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS public.correccion_cuenta_cerrada (
    id BIGSERIAL PRIMARY KEY,
    tipo_cuenta VARCHAR(24) NOT NULL,
    cuenta_clave VARCHAR(80) NOT NULL,
    estado_antes_json TEXT NOT NULL,
    estado_despues_json TEXT NOT NULL,
    diferencia_json TEXT NOT NULL,
    total_antes NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_despues NUMERIC(14,2) NOT NULL DEFAULT 0,
    admin_usuario_id BIGINT NOT NULL REFERENCES public.usuarios(id),
    operador_usuario_id BIGINT NOT NULL REFERENCES public.usuarios(id),
    admin_nombre VARCHAR(120) NOT NULL,
    operador_nombre VARCHAR(120) NOT NULL,
    fecha_hora TIMESTAMP NOT NULL DEFAULT now()
);

ALTER TABLE IF EXISTS public.correccion_cuenta_cerrada
    DROP CONSTRAINT IF EXISTS correccion_cuenta_cerrada_tipo_check;
ALTER TABLE IF EXISTS public.correccion_cuenta_cerrada
    ADD CONSTRAINT correccion_cuenta_cerrada_tipo_check
    CHECK (tipo_cuenta IN ('HOSPITALARIA', 'FARMACIA'));

CREATE INDEX IF NOT EXISTS ix_correccion_cuenta_origen
    ON public.correccion_cuenta_cerrada (tipo_cuenta, cuenta_clave, fecha_hora DESC);

-- Solicitudes: additive pre-JPA schema, also applied in dev by the dedicated runner.
CREATE TABLE IF NOT EXISTS inventario_solicitud (
 id BIGSERIAL PRIMARY KEY,
 clinica_id BIGINT NOT NULL REFERENCES clinicas(id),
 destino VARCHAR(32) NOT NULL CHECK (destino IN ('ENFERMERIA','SALA_OPERACIONES','USO_PACIENTE_INTERNO','CARRITO_ROJO')),
 tipo VARCHAR(24) NOT NULL CHECK (tipo IN ('NUEVO_REQUERIMIENTO','DEVOLUCION')),
 estado VARCHAR(24) NOT NULL CHECK (estado IN ('PENDIENTE','APROBADA','RECHAZADA')),
 solicitante VARCHAR(80) NOT NULL, persona_recibe VARCHAR(180) NOT NULL,
 aprobador VARCHAR(80), motivo VARCHAR(500),
 idempotency_key VARCHAR(36) NOT NULL UNIQUE,
 fecha TIMESTAMP NOT NULL, fecha_resolucion TIMESTAMP,
 requerimiento_id BIGINT,
 version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS inventario_solicitud_item (
 id BIGSERIAL PRIMARY KEY,
 solicitud_id BIGINT NOT NULL REFERENCES inventario_solicitud(id) ON DELETE CASCADE,
 medicamento_id BIGINT NOT NULL, nombre VARCHAR(180) NOT NULL, presentacion VARCHAR(120),
 cantidad_solicitada INTEGER NOT NULL CHECK (cantidad_solicitada > 0),
 cantidad_aprobada INTEGER CHECK (cantidad_aprobada >= 0),
 UNIQUE (solicitud_id, medicamento_id)
);
CREATE INDEX IF NOT EXISTS ix_solicitud_pendiente ON inventario_solicitud (clinica_id, estado, fecha DESC, id DESC);
ALTER TABLE inventario_solicitud ADD COLUMN IF NOT EXISTS oculta_en_hijo BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS ix_solicitud_inventario ON inventario_solicitud (clinica_id, destino, estado, fecha DESC, id DESC);
CREATE INDEX IF NOT EXISTS ix_solicitud_requerimiento ON inventario_solicitud (clinica_id, requerimiento_id, tipo, estado);
CREATE INDEX IF NOT EXISTS ix_requerimiento_destino_fecha ON inventario_requerimiento (clinica_id, destino, fecha_envio DESC, id DESC);

-- Baja lógica: conserva referencias históricas; se ejecuta antes de JPA.
ALTER TABLE IF EXISTS medicamentos ADD COLUMN IF NOT EXISTS eliminado BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE IF EXISTS medicamentos ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
