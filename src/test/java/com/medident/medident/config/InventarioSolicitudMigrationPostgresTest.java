package com.medident.medident.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import java.sql.DriverManager;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

/** Dedicated disposable local cluster only; never uses application datasource settings. */
@EnabledIfSystemProperty(named = "devolucion.test.postgres", matches = "true")
class InventarioSolicitudMigrationPostgresTest {
    @Test void eliminaSoloCheckLegacyYConservaDevolucionesEnPostgres() throws Exception {
        var ds = new SingleConnectionDataSource(DriverManager.getConnection(
                "jdbc:postgresql://127.0.0.1:55439/postgres", "codex_devolucion", ""), true);
        var jdbc = new JdbcTemplate(ds);
        String schema = "qa_devolucion_" + UUID.randomUUID().toString().replace("-", "");
        try {
            jdbc.execute("CREATE SCHEMA " + schema);
            jdbc.execute("SET search_path TO " + schema);
            jdbc.execute("CREATE TABLE clinicas (id BIGINT PRIMARY KEY)");
            jdbc.execute("CREATE TABLE inventario_requerimiento (id BIGINT PRIMARY KEY, clinica_id BIGINT, destino VARCHAR(32), fecha_envio TIMESTAMP)");
            jdbc.update("INSERT INTO clinicas VALUES (1)");
            var migration = new InventarioSolicitudMigration(ds);
            migration.run(null);
            jdbc.execute("ALTER TABLE inventario_solicitud ADD CHECK (tipo <> 'DEVOLUCION' OR requerimiento_id IS NOT NULL)");
            jdbc.update("""
                INSERT INTO inventario_solicitud
                  (clinica_id,destino,tipo,estado,solicitante,persona_recibe,idempotency_key,fecha,requerimiento_id)
                VALUES (1,'ENFERMERIA','DEVOLUCION','APROBADA','usuario','Persona','legacy',CURRENT_TIMESTAMP,99)
                """);
            migration.run(null);
            migration.run(null);
            jdbc.update("""
                INSERT INTO inventario_solicitud
                  (clinica_id,destino,tipo,estado,solicitante,persona_recibe,idempotency_key,fecha)
                VALUES (1,'ENFERMERIA','DEVOLUCION','PENDIENTE','usuario','Persona','nueva',CURRENT_TIMESTAMP)
                """);
            assertThat(jdbc.queryForObject("SELECT requerimiento_id FROM inventario_solicitud WHERE idempotency_key='legacy'", Long.class)).isEqualTo(99L);
            assertThat(jdbc.queryForObject("SELECT requerimiento_id FROM inventario_solicitud WHERE idempotency_key='nueva'", Long.class)).isNull();
            assertThatThrownBy(() -> jdbc.update("UPDATE inventario_solicitud SET tipo='INVALIDO' WHERE idempotency_key='nueva'"))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        } finally {
            try { jdbc.execute("DROP SCHEMA " + schema + " CASCADE"); } finally { ds.destroy(); }
        }
    }
}
