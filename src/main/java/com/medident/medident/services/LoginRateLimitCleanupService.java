package com.medident.medident.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LoginRateLimitCleanupService {

    private final LoginRateLimitService loginRateLimitService;
    private final int retentionDays;

    public LoginRateLimitCleanupService(
            LoginRateLimitService loginRateLimitService,
            @Value("${security.login-rate-limit.cleanup.retention-days:30}") int retentionDays
    ) {
        this.loginRateLimitService = loginRateLimitService;
        this.retentionDays = Math.max(1, retentionDays);
    }

    @Scheduled(cron = "${security.login-rate-limit.cleanup.cron:0 45 2 * * *}", zone = "America/Guatemala")
    public void limpiarRegistrosRateLimitAntiguos() {
        LocalDateTime fechaCorte = LocalDateTime.now().minusDays(retentionDays);
        loginRateLimitService.limpiarRegistrosObsoletos(fechaCorte);
    }
}
