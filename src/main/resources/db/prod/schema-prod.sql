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
