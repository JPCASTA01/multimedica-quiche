package com.medident.medident.config;

import com.medident.medident.model.AlertaStockDescartada;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Mantiene sincronizado el CHECK de inventario_origen con los orígenes soportados.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class AlertaStockOrigenConstraintMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public AlertaStockOrigenConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String origenesPermitidos = Arrays.stream(AlertaStockDescartada.InventarioOrigen.values())
                .map(origen -> "'" + origen.name() + "'")
                .collect(Collectors.joining(","));
        String validacionOrigenes = Arrays.stream(AlertaStockDescartada.InventarioOrigen.values())
                .map(origen -> "AND pg_get_constraintdef(c.oid) LIKE '%''" + origen.name() + "''%'")
                .collect(Collectors.joining(System.lineSeparator() + "                              "));

        String sql = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'alertas_stock_descartadas'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'alertas_stock_descartadas'
                              AND c.conname = 'alertas_stock_descartadas_inventario_origen_check'
                              %s
                        ) THEN
                            ALTER TABLE public.alertas_stock_descartadas
                                DROP CONSTRAINT IF EXISTS alertas_stock_descartadas_inventario_origen_check;

                            ALTER TABLE public.alertas_stock_descartadas
                                ADD CONSTRAINT alertas_stock_descartadas_inventario_origen_check
                                CHECK (inventario_origen IN (%s));
                        END IF;
                    END IF;
                END $$;
                """.formatted(validacionOrigenes, origenesPermitidos);

        jdbcTemplate.execute(sql);
    }
}
