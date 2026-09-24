package com.medident.medident.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.*;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.assertThat;

class InventarioSolicitudMigrationTest {
    @ParameterizedTest
    @ValueSource(strings={"db/inventario-solicitudes.sql", "db/prod/schema-prod.sql"})
    void migracionAdicionaColumnaSinBorrarRegistrosYEsIdempotente(String resource) throws Exception {
        var db = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(db);
            jdbc.execute("CREATE TABLE clinicas (id BIGINT PRIMARY KEY)");
            jdbc.execute("CREATE TABLE inventario_requerimiento (id BIGINT PRIMARY KEY, clinica_id BIGINT, destino VARCHAR(32), fecha_envio TIMESTAMP)");
            jdbc.update("INSERT INTO clinicas VALUES (1)");
            String sql = Files.readString(Path.of("src/main/resources", resource));
            sql = sql.substring(sql.indexOf("CREATE TABLE IF NOT EXISTS inventario_solicitud ("));
            String alter = "ALTER TABLE inventario_solicitud ADD COLUMN IF NOT EXISTS oculta_en_hijo BOOLEAN NOT NULL DEFAULT FALSE;";
            assertThat(sql).contains(alter);
            new ResourceDatabasePopulator(new ByteArrayResource(sql.replace(alter, "").getBytes(StandardCharsets.UTF_8))).execute(db);
            jdbc.update("""
                INSERT INTO inventario_solicitud
                  (id,clinica_id,destino,tipo,estado,solicitante,persona_recibe,idempotency_key,fecha,motivo)
                VALUES (1,1,'ENFERMERIA','NUEVO_REQUERIMIENTO','RECHAZADA','usuario','Persona','legacy',CURRENT_TIMESTAMP,'Conservar motivo')
                """);
            var migration = new ResourceDatabasePopulator(new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
            migration.execute(db);
            assertThat(jdbc.queryForObject("SELECT oculta_en_hijo FROM inventario_solicitud WHERE id=1", Boolean.class)).isFalse();
            jdbc.update("UPDATE inventario_solicitud SET oculta_en_hijo=true WHERE id=1");
            migration.execute(db);
            assertThat(jdbc.queryForObject("SELECT oculta_en_hijo FROM inventario_solicitud WHERE id=1", Boolean.class)).isTrue();
            assertThat(jdbc.queryForObject("SELECT motivo FROM inventario_solicitud WHERE id=1", String.class)).isEqualTo("Conservar motivo");
            jdbc.execute("ALTER TABLE inventario_solicitud ADD CONSTRAINT legacy_return_check CHECK (tipo <> 'DEVOLUCION' OR requerimiento_id IS NOT NULL)");
            var upgrade = new InventarioSolicitudMigration(db);
            upgrade.run(null);
            upgrade.run(null);
            jdbc.update("""
                INSERT INTO inventario_solicitud
                  (id,clinica_id,destino,tipo,estado,solicitante,persona_recibe,idempotency_key,fecha)
                VALUES (2,1,'ENFERMERIA','DEVOLUCION','PENDIENTE','usuario','Persona','nueva',CURRENT_TIMESTAMP)
                """);
            assertThat(jdbc.queryForObject("SELECT requerimiento_id FROM inventario_solicitud WHERE id=2", Long.class)).isNull();
            assertThat(jdbc.queryForObject("SELECT motivo FROM inventario_solicitud WHERE id=1", String.class)).isEqualTo("Conservar motivo");
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update("UPDATE inventario_solicitud SET tipo='INVALIDO' WHERE id=2"))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        } finally { db.shutdown(); }
    }
}
