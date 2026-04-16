package com.medident.medident.controllers;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import com.medident.medident.services.ArchivoStorageService;
import com.medident.medident.services.GmHabitacionService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class CirugiasController {
    private static final int DEFAULT_PAGE_SIZE = 25;

    private static final DateTimeFormatter F_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter F_HORA  = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter F_EXPORT_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");

    private final CalProcedimientoRepository procedimientoRepository;
    private final CirugiaDocumentoRepository documentoRepository;
    private final CirugiaNotaEntryRepository notaEntryRepository;
    private final NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository;
    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;
    private final ArchivoStorageService archivoStorageService;

    public CirugiasController(
            CalProcedimientoRepository procedimientoRepository,
            CirugiaDocumentoRepository documentoRepository,
            CirugiaNotaEntryRepository notaEntryRepository,
            NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository,
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService,
            ArchivoStorageService archivoStorageService
    ) {
        this.procedimientoRepository = procedimientoRepository;
        this.documentoRepository = documentoRepository;
        this.notaEntryRepository = notaEntryRepository;
        this.notaOperatoriaCuentaRepository = notaOperatoriaCuentaRepository;
        this.usuarioRepository = usuarioRepository;
        this.gmHabitacionService = gmHabitacionService;
        this.archivoStorageService = archivoStorageService;
    }

    // ==========================
    // INDEX
    // ==========================
    @GetMapping("/cirugias")
    public String cirugias(Model model,
                           Principal principal,
                           @RequestParam(name = "paciente", required = false) String paciente,
                           @RequestParam(name = "dx", required = false) String dx,
                           @RequestParam(defaultValue = "1") int page,
                           @RequestParam(defaultValue = "25") int size) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.DESC, "fechaHora"));

        Page<CalProcedimiento> procedimientosPage = buscarCirugiasPaginadas(clinicaId, paciente, dx, pageable);
        List<CirugiaRow> rows = new ArrayList<>();
        for (CalProcedimiento p : procedimientosPage.getContent()) rows.add(toRow(p));

        model.addAttribute("rows", rows);
        model.addAttribute("activeKey", "citas");
        model.addAttribute("pacienteFiltro", safeTrim(paciente));
        model.addAttribute("dxFiltro", safeTrim(dx));
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, procedimientosPage.getTotalPages()));
        model.addAttribute("totalItems", procedimientosPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildCirugiasQuerySuffix(paciente, dx));

        model.addAttribute("backHref", "/citas/calendario?view=dia");
        model.addAttribute("nuevoHref", "/citas/nuevo-procedimiento?returnTo=/cirugias");

        model.addAttribute("fCirujano", unique(rows.stream().map(r -> r.cirujano).toList()));
        model.addAttribute("fPrimer", unique(rows.stream().map(r -> r.primerAyudante).toList()));
        model.addAttribute("fSegundo", unique(rows.stream().map(r -> r.segundoAyudante).toList()));
        model.addAttribute("fAnestesia", unique(rows.stream().map(r -> r.anestesiologo).toList()));
        model.addAttribute("fEnfermeria", unique(rows.stream().map(r -> r.enfermeria).toList()));
        model.addAttribute("fCirugia", unique(rows.stream().map(r -> r.tituloCirugia).toList()));

        return "cirugias/index";
    }

    private Page<CalProcedimiento> buscarCirugiasPaginadas(Long clinicaId,
                                                            String paciente,
                                                            String dx,
                                                            Pageable pageable) {
        Specification<CalProcedimiento> spec = (root, query, cb) -> cb.equal(root.get("clinica").get("id"), clinicaId);

        String pacienteFiltro = safeTrim(paciente);
        if (!pacienteFiltro.isBlank()) {
            String like = "%" + pacienteFiltro.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(cb.coalesce(root.get("pacienteNombreSnapshot"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("paciente").get("nombres"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("paciente").get("apellidos"), "")), like)
            ));
        }

        String dxFiltro = safeTrim(dx);
        if (!dxFiltro.isBlank()) {
            String like = "%" + dxFiltro.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("tituloCirugiaSnapshot"), "")), like));
        }

        return procedimientoRepository.findAll(spec, pageable);
    }

    private String buildCirugiasQuerySuffix(String paciente, String dx) {
        StringBuilder out = new StringBuilder();
        appendQueryParam(out, "paciente", safeTrim(paciente));
        appendQueryParam(out, "dx", safeTrim(dx));
        return out.toString();
    }

    private void appendQueryParam(StringBuilder out, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        out.append("&")
                .append(key)
                .append("=")
                .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    // ==========================
    // EXPORT EXCEL
    // ==========================
    @GetMapping("/cirugias/export.xlsx")
    public ResponseEntity<byte[]> exportExcel(
            Principal principal,
            @RequestParam(name = "paciente", required = false) String paciente,
            @RequestParam(name = "dx", required = false) String dx
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        List<CalProcedimiento> procedimientos = procedimientoRepository.findByClinica_IdOrderByFechaHoraDesc(clinicaId);

        List<CirugiaRow> rows = new ArrayList<>();
        for (CalProcedimiento p : procedimientos) rows.add(toRow(p));

        final String pNeedle = norm(paciente);
        final String dxNeedle = norm(dx);

        List<CirugiaRow> filtered = rows.stream()
                .filter(r -> (pNeedle.isEmpty() || norm(r.paciente).contains(pNeedle)) &&
                        (dxNeedle.isEmpty() || norm(r.tituloCirugia).contains(dxNeedle)))
                .toList();

        byte[] bytes = buildExcel(filtered, usuario);

        String filename = "cirugias_" + LocalDateTime.now().format(F_EXPORT_TS) + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    private byte[] buildExcel(List<CirugiaRow> rows, Usuario usuario) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = wb.createSheet("Cirugías");

            // ✅ POI Font (para no chocar con iText Font)
            org.apache.poi.ss.usermodel.Font titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);

            CellStyle titleStyle = wb.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.LEFT);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            org.apache.poi.ss.usermodel.Font subFont = wb.createFont();
            subFont.setFontHeightInPoints((short) 11);

            CellStyle subStyle = wb.createCellStyle();
            subStyle.setFont(subFont);
            subStyle.setAlignment(HorizontalAlignment.LEFT);
            subStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            org.apache.poi.ss.usermodel.Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 11);

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle cellStyle = wb.createCellStyle();
            cellStyle.setBorderTop(BorderStyle.THIN);
            cellStyle.setBorderBottom(BorderStyle.THIN);
            cellStyle.setBorderLeft(BorderStyle.THIN);
            cellStyle.setBorderRight(BorderStyle.THIN);
            cellStyle.setVerticalAlignment(VerticalAlignment.TOP);
            cellStyle.setWrapText(true);

            int rowIdx = 0;

            org.apache.poi.ss.usermodel.Row poiR0 = sheet.createRow(rowIdx++);
            poiR0.setHeightInPoints(26);
            Cell c0 = poiR0.createCell(0);
            c0.setCellValue("MEDIDENT · Historial de Cirugías");
            c0.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));

            org.apache.poi.ss.usermodel.Row poiR1 = sheet.createRow(rowIdx++);
            Cell c1 = poiR1.createCell(0);
            String clinica = (usuario.getClinica() != null) ? String.valueOf(usuario.getClinica().getNombre()) : "Clínica";
            c1.setCellValue("Clínica: " + clinica + " · Exportado: " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            c1.setCellStyle(subStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 10));

            rowIdx++;

            String[] headers = new String[]{
                    "Fecha", "Hora", "Paciente", "Diagnóstico / Procedimiento", "Quirófano",
                    "Cirujano", "1er Ayudante", "2do Ayudante", "Anestesiólogo", "Enfermería", "ID"
            };

            org.apache.poi.ss.usermodel.Row h = sheet.createRow(rowIdx++);
            h.setHeightInPoints(20);
            for (int i = 0; i < headers.length; i++) {
                Cell hc = h.createCell(i);
                hc.setCellValue(headers[i]);
                hc.setCellStyle(headerStyle);
            }

            for (CirugiaRow rr : rows) {
                org.apache.poi.ss.usermodel.Row x = sheet.createRow(rowIdx++);
                writeCell(x, 0, rr.fechaStr, cellStyle);
                writeCell(x, 1, rr.horaStr, cellStyle);
                writeCell(x, 2, rr.paciente, cellStyle);
                writeCell(x, 3, rr.tituloCirugia, cellStyle);
                writeCell(x, 4, rr.quirofano, cellStyle);
                writeCell(x, 5, rr.cirujano, cellStyle);
                writeCell(x, 6, rr.primerAyudante, cellStyle);
                writeCell(x, 7, rr.segundoAyudante, cellStyle);
                writeCell(x, 8, rr.anestesiologo, cellStyle);
                writeCell(x, 9, rr.enfermeria, cellStyle);
                writeCell(x, 10, rr.id != null ? String.valueOf(rr.id) : "-", cellStyle);
            }

            sheet.createFreezePane(0, 4);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                int w = sheet.getColumnWidth(i);
                int max = 12000;
                if (w > max) sheet.setColumnWidth(i, max);
            }

            wb.write(out);
            return out.toByteArray();

        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static void writeCell(org.apache.poi.ss.usermodel.Row row, int col, String value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(value == null ? "-" : value);
        c.setCellStyle(style);
    }

    // ==========================
    // VER CIRUGÍA
    // ==========================
    @GetMapping("/cirugias/{id}/notas")
    public String resolverNotas(@PathVariable Long id, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        if (p.getNotaOperatoriaCuentaId() != null) {
            Optional<NotaOperatoriaCuenta> cuentaOpt = notaOperatoriaCuentaRepository.findByIdAndClinica_Id(p.getNotaOperatoriaCuentaId(), clinicaId);
            if (cuentaOpt.isPresent() && !cuentaOpt.get().isFinalizada()) {
                return "redirect:/gastos-medicos/habitaciones/notas-cuenta/" + cuentaOpt.get().getId();
            }
        }

        return "redirect:/cirugias/" + id;
    }

    @GetMapping("/cirugias/{id}")
    public String verCirugia(@PathVariable Long id, Model model, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        List<CirugiaDocumento> docs = documentoRepository
                .findByProcedimiento_IdAndProcedimiento_Clinica_IdOrderByUploadedAtDesc(id, clinicaId);

        // Listas de entradas guardadas (para los selects)
        model.addAttribute("entriesPro",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.PROCEDIMIENTO));
        model.addAttribute("entriesHal",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.HALLAZGOS));
        model.addAttribute("entriesCom",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.COMPLICACIONES));
        model.addAttribute("entriesEvo",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.EVOLUCION));

        // Valores actuales persistidos
        model.addAttribute("dxPreOp", asStr(p.getDxPreOp()));
        model.addAttribute("dxPostOp", asStr(p.getDxPostOp()));
        model.addAttribute("posicionPaciente", asStr(p.getPosicionPaciente()));
        model.addAttribute("incisionCirugia", asStr(p.getIncisionCirugia()));

        // ✅ IMPORTANTE: al abrir "Ver", las notas actuales deben iniciar con lo persistido
        model.addAttribute("notaProcedimiento", asStr(p.getNotaProcedimiento()));
        model.addAttribute("notaHallazgos", asStr(p.getNotaHallazgos()));
        model.addAttribute("notaComplicaciones", asStr(p.getNotaComplicaciones()));
        model.addAttribute("notaEvolucion", asStr(p.getNotaEvolucion()));

        // ✅ También arrancamos “sin selección” explícita
        model.addAttribute("selectedProId", null);
        model.addAttribute("selectedHalId", null);
        model.addAttribute("selectedComId", null);
        model.addAttribute("selectedEvoId", null);

        model.addAttribute("activeKey", "citas");
        model.addAttribute("cirugia", p);
        model.addAttribute("docs", docs);

        return "cirugias/ver";
    }

    // ==========================
    // CARGAR UNA ENTRADA (JSON)
    // ==========================
    @GetMapping("/cirugias/notas/entry/{entryId}")
    @ResponseBody
    public Map<String, Object> getEntry(@PathVariable Long entryId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CirugiaNotaEntry e = notaEntryRepository.findByIdAndProcedimiento_Clinica_Id(entryId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada"));

        return Map.of(
                "id", e.getId(),
                "campo", e.getCampo().name(),
                "titulo", e.getTitulo(),
                "contenido", e.getContenido() == null ? "" : e.getContenido()
        );
    }

    // ==========================
    // CREAR NUEVA ENTRADA (JSON)
    // ==========================
    @PostMapping("/cirugias/{id}/notas/entry/create")
    @ResponseBody
    public Map<String, Object> createEntry(@PathVariable Long id,
                                           @RequestBody Map<String, String> payload,
                                           Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        CirugiaNotaEntry.Campo campo = CirugiaNotaEntry.Campo.from(payload.get("campo"));
        if (campo == null) throw new RuntimeException("Campo inválido");

        String titulo = (payload.getOrDefault("titulo", "")).trim();
        if (titulo.isBlank()) titulo = "Sin título";

        String contenido = payload.getOrDefault("contenido", "");

        CirugiaNotaEntry e = new CirugiaNotaEntry();
        e.setProcedimiento(p);
        e.setCampo(campo);
        e.setTitulo(titulo);
        e.setContenido(contenido);
        e.setCreatedAt(LocalDateTime.now());
        e.setUpdatedAt(LocalDateTime.now());
        e.setCreatedBy(usuario.getUsername());

        notaEntryRepository.save(e);

        return Map.of("status", "ok", "id", e.getId());
    }

    // ==========================
    // ELIMINAR ENTRADA
    // ==========================
    @Transactional
    @PostMapping("/cirugias/notas/entry/{entryId}/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteEntry(@PathVariable Long entryId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CirugiaNotaEntry e = notaEntryRepository.findByIdAndProcedimiento_Clinica_Id(entryId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada"));

        notaEntryRepository.deleteById(e.getId());
        notaEntryRepository.flush();

        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "deletedId", entryId
        ));
    }

    // ==========================
    // AUTOSAVE NOTAS (JSON)
    // ==========================
    @PostMapping("/cirugias/{id}/notas/autosave")
    @ResponseBody
    public Map<String, Object> autosaveNotas(@PathVariable Long id,
                                             @RequestBody Map<String, Object> payload,
                                             Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        String dxPreOp = asStr(payload.get("dxPreOp")).trim();
        String dxPostOp = asStr(payload.get("dxPostOp")).trim();
        String posicionPaciente = asStr(payload.get("posicionPaciente")).trim();
        String incisionCirugia = asStr(payload.get("incisionCirugia")).trim();

        String pro = asStr(payload.get("notaProcedimiento"));
        String hal = asStr(payload.get("notaHallazgos"));
        String com = asStr(payload.get("notaComplicaciones"));
        String evo = asStr(payload.get("notaEvolucion"));

        p.setDxPreOp(dxPreOp);
        p.setDxPostOp(dxPostOp);
        p.setPosicionPaciente(posicionPaciente);
        p.setIncisionCirugia(incisionCirugia);

        p.setNotaProcedimiento(pro);
        p.setNotaHallazgos(hal);
        p.setNotaComplicaciones(com);
        p.setNotaEvolucion(evo);

        procedimientoRepository.save(p);

        updateEntryIfPresent(payload.get("entryProId"), clinicaId, pro);
        updateEntryIfPresent(payload.get("entryHalId"), clinicaId, hal);
        updateEntryIfPresent(payload.get("entryComId"), clinicaId, com);
        updateEntryIfPresent(payload.get("entryEvoId"), clinicaId, evo);

        return Map.of("status", "ok", "savedAt", LocalDateTime.now().toString());
    }

    private void updateEntryIfPresent(Object entryIdObj, Long clinicaId, String contenido) {
        Long entryId = asLong(entryIdObj);
        if (entryId == null) return;

        CirugiaNotaEntry e = notaEntryRepository.findByIdAndProcedimiento_Clinica_Id(entryId, clinicaId)
                .orElse(null);
        if (e == null) return;

        e.setContenido(contenido);
        e.setUpdatedAt(LocalDateTime.now());
        notaEntryRepository.save(e);
    }

    private static String asStr(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private static Long asLong(Object v) {
        if (v == null) return null;
        try { return Long.parseLong(String.valueOf(v)); }
        catch (Exception e) { return null; }
    }

    // ==========================
    // PDF: CIRUGÍA ACTUAL
    // ==========================
    @GetMapping("/cirugias/{id}/pdf")
    public ResponseEntity<byte[]> pdfCirugia(@PathVariable Long id, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        List<CirugiaNotaEntry> evo = notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.EVOLUCION);
        List<CirugiaNotaEntry> hal = notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.HALLAZGOS);
        List<CirugiaNotaEntry> pro = notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.PROCEDIMIENTO);
        List<CirugiaNotaEntry> com = notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.COMPLICACIONES);

        byte[] pdf = buildPdf(p, usuario, evo, hal, pro, com);

        String filename = "cirugia_" + id + "_" + LocalDateTime.now().format(F_EXPORT_TS) + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private byte[] buildPdf(CalProcedimiento p,
                            Usuario usuario,
                            List<CirugiaNotaEntry> evo,
                            List<CirugiaNotaEntry> hal,
                            List<CirugiaNotaEntry> pro,
                            List<CirugiaNotaEntry> com) {

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Document doc = new Document(PageSize.LETTER, 42, 42, 42, 42);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font fTitle = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font fH = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD);
            Font fN = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
            Font fB = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);

            String clinica = (usuario.getClinica() != null && usuario.getClinica().getNombre() != null)
                    ? usuario.getClinica().getNombre()
                    : "Clínica";

            Paragraph title = new Paragraph("MEDIDENT · Nota operatoria", fTitle);
            title.setSpacingAfter(10);
            doc.add(title);

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(12);
            meta.setWidths(new float[]{1f, 2f});

            meta.addCell(metaCell("Clínica:", fH));
            meta.addCell(metaCell(clinica, fN));

            meta.addCell(metaCell("Procedimiento:", fH));
            meta.addCell(metaCell(nz2(p.getTituloCirugiaSnapshot(), "Procedimiento"), fN));

            String paciente = nz2(p.getPacienteNombreSnapshot(), "(Sin nombre)");
            if (p.getPacienteEdadSnapshot() != null) paciente += " · " + p.getPacienteEdadSnapshot() + "a";

            meta.addCell(metaCell("Paciente:", fH));
            meta.addCell(metaCell(paciente, fN));

            meta.addCell(metaCell("Quirófano:", fH));
            meta.addCell(metaCell(nz2(p.getQuirofano(), "-"), fN));

            String fecha = (p.getFechaHora() != null)
                    ? p.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "-";

            meta.addCell(metaCell("Fecha/Hora:", fH));
            meta.addCell(metaCell(fecha, fN));

            if (!asStr(p.getDxPreOp()).trim().isBlank()) {
                meta.addCell(metaCell("Dx Pre-Op:", fH));
                meta.addCell(metaCell(asStr(p.getDxPreOp()).trim(), fN));
            }

            if (!asStr(p.getDxPostOp()).trim().isBlank()) {
                meta.addCell(metaCell("Dx Post-Op:", fH));
                meta.addCell(metaCell(asStr(p.getDxPostOp()).trim(), fN));
            }

            if (!asStr(p.getPosicionPaciente()).trim().isBlank()) {
                meta.addCell(metaCell("Posición del paciente:", fH));
                meta.addCell(metaCell(asStr(p.getPosicionPaciente()).trim(), fN));
            }

            if (!asStr(p.getIncisionCirugia()).trim().isBlank()) {
                meta.addCell(metaCell("Incisión de la cirugía:", fH));
                meta.addCell(metaCell(asStr(p.getIncisionCirugia()).trim(), fN));
            }

            doc.add(meta);

            addDraftIfAny(doc, "Borrador actual (Procedimiento realizado)", p.getNotaProcedimiento(), fH, fN);
            addDraftIfAny(doc, "Borrador actual (Hallazgos)", p.getNotaHallazgos(), fH, fN);
            addDraftIfAny(doc, "Borrador actual (Complicaciones)", p.getNotaComplicaciones(), fH, fN);
            addDraftIfAny(doc, "Borrador actual (Evolución)", p.getNotaEvolucion(), fH, fN);

            addSection(doc, "Procedimiento realizado (Entradas)", pro, fH, fB, fN);
            addSection(doc, "Hallazgos (Entradas)", hal, fH, fB, fN);
            addSection(doc, "Complicaciones (Entradas)", com, fH, fB, fN);
            addSection(doc, "Evolución (Entradas)", evo, fH, fB, fN);

            doc.close();
            return out.toByteArray();

        } catch (Exception e) {
            return new byte[0];
        }
    }

    private void addDraftIfAny(Document doc, String title, String text, Font fH, Font fN) throws DocumentException {
        String t = (text == null) ? "" : text.trim();
        if (t.isBlank()) return;

        Paragraph h = new Paragraph(title, fH);
        h.setSpacingBefore(6);
        h.setSpacingAfter(4);
        doc.add(h);

        Paragraph p = new Paragraph(t, fN);
        p.setSpacingAfter(8);
        doc.add(p);
    }

    private void addSection(Document doc, String title, List<CirugiaNotaEntry> entries, Font fH, Font fB, Font fN) throws DocumentException {
        Paragraph h = new Paragraph(title, fH);
        h.setSpacingBefore(10);
        h.setSpacingAfter(6);
        doc.add(h);

        if (entries == null || entries.isEmpty()) {
            Paragraph p = new Paragraph("(Sin entradas)", fN);
            p.setSpacingAfter(6);
            doc.add(p);
            return;
        }

        List<CirugiaNotaEntry> ordered = new ArrayList<>(entries);
        ordered.sort(Comparator.comparing(
                e -> (e.getCreatedAt() != null ? e.getCreatedAt() : e.getUpdatedAt()),
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        for (CirugiaNotaEntry e : ordered) {
            String titulo = nz2(e.getTitulo(), "Sin título");
            Paragraph pt = new Paragraph("• " + titulo, fB);
            pt.setSpacingAfter(2);
            doc.add(pt);

            String body = nz2(e.getContenido(), "");
            Paragraph pb = new Paragraph(body, fN);
            pb.setSpacingAfter(8);
            doc.add(pb);
        }
    }

    private PdfPCell metaCell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(4);
        return c;
    }

    private String nz2(String s, String def) {
        if (s == null) return def;
        String t = s.trim();
        return t.isBlank() ? def : t;
    }

    // ==========================
    // DOCUMENTOS: UPLOAD / DOWNLOAD / DELETE
    // ==========================
    @PostMapping("/cirugias/{id}/docs/upload")
    public String uploadDoc(@PathVariable Long id,
                            @RequestParam("tipo") String tipo,
                            @RequestParam("file") MultipartFile file,
                            Principal principal) throws IOException {

        if (file == null || file.isEmpty()) return "redirect:/cirugias/" + id;

        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugía no encontrada"));

        archivoStorageService.guardarDocumentoCirugia(
                p,
                tipo,
                file,
                usuario.getUsername()
        );

        return "redirect:/cirugias/" + id;
    }

    @GetMapping("/cirugias/docs/{docId}/download")
    public ResponseEntity<ByteArrayResource> downloadDoc(@PathVariable Long docId, Principal principal) throws IOException {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CirugiaDocumento doc = documentoRepository.findByIdAndProcedimiento_Clinica_Id(docId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        byte[] bytes = archivoStorageService.descargarDocumentoCirugia(doc);

        String downloadName = (doc.getNombreOriginal() != null && !doc.getNombreOriginal().isBlank())
                ? doc.getNombreOriginal()
                : "documento";

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (doc.getMimeType() != null && !doc.getMimeType().isBlank()) {
            try { mediaType = MediaType.parseMediaType(doc.getMimeType()); } catch (Exception ignored) {}
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFilename(downloadName) + "\"")
                .body(new ByteArrayResource(bytes));
    }

    @PostMapping("/cirugias/docs/{docId}/delete")
    public String deleteDoc(@PathVariable Long docId, Principal principal) throws IOException {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CirugiaDocumento doc = documentoRepository.findByIdAndProcedimiento_Clinica_Id(docId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        Long procedimientoId = doc.getProcedimiento().getId();

        archivoStorageService.eliminarDocumentoCirugia(doc, usuario.getUsername());
        documentoRepository.delete(doc);

        return "redirect:/cirugias/" + procedimientoId;
    }

    // ==========================
    // DTO Index
    // ==========================
    public static class CirugiaRow {
        public Long id;
        public Long habitacionId;
        public String paciente;
        public String tituloCirugia;
        public String quirofano;
        public String fechaStr;
        public String horaStr;
        public LocalDateTime fechaHora;
        public String cirujano;
        public String primerAyudante;
        public String segundoAyudante;
        public String anestesiologo;
        public String enfermeria;
    }

    private CirugiaRow toRow(CalProcedimiento p) {
        CirugiaRow r = new CirugiaRow();
        r.id = p.getId();
        r.habitacionId = p.getHabitacionId();
        r.fechaHora = p.getFechaHora();

        if (p.getFechaHora() != null) {
            r.fechaStr = p.getFechaHora().toLocalDate().format(F_FECHA);
            r.horaStr = p.getFechaHora().toLocalTime().format(F_HORA);
        } else {
            r.fechaStr = "-";
            r.horaStr = "-";
        }

        r.quirofano = nz(p.getQuirofano());

        r.cirujano = nz(p.getCirujano());
        r.primerAyudante = nz(p.getPrimerAyudante());
        r.segundoAyudante = nz(p.getSegundoAyudante());
        r.anestesiologo = nz(p.getAnestesiologo());
        r.enfermeria = nz(p.getEnfermeria());

        r.paciente = "(Sin paciente asignado)";

        String tituloSnapshot = null;
        if (p.getTituloCirugiaSnapshot() != null && !p.getTituloCirugiaSnapshot().isBlank()) {
            tituloSnapshot = p.getTituloCirugiaSnapshot().trim();
        }

        r.tituloCirugia = (tituloSnapshot != null) ? tituloSnapshot : "Procedimiento";

        if (p.getPacienteNombreSnapshot() != null && !p.getPacienteNombreSnapshot().isBlank()) {
            String nombre = p.getPacienteNombreSnapshot().trim();
            Integer edad = p.getPacienteEdadSnapshot();
            r.paciente = (edad != null && edad > 0) ? (nombre + " · " + edad + "a") : nombre;
        }

        try {
            GmHabitacion h = gmHabitacionService.getOrThrow(p.getHabitacionId());

            if ((r.paciente == null || r.paciente.isBlank() || "(Sin paciente asignado)".equals(r.paciente))
                    && h.getPacienteNombre() != null && !h.getPacienteNombre().isBlank()) {

                String nombre = h.getPacienteNombre().trim();

                Integer edad = null;
                try {
                    Object v = invokeGetter(h, "getPacienteEdad");
                    if (v instanceof Integer) edad = (Integer) v;
                    else if (v != null) edad = Integer.parseInt(String.valueOf(v));
                } catch (Exception ignored) {}

                r.paciente = (edad != null && edad > 0) ? (nombre + " · " + edad + "a") : nombre;
            }
        } catch (Exception ignored) {}

        return r;
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String nz(String s) {
        return (s == null || s.trim().isBlank()) ? "-" : s.trim();
    }

    private static List<String> unique(List<String> values) {
        return values.stream()
                .filter(v -> v != null && !v.trim().isBlank() && !v.trim().equals("-"))
                .map(String::trim)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }

    private static Object invokeGetter(Object target, String methodName) {
        try { return target.getClass().getMethod(methodName).invoke(target); }
        catch (Exception e) { return null; }
    }

    private static boolean invokeSetter(Object target, String methodName, String value) {
        try {
            target.getClass().getMethod(methodName, String.class).invoke(target, value);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String norm(String s) {
        return (s == null) ? "" : s.trim().toLowerCase();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String safeFilename(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]+", "_").trim();
    }
}
