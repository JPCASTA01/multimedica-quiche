package com.medident.medident.controllers;

import com.medident.medident.services.GmHabitacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/agenda-hospital")
public class AgendaHospitalController {

    private static final String VIEWS_BASE = "agenda-hospital";
    private static final String AGENDA_SESSION_KEY = "gm_agenda_items";

    private final GmHabitacionService habitacionService;

    public AgendaHospitalController(GmHabitacionService habitacionService) {
        this.habitacionService = habitacionService;
    }

    @GetMapping
    public String index(
            @RequestParam(value = "date", required = false) String date,
            HttpSession session,
            Model model
    ) {
        LocalDate d = safeDate(date);

        List<AgendaItem> all = getAgendaFromSession(session);
        all.sort(Comparator.comparing(AgendaHospitalController::inicioAsLdtSafe));

        List<AgendaItem> itemsDia = new ArrayList<>();
        for (AgendaItem it : all) {
            LocalDateTime ldt = inicioAsLdtSafe(it);
            if (ldt != null && Objects.equals(ldt.toLocalDate(), d)) itemsDia.add(it);
        }

        model.addAttribute("date", d.toString());
        model.addAttribute("items", all);
        model.addAttribute("itemsDia", itemsDia);

        // Usaremos esto después para “solo disponibles” si tu estado ya lo define;
        // por ahora se muestra toda la lista del módulo (sin romper nada).
        model.addAttribute("habitaciones", habitacionService.listar());

        return VIEWS_BASE + "/index";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "tipo", required = false) String tipo,
            @RequestParam(value = "inicio", required = false) String inicio,
            @RequestParam(value = "paciente", required = false) String paciente,
            @RequestParam(value = "diagnostico", required = false) String diagnostico,
            @RequestParam(value = "quirofano", required = false) String quirofano,
            @RequestParam(value = "habitacionId", required = false) String habitacionId,
            @RequestParam(value = "habitacionNombre", required = false) String habitacionNombre,
            @RequestParam(value = "cirujano", required = false) String cirujano,
            @RequestParam(value = "ayudante1", required = false) String ayudante1,
            @RequestParam(value = "ayudante2", required = false) String ayudante2,
            @RequestParam(value = "anestesiologo", required = false) String anestesiologo,
            @RequestParam(value = "enfermeria", required = false) String enfermeria,
            HttpSession session,
            RedirectAttributes ra
    ) {
        String dt = trimOrNull(inicio);
        if (dt == null) {
            ra.addFlashAttribute("error", "La fecha y hora es obligatoria.");
            return "redirect:/agenda-hospital";
        }

        // Validar formato datetime-local
        try {
            LocalDateTime.parse(dt, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Fecha/hora inválida.");
            return "redirect:/agenda-hospital";
        }

        List<AgendaItem> all = getAgendaFromSession(session);

        boolean isEdit = (trimOrNull(id) != null);
        if (!isEdit) {
            AgendaItem it = new AgendaItem();
            it.setId(UUID.randomUUID().toString());
            it.setTipo(normTipo(tipo));
            it.setInicio(dt);
            it.setPaciente(safe(paciente));
            it.setDiagnostico(safe(diagnostico));
            it.setQuirofano(safe(quirofano));
            it.setHabitacionId(trimOrNull(habitacionId));
            it.setHabitacionNombre(safe(habitacionNombre));
            it.setCirujano(safe(cirujano));
            it.setAyudante1(safe(ayudante1));
            it.setAyudante2(safe(ayudante2));
            it.setAnestesiologo(safe(anestesiologo));
            it.setEnfermeria(safe(enfermeria));
            all.add(it);
            ra.addFlashAttribute("success", "Evento agregado.");
        } else {
            boolean updated = false;
            for (AgendaItem it : all) {
                if (Objects.equals(it.getId(), id)) {
                    it.setTipo(normTipo(tipo));
                    it.setInicio(dt);
                    it.setPaciente(safe(paciente));
                    it.setDiagnostico(safe(diagnostico));
                    it.setQuirofano(safe(quirofano));
                    it.setHabitacionId(trimOrNull(habitacionId));
                    it.setHabitacionNombre(safe(habitacionNombre));
                    it.setCirujano(safe(cirujano));
                    it.setAyudante1(safe(ayudante1));
                    it.setAyudante2(safe(ayudante2));
                    it.setAnestesiologo(safe(anestesiologo));
                    it.setEnfermeria(safe(enfermeria));
                    updated = true;
                    break;
                }
            }
            if (updated) ra.addFlashAttribute("success", "Evento actualizado.");
            else ra.addFlashAttribute("error", "No se encontró el evento para editar.");
        }

        session.setAttribute(AGENDA_SESSION_KEY, all);

        LocalDate d = safeDate(dt.substring(0, 10));
        return "redirect:/agenda-hospital?date=" + d;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable String id, HttpSession session, RedirectAttributes ra) {
        List<AgendaItem> all = getAgendaFromSession(session);
        boolean removed = all.removeIf(x -> Objects.equals(x.getId(), id));
        session.setAttribute(AGENDA_SESSION_KEY, all);

        if (removed) ra.addFlashAttribute("success", "Evento eliminado.");
        else ra.addFlashAttribute("error", "No se encontró el evento.");

        return "redirect:/agenda-hospital";
    }

    // ===== Helpers sesión =====

    public static void addAgendaItemToSession(HttpSession session, AgendaItem item) {
        List<AgendaItem> all = getAgendaFromSession(session);
        all.add(item);
        session.setAttribute(AGENDA_SESSION_KEY, all);
    }

    @SuppressWarnings("unchecked")
    private static List<AgendaItem> getAgendaFromSession(HttpSession session) {
        Object obj = session.getAttribute(AGENDA_SESSION_KEY);
        if (obj instanceof List<?> list) {
            List<AgendaItem> out = new ArrayList<>();
            for (Object x : list) if (x instanceof AgendaItem ai) out.add(ai);
            return out;
        }
        return new ArrayList<>();
    }

    private static LocalDate safeDate(String date) {
        try {
            String s = trimOrNull(date);
            if (s == null) return LocalDate.now();
            return LocalDate.parse(s);
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }

    private static LocalDateTime inicioAsLdtSafe(AgendaItem it) {
        if (it == null) return null;
        try {
            String s = trimOrNull(it.getInicio());
            if (s == null) return null;
            return LocalDateTime.parse(s, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception ex) {
            return null;
        }
    }

    private static String normTipo(String t) {
        String x = safe(t).trim().toUpperCase(Locale.ROOT);
        if ("CONSULTA".equals(x)) return "CONSULTA";
        return "CIRUGIA";
    }

    private static String safe(String v) {
        return v == null ? "" : v.trim();
    }

    private static String trimOrNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }

    // ===== DTO =====
    public static class AgendaItem {
        private String id;
        private String tipo; // CIRUGIA / CONSULTA
        private String inicio; // ISO datetime-local yyyy-MM-ddTHH:mm

        private String paciente;
        private String diagnostico;
        private String quirofano;

        private String habitacionId;
        private String habitacionNombre;

        private String cirujano;
        private String ayudante1;
        private String ayudante2;
        private String anestesiologo;
        private String enfermeria;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }

        public String getInicio() { return inicio; }
        public void setInicio(String inicio) { this.inicio = inicio; }

        public String getPaciente() { return paciente; }
        public void setPaciente(String paciente) { this.paciente = paciente; }

        public String getDiagnostico() { return diagnostico; }
        public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }

        public String getQuirofano() { return quirofano; }
        public void setQuirofano(String quirofano) { this.quirofano = quirofano; }

        public String getHabitacionId() { return habitacionId; }
        public void setHabitacionId(String habitacionId) { this.habitacionId = habitacionId; }

        public String getHabitacionNombre() { return habitacionNombre; }
        public void setHabitacionNombre(String habitacionNombre) { this.habitacionNombre = habitacionNombre; }

        public String getCirujano() { return cirujano; }
        public void setCirujano(String cirujano) { this.cirujano = cirujano; }

        public String getAyudante1() { return ayudante1; }
        public void setAyudante1(String ayudante1) { this.ayudante1 = ayudante1; }

        public String getAyudante2() { return ayudante2; }
        public void setAyudante2(String ayudante2) { this.ayudante2 = ayudante2; }

        public String getAnestesiologo() { return anestesiologo; }
        public void setAnestesiologo(String anestesiologo) { this.anestesiologo = anestesiologo; }

        public String getEnfermeria() { return enfermeria; }
        public void setEnfermeria(String enfermeria) { this.enfermeria = enfermeria; }
    }
}