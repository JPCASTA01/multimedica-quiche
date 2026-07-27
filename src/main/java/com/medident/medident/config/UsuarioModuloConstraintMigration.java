package com.medident.medident.config;

import com.medident.medident.model.ModuloSistema;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class UsuarioModuloConstraintMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public UsuarioModuloConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String modulosPermitidos = Arrays.stream(ModuloSistema.values())
                .map(modulo -> "'" + modulo.name() + "'")
                .collect(Collectors.joining(","));
        String validacionModulos = Arrays.stream(ModuloSistema.values())
                .map(modulo -> "AND pg_get_constraintdef(c.oid) LIKE '%''" + modulo.name() + "''%'")
                .collect(Collectors.joining(System.lineSeparator() + "                              "));

        String sql = """
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name = 'usuario_modulos'
                    ) THEN
                        IF NOT EXISTS (
                            SELECT 1
                            FROM pg_constraint c
                            JOIN pg_class t ON t.oid = c.conrelid
                            JOIN pg_namespace n ON n.oid = t.relnamespace
                            WHERE n.nspname = 'public'
                              AND t.relname = 'usuario_modulos'
                              AND c.conname = 'usuario_modulos_modulo_check'
                              %s
                        ) THEN
                            ALTER TABLE public.usuario_modulos
                                DROP CONSTRAINT IF EXISTS usuario_modulos_modulo_check;

                            ALTER TABLE public.usuario_modulos
                                ADD CONSTRAINT usuario_modulos_modulo_check
                                CHECK (modulo IN (%s));
                        END IF;
                    END IF;
                END $$;
                """.formatted(validacionModulos, modulosPermitidos);

        jdbcTemplate.execute(sql);
    }
}
