package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class NotaOperatoriaEquipoQuirurgicoMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public NotaOperatoriaEquipoQuirurgicoMigration(JdbcTemplate jdbcTemplate) {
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
                           AND table_name = 'cal_procedimiento'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'cal_procedimiento'
                               AND column_name = 'equipo_cirujano'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN equipo_cirujano TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'cal_procedimiento'
                               AND column_name = 'equipo_ayudante'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN equipo_ayudante TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'cal_procedimiento'
                               AND column_name = 'equipo_anestesiologo'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN equipo_anestesiologo TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'cal_procedimiento'
                               AND column_name = 'equipo_instrumentista'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN equipo_instrumentista TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'cal_procedimiento'
                               AND column_name = 'equipo_circulante'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN equipo_circulante TEXT';
                        END IF;
                    END IF;

                    IF EXISTS (
                        SELECT 1
                          FROM information_schema.tables
                         WHERE table_schema = 'public'
                           AND table_name = 'nota_operatoria_cuenta'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta'
                               AND column_name = 'equipo_cirujano'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN equipo_cirujano TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta'
                               AND column_name = 'equipo_ayudante'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN equipo_ayudante TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta'
                               AND column_name = 'equipo_anestesiologo'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN equipo_anestesiologo TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta'
                               AND column_name = 'equipo_instrumentista'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN equipo_instrumentista TEXT';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta'
                               AND column_name = 'equipo_circulante'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN equipo_circulante TEXT';
                        END IF;
                    END IF;
                END $$;
                """;

        jdbcTemplate.execute(sql);
    }
}
