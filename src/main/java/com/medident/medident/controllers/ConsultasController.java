package com.medident.medident.controllers;

import com.medident.medident.model.Cita;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/citas")
public class ConsultasController {

    private final CitaRepository citaRepository;
    private final UsuarioRepository usuarioRepository;

    public ConsultasController(CitaRepository citaRepository, UsuarioRepository usuarioRepository) {
        this.citaRepository = citaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/consultas")
    public String consultas(
            @RequestParam(required = false) String q,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        String query = safeTrim(q);

        // Más recientes primero
        List<Cita> citas = citaRepository.findByClinica_IdOrderByFechaHoraDesc(clinicaId);

        // Buscador por nombre del paciente
        if (!query.isBlank()) {
            String ql = query.toLowerCase(Locale.ROOT);
            citas = citas.stream()
                    .filter(c -> {
                        Paciente p = c.getPaciente();
                        if (p == null) return false;
                        String nombre = (safeTrim(p.getNombres()) + " " + safeTrim(p.getApellidos())).trim();
                        return nombre.toLowerCase(Locale.ROOT).contains(ql);
                    })
                    .collect(Collectors.toList());
        }

        List<ConsultaRow> rows = new ArrayList<>();
        for (Cita c : citas) {
            rows.add(toRow(c));
        }

        model.addAttribute("activeKey", "citas");
        model.addAttribute("q", query);
        model.addAttribute("rows", rows);

        // Botones canónicos
        model.addAttribute("backHref", "/citas/calendario?view=dia");
        model.addAttribute("nuevaConsultaHref", "/citas/nueva-consulta?returnTo=/citas/consultas");

        // Base real para ver paciente (PacienteController)
        model.addAttribute("pacienteAtencionBase", "/pacientes");

        return "citas/consultas";
    }

    public static class ConsultaRow {
        private Long citaId;

        private Long pacienteId;
        private String pacienteNombre;
        private Integer edad;
        private String telefono;

        private String motivo3;
        private String tipo; // PRIMERA / RE_CONSULTA

        private LocalDateTime fechaHora;

        public Long getCitaId() { return citaId; }
        public Long getPacienteId() { return pacienteId; }
        public String getPacienteNombre() { return pacienteNombre; }
        public Integer getEdad() { return edad; }
        public String getTelefono() { return telefono; }
        public String getMotivo3() { return motivo3; }
        public String getTipo() { return tipo; }
        public LocalDateTime getFechaHora() { return fechaHora; }
    }

    private ConsultaRow toRow(Cita c) {
        ConsultaRow r = new ConsultaRow();

        r.citaId = c.getId();
        r.fechaHora = c.getFechaHora();

        Paciente p = c.getPaciente();
        if (p != null) {
            r.pacienteId = p.getId();

            String nombre = (safeTrim(p.getNombres()) + " " + safeTrim(p.getApellidos())).trim();
            r.pacienteNombre = nombre.isBlank() ? "-" : nombre;

            Integer edad = null;
            try {
                edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
            } catch (Exception ignored) {}
            r.edad = edad;

            r.telefono = safeTrim(p.getTelefono());
        } else {
            r.pacienteNombre = "-";
        }

        // tipo desde el prefijo del motivo
        String motivoRaw = safeTrim(c.getMotivo());

        String tipo = "PRIMERA";
        String motivoSinPrefijo = motivoRaw;

        if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("PRIMERA_CONSULTA - ")) {
            tipo = "PRIMERA";
            motivoSinPrefijo = motivoRaw.substring("PRIMERA_CONSULTA - ".length()).trim();
        } else if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("RECONSULTA - ")) {
            tipo = "RE_CONSULTA";
            motivoSinPrefijo = motivoRaw.substring("RECONSULTA - ".length()).trim();
        }

        r.tipo = tipo;
        r.motivo3 = firstWords(motivoSinPrefijo, 3);

        return r;
    }

    private static String firstWords(String text, int maxWords) {
        String s = safeTrim(text);
        if (s.isBlank()) return "-";

        String[] parts = s.split("\\s+");
        int n = Math.min(parts.length, Math.max(1, maxWords));

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(parts[i]);
        }
        return out.toString().trim().isBlank() ? "-" : out.toString();
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
