package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Normaliza constraints CHECK de metodo_pago para permitir MIXTO en tablas legacy.
 */
@Component
public class MetodoPagoConstraintMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public MetodoPagoConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureMetodoPagoCheck(
                "cobro_cuenta_hospitalaria",
                "cobro_cuenta_hospitalaria_metodo_pago_check",
                "metodo_pago",
                "'EFECTIVO','TARJETA','TRANSFERENCIA','MIXTO'"
        );
        ensureMetodoPagoCheck(
                "venta_farmacia",
                "venta_farmacia_metodo_pago_check",
                "metodo_pago",
                "'EFECTIVO','TARJETA','TRANSFERENCIA','MIXTO'"
        );
    }

    private void ensureMetodoPagoCheck(
            String tableName,
            String constraintName,
            String columnName,
            String allowedValuesSql
    ) {
        String escapedAllowedValuesSql = allowedValuesSql == null
                ? ""
                : allowedValuesSql.replace("'", "''");

        String sql = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = '%s'
                    ) THEN
                        IF EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = '%s'
                              AND c.conname = '%s'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.%s DROP CONSTRAINT %s';
                        END IF;

                        EXECUTE 'ALTER TABLE public.%s ADD CONSTRAINT %s CHECK (%s IN (%s))';
                    END IF;
                END $$;
                """.formatted(
                tableName,
                tableName,
                constraintName,
                tableName, constraintName,
                tableName, constraintName, columnName, escapedAllowedValuesSql
        );

        jdbcTemplate.execute(sql);
    }
}
