package com.medident.medident.config;

import com.medident.medident.services.TrafficMeasurements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private TrafficMeasurements trafficMeasurements;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(trafficMeasurements);
    }

    /**
     * Ruta base donde se guardan archivos subidos (imágenes, etc).
     * Puede ser relativa (ej: uploads) o absoluta (ej: C:/medident/uploads).
     */
    @Value("${medident.upload-dir:uploads}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(uploadPath);
        } catch (Exception e) {
            // Si falla, igual registramos el handler; solo dejamos evidencia en consola.
            System.err.println("[WebConfig] No se pudo crear el directorio de uploads: " + uploadPath);
            System.err.println("[WebConfig] Error: " + e.getMessage());
        }

        String location = uploadPath.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
    }
}
