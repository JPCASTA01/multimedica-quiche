package com.medident.medident.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;

/**
 * Falla temprano en prod si hay configuración crítica de seguridad incompleta.
 */
@Component
public class ProdSecurityGuard implements ApplicationRunner {

    private final Environment environment;

    public ProdSecurityGuard(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!isProdProfileActive()) {
            return;
        }

        boolean storageEnabled = Boolean.parseBoolean(environment.getProperty("supabase.storage.enabled", "true"));
        String supabaseUrl = environment.getProperty("supabase.url", "");
        String supabaseServiceRoleKey = environment.getProperty("supabase.service-role-key", "");

        if (storageEnabled) {
            require("supabase.url", supabaseUrl);
            require("supabase.service-role-key", supabaseServiceRoleKey);
        }

        String datasourceUrl = environment.getProperty("spring.datasource.url", "");
        String datasourceUser = environment.getProperty("spring.datasource.username", "");
        String datasourcePassword = environment.getProperty("spring.datasource.password", "");

        require("spring.datasource.url", datasourceUrl);
        require("spring.datasource.username", datasourceUser);
        require("spring.datasource.password", datasourcePassword);

        boolean seedEnabled = Boolean.parseBoolean(environment.getProperty("app.seed.enabled", "false"));
        if (seedEnabled) {
            String seedAdminPassword = environment.getProperty("app.seed.admin.password", "");
            require("app.seed.admin.password (cuando app.seed.enabled=true)", seedAdminPassword);
        }
    }

    private boolean isProdProfileActive() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> "prod".equalsIgnoreCase(p));
    }

    private void require(String key, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalStateException("Configuracion de seguridad obligatoria ausente en prod: " + key);
        }
    }
}
