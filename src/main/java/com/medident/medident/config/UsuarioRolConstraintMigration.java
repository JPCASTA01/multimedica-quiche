package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Normaliza rol SUPERADMIN a ADMIN y recompone el CHECK de roles
 * permitido para evitar regresiones en acceso.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UsuarioRolConstraintMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public UsuarioRolConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String sql = """
                DO $$
                DECLARE
                    allowed_roles text;
                BEGIN
                    IF EXISTS (
                        SELECT 1
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'usuarios'
                    ) THEN
                        UPDATE public.usuarios
                           SET rol = 'ADMIN'
                         WHERE upper(trim(rol)) = 'SUPERADMIN';

                        IF EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'usuarios'
                              AND c.conname = 'usuarios_rol_check'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.usuarios DROP CONSTRAINT usuarios_rol_check';
                        END IF;

                        SELECT string_agg(DISTINCT quote_literal(upper(trim(rol))), ',')
                          INTO allowed_roles
                          FROM public.usuarios
                         WHERE rol IS NOT NULL
                           AND trim(rol) <> '';

                        IF allowed_roles IS NULL OR allowed_roles = '' THEN
                            allowed_roles := '''ADMIN'',''SECRETARIA'',''JEFE_ENFERMERIA'',''ENFERMERA'',''DOCTOR'',''FARMACIA'',''RECEPCION''';
                        END IF;

                        EXECUTE 'ALTER TABLE public.usuarios ADD CONSTRAINT usuarios_rol_check CHECK (upper(trim(rol)) IN (' || allowed_roles || '))';
                    END IF;
                END $$;
                """;

        jdbcTemplate.execute(sql);
    }
}
