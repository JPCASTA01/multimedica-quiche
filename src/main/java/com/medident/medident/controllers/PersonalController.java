package com.medident.medident.controllers;

import com.medident.medident.model.Personal;
import com.medident.medident.repositories.PersonalRepository;
import com.medident.medident.services.PersonalImportService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/personal")
public class PersonalController {

    private final PersonalRepository personalRepository;
    private final PersonalImportService personalImportService;

    public PersonalController(PersonalRepository personalRepository,
                              PersonalImportService personalImportService) {
        this.personalRepository = personalRepository;
        this.personalImportService = personalImportService;
    }

    @GetMapping
    public String listar(@RequestParam(value = "buscar", required = false) String buscar,
                         Model model) {

        List<Personal> personal;
        if (buscar != null && !buscar.trim().isEmpty()) {
            personal = personalRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(buscar.trim());
        } else {
            personal = personalRepository.findAllByOrderByNombreAsc();
        }

        model.addAttribute("personal", personal);
        model.addAttribute("buscar", buscar == null ? "" : buscar);
        return "personal/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Personal personal = new Personal();
        personal.setActivo(true);
        personal.setSalarioMensual(BigDecimal.ZERO);
        personal.setSalarioPorTurno(BigDecimal.ZERO);
        model.addAttribute("personal", personal);
        return "personal/nuevo";
    }

    @PostMapping
    public String guardarNuevo(@ModelAttribute Personal personal,
                               @RequestParam(value = "activo", required = false) String activo,
                               Model model,
                               RedirectAttributes ra) {

        personal.setActivo(activo != null);

        String error = validarPersonal(personal, null);
        if (error != null) {
            model.addAttribute("personal", personal);
            model.addAttribute("errorMessage", error);
            return "personal/nuevo";
        }

        personalRepository.save(personal);
        ra.addFlashAttribute("successMessage", "Personal creado correctamente.");
        return "redirect:/personal";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         RedirectAttributes ra) {

        Personal personal = personalRepository.findById(id).orElse(null);
        if (personal == null) {
            ra.addFlashAttribute("errorMessage", "Registro de personal no encontrado.");
            return "redirect:/personal";
        }

        model.addAttribute("personal", personal);
        return "personal/editar";
    }

    @PostMapping("/{id}")
    public String guardarEdicion(@PathVariable Long id,
                                 @ModelAttribute Personal form,
                                 @RequestParam(value = "activo", required = false) String activo,
                                 Model model,
                                 RedirectAttributes ra) {

        Personal personal = personalRepository.findById(id).orElse(null);
        if (personal == null) {
            ra.addFlashAttribute("errorMessage", "Registro de personal no encontrado.");
            return "redirect:/personal";
        }

        form.setActivo(activo != null);

        String error = validarPersonal(form, id);
        if (error != null) {
            form.setId(id);
            model.addAttribute("personal", form);
            model.addAttribute("errorMessage", error);
            return "personal/editar";
        }

        personal.setNombre(form.getNombre());
        personal.setEdad(form.getEdad());
        personal.setFechaNacimiento(form.getFechaNacimiento());
        personal.setCorreo(form.getCorreo());
        personal.setPuesto(form.getPuesto());
        personal.setSalarioMensual(form.getSalarioMensual());
        personal.setSalarioPorTurno(form.getSalarioPorTurno());
        personal.setActivo(form.getActivo());

        personalRepository.save(personal);
        ra.addFlashAttribute("successMessage", "Personal actualizado correctamente.");
        return "redirect:/personal";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        if (!personalRepository.existsById(id)) {
            ra.addFlashAttribute("errorMessage", "Registro de personal no encontrado.");
            return "redirect:/personal";
        }

        personalRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Registro eliminado correctamente.");
        return "redirect:/personal";
    }

    @GetMapping("/template-excel")
    public void descargarPlantillaExcel(HttpServletResponse response) throws IOException {
        personalImportService.descargarPlantillaExcel(response);
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("file") MultipartFile file,
                                RedirectAttributes ra) {

        PersonalImportService.ImportacionResultado resultado;
        try {
            resultado = personalImportService.importarExcel(file);
        } catch (IOException ex) {
            ra.addFlashAttribute("errorMessage", "No se pudo leer el archivo Excel.");
            return "redirect:/personal";
        }

        if (resultado.tieneErrorGeneral()) {
            ra.addFlashAttribute("errorMessage", resultado.getErrorGeneral());
            return "redirect:/personal";
        }

        if (resultado.tieneCambios()) {
            ra.addFlashAttribute("successMessage", resultado.construirMensajeExito());
        }

        if (resultado.tieneErrores()) {
            ra.addFlashAttribute("errorMessage", resultado.construirMensajeErrores());
        }

        if (!resultado.tieneCambios() && !resultado.tieneErrores()) {
            ra.addFlashAttribute("errorMessage", "El archivo no contenia registros validos para importar.");
        }

        return "redirect:/personal";
    }

    private String validarPersonal(Personal personal, Long idActual) {
        if (personal == null) {
            return "No se recibio la informacion del personal.";
        }

        if (isBlank(personal.getNombre())) {
            return "El nombre es obligatorio.";
        }

        if (isBlank(personal.getCorreo())) {
            return "El correo es obligatorio.";
        }

        if (isBlank(personal.getPuesto())) {
            return "El puesto es obligatorio.";
        }

        if (idActual == null) {
            if (personalRepository.findFirstByCorreoIgnoreCase(personal.getCorreo()).isPresent()) {
                return "Ya existe un registro con ese correo electronico.";
            }
        } else if (personalRepository.existsByCorreoIgnoreCaseAndIdNot(personal.getCorreo(), idActual)) {
            return "Ya existe otro registro con ese correo electronico.";
        }

        if (personal.getSalarioMensual() != null && personal.getSalarioMensual().compareTo(BigDecimal.ZERO) < 0) {
            return "El salario mensual no puede ser negativo.";
        }

        if (personal.getSalarioPorTurno() != null && personal.getSalarioPorTurno().compareTo(BigDecimal.ZERO) < 0) {
            return "El salario por turno no puede ser negativo.";
        }

        return null;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
