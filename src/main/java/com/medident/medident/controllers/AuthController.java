package com.medident.medident.controllers;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String login(HttpSession session, Model model) {
        Object msg = session.getAttribute("LOGIN_ERROR_MSG");
        if (msg != null) {
            model.addAttribute("loginErrorMsg", String.valueOf(msg));
            session.removeAttribute("LOGIN_ERROR_MSG");
        }
        return "login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado(HttpSession session, Model model) {
        Object deniedPath = session.getAttribute("DENIED_PATH");
        if (deniedPath != null) {
            model.addAttribute("deniedPath", String.valueOf(deniedPath));
            session.removeAttribute("DENIED_PATH");
        }
        return "acceso-denegado";
    }
}