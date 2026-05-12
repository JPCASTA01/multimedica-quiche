package com.medident.medident.config;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public Object handleResponseStatusException(ResponseStatusException ex,
                                                HttpServletRequest request,
                                                RedirectAttributes ra) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() == null || ex.getReason().isBlank()
                ? "Error en la solicitud."
                : ex.getReason();
        return buildResponse(request, ra, status, message);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResourceFoundException(NoResourceFoundException ex,
                                                 HttpServletRequest request,
                                                 RedirectAttributes ra) {
        return buildResponse(request, ra, HttpStatus.NOT_FOUND, "Recurso no encontrado.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex,
                                     HttpServletRequest request,
                                     RedirectAttributes ra) {
        if (!isApiRequest(request)) {
            return "redirect:/acceso-denegado";
        }
        return buildResponse(request, ra, HttpStatus.FORBIDDEN, "Acceso denegado.");
    }

    @ExceptionHandler(RuntimeException.class)
    public Object handleRuntimeException(RuntimeException ex,
                                         HttpServletRequest request,
                                         RedirectAttributes ra) {
        HttpStatus status = resolveStatus(ex);
        if (status.is5xxServerError()) {
            log.error("RuntimeException no controlada en {} {}",
                    request.getMethod(), request.getRequestURI(), ex);
            return buildResponse(request, ra, HttpStatus.INTERNAL_SERVER_ERROR,
                    "Ocurrió un error interno inesperado.");
        }
        return buildResponse(request, ra, status, safeMessage(ex));
    }

    @ExceptionHandler(Exception.class)
    public Object handleException(Exception ex,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {
        log.error("Excepción no controlada en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return buildResponse(request, ra, HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno inesperado.");
    }

    private Object buildResponse(HttpServletRequest request,
                                 RedirectAttributes ra,
                                 HttpStatus status,
                                 String message) {
        if (isApiRequest(request)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", status.value());
            body.put("error", status.getReasonPhrase());
            body.put("message", message);
            body.put("path", request.getRequestURI());
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body);
        }

        if (status == HttpStatus.FORBIDDEN) {
            return "redirect:/acceso-denegado";
        }

        String back = safeBackPath(request);
        ra.addFlashAttribute("error", message);
        return "redirect:" + back;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null && uri.startsWith("/api/")) {
            return true;
        }
        String accept = request.getHeader("Accept");
        if (accept != null && accept.toLowerCase(Locale.ROOT).contains("application/json")) {
            return true;
        }
        String xrw = request.getHeader("X-Requested-With");
        return xrw != null && "XMLHttpRequest".equalsIgnoreCase(xrw);
    }

    private HttpStatus resolveStatus(RuntimeException ex) {
        String raw = ex.getMessage();
        String msg = raw == null ? "" : raw.toLowerCase(Locale.ROOT);

        if (msg.contains("no autenticado") || msg.contains("sesión inválida")) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (msg.contains("acceso denegado")
                || msg.contains("no pertenece")
                || msg.contains("sin clínica")
                || msg.contains("usuario sin clínica")
                || msg.contains("no permitido")) {
            return HttpStatus.FORBIDDEN;
        }
        if (msg.contains("no encontrado")) {
            return HttpStatus.NOT_FOUND;
        }
        if (msg.contains("inválido")
                || msg.contains("invalido")
                || msg.contains("obligatoria")
                || msg.contains("obligatorio")
                || msg.contains("vacio")
                || msg.contains("vacío")
                || msg.contains("insuficiente")
                || msg.contains("debe")) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String safeMessage(RuntimeException ex) {
        String msg = ex.getMessage();
        if (msg == null || msg.isBlank()) {
            return "Error en la solicitud.";
        }
        return msg;
    }

    private String safeBackPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank()) {
            return "/inicio";
        }
        try {
            java.net.URI uri = java.net.URI.create(referer);
            String path = uri.getPath();
            if (path == null || path.isBlank() || !path.startsWith("/")) {
                return "/inicio";
            }
            String query = uri.getRawQuery();
            return (query == null || query.isBlank()) ? path : (path + "?" + query);
        } catch (Exception ignored) {
            return "/inicio";
        }
    }
}
