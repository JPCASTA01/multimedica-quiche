package com.medident.medident.controllers;

import com.medident.medident.dto.CorreccionCuentaCerradaDtos.Detalle;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.MedicamentoDisponible;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.Resultado;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.Solicitud;
import com.medident.medident.services.CorreccionCuentaCerradaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cuentas-cerradas")
public class CorreccionCuentaCerradaController {
    private final CorreccionCuentaCerradaService service;

    public CorreccionCuentaCerradaController(CorreccionCuentaCerradaService service) {
        this.service = service;
    }

    @GetMapping("/farmacia/{ventaId}")
    public Detalle detalleFarmacia(@PathVariable Long ventaId, Authentication auth) {
        return service.detalleFarmacia(ventaId, username(auth));
    }

    @GetMapping("/farmacia/{ventaId}/medicamentos")
    public List<MedicamentoDisponible> buscarMedicamentosFarmacia(@PathVariable Long ventaId,
                                                                  @RequestParam String q, Authentication auth) {
        return service.buscarMedicamentosFarmacia(ventaId, q, username(auth));
    }

    @PostMapping("/farmacia/{ventaId}")
    public Resultado corregirFarmacia(@PathVariable Long ventaId, @RequestBody Solicitud solicitud, Authentication auth) {
        return service.corregirFarmacia(ventaId, solicitud, username(auth));
    }

    @GetMapping("/hospitalaria/{resumenUuid}")
    public Detalle detalleHospitalaria(@PathVariable String resumenUuid, Authentication auth) {
        return service.detalleHospitalario(resumenUuid, username(auth));
    }

    @PostMapping("/hospitalaria/{resumenUuid}")
    public Resultado corregirHospitalaria(@PathVariable String resumenUuid, @RequestBody Solicitud solicitud, Authentication auth) {
        return service.corregirHospitalaria(resumenUuid, solicitud, username(auth));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> conflicto(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalido(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    private String username(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new IllegalArgumentException("Usuario no autenticado.");
        }
        return auth.getName();
    }
}
