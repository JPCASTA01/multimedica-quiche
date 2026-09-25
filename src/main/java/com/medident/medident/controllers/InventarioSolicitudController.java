package com.medident.medident.controllers;

import com.medident.medident.model.Usuario;
import com.medident.medident.model.InventarioSolicitud.Tipo;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.*;

@Controller
@RequestMapping("/solicitudes-inventario/{scope}")
public class InventarioSolicitudController {
    private final InventarioSolicitudService service;
    private final InventarioHistorialService historial;
    private final UsuarioRepository usuarios;
    public InventarioSolicitudController(InventarioSolicitudService service, InventarioHistorialService historial, UsuarioRepository usuarios) {
        this.service = service; this.historial = historial; this.usuarios = usuarios;
    }
    private Usuario usuario(UserDetails details) {
        if (details == null) throw new AccessDeniedException("Sesión requerida.");
        return usuarios.findByUsername(details.getUsername()).orElseThrow(() -> new AccessDeniedException("Usuario no encontrado."));
    }
    @GetMapping
    public String lista(@PathVariable String scope, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "false") boolean nuevo,
            @RequestParam(defaultValue = "false") boolean devolucion, @AuthenticationPrincipal UserDetails details, Model model) {
        if (!"general".equals(scope)) {
            InventarioSolicitudAccess.validar(usuario(details), InventarioSolicitudAccess.destino(scope));
            return "redirect:/solicitudes-inventario/" + scope + "/historial?page=" + Math.max(1, page) + (nuevo ? "&nuevo=true" : "") + (devolucion ? "&devolucion=true" : "");
        }
        var datos = service.listar(usuario(details), scope, page);
        model.addAttribute("solicitudes", datos);
        model.addAttribute("scope", scope); model.addAttribute("nombreInventario", InventarioSolicitudAccess.nombre(scope));
        model.addAttribute("abrirNueva", nuevo && !scope.equals("general"));
        return "inventario-solicitudes/lista";
    }
    @GetMapping("/historial")
    public String historial(@PathVariable String scope, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "false") boolean nuevo,
            @RequestParam(defaultValue = "false") boolean devolucion,
            @AuthenticationPrincipal UserDetails details, Model model) {
        if ("general".equals(scope)) return "redirect:/medicamentos/interna/historial?page=" + Math.max(1, page);
        var datos = historial.listar(usuario(details), scope, page);
        model.addAttribute("historialEnvios", datos.getContent()); model.addAttribute("historialPage", datos);
        model.addAttribute("scope", scope); model.addAttribute("esAdmin", false);
        model.addAttribute("abrirNueva", nuevo && !devolucion);
        model.addAttribute("abrirDevolucion", devolucion);
        model.addAttribute("nombreInventario", InventarioSolicitudAccess.nombre(scope));
        return "medicamentos/interna-historial";
    }
    @GetMapping("/{id}") @ResponseBody
    public InventarioSolicitudService.Detalle detalle(@PathVariable String scope, @PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        return service.detalle(usuario(u), scope, id);
    }
    @GetMapping("/catalogo") @ResponseBody
    public List<InventarioSolicitudService.Opcion> catalogo(@PathVariable String scope, @RequestParam String q, @RequestParam(defaultValue = "NUEVO_REQUERIMIENTO") Tipo tipo, @AuthenticationPrincipal UserDetails u) {
        return service.catalogo(usuario(u), scope, q, tipo);
    }
    @GetMapping("/requerimientos/{id}") @ResponseBody
    public InventarioSolicitudService.Recibido recibido(@PathVariable String scope, @PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        return service.recibido(usuario(u), scope, id);
    }
    @GetMapping("/requerimientos/{id}/devoluciones") @ResponseBody
    public List<InventarioSolicitudService.Detalle> devoluciones(@PathVariable String scope, @PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        return service.devoluciones(usuario(u), scope, id);
    }
    @PostMapping @ResponseBody
    public Map<String, Object> crear(@PathVariable String scope, @RequestParam(required = false) Long requerimientoId,
            @RequestParam(required = false) Tipo tipo, @RequestParam(defaultValue = "") String personaRecibe, @RequestParam List<Long> medicamentoIds,
            @RequestParam List<Integer> cantidades, @RequestParam String idempotencyKey, @AuthenticationPrincipal UserDetails u) {
        return Map.of("id", service.crear(usuario(u), scope, requerimientoId, personaRecibe, medicamentoIds, cantidades, idempotencyKey, tipo));
    }
    @PostMapping("/{id}/aprobar") @ResponseBody
    public Map<String, Boolean> aprobar(@PathVariable String scope, @PathVariable Long id,
            @RequestParam List<Long> medicamentoIds, @RequestParam List<Integer> cantidades, @AuthenticationPrincipal UserDetails u) {
        if (!"general".equals(scope)) throw new AccessDeniedException("Solo Farmacia General puede aprobar.");
        service.aprobar(usuario(u), id, medicamentoIds, cantidades); return Map.of("ok", true);
    }
    @PostMapping("/{id}/ocultar") @ResponseBody
    public Map<String, Boolean> ocultar(@PathVariable String scope, @PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        service.ocultar(usuario(u), scope, id); return Map.of("ok", true);
    }
    @PostMapping("/{id}/rechazar") @ResponseBody
    public Map<String, Boolean> rechazar(@PathVariable String scope, @PathVariable Long id,
            @RequestParam(defaultValue = "") String motivo, @AuthenticationPrincipal UserDetails u) {
        if (!"general".equals(scope)) throw new AccessDeniedException("Solo Farmacia General puede rechazar.");
        service.rechazar(usuario(u), id, motivo); return Map.of("ok", true);
    }
    @ExceptionHandler(IllegalArgumentException.class) @ResponseBody
    public ResponseEntity<Map<String, String>> invalid(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
    @ExceptionHandler({DataIntegrityViolationException.class, org.springframework.dao.ConcurrencyFailureException.class})
    @ResponseBody
    public ResponseEntity<Map<String, String>> conflicto(Exception ex) {
        return ResponseEntity.status(409).body(Map.of("error", "El envío ya existe o fue actualizado por otra persona. Actualiza el listado antes de continuar."));
    }
}
