package com.medident.medident.services;

import com.medident.medident.model.LoginRateLimit;
import com.medident.medident.repositories.LoginRateLimitRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ApiRateLimitCleanupService {

    private final LoginRateLimitRepository loginRateLimitRepository;
    private final int retentionDays;

    public ApiRateLimitCleanupService(
            LoginRateLimitRepository loginRateLimitRepository,
            @Value("${security.api-rate-limit.cleanup.retention-days:7}") int retentionDays
    ) {
        this.loginRateLimitRepository = loginRateLimitRepository;
        this.retentionDays = Math.max(1, retentionDays);
    }

    @Scheduled(cron = "${security.api-rate-limit.cleanup.cron:0 35 2 * * *}", zone = "America/Guatemala")
    @Transactional
    public void limpiarRegistrosApiAntiguos() {
        LocalDateTime fechaCorte = LocalDateTime.now().minusDays(retentionDays);
        loginRateLimitRepository.deleteByTipoAndUpdatedAtBefore(LoginRateLimit.TipoRegistro.API, fechaCorte);
    }
}
