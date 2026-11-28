package com.medident.medident.controllers;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.services.DoctorImportService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/doctores")
public class DoctorController {

    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final DoctorImportService doctorImportService;

    public DoctorController(DoctorRepository doctorRepository,
                            PasswordEncoder passwordEncoder,
                            DoctorImportService doctorImportService) {
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
        this.doctorImportService = doctorImportService;
    }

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

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Doctor doctor = new Doctor();
        doctor.setActivo(true);
        doctor.setPinConfigurado(false);
        doctor.setRolMedico(Doctor.RolMedico.MEDICINA_INTERNA);

        prepararFormularioDoctor(model, doctor, null);
        return "doctores/nuevo";
    }

    @GetMapping("/nuevo-enfermero")
    public String nuevoEnfermero(Model model) {
        Doctor doctor = new Doctor();
        doctor.setEspecialidad("ENFERMERO");
        prepararFormularioDoctor(model, doctor, null);
        return "doctores/nuevo";
    }

    @PostMapping
    public String guardarNuevo(@ModelAttribute Doctor doctor,
                               @RequestParam(value = "activo", required = false) String activo,
                               @RequestParam(value = "especialidadCustom", required = false) String especialidadCustom,
                               @RequestParam(value = "pin", required = false) String pin,
                               @RequestParam(value = "confirmarPin", required = false) String confirmarPin,
                               Model model,
                               RedirectAttributes ra) {

        doctor.setActivo(activo != null);
        String especialidadCustomLimpia = limpiar(especialidadCustom);
        if ("ENFERMERO".equals(especialidadCustomLimpia) || "ENFERMERA".equals(especialidadCustomLimpia)) {
            doctor.setEspecialidad(especialidadCustomLimpia);
        }

        if (doctor.getRolMedico() == null && especialidadCustomLimpia.isBlank()) {
            prepararFormularioDoctor(model, doctor, especialidadCustomLimpia);
            model.addAttribute("errorMessage", "Debes seleccionar una especialidad o escribir una nueva.");
            return "doctores/nuevo";
        }

        String errorPin = validarPin(pin, confirmarPin, false);
        if (errorPin != null) {
            prepararFormularioDoctor(model, doctor, especialidadCustomLimpia);
            model.addAttribute("errorMessage", errorPin);
            return "doctores/nuevo";
        }

        if (pin != null && !pin.isBlank()) {
            doctor.setPinHash(passwordEncoder.encode(pin.trim()));
            doctor.setPinConfigurado(true);
        } else {
            doctor.setPinHash(null);
            doctor.setPinConfigurado(false);
        }

        aplicarEspecialidadSeleccionada(doctor, especialidadCustomLimpia, Doctor.RolMedico.MEDICINA_INTERNA);

        doctorRepository.save(doctor);
        ra.addFlashAttribute("successMessage", "Doctor creado correctamente.");
        return "redirect:/doctores";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         RedirectAttributes ra) {

        Doctor doctor = doctorRepository.findById(id).orElse(null);
        if (doctor == null) {
            ra.addFlashAttribute("errorMessage", "Doctor no encontrado.");
            return "redirect:/doctores";
        }

        prepararFormularioDoctor(model, doctor, null);
        return "doctores/editar";
    }

    @PostMapping("/{id}")
    public String guardarEdicion(@PathVariable Long id,
                                 @ModelAttribute Doctor doctorForm,
                                 @RequestParam(value = "activo", required = false) String activo,
                                 @RequestParam(value = "especialidadCustom", required = false) String especialidadCustom,
                                 @RequestParam(value = "pin", required = false) String pin,
                                 @RequestParam(value = "confirmarPin", required = false) String confirmarPin,
                                 Model model,
                                 RedirectAttributes ra) {

        Doctor doctor = doctorRepository.findById(id).orElse(null);
        if (doctor == null) {
            ra.addFlashAttribute("errorMessage", "Doctor no encontrado.");
            return "redirect:/doctores";
        }

        String especialidadCustomLimpia = limpiar(especialidadCustom);
        if ("ENFERMERO".equals(especialidadCustomLimpia) || "ENFERMERA".equals(especialidadCustomLimpia)) {
            doctorForm.setEspecialidad(especialidadCustomLimpia);
        }
        if (doctorForm.getRolMedico() == null && especialidadCustomLimpia.isBlank()) {
            doctorForm.setId(id);
            doctorForm.setPinHash(doctor.getPinHash());
            doctorForm.setPinConfigurado(doctor.getPinConfigurado());
            doctorForm.setFirmaPath(doctor.getFirmaPath());
            doctorForm.setSelloPath(doctor.getSelloPath());
            prepararFormularioDoctor(model, doctorForm, especialidadCustomLimpia);
            model.addAttribute("errorMessage", "Debes seleccionar una especialidad o escribir una nueva.");
            return "doctores/editar";
        }

        String errorPin = validarPin(pin, confirmarPin, true);
        if (errorPin != null) {
            doctorForm.setId(id);
            doctorForm.setPinHash(doctor.getPinHash());
            doctorForm.setPinConfigurado(doctor.getPinConfigurado());
            doctorForm.setFirmaPath(doctor.getFirmaPath());
            doctorForm.setSelloPath(doctor.getSelloPath());
            prepararFormularioDoctor(model, doctorForm, especialidadCustomLimpia);
            model.addAttribute("errorMessage", errorPin);
            return "doctores/editar";
        }

        doctor.setNombre(doctorForm.getNombre());
        doctor.setTelefono(doctorForm.getTelefono());
        doctor.setCorreo(doctorForm.getCorreo());
        doctor.setColegiado(doctorForm.getColegiado());
        doctor.setSubespecialidad(doctorForm.getSubespecialidad());
        doctor.setClinica(doctorForm.getClinica());
        doctor.setObservaciones(doctorForm.getObservaciones());
        doctor.setRolMedico(doctorForm.getRolMedico());
        aplicarEspecialidadSeleccionada(doctor, especialidadCustomLimpia, Doctor.RolMedico.MEDICINA_INTERNA);
        doctor.setActivo(activo != null);

        if (pin != null && !pin.isBlank()) {
            doctor.setPinHash(passwordEncoder.encode(pin.trim()));
            doctor.setPinConfigurado(true);
        }

        doctorRepository.save(doctor);
        ra.addFlashAttribute("successMessage", "Doctor actualizado correctamente.");
        return "redirect:/doctores";
    }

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

    @GetMapping("/template-excel")
    public void descargarPlantillaExcel(HttpServletResponse response) throws IOException {
        doctorImportService.descargarPlantillaExcel(response);
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("file") MultipartFile file,
                                RedirectAttributes ra) {

        DoctorImportService.ImportacionResultado resultado;
        try {
            resultado = doctorImportService.importarExcel(file);
        } catch (IOException ex) {
            ra.addFlashAttribute("errorMessage", "No se pudo leer el archivo Excel.");
            return "redirect:/doctores";
        }

        if (resultado.tieneErrorGeneral()) {
            ra.addFlashAttribute("errorMessage", resultado.getErrorGeneral());
            return "redirect:/doctores";
        }

        if (resultado.tieneCambios()) {
            ra.addFlashAttribute("successMessage", resultado.construirMensajeExito());
        }

        if (resultado.tieneErrores()) {
            ra.addFlashAttribute("errorMessage", resultado.construirMensajeErrores());
        }

        if (!resultado.tieneCambios() && !resultado.tieneErrores()) {
            ra.addFlashAttribute("errorMessage", "El archivo no contenía registros válidos para importar.");
        }

        return "redirect:/doctores";
    }

    private String validarPin(String pin, String confirmarPin, boolean permitirVacio) {
        String pinLimpio = pin == null ? "" : pin.trim();
        String confirmarLimpio = confirmarPin == null ? "" : confirmarPin.trim();

        if (permitirVacio && pinLimpio.isEmpty() && confirmarLimpio.isEmpty()) {
            return null;
        }

        if (!permitirVacio && pinLimpio.isEmpty() && confirmarLimpio.isEmpty()) {
            return null;
        }

        if (!esPinValido(pinLimpio)) {
            return "El PIN debe contener exactamente 4 dígitos.";
        }

        if (!pinLimpio.equals(confirmarLimpio)) {
            return "La confirmación del PIN no coincide.";
        }

        return null;
    }

    private boolean esPinValido(String pin) {
        return pin != null && pin.matches("\\d{4}");
    }

    private void prepararFormularioDoctor(Model model, Doctor doctor, String especialidadCustomInput) {
        model.addAttribute("doctor", doctor);
        model.addAttribute("esEnfermeria", doctor != null && doctor.isEnfermeria());
        model.addAttribute("rolesMedicos", Doctor.RolMedico.values());
        model.addAttribute("coloresAgenda", Doctor.ColorAgenda.values());
        String especialidadCustom = resolverEspecialidadCustom(doctor, especialidadCustomInput);
        model.addAttribute("especialidadCustom", especialidadCustom);
        model.addAttribute("usarEspecialidadCustom", !especialidadCustom.isBlank());
    }

    private String resolverEspecialidadCustom(Doctor doctor, String especialidadCustomInput) {
        String input = limpiar(especialidadCustomInput);
        if (!input.isBlank()) {
            return input;
        }
        if (doctor == null) {
            return "";
        }
        if (doctor.getRolMedico() != null) {
            return "";
        }
        return limpiar(doctor.getEspecialidadLabel());
    }

    private void aplicarEspecialidadSeleccionada(Doctor doctor,
                                                 String especialidadCustom,
                                                 Doctor.RolMedico rolPorDefecto) {
        String custom = limpiar(especialidadCustom);
        if (!custom.isBlank()) {
            Doctor.RolMedico rolDetectado = Doctor.RolMedico.fromInput(custom);
            if (rolDetectado != null) {
                doctor.setRolMedico(rolDetectado);
                doctor.setColorAgenda(Doctor.colorAgendaPorRol(rolDetectado));
            } else {
                doctor.setRolMedico(null);
                doctor.setEspecialidad(custom);
                doctor.setColorAgenda(Doctor.ColorAgenda.AZUL_OSCURO);
            }
            return;
        }

        if (doctor.getRolMedico() == null) {
            doctor.setRolMedico(rolPorDefecto);
        }
        doctor.setColorAgenda(Doctor.colorAgendaPorRol(doctor.getRolMedico()));
    }

    private String limpiar(String value) {
        return value == null ? "" : value.trim();
    }
}
