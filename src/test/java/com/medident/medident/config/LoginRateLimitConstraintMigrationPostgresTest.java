package com.medident.medident.config;

import com.medident.medident.model.LoginRateLimit.TipoRegistro;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "cuenta.postgres.enabled", matches = "true")
class LoginRateLimitConstraintMigrationPostgresTest {
    @Test
    void reparaCheckLegacySinPerderContadoresYConservaRestricciones() throws Exception {
        // Cluster local desechable; nunca utiliza la configuracion de produccion.
        var ds = new SingleConnectionDataSource(DriverManager.getConnection(
                "jdbc:postgresql://127.0.0.1:55439/postgres", "codex_cuenta", ""), true);
        var jdbc = new JdbcTemplate(ds);
        try {
            jdbc.execute("""
                CREATE TABLE public.login_rate_limit (
                    tipo VARCHAR(20) NOT NULL,
                    clave VARCHAR(160) NOT NULL,
                    intentos_fallidos INTEGER NOT NULL,
                    CONSTRAINT login_rate_limit_tipo_check CHECK (tipo IN ('USUARIO','IP')),
                    CONSTRAINT idx_login_rl_tipo_clave UNIQUE (tipo, clave))
                """);
            jdbc.update("INSERT INTO public.login_rate_limit VALUES ('USUARIO','existente',3)");
            assertThrows(DataIntegrityViolationException.class,
                    () -> jdbc.update("INSERT INTO public.login_rate_limit VALUES ('API','prueba',1)"));

            var migration = new LoginRateLimitConstraintMigration(jdbc);
            migration.run(null);
            for (TipoRegistro tipo : TipoRegistro.values()) {
                jdbc.update("INSERT INTO public.login_rate_limit VALUES (?, 'prueba', 1)", tipo.name());
            }
            migration.run(null);
            assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM public.login_rate_limit", Integer.class));
            assertEquals(3, jdbc.queryForObject(
                    "SELECT intentos_fallidos FROM public.login_rate_limit WHERE clave='existente'", Integer.class));
            assertThrows(DataIntegrityViolationException.class,
                    () -> jdbc.update("INSERT INTO public.login_rate_limit VALUES ('OTRO','invalido',1)"));
            assertThrows(DataIntegrityViolationException.class,
                    () -> jdbc.update("INSERT INTO public.login_rate_limit VALUES ('API','negativo',-1)"));
            assertThrows(DataIntegrityViolationException.class,
                    () -> jdbc.update("INSERT INTO public.login_rate_limit VALUES ('API','   ',1)"));
            assertThrows(DataIntegrityViolationException.class,
                    () -> jdbc.update("INSERT INTO public.login_rate_limit VALUES ('API','prueba',1)"));
        } finally {
            jdbc.execute("DROP TABLE IF EXISTS public.login_rate_limit");
            ds.destroy();
        }
    }
}
