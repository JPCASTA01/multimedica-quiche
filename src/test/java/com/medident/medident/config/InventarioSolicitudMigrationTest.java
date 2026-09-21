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
        } finally { db.shutdown(); }
    }
}
