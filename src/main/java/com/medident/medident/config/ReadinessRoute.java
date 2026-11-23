package com.medident.medident.config;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration(proxyBeanMethods = false)
public class ReadinessRoute {
    @Bean
    RouterFunction<ServerResponse> readiness(ApplicationAvailability availability) {
        return RouterFunctions.route().GET("/health/ready", request -> {
            HttpStatus status = availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC
                    ? HttpStatus.NO_CONTENT : HttpStatus.SERVICE_UNAVAILABLE;
            return ServerResponse.status(status).cacheControl(CacheControl.noStore()).build();
        }).build();
    }
}
