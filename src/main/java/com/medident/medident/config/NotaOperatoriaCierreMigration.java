package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class NotaOperatoriaCierreMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public NotaOperatoriaCierreMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String sql = """
                DO $$
                DECLARE
                    c record;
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
                               AND column_name = 'nota_cierre'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.cal_procedimiento ADD COLUMN nota_cierre TEXT';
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
                               AND column_name = 'nota_cierre'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta ADD COLUMN nota_cierre TEXT';
                        END IF;
                    END IF;

                    IF EXISTS (
                        SELECT 1
                          FROM information_schema.tables
                         WHERE table_schema = 'public'
                           AND table_name = 'nota_operatoria_cuenta_documento'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta_documento'
                               AND column_name = 'titulo'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta_documento ADD COLUMN titulo VARCHAR(255)';
                            EXECUTE 'UPDATE public.nota_operatoria_cuenta_documento SET titulo = nombre_original WHERE titulo IS NULL';
                        END IF;

                        IF NOT EXISTS (
                            SELECT 1
                              FROM information_schema.columns
                             WHERE table_schema = 'public'
                               AND table_name = 'nota_operatoria_cuenta_documento'
                               AND column_name = 'seccion'
                        ) THEN
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta_documento ADD COLUMN seccion VARCHAR(32)';
                        END IF;

                        EXECUTE 'UPDATE public.nota_operatoria_cuenta_documento SET seccion = ''OPERATORIA'' WHERE seccion IS NULL OR btrim(seccion) = ''''';
                        EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta_documento ALTER COLUMN seccion SET NOT NULL';
                    END IF;

                    IF EXISTS (
                        SELECT 1
                          FROM information_schema.tables
                         WHERE table_schema = 'public'
                           AND table_name = 'cirugia_nota_entry'
                    ) THEN
                        FOR c IN
                            SELECT conname
                              FROM pg_constraint
                             WHERE conrelid = 'public.cirugia_nota_entry'::regclass
                               AND contype = 'c'
                               AND pg_get_constraintdef(oid) ILIKE '%campo%'
                        LOOP
                            EXECUTE 'ALTER TABLE public.cirugia_nota_entry DROP CONSTRAINT ' || quote_ident(c.conname);
                        END LOOP;

                        EXECUTE 'ALTER TABLE public.cirugia_nota_entry ADD CONSTRAINT cirugia_nota_entry_campo_check CHECK ((campo)::text = ANY ((ARRAY[''EVOLUCION'',''HALLAZGOS'',''PROCEDIMIENTO'',''CIERRE'',''COMPLICACIONES''])::text[]))';
                    END IF;

                    IF EXISTS (
                        SELECT 1
                          FROM information_schema.tables
                         WHERE table_schema = 'public'
                           AND table_name = 'nota_operatoria_cuenta_entry'
                    ) THEN
                        FOR c IN
                            SELECT conname
                              FROM pg_constraint
                             WHERE conrelid = 'public.nota_operatoria_cuenta_entry'::regclass
                               AND contype = 'c'
                               AND pg_get_constraintdef(oid) ILIKE '%campo%'
                        LOOP
                            EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta_entry DROP CONSTRAINT ' || quote_ident(c.conname);
                        END LOOP;

                        EXECUTE 'ALTER TABLE public.nota_operatoria_cuenta_entry ADD CONSTRAINT nota_operatoria_cuenta_entry_campo_check CHECK ((campo)::text = ANY ((ARRAY[''EVOLUCION'',''HALLAZGOS'',''PROCEDIMIENTO'',''CIERRE'',''COMPLICACIONES''])::text[]))';
                    END IF;
                END $$;
                """;

        jdbcTemplate.execute(sql);
    }
}
