package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Insumo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/medicamentos/insumos")
public class InsumoController {

    private final InsumoRepository insumoRepository;
    private final UsuarioRepository usuarioRepository;

    public InsumoController(InsumoRepository insumoRepository, UsuarioRepository usuarioRepository) {
        this.insumoRepository = insumoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String lista(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        List<Insumo> insumos = insumoRepository.findByClinica_IdOrderByTituloAsc(clinicaId);

        model.addAttribute("insumos", insumos);
        return "medicamentos/insumos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("insumo", new Insumo());
        model.addAttribute("modo", "nuevo");
        return "medicamentos/insumos-form";
    }

    @PostMapping
    public String crear(@ModelAttribute Insumo insumo,
                        @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Clinica c = u.getClinica();
        if (c == null || c.getId() == null) throw new RuntimeException("Usuario sin clínica.");

        // defaults / sanitización mínima
        if (insumo.getCosto() == null) insumo.setCosto(BigDecimal.ZERO);
        if (insumo.getTitulo() != null) insumo.setTitulo(insumo.getTitulo().trim());
        if (insumo.getDescripcion() != null) insumo.setDescripcion(insumo.getDescripcion().trim());

        // ✅ IMPORTANTE: para que aparezca en búsquedas que filtran por activo=true
        insumo.setActivo(true);

        insumo.setClinica(c);
        insumoRepository.save(insumo);

        return "redirect:/medicamentos/insumos";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         Model model,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        Insumo insumo = insumoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));

        model.addAttribute("insumo", insumo);
        model.addAttribute("modo", "editar");
        return "medicamentos/insumos-form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute Insumo form,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        Insumo actual = insumoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));

        actual.setTitulo(form.getTitulo() != null ? form.getTitulo().trim() : actual.getTitulo());
        actual.setDescripcion(form.getDescripcion() != null ? form.getDescripcion().trim() : null);
        actual.setCosto(form.getCosto() != null ? form.getCosto() : BigDecimal.ZERO);
        actual.setActivo(form.isActivo());

        insumoRepository.save(actual);
        return "redirect:/medicamentos/insumos";
    }

    private Usuario usuario(UserDetails ud) {
        if (ud == null || ud.getUsername() == null) throw new RuntimeException("No autenticado.");
        return usuarioRepository.findByUsername(ud.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private Long clinicaId(Usuario u) {
        if (u.getClinica() == null || u.getClinica().getId() == null) {
            throw new RuntimeException("Usuario sin clínica.");
        }
        return u.getClinica().getId();
    }
}
