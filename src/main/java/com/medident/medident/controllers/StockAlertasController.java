package com.medident.medident.controllers;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StockAlertasController {
    @GetMapping("/stock-alertas/panel")
    public String panel(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return "layout/stock-alertas :: panel";
    }
}
