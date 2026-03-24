package com.medident.medident.controllers;

import com.medident.medident.model.Cita;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        String query = safeTrim(q);

        List<Cita> citas = citaRepository.findByClinica_IdOrderByFechaHoraDesc(clinicaId);

        List<ConsultaRow> rows = new ArrayList<>();
        Map<String, String> doctorOptionsMap = new LinkedHashMap<>();

        for (Cita c : citas) {
            if (fecha != null) {
                if (c.getFechaHora() == null || !fecha.equals(c.getFechaHora().toLocalDate())) {
                    continue;
                }
            }

            ConsultaRow row = toRow(c);
            rows.add(row);

            if (!row.getDoctorAsignadoNorm().isBlank()) {
                doctorOptionsMap.putIfAbsent(row.getDoctorAsignadoNorm(), row.getDoctorAsignado());
            }
            if (!row.getDoctorSuplenteNorm().isBlank()) {
                doctorOptionsMap.putIfAbsent(row.getDoctorSuplenteNorm(), row.getDoctorSuplente());
            }
        }

        List<DoctorOption> doctorOptions = new ArrayList<>();
        for (Map.Entry<String, String> e : doctorOptionsMap.entrySet()) {
            doctorOptions.add(new DoctorOption(e.getKey(), e.getValue()));
        }

        model.addAttribute("activeKey", "citas");
        model.addAttribute("q", query);
        model.addAttribute("fecha", fecha);
        model.addAttribute("rows", rows);
        model.addAttribute("doctorOptions", doctorOptions);

        model.addAttribute("backHref", "/citas/calendario?view=dia");
        model.addAttribute("nuevaConsultaHref", "/citas/nueva-consulta?returnTo=/citas/consultas");
        model.addAttribute("pacienteAtencionBase", "/pacientes");

        return "citas/consultas";
    }

    public static class DoctorOption {
        private final String key;
        private final String label;

        public DoctorOption(String key, String label) {
            this.key = key == null ? "" : key;
            this.label = label == null ? "" : label;
        }

        public String getKey() {
            return key;
        }

        public String getLabel() {
            return label;
        }
    }

    public static class ConsultaRow {
        private Long citaId;

        private Long pacienteId;
        private String pacienteNombre;
        private Integer edad;
        private String telefono;

        private String motivo3;
        private String tipo;

        private String doctorAsignado;
        private String doctorSuplente;
        private String doctorAsignadoNorm;
        private String doctorSuplenteNorm;

        private LocalDateTime fechaHora;

        public Long getCitaId() { return citaId; }
        public Long getPacienteId() { return pacienteId; }
        public String getPacienteNombre() { return pacienteNombre; }
        public Integer getEdad() { return edad; }
        public String getTelefono() { return telefono; }
        public String getMotivo3() { return motivo3; }
        public String getTipo() { return tipo; }
        public String getDoctorAsignado() { return doctorAsignado; }
        public String getDoctorSuplente() { return doctorSuplente; }
        public String getDoctorAsignadoNorm() { return doctorAsignadoNorm; }
        public String getDoctorSuplenteNorm() { return doctorSuplenteNorm; }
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
            r.telefono = "";
        }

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

        String doctorAsignado = normalizarNombreDoctor(
                safeTrim(c.getDoctorAsignado()).isBlank()
                        ? (c.getDoctor() != null ? c.getDoctor().getNombreCompleto() : "")
                        : c.getDoctorAsignado()
        );

        String doctorSuplente = normalizarNombreDoctor(c.getDoctorSuplente());

        r.doctorAsignado = doctorAsignado.isBlank() ? "-" : doctorAsignado;
        r.doctorSuplente = doctorSuplente;
        r.doctorAsignadoNorm = normalizarDoctorKey(doctorAsignado);
        r.doctorSuplenteNorm = normalizarDoctorKey(doctorSuplente);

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

    private static String normalizarNombreDoctor(String raw) {
        String s = safeTrim(raw);
        if (s.isBlank()) return "";

        s = s.replaceAll("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = s.replaceAll("\\s+", " ").trim();

        if (s.isBlank()) return "";

        String[] parts = s.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder out = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                out.append(part.substring(1));
            }
        }

        return out.isEmpty() ? "" : "Dr. " + out;
    }

    private static String normalizarDoctorKey(String raw) {
        String s = safeTrim(raw);
        if (s.isBlank()) return "";

        s = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        s = s.toLowerCase(Locale.ROOT);
        s = s.replaceAll("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = s.replaceAll("[^a-z0-9\\s]", " ");
        s = s.replaceAll("\\s+", " ").trim();

        return s;
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}