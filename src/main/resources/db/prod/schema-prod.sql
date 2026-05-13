-- Migraciones idempotentes de compatibilidad para produccion.
-- Se ejecutan antes de JPA validate.

ALTER TABLE IF EXISTS public.inventario_enfermeria_items
    ADD COLUMN IF NOT EXISTS parent_medicamento_id BIGINT NULL;

ALTER TABLE IF EXISTS public.inventario_sala_operaciones
    ADD COLUMN IF NOT EXISTS parent_medicamento_id BIGINT NULL;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = 'public'
          AND table_name = 'medicamentos'
    ) THEN
        IF EXISTS (
            SELECT 1
            FROM information_schema.table_constraints
            WHERE table_schema = 'public'
              AND table_name = 'medicamentos'
              AND constraint_name = 'medicamentos_tipo_farmacia_check'
              AND constraint_type = 'CHECK'
        ) THEN
            ALTER TABLE public.medicamentos
                DROP CONSTRAINT medicamentos_tipo_farmacia_check;
        END IF;

        ALTER TABLE public.medicamentos
            ADD CONSTRAINT medicamentos_tipo_farmacia_check
            CHECK (tipo_farmacia IN ('INTERNA', 'PUBLICO', 'ENFERMERIA'));
    END IF;
END $$;
