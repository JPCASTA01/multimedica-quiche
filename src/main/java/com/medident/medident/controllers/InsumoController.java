package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Insumo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
@RequestMapping("/medicamentos/insumos")
public class InsumoController {

    private static final int INVENTORY_PAGE_SIZE = 20;

    private final InsumoRepository insumoRepository;
    private final UsuarioRepository usuarioRepository;

    public InsumoController(InsumoRepository insumoRepository, UsuarioRepository usuarioRepository) {
        this.insumoRepository = insumoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =========================
    // LISTADO
    // =========================
    @GetMapping
    public String lista(@RequestParam(defaultValue = "1") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @RequestParam(value = "q", required = false) String q,
                        Model model,
                        @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        int currentPage = Math.max(1, page);
        int pageSize = INVENTORY_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<Insumo> insumosPage = q != null && !q.isBlank()
                ? insumoRepository.buscar(clinicaId, q.trim(), pageable)
                : insumoRepository.findByClinica_IdOrderByTituloAsc(clinicaId, pageable);

        if (currentPage > Math.max(1, insumosPage.getTotalPages())) {
            currentPage = Math.max(1, insumosPage.getTotalPages());
            Pageable lastPage = PageRequest.of(currentPage - 1, pageSize, pageable.getSort());
            insumosPage = q != null && !q.isBlank()
                    ? insumoRepository.buscar(clinicaId, q.trim(), lastPage)
                    : insumoRepository.findByClinica_IdOrderByTituloAsc(clinicaId, lastPage);
        }

        model.addAttribute("insumos", insumosPage.getContent());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, insumosPage.getTotalPages()));
        model.addAttribute("totalItems", insumosPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", querySuffix("q", q));
        return "medicamentos/insumos";
    }

    private String querySuffix(String nombre, String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return "&" + nombre + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    // =========================
    // CREAR / EDITAR
    // =========================
    @GetMapping("/nuevo")
    public String nuevo(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                        Model model) {
        model.addAttribute("insumo", new Insumo());
        model.addAttribute("modo", "nuevo");
        return "medicamentos/insumos-form";
    }

    @PostMapping
    public String crear(@ModelAttribute Insumo insumo,
                        @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Clinica c = u.getClinica();

        if (insumo.getCosto() == null) insumo.setCosto(BigDecimal.ZERO);

        insumo.setActivo(true);
        insumo.setClinica(c);

        insumoRepository.save(insumo);

        return "redirect:/medicamentos/insumos";
    }

    @GetMapping("/{id}/editar")
    public String editar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                         @PathVariable Long id,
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
    public String actualizar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                             @PathVariable Long id,
                             @ModelAttribute Insumo form,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        Insumo actual = insumoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));

        actual.setTitulo(form.getTitulo());
        actual.setDescripcion(form.getDescripcion());
        actual.setCosto(form.getCosto() != null ? form.getCosto() : BigDecimal.ZERO);
        actual.setActivo(form.isActivo());

        insumoRepository.save(actual);

        return navigation.redirect("/medicamentos/insumos", "q");
    }

    // =========================
    // ELIMINAR
    // =========================
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        Insumo insumo = insumoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));

        insumoRepository.delete(insumo);

        return "redirect:/medicamentos/insumos";
    }

    // =========================
    // PLANTILLA EXCEL
    // =========================
    @GetMapping("/plantilla")
    public ResponseEntity<byte[]> plantilla() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = wb.createSheet("insumos");

            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Titulo");
            header.createCell(1).setCellValue("Descripcion");
            header.createCell(2).setCellValue("Costo");

            Row example = sheet.createRow(1);
            example.createCell(0).setCellValue("Oxigeno");
            example.createCell(1).setCellValue("Uso por hora");
            example.createCell(2).setCellValue(50);

            wb.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=plantilla_insumos.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("Error generando plantilla");
        }
    }

    // =========================
    // EXPORTAR
    // =========================
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        List<Insumo> insumos = insumoRepository.findByClinica_IdOrderByTituloAsc(clinicaId);

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = wb.createSheet("insumos");

            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Titulo");
            header.createCell(1).setCellValue("Descripcion");
            header.createCell(2).setCellValue("Costo");
            header.createCell(3).setCellValue("Activo");

            int rowIdx = 1;

            for (Insumo i : insumos) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(i.getTitulo());
                row.createCell(1).setCellValue(i.getDescripcion());
                row.createCell(2).setCellValue(i.getCosto().doubleValue());
                row.createCell(3).setCellValue(i.isActivo() ? "SI" : "NO");
            }

            wb.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=insumos.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("Error exportando");
        }
    }

    // =========================
    // HELPERS
    // =========================
    private Usuario usuario(UserDetails ud) {
        return usuarioRepository.findByUsername(ud.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private Long clinicaId(Usuario u) {
        return u.getClinica().getId();
    }
}
