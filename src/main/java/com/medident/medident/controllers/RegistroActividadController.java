package com.medident.medident.controllers;

import com.medident.medident.model.RegistroActividad;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.RegistroActividadService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/general/actividad")
public class RegistroActividadController {

    private final RegistroActividadService registroActividadService;
    private final UsuarioRepository usuarioRepository;

    public RegistroActividadController(RegistroActividadService registroActividadService,
                                       UsuarioRepository usuarioRepository) {
        this.registroActividadService = registroActividadService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Long usuarioId,
                         @RequestParam(required = false) String modulo,
                         @RequestParam(required = false) String accion,
                         @RequestParam(required = false) String texto,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Model model,
                         Authentication authentication) {

        List<RegistroActividad> registros = registroActividadService.buscar(
                usuarioId,
                modulo,
                accion,
                texto,
                desde,
                hasta
        );

        List<Usuario> usuarios = usuarioRepository.findAllOrderedForView();

        cargarUsuarioTopbar(model, authentication);

        model.addAttribute("registros", registros);
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("modulos", registroActividadService.modulosDisponibles());
        model.addAttribute("acciones", registroActividadService.accionesDisponibles());

        model.addAttribute("usuarioId", usuarioId);
        model.addAttribute("modulo", modulo);
        model.addAttribute("accion", accion);
        model.addAttribute("texto", texto);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);

        return "general/actividad";
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }

        usuarioRepository.findByUsername(authentication.getName())
                .ifPresent(usuario -> model.addAttribute("usuarioTopbar", usuario));
    }
}