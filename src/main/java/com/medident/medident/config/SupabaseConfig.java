package com.medident.medident.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Configuration
public class SupabaseConfig {

    @Bean
    public RestClient supabaseRestClient(SupabaseProperties properties, Environment environment) {
        if (environment.acceptsProfiles(Profiles.of("dev"))) {
            properties.getStorage().setEnabled(false);
        }

        validarConfiguracion(properties);

        String baseUrl = normalizarBaseUrl(properties.getUrl());
        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl);

        if (properties.getStorage().isEnabled()) {
            builder.defaultHeader("apikey", properties.getServiceRoleKey());
            builder.defaultHeader("Authorization", "Bearer " + properties.getServiceRoleKey());
        }

        return builder.build();
    }

    private void validarConfiguracion(SupabaseProperties properties) {
        if (!properties.getStorage().isEnabled()) {
            return;
        }

        if (!StringUtils.hasText(properties.getUrl())) {
            throw new IllegalStateException("Falta configurar supabase.url");
        }

        if (!StringUtils.hasText(properties.getServiceRoleKey())) {
            throw new IllegalStateException("Falta configurar supabase.service-role-key");
        }

        if (!StringUtils.hasText(properties.getStorage().getBucket().getPacientes())) {
            throw new IllegalStateException("Falta configurar supabase.storage.bucket.pacientes");
        }

        if (!StringUtils.hasText(properties.getStorage().getBucket().getCirugias())) {
            throw new IllegalStateException("Falta configurar supabase.storage.bucket.cirugias");
        }

        if (!StringUtils.hasText(properties.getStorage().getBucket().getFarmacia())) {
            throw new IllegalStateException("Falta configurar supabase.storage.bucket.farmacia");
        }

        if (!StringUtils.hasText(properties.getStorage().getBucket().getSistema())) {
            throw new IllegalStateException("Falta configurar supabase.storage.bucket.sistema");
        }

        if (properties.getStorage().getMaxFileSizeBytes() <= 0) {
            throw new IllegalStateException("supabase.storage.max-file-size-bytes debe ser mayor que 0");
        }

        if (properties.getStorage().getSignedUrlDurationSeconds() <= 0) {
            throw new IllegalStateException("supabase.storage.signed-url-duration-seconds debe ser mayor que 0");
        }
    }

    private String normalizarBaseUrl(String url) {
        String limpia = StringUtils.hasText(url) ? url.trim() : "http://localhost";
        if (limpia.endsWith("/")) {
            limpia = limpia.substring(0, limpia.length() - 1);
        }
        return limpia;
    }
}
