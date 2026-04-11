package com.medident.medident.services;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class RegistroActividadCleanupService {

    private static final int DIAS_RETENCION = 15;

    private final RegistroActividadService registroActividadService;

    public RegistroActividadCleanupService(RegistroActividadService registroActividadService) {
        this.registroActividadService = registroActividadService;
    }

    @Scheduled(cron = "0 20 2 * * *", zone = "America/Guatemala")
    public void limpiarRegistrosAntiguos() {
        LocalDateTime limite = LocalDateTime.now().minusDays(DIAS_RETENCION);
        registroActividadService.eliminarRegistrosAnterioresA(limite);
    }
}
