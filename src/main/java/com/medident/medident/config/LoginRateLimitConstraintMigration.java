package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Endurece la tabla login_rate_limit con constraints defensivos idempotentes.
 */
@Component
public class LoginRateLimitConstraintMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public LoginRateLimitConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String sql = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'login_rate_limit'
                    ) THEN
                        -- Las tablas anteriores al rate limit de APIs solo admitian USUARIO e IP.
                        -- Reemplazar el CHECK dentro del mismo bloque mantiene la proteccion atomica.
                        ALTER TABLE public.login_rate_limit
                            DROP CONSTRAINT IF EXISTS login_rate_limit_tipo_check;
                        ALTER TABLE public.login_rate_limit
                            ADD CONSTRAINT login_rate_limit_tipo_check
                            CHECK (tipo IN ('USUARIO', 'IP', 'API'));

                        IF EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'login_rate_limit'
                              AND c.conname = 'login_rate_limit_intentos_no_negativos_check'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.login_rate_limit DROP CONSTRAINT login_rate_limit_intentos_no_negativos_check';
                        END IF;

                        EXECUTE 'ALTER TABLE public.login_rate_limit ADD CONSTRAINT login_rate_limit_intentos_no_negativos_check CHECK (intentos_fallidos >= 0)';

                        IF EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'login_rate_limit'
                              AND c.conname = 'login_rate_limit_clave_no_vacia_check'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.login_rate_limit DROP CONSTRAINT login_rate_limit_clave_no_vacia_check';
                        END IF;

                        EXECUTE 'ALTER TABLE public.login_rate_limit ADD CONSTRAINT login_rate_limit_clave_no_vacia_check CHECK (length(trim(clave)) > 0)';
                    END IF;
                END $$;
                """;

        jdbcTemplate.execute(sql);
    }
}
