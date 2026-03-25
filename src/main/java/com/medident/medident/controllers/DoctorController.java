package com.medident.medident.controllers;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/doctores")
public class DoctorController {

    private final DoctorRepository doctorRepository;

    public DoctorController(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    // LISTA
    @GetMapping
    public String listar(@RequestParam(value = "buscar", required = false) String buscar,
                         Model model) {

        List<Doctor> doctores;
        if (buscar != null && !buscar.trim().isEmpty()) {
            doctores = doctorRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(buscar.trim());
        } else {
            doctores = doctorRepository.findAllByOrderByNombreAsc();
        }

        model.addAttribute("doctores", doctores);
        model.addAttribute("buscar", buscar == null ? "" : buscar);
        return "doctores/lista";
    }

    // FORM NUEVO
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Doctor doctor = new Doctor();
        doctor.setActivo(true);
        model.addAttribute("doctor", doctor);
        model.addAttribute("coloresAgenda", Doctor.ColorAgenda.values());
        return "doctores/nuevo";
    }

    // GUARDAR NUEVO
    @PostMapping
    public String guardarNuevo(@ModelAttribute Doctor doctor,
                               @RequestParam(value = "activo", required = false) String activo,
                               RedirectAttributes ra) {

        doctor.setActivo(activo != null);
        doctorRepository.save(doctor);
        ra.addFlashAttribute("successMessage", "Doctor creado correctamente.");
        return "redirect:/doctores";
    }

    // FORM EDITAR
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         RedirectAttributes ra) {

        Doctor doctor = doctorRepository.findById(id).orElse(null);
        if (doctor == null) {
            ra.addFlashAttribute("errorMessage", "Doctor no encontrado.");
            return "redirect:/doctores";
        }

        model.addAttribute("doctor", doctor);
        model.addAttribute("coloresAgenda", Doctor.ColorAgenda.values());
        return "doctores/editar";
    }

    // GUARDAR EDICION
    @PostMapping("/{id}")
    public String guardarEdicion(@PathVariable Long id,
                                 @ModelAttribute Doctor doctorForm,
                                 @RequestParam(value = "activo", required = false) String activo,
                                 RedirectAttributes ra) {

        Doctor doctor = doctorRepository.findById(id).orElse(null);
        if (doctor == null) {
            ra.addFlashAttribute("errorMessage", "Doctor no encontrado.");
            return "redirect:/doctores";
        }

        doctor.setNombre(doctorForm.getNombre());
        doctor.setTelefono(doctorForm.getTelefono());
        doctor.setCorreo(doctorForm.getCorreo());
        doctor.setEspecialidad(doctorForm.getEspecialidad());
        doctor.setColorAgenda(doctorForm.getColorAgenda());
        doctor.setActivo(activo != null);

        doctorRepository.save(doctor);
        ra.addFlashAttribute("successMessage", "Doctor actualizado correctamente.");
        return "redirect:/doctores";
    }

    // ELIMINAR
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        if (!doctorRepository.existsById(id)) {
            ra.addFlashAttribute("errorMessage", "Doctor no encontrado.");
            return "redirect:/doctores";
        }

        doctorRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Doctor eliminado correctamente.");
        return "redirect:/doctores";
    }
}