package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 26)
public class HistorialEnvioInventarioMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public HistorialEnvioInventarioMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String sql = """
                DO $$
                BEGIN
                    IF NOT EXISTS (
                        SELECT 1 FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'historial_envio_inventario'
                    ) THEN
                        CREATE TABLE public.historial_envio_inventario (
                            id BIGSERIAL PRIMARY KEY,
                            clinica_id BIGINT NOT NULL,
                            medicamento_padre_id BIGINT NOT NULL,
                            medicamento_nombre VARCHAR(180) NOT NULL,
                            medicamento_presentacion VARCHAR(120) NULL,
                            cantidad INTEGER NOT NULL,
                            destino VARCHAR(32) NOT NULL,
                            persona_recibe VARCHAR(180) NOT NULL,
                            fecha_envio TIMESTAMP NOT NULL DEFAULT now(),
                            username_envio VARCHAR(80) NOT NULL
                        );
                    END IF;

                    IF NOT EXISTS (
                        SELECT 1 FROM information_schema.table_constraints
                        WHERE table_schema = 'public'
                          AND table_name = 'historial_envio_inventario'
                          AND constraint_name = 'fk_historial_envio_inventario_clinica'
                    ) THEN
                        ALTER TABLE public.historial_envio_inventario
                            ADD CONSTRAINT fk_historial_envio_inventario_clinica
                            FOREIGN KEY (clinica_id) REFERENCES public.clinicas(id);
                    END IF;

                    IF NOT EXISTS (
                        SELECT 1
                        FROM pg_constraint c
                        JOIN pg_class t ON t.oid = c.conrelid
                        JOIN pg_namespace n ON n.oid = t.relnamespace
                        WHERE n.nspname = 'public'
                          AND t.relname = 'historial_envio_inventario'
                          AND c.conname = 'historial_envio_inventario_destino_check'
                          AND pg_get_constraintdef(c.oid) LIKE '%USO_PACIENTE_INTERNO%'
                    ) THEN
                        ALTER TABLE public.historial_envio_inventario
                            DROP CONSTRAINT IF EXISTS historial_envio_inventario_destino_check;

                        ALTER TABLE public.historial_envio_inventario
                            ADD CONSTRAINT historial_envio_inventario_destino_check
                            CHECK (destino IN (
                                'ENFERMERIA',
                                'SALA_OPERACIONES',
                                'USO_PACIENTE_INTERNO',
                                'CARRITO_ROJO'
                            ));
                    END IF;
                END $$;
                """;
        jdbcTemplate.execute(sql);
    }
}
