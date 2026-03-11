package com.medident.medident.controllers;

import com.medident.medident.model.Proveedor;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProveedorController {

    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;

    public ProveedorController(ProveedorRepository proveedorRepository,
                               UsuarioRepository usuarioRepository) {
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // LISTA
    @GetMapping("/proveedores")
    public String listarProveedores(Model model) {
        model.addAttribute("proveedores", proveedorRepository.findAll());
        return "proveedores/lista";
    }

    // NUEVO
    @GetMapping("/proveedores/nuevo")
    public String mostrarFormularioNuevoProveedor(Model model) {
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

        return "redirect:/proveedores";
    }

    // EDITAR
    @GetMapping("/proveedores/{id}/editar")
    public String mostrarFormularioEditarProveedor(@PathVariable Long id, Model model) {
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
            @RequestParam String notas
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

        return "redirect:/proveedores";
    }

    // ELIMINAR
    @PostMapping("/proveedores/{id}/eliminar")
    public String eliminarProveedor(@PathVariable Long id) {
        proveedorRepository.deleteById(id);
        return "redirect:/proveedores";
    }
}
