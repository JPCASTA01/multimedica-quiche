package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Locale;
import javax.sql.DataSource;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 28)
public class InventarioSolicitudMigration implements ApplicationRunner {
    private final DataSource dataSource;
    public InventarioSolicitudMigration(DataSource dataSource) { this.dataSource = dataSource; }
    @Override public void run(ApplicationArguments args) {
        new ResourceDatabasePopulator(new ClassPathResource("db/inventario-solicitudes.sql")).execute(dataSource);
        var jdbc = new JdbcTemplate(dataSource);
        // Locate the legacy check by its exact expression: PostgreSQL and H2 generate different names.
        var checks = jdbc.queryForList("""
            SELECT tc.constraint_schema, tc.constraint_name, cc.check_clause
            FROM information_schema.table_constraints tc
            JOIN information_schema.check_constraints cc
              ON cc.constraint_catalog=tc.constraint_catalog
             AND cc.constraint_schema=tc.constraint_schema AND cc.constraint_name=tc.constraint_name
            WHERE lower(tc.table_name)='inventario_solicitud'
              AND tc.table_schema=current_schema AND tc.constraint_type='CHECK'
            """);
        for (var check : checks) {
            String clause = check.get("check_clause").toString().toUpperCase(Locale.ROOT)
                    .replace("::TEXT", "").replace("::CHARACTER VARYING", "")
                    .replaceAll("[\\s()\"]", "");
            if (!clause.equals("TIPO<>'DEVOLUCION'ORREQUERIMIENTO_IDISNOTNULL")) continue;
            String name = check.get("constraint_name").toString().replace("\"", "\"\"");
            jdbc.execute("ALTER TABLE inventario_solicitud DROP CONSTRAINT IF EXISTS \"" + name + "\"");
        }
    }
}
