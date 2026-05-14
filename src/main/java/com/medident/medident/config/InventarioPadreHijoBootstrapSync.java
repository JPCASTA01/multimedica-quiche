package com.medident.medident.config;

import com.medident.medident.services.InventarioPadreHijoService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class InventarioPadreHijoBootstrapSync {

    private static final Logger log = LoggerFactory.getLogger(InventarioPadreHijoBootstrapSync.class);

    private final InventarioPadreHijoService inventarioPadreHijoService;

    public InventarioPadreHijoBootstrapSync(InventarioPadreHijoService inventarioPadreHijoService) {
        this.inventarioPadreHijoService = inventarioPadreHijoService;
    }

    @PostConstruct
    public void runOncePerDeployment() {
        try {
            int total = inventarioPadreHijoService.sincronizarFaltantesPadreHijos();
            log.info("Inventario padre-hijo sincronizado al arranque. Padres procesados={}", total);
        } catch (Exception ex) {
            log.error("No se pudo completar la sincronizacion inicial padre-hijo.", ex);
        }
    }
}
