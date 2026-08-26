package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Compatibilidad idempotente para el permiso y el origen contable de Cirugía Menor.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class CirugiaMenorMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public CirugiaMenorMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        actualizarConstraintCobros();
        heredarPermisoEmergencia();
    }

    private void actualizarConstraintCobros() {
        jdbcTemplate.execute("""
                DO $$
                DECLARE restriccion RECORD;
                BEGIN
                    IF EXISTS (
                        SELECT 1 FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'cobro_cuenta_hospitalaria'
                    ) AND NOT EXISTS (
                        SELECT 1
                        FROM pg_constraint c
                        JOIN pg_class t ON t.oid = c.conrelid
                        JOIN pg_namespace n ON n.oid = t.relnamespace
                        WHERE n.nspname = 'public'
                          AND t.relname = 'cobro_cuenta_hospitalaria'
                          AND c.contype = 'c'
                          AND pg_get_constraintdef(c.oid) ILIKE '%CIRUGIA_MENOR%'
                    ) THEN
                        FOR restriccion IN
                            SELECT c.conname
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'cobro_cuenta_hospitalaria'
                              AND c.contype = 'c'
                              AND pg_get_constraintdef(c.oid) ILIKE '%modulo%'
                              AND pg_get_constraintdef(c.oid) ILIKE '%GASTOS_MEDICOS%'
                              AND pg_get_constraintdef(c.oid) ILIKE '%EMERGENCIA%'
                        LOOP
                            EXECUTE format(
                                'ALTER TABLE public.cobro_cuenta_hospitalaria DROP CONSTRAINT %I',
                                restriccion.conname
                            );
                        END LOOP;

                        ALTER TABLE public.cobro_cuenta_hospitalaria
                            ADD CONSTRAINT cobro_cuenta_hospitalaria_modulo_check
                            CHECK (modulo IN ('GASTOS_MEDICOS', 'EMERGENCIA', 'CIRUGIA_MENOR'));
                    END IF;
                END $$;
                """);
    }

    private void heredarPermisoEmergencia() {
        jdbcTemplate.execute("""
                INSERT INTO public.usuario_modulos (usuario_id, modulo)
                SELECT em.usuario_id, 'CIRUGIA_MENOR'
                FROM public.usuario_modulos em
                WHERE em.modulo = 'EMERGENCIA_247'
                  AND NOT EXISTS (
                      SELECT 1
                      FROM public.usuario_modulos cm
                      WHERE cm.usuario_id = em.usuario_id
                        AND cm.modulo = 'CIRUGIA_MENOR'
                  );
                """);
    }
}
