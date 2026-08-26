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
