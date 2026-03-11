package com.medident.medident.controllers;

import com.medident.medident.model.MetodoPagoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.model.VentaFarmacia;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.VentaFarmaciaRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/historial-financiero")
public class HistorialFinancieroController {

    private final UsuarioRepository usuarioRepository;
    private final VentaFarmaciaRepository ventaFarmaciaRepository;

    public HistorialFinancieroController(UsuarioRepository usuarioRepository,
                                         VentaFarmaciaRepository ventaFarmaciaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.ventaFarmaciaRepository = ventaFarmaciaRepository;
    }

    @GetMapping
    public String index() {
        return "historial-financiero/index";
    }

    @GetMapping("/farmacia")
    public String farmacia(@RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
                           @RequestParam(value = "desde", required = false) String desdeStr,
                           @RequestParam(value = "hasta", required = false) String hastaStr,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        LocalDate hoy = LocalDate.now();
        LocalDate desde;
        LocalDate hasta;

        if ("rango".equalsIgnoreCase(periodo)) {
            desde = parseDateOrDefault(desdeStr, hoy);
            hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }
        } else {
            // ✅ DIA: usar "desde" como el día seleccionado (para flechas)
            periodo = "dia";
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        LocalDateTime desdeDt = desde.atStartOfDay();
        LocalDateTime hastaDt = LocalDateTime.of(hasta, LocalTime.of(23, 59, 59, 999_999_999));

        List<VentaFarmacia> ventas = ventaFarmaciaRepository
                .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(clinicaId, desdeDt, hastaDt);

        BigDecimal totalVentas = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalTarjeta = BigDecimal.ZERO;
        BigDecimal totalTransferencia = BigDecimal.ZERO;

        if (ventas != null) {
            for (VentaFarmacia v : ventas) {
                if (v == null) continue;

                BigDecimal t = (v.getTotal() == null) ? BigDecimal.ZERO : v.getTotal();
                totalVentas = totalVentas.add(t);

                MetodoPagoFarmacia mp = v.getMetodoPago();
                if (mp == MetodoPagoFarmacia.EFECTIVO) totalEfectivo = totalEfectivo.add(t);
                else if (mp == MetodoPagoFarmacia.TARJETA) totalTarjeta = totalTarjeta.add(t);
                else if (mp == MetodoPagoFarmacia.TRANSFERENCIA) totalTransferencia = totalTransferencia.add(t);
            }
        }

        model.addAttribute("periodo", periodo.toLowerCase());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);

        model.addAttribute("ventas", ventas);
        model.addAttribute("totalVentas", totalVentas);
        model.addAttribute("totalEfectivo", totalEfectivo);
        model.addAttribute("totalTarjeta", totalTarjeta);
        model.addAttribute("totalTransferencia", totalTransferencia);

        return "historial-financiero/farmacia";
    }

    // ===== Helpers =====

    private Usuario usuario(UserDetails userDetails) {
        if (userDetails == null) throw new RuntimeException("Sesión inválida.");
        return usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private Long clinicaId(Usuario u) {
        if (u == null || u.getClinica() == null || u.getClinica().getId() == null) {
            throw new RuntimeException("Clínica no configurada.");
        }
        return u.getClinica().getId();
    }

    private LocalDate parseDateOrDefault(String value, LocalDate def) {
        try {
            if (value == null || value.trim().isEmpty()) return def;
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return def;
        }
    }
}
