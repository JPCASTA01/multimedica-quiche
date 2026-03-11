package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.repositories.ClinicaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/clinicas")
public class ClinicaController {

    private final ClinicaRepository clinicaRepository;

    public ClinicaController(ClinicaRepository clinicaRepository) {
        this.clinicaRepository = clinicaRepository;
    }

    // LISTA
    @GetMapping
    public String listar(Model model) {
        List<Clinica> clinicas = clinicaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre"));
        model.addAttribute("clinicas", clinicas);
        return "clinicas/lista";
    }

    // FORM NUEVA
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("clinica", new Clinica());
        return "clinicas/nueva";
    }

    // GUARDAR NUEVA
    @PostMapping
    public String guardarNueva(@ModelAttribute Clinica clinica, RedirectAttributes ra) {
        clinicaRepository.save(clinica);
        ra.addFlashAttribute("successMessage", "Clinica creada correctamente.");
        return "redirect:/clinicas";
    }

    // FORM EDITAR
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Clinica clinica = clinicaRepository.findById(id).orElse(null);
        if (clinica == null) {
            ra.addFlashAttribute("errorMessage", "Clinica no encontrada.");
            return "redirect:/clinicas";
        }
        model.addAttribute("clinica", clinica);
        return "clinicas/editar";
    }

    // GUARDAR EDICION
    @PostMapping("/{id}")
    public String guardarEdicion(@PathVariable Long id,
                                 @ModelAttribute Clinica clinicaForm,
                                 RedirectAttributes ra) {

        Clinica clinica = clinicaRepository.findById(id).orElse(null);
        if (clinica == null) {
            ra.addFlashAttribute("errorMessage", "Clinica no encontrada.");
            return "redirect:/clinicas";
        }

        // Copiamos campos (sin tocar ID)
        clinica.setNombre(clinicaForm.getNombre());
        clinica.setDireccion(clinicaForm.getDireccion());
        clinica.setTelefono(clinicaForm.getTelefono());

        clinicaRepository.save(clinica);
        ra.addFlashAttribute("successMessage", "Clinica actualizada correctamente.");
        return "redirect:/clinicas";
    }

    // ELIMINAR
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        if (!clinicaRepository.existsById(id)) {
            ra.addFlashAttribute("errorMessage", "Clinica no encontrada.");
            return "redirect:/clinicas";
        }
        clinicaRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Clinica eliminada correctamente.");
        return "redirect:/clinicas";
    }
}
