package com.medident.medident.controllers;

import com.medident.medident.model.Proveedor;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.RegistroActividadService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProveedorController {

    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegistroActividadService registroActividadService;

    public ProveedorController(ProveedorRepository proveedorRepository,
                               UsuarioRepository usuarioRepository,
                               RegistroActividadService registroActividadService) {
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
        this.registroActividadService = registroActividadService;
    }

    @GetMapping("/proveedores")
    public String listarProveedores(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);
        model.addAttribute("proveedores", proveedorRepository.findAll());
        return "proveedores/lista";
    }

    @GetMapping("/proveedores/nuevo")
    public String mostrarFormularioNuevoProveedor(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);
        model.addAttribute("proveedor", new Proveedor());
        return "proveedores/nuevo";
    }

    @PostMapping("/proveedores")
    public String guardarProveedor(
            @RequestParam String nombre,
            @RequestParam String contacto,
            @RequestParam String telefono,
            @RequestParam String email,
            @RequestParam String direccion,
            @RequestParam String notas,
            Authentication auth
    ) {
        Usuario usuarioActual = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("Usuario actual no encontrado"));

        Proveedor proveedor = new Proveedor(
                nombre,
                contacto,
                telefono,
                email,
                direccion,
                notas,
                usuarioActual.getClinica()
        );

        proveedorRepository.save(proveedor);

        registroActividadService.registrar(
                usuarioActual,
                RegistroActividadService.MODULO_PROVEEDORES,
                RegistroActividadService.ACCION_CREAR,
                "PROVEEDOR",
                proveedor.getId(),
                "Se creó el proveedor: " + valorSeguro(proveedor.getNombre()),
                RegistroActividadService.RESULTADO_OK,
                null
        );

        return "redirect:/proveedores";
    }

    @GetMapping("/proveedores/{id}/editar")
    public String mostrarFormularioEditarProveedor(@PathVariable Long id,
                                                   Model model,
                                                   Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));

        model.addAttribute("proveedor", proveedor);
        return "proveedores/editar";
    }

    @PostMapping("/proveedores/{id}")
    public String actualizarProveedor(
            @PathVariable Long id,
            @RequestParam String nombre,
            @RequestParam String contacto,
            @RequestParam String telefono,
            @RequestParam String email,
            @RequestParam String direccion,
            @RequestParam String notas,
            Authentication authentication
    ) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));

        proveedor.setNombre(nombre);
        proveedor.setContacto(contacto);
        proveedor.setTelefono(telefono);
        proveedor.setEmail(email);
        proveedor.setDireccion(direccion);
        proveedor.setNotas(notas);

        proveedorRepository.save(proveedor);

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_PROVEEDORES,
                RegistroActividadService.ACCION_EDITAR,
                "PROVEEDOR",
                proveedor.getId(),
                "Se actualizó el proveedor: " + valorSeguro(proveedor.getNombre()),
                RegistroActividadService.RESULTADO_OK,
                null
        );

        return "redirect:/proveedores";
    }

    @PostMapping("/proveedores/{id}/eliminar")
    public String eliminarProveedor(@PathVariable Long id, Authentication authentication) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));

        String nombre = valorSeguro(proveedor.getNombre());

        proveedorRepository.deleteById(id);

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_PROVEEDORES,
                RegistroActividadService.ACCION_ELIMINAR,
                "PROVEEDOR",
                id,
                "Se eliminó el proveedor: " + nombre,
                RegistroActividadService.RESULTADO_OK,
                null
        );

        return "redirect:/proveedores";
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }

        usuarioRepository.findByUsername(authentication.getName())
                .ifPresent(usuario -> model.addAttribute("usuarioTopbar", usuario));
    }

    private Usuario obtenerUsuarioActual(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }
        return usuarioRepository.findByUsername(authentication.getName()).orElse(null);
    }

    private String valorSeguro(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : "—";
    }
}