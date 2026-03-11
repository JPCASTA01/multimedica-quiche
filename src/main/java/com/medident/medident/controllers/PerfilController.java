package com.medident.medident.controllers;

import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PerfilController {

    private final UsuarioRepository usuarioRepository;

    public PerfilController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/perfil")
    public String perfil(Authentication authentication, Model model) {
        if (authentication == null || authentication.getName() == null) {
            return "redirect:/login";
        }

        Usuario u = usuarioRepository.findByUsername(authentication.getName()).orElse(null);
        model.addAttribute("usuario", u);
        return "perfil";
    }
}