package com.medident.medident.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String login(HttpServletRequest request,
                        @RequestParam(name = "msg", required = false) String msgParam,
                        Model model) {
        HttpSession session = request.getSession(true);

        if (StringUtils.hasText(msgParam)) {
            model.addAttribute("loginErrorMsg", msgParam);
            session.removeAttribute("LOGIN_ERROR_MSG");
            return "login";
        }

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
