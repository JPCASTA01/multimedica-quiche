package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 28)
public class InventarioSolicitudMigration implements ApplicationRunner {
    private final DataSource dataSource;
    public InventarioSolicitudMigration(DataSource dataSource) { this.dataSource = dataSource; }
    @Override public void run(ApplicationArguments args) {
        new ResourceDatabasePopulator(new ClassPathResource("db/inventario-solicitudes.sql")).execute(dataSource);
    }
}
