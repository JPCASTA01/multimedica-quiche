package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 25)
public class InventarioPadreHijoMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public InventarioPadreHijoMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String sql = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1 FROM information_schema.tables
                        WHERE table_schema = 'public' AND table_name = 'inventario_enfermeria_items'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1 FROM information_schema.columns
                            WHERE table_schema = 'public'
                              AND table_name = 'inventario_enfermeria_items'
                              AND column_name = 'parent_medicamento_id'
                        ) THEN
                            ALTER TABLE public.inventario_enfermeria_items
                                ADD COLUMN parent_medicamento_id BIGINT NULL;
                        END IF;
                    END IF;

                    IF EXISTS (
                        SELECT 1 FROM information_schema.tables
                        WHERE table_schema = 'public' AND table_name = 'inventario_sala_operaciones'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1 FROM information_schema.columns
                            WHERE table_schema = 'public'
                              AND table_name = 'inventario_sala_operaciones'
                              AND column_name = 'parent_medicamento_id'
                        ) THEN
                            ALTER TABLE public.inventario_sala_operaciones
                                ADD COLUMN parent_medicamento_id BIGINT NULL;
                        END IF;
                    END IF;

                    IF EXISTS (
                        SELECT 1 FROM information_schema.tables
                        WHERE table_schema = 'public' AND table_name = 'medicamentos'
                    ) THEN
                        IF EXISTS (
                            SELECT 1 FROM information_schema.table_constraints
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
                """;
        jdbcTemplate.execute(sql);
    }
}
