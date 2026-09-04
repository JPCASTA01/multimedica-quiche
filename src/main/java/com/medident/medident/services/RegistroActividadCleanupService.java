package com.medident.medident.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class RegistroActividadCleanupService {

    private static final Logger log = LoggerFactory.getLogger(RegistroActividadCleanupService.class);
    private static final int DIAS_RETENCION = 15;

    private final RegistroActividadService registroActividadService;

    public RegistroActividadCleanupService(RegistroActividadService registroActividadService) {
        this.registroActividadService = registroActividadService;
    }

    @Scheduled(cron = "0 20 2 * * *", zone = "America/Guatemala")
    public void limpiarRegistrosAntiguos() {
        LocalDateTime limite = LocalDateTime.now().minusDays(DIAS_RETENCION);
        long eliminados = registroActividadService.eliminarRegistrosAnterioresA(limite);
        log.info("Limpieza de actividad completada: limite={}, eliminados={}", limite, eliminados);
    }
}
