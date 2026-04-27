package com.medident.medident.controllers;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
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
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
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
import java.text.Normalizer;
import java.time.LocalDate;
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
    private final NotaOperatoriaCuentaDocumentoRepository notaOperatoriaCuentaDocumentoRepository;
    private final CirugiaNotaEntryRepository notaEntryRepository;
    private final NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository;
    private final NotaOperatoriaCuentaEntryRepository notaOperatoriaCuentaEntryRepository;
    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;
    private final ArchivoStorageService archivoStorageService;

    public CirugiasController(
            CalProcedimientoRepository procedimientoRepository,
            CirugiaDocumentoRepository documentoRepository,
            NotaOperatoriaCuentaDocumentoRepository notaOperatoriaCuentaDocumentoRepository,
            CirugiaNotaEntryRepository notaEntryRepository,
            NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository,
            NotaOperatoriaCuentaEntryRepository notaOperatoriaCuentaEntryRepository,
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService,
            ArchivoStorageService archivoStorageService
    ) {
        this.procedimientoRepository = procedimientoRepository;
        this.documentoRepository = documentoRepository;
        this.notaOperatoriaCuentaDocumentoRepository = notaOperatoriaCuentaDocumentoRepository;
        this.notaEntryRepository = notaEntryRepository;
        this.notaOperatoriaCuentaRepository = notaOperatoriaCuentaRepository;
        this.notaOperatoriaCuentaEntryRepository = notaOperatoriaCuentaEntryRepository;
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

            Sheet sheet = wb.createSheet("Cirug\u00edas");

            // POI Font (para no chocar con iText Font)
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
            c0.setCellValue("MEDIDENT \u00b7 Historial de Cirug\u00edas");
            c0.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));

            org.apache.poi.ss.usermodel.Row poiR1 = sheet.createRow(rowIdx++);
            Cell c1 = poiR1.createCell(0);
            String clinica = (usuario.getClinica() != null) ? String.valueOf(usuario.getClinica().getNombre()) : "Cl\u00ednica";
            c1.setCellValue("Cl\u00ednica: " + clinica + " \u00b7 Exportado: " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            c1.setCellStyle(subStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 10));

            rowIdx++;

            String[] headers = new String[]{
                    "Fecha", "Hora", "Paciente", "Diagn\u00f3stico / Procedimiento", "Quir\u00f3fano",
                    "Cirujano", "1er Ayudante", "2do Ayudante", "Anestesi\u00f3logo", "Enfermer\u00eda", "ID"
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
    // VER CIRUGIA
    // ==========================
    @GetMapping("/cirugias/{id}/notas")
    public String resolverNotas(@PathVariable Long id, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirug\u00eda no encontrada"));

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
                .orElseThrow(() -> new RuntimeException("Cirug\u00eda no encontrada"));

        List<CirugiaDocumento> docs = documentoRepository
                .findByProcedimiento_IdAndProcedimiento_Clinica_IdOrderByUploadedAtDesc(id, clinicaId);

        // Listas de entradas guardadas (para los selects)
        model.addAttribute("entriesPro",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.PROCEDIMIENTO));
        model.addAttribute("entriesHal",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.HALLAZGOS));
        model.addAttribute("entriesCie",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.CIERRE));
        model.addAttribute("entriesCom",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.COMPLICACIONES));
        model.addAttribute("entriesEvo",
                notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.EVOLUCION));

        // Valores actuales persistidos
        model.addAttribute("dxPreOp", asStr(p.getDxPreOp()));
        model.addAttribute("dxPostOp", asStr(p.getDxPostOp()));
        model.addAttribute("posicionPaciente", asStr(p.getPosicionPaciente()));
        model.addAttribute("incisionCirugia", asStr(p.getIncisionCirugia()));

        // IMPORTANTE: al abrir "Ver", las notas actuales deben iniciar con lo persistido
        model.addAttribute("notaProcedimiento", asStr(p.getNotaProcedimiento()));
        model.addAttribute("notaHallazgos", asStr(p.getNotaHallazgos()));
        model.addAttribute("notaCierre", asStr(p.getNotaCierre()));
        model.addAttribute("notaComplicaciones", asStr(p.getNotaComplicaciones()));
        model.addAttribute("notaEvolucion", asStr(p.getNotaEvolucion()));
        model.addAttribute("equipoCirujano", normalizeTeamField(asStr(p.getEquipoCirujano()), asStr(p.getCirujano())));
        model.addAttribute("equipoAyudante", normalizeTeamField(asStr(p.getEquipoAyudante()), joinNonBlankLines(p.getPrimerAyudante(), p.getSegundoAyudante())));
        model.addAttribute("equipoAnestesiologo", normalizeTeamField(asStr(p.getEquipoAnestesiologo()), asStr(p.getAnestesiologo())));
        model.addAttribute("equipoInstrumentista", normalizeTeamField(asStr(p.getEquipoInstrumentista()), asStr(p.getEnfermeria())));
        model.addAttribute("equipoCirculante", normalizeTeamField(asStr(p.getEquipoCirculante()), ""));

        // Tambien arrancamos "sin seleccion" explicita
        model.addAttribute("selectedProId", null);
        model.addAttribute("selectedHalId", null);
        model.addAttribute("selectedCieId", null);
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
                .orElseThrow(() -> new RuntimeException("Cirug\u00eda no encontrada"));

        CirugiaNotaEntry.Campo campo = CirugiaNotaEntry.Campo.from(payload.get("campo"));
        if (campo == null) throw new RuntimeException("Campo inv\u00e1lido");

        String titulo = (payload.getOrDefault("titulo", "")).trim();
        if (titulo.isBlank()) titulo = "Sin t\u00edtulo";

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
                .orElseThrow(() -> new RuntimeException("Cirug\u00eda no encontrada"));

        String dxPreOp = asStr(payload.get("dxPreOp")).trim();
        String dxPostOp = asStr(payload.get("dxPostOp")).trim();
        String posicionPaciente = asStr(payload.get("posicionPaciente")).trim();
        String incisionCirugia = asStr(payload.get("incisionCirugia")).trim();

        String pro = asStr(payload.get("notaProcedimiento"));
        String hal = asStr(payload.get("notaHallazgos"));
        String cie = asStr(payload.get("notaCierre"));
        String com = asStr(payload.get("notaComplicaciones"));
        String evo = asStr(payload.get("notaEvolucion"));
        String equipoCirujano = normalizeTeamField(asStr(payload.get("equipoCirujano")), asStr(p.getCirujano()));
        String equipoAyudante = normalizeTeamField(asStr(payload.get("equipoAyudante")), joinNonBlankLines(p.getPrimerAyudante(), p.getSegundoAyudante()));
        String equipoAnestesiologo = normalizeTeamField(asStr(payload.get("equipoAnestesiologo")), asStr(p.getAnestesiologo()));
        String equipoInstrumentista = normalizeTeamField(asStr(payload.get("equipoInstrumentista")), asStr(p.getEnfermeria()));
        String equipoCirculante = normalizeTeamField(asStr(payload.get("equipoCirculante")), "");

        p.setDxPreOp(dxPreOp);
        p.setDxPostOp(dxPostOp);
        p.setPosicionPaciente(posicionPaciente);
        p.setIncisionCirugia(incisionCirugia);

        p.setNotaProcedimiento(pro);
        p.setNotaHallazgos(hal);
        p.setNotaCierre(cie);
        p.setNotaComplicaciones(com);
        p.setNotaEvolucion(evo);
        p.setEquipoCirujano(equipoCirujano);
        p.setEquipoAyudante(equipoAyudante);
        p.setEquipoAnestesiologo(equipoAnestesiologo);
        p.setEquipoInstrumentista(equipoInstrumentista);
        p.setEquipoCirculante(equipoCirculante);
        p.setCirujano(firstTeamMember(equipoCirujano));
        p.setPrimerAyudante(firstTeamMember(equipoAyudante));
        p.setSegundoAyudante(secondTeamMember(equipoAyudante));
        p.setAnestesiologo(firstTeamMember(equipoAnestesiologo));
        p.setEnfermeria(firstTeamMember(equipoInstrumentista));

        procedimientoRepository.save(p);

        updateEntryIfPresent(payload.get("entryProId"), clinicaId, pro);
        updateEntryIfPresent(payload.get("entryHalId"), clinicaId, hal);
        updateEntryIfPresent(payload.get("entryCieId"), clinicaId, cie);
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
    // PDF: CIRUGIA ACTUAL
    // ==========================
    @GetMapping("/cirugias/{id}/pdf")
    public ResponseEntity<byte[]> pdfCirugia(@PathVariable Long id, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cirugia no encontrada"));

        NotaOperatoriaCuenta cuenta = null;
        if (p.getNotaOperatoriaCuentaId() != null) {
            cuenta = notaOperatoriaCuentaRepository.findByIdAndClinica_Id(p.getNotaOperatoriaCuentaId(), clinicaId).orElse(null);
        }

        List<NotaPdfItem> evo;
        List<NotaPdfItem> hal;
        List<NotaPdfItem> cie;
        List<NotaPdfItem> pro;
        List<NotaPdfItem> com;

        if (cuenta != null) {
            Long cuentaId = cuenta.getId();
            evo = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.EVOLUCION));
            hal = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.HALLAZGOS));
            cie = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.CIERRE));
            pro = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.PROCEDIMIENTO));
            com = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.COMPLICACIONES));
        } else {
            evo = toPdfItemsFromCirugia(notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.EVOLUCION));
            hal = toPdfItemsFromCirugia(notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.HALLAZGOS));
            cie = toPdfItemsFromCirugia(notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.CIERRE));
            pro = toPdfItemsFromCirugia(notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.PROCEDIMIENTO));
            com = toPdfItemsFromCirugia(notaEntryRepository.findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(id, CirugiaNotaEntry.Campo.COMPLICACIONES));
        }

        byte[] pdf = buildPdf(p, cuenta, usuario, evo, hal, cie, pro, com, false, false, List.of(), List.of());
        String filename = buildNotaOperatoriaFilename(p, cuenta);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/cirugias/notas-cuenta/{cuentaId}/pdf")
    public ResponseEntity<byte[]> pdfNotasCuenta(@PathVariable Long cuentaId,
                                                 @RequestParam(defaultValue = "false") boolean soloEvolucion,
                                                 @RequestParam(defaultValue = "false") boolean includeImages,
                                                 Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = notaOperatoriaCuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta de nota operatoria no encontrada"));

        Optional<CalProcedimiento> procedimientoOpt = Optional.empty();
        if (cuenta.getCirugiaPrincipalId() != null) {
            procedimientoOpt = procedimientoRepository.findByIdAndClinica_Id(cuenta.getCirugiaPrincipalId(), clinicaId);
        }
        if (procedimientoOpt.isEmpty()) {
            procedimientoOpt = procedimientoRepository.findTopByNotaOperatoriaCuentaIdAndClinica_IdOrderByFechaHoraDesc(cuentaId, clinicaId);
        }

        CalProcedimiento procedimiento = procedimientoOpt.orElseGet(() -> construirProcedimientoDesdeCuenta(cuenta));

        List<NotaPdfItem> evo = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.EVOLUCION));
        List<NotaPdfItem> hal = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.HALLAZGOS));
        List<NotaPdfItem> cie = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.CIERRE));
        List<NotaPdfItem> pro = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.PROCEDIMIENTO));
        List<NotaPdfItem> com = toPdfItemsFromCuenta(notaOperatoriaCuentaEntryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.COMPLICACIONES));

        List<NotaOperatoriaCuentaDocumento> imagenesEvolucion = List.of();
        if (soloEvolucion && includeImages) {
            imagenesEvolucion = notaOperatoriaCuentaDocumentoRepository
                    .findByCuenta_IdAndCuenta_Clinica_IdAndSeccionOrderByUploadedAtDesc(
                            cuentaId,
                            clinicaId,
                            NotaOperatoriaCuentaDocumento.Seccion.EVOLUCION
                    );
        }

        List<NotaOperatoriaCuentaDocumento> adjuntosOperatoria = List.of();
        if (!soloEvolucion && includeImages) {
            adjuntosOperatoria = notaOperatoriaCuentaDocumentoRepository
                    .findByCuenta_IdAndCuenta_Clinica_IdAndSeccionOrderByUploadedAtDesc(
                            cuentaId,
                            clinicaId,
                            NotaOperatoriaCuentaDocumento.Seccion.OPERATORIA
                    );
        }

        byte[] pdf = buildPdf(
                procedimiento,
                cuenta,
                usuario,
                evo,
                hal,
                cie,
                pro,
                com,
                soloEvolucion,
                includeImages,
                imagenesEvolucion,
                adjuntosOperatoria
        );
        String filename = buildNotaOperatoriaFilename(procedimiento, cuenta);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private byte[] buildPdf(CalProcedimiento p,
                            NotaOperatoriaCuenta cuenta,
                            Usuario usuario,
                            List<NotaPdfItem> evo,
                            List<NotaPdfItem> hal,
                            List<NotaPdfItem> cie,
                            List<NotaPdfItem> pro,
                            List<NotaPdfItem> com,
                            boolean soloEvolucion,
                            boolean includeImages,
                            List<NotaOperatoriaCuentaDocumento> imagenesEvolucion,
                            List<NotaOperatoriaCuentaDocumento> adjuntosOperatoria) {

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.LETTER, 32, 32, 30, 30);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, BaseColor.BLACK);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BaseColor.WHITE);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.BLACK);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.BLACK);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.WHITE);
            Font tableValueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.BLACK);

            String clinica = (usuario.getClinica() != null && usuario.getClinica().getNombre() != null)
                    ? usuario.getClinica().getNombre()
                    : "Cl\u00ednica";

            try {
                Image logo = Image.getInstance(readLogoPngBytes());
                logo.scaleToFit(120f, 50f);
                logo.setAlignment(Element.ALIGN_LEFT);
                doc.add(logo);
            } catch (Exception ignored) {
            }

            Paragraph title = new Paragraph("Multimedica Quiche - Nota Operatoria", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(2f);
            doc.add(title);

            String fecha = (p.getFechaHora() != null)
                    ? p.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "-";
            Paragraph subtitle = new Paragraph(
                    "Cl\u00ednica: " + clinica + " | Fecha de emisi\u00f3n: " + fecha,
                    subtitleFont
            );
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            doc.add(subtitle);

            PdfPTable meta = new PdfPTable(new float[]{1.1f, 1.9f, 1.1f, 1.9f});
            meta.setWidthPercentage(100f);
            meta.setSpacingAfter(10f);
            addMetaPair(meta, "Paciente", resolvePacienteNombre(p, cuenta), "Edad", resolvePacienteEdad(p), labelFont, valueFont);
            addMetaPair(meta, "Procedimiento", nz2(p.getTituloCirugiaSnapshot(), "Procedimiento"), "Quir\u00f3fano", nz2(p.getQuirofano(), "-"), labelFont, valueFont);
            addMetaPair(meta, "Dx Pre-Op", resolveDxPreOp(p, cuenta), "Dx Post-Op", resolveDxPostOp(p, cuenta), labelFont, valueFont);
            addMetaPair(meta, "Posici\u00f3n", resolvePosicionPaciente(p, cuenta), "Incisi\u00f3n", resolveIncisionCirugia(p, cuenta), labelFont, valueFont);
            doc.add(meta);

            if (soloEvolucion) {
                addEntriesSection(doc, "Evoluci\u00f3n", evo, sectionFont, tableHeaderFont, tableValueFont);
                if (includeImages) {
                    addEvolucionImagesSection(doc, imagenesEvolucion, sectionFont, valueFont);
                }
            } else {
                addTeamSection(
                        doc,
                        resolveEquipoCirujano(p, cuenta),
                        resolveEquipoAyudante(p, cuenta),
                        resolveEquipoAnestesiologo(p, cuenta),
                        resolveEquipoInstrumentista(p, cuenta),
                        resolveEquipoCirculante(p, cuenta),
                        sectionFont,
                        tableHeaderFont,
                        tableValueFont
                );

                addDraftSection(doc, "Procedimiento Realizado", resolveDraftProcedimiento(p, cuenta), sectionFont, tableHeaderFont, tableValueFont);
                addDraftSection(doc, "Hallazgos", resolveDraftHallazgos(p, cuenta), sectionFont, tableHeaderFont, tableValueFont);
                addDraftSection(doc, "Cierre", resolveDraftCierre(p, cuenta), sectionFont, tableHeaderFont, tableValueFont);
                addDraftSection(doc, "Complicaciones", resolveDraftComplicaciones(p, cuenta), sectionFont, tableHeaderFont, tableValueFont);

                addEntriesSection(doc, "Procedimiento Realizado", pro, sectionFont, tableHeaderFont, tableValueFont);
                addEntriesSection(doc, "Hallazgos", hal, sectionFont, tableHeaderFont, tableValueFont);
                addEntriesSection(doc, "Cierre", cie, sectionFont, tableHeaderFont, tableValueFont);
                addEntriesSection(doc, "Complicaciones", com, sectionFont, tableHeaderFont, tableValueFont);
                addEntriesSection(doc, "Evoluci\u00f3n", evo, sectionFont, tableHeaderFont, tableValueFont);
                if (includeImages) {
                    addOperatoriaAdjuntosSection(doc, adjuntosOperatoria, sectionFont, valueFont);
                }
            }

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private void addMetaPair(PdfPTable table,
                             String leftLabel,
                             String leftValue,
                             String rightLabel,
                             String rightValue,
                             Font labelFont,
                             Font valueFont) {
        table.addCell(metaCell(leftLabel + ":", labelFont, true));
        table.addCell(metaCell(safeText(leftValue), valueFont, false));
        table.addCell(metaCell(rightLabel + ":", labelFont, true));
        table.addCell(metaCell(safeText(rightValue), valueFont, false));
    }

    private void addTeamSection(Document doc,
                                String cirujano,
                                String ayudante,
                                String anestesiologo,
                                String instrumentista,
                                String circulante,
                                Font sectionFont,
                                Font headerFont,
                                Font valueFont) throws DocumentException {
        addSectionBanner(doc, "Equipo Quir\u00fargico", sectionFont);
        PdfPTable table = new PdfPTable(new float[]{1.2f, 3.8f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(8f);
        addTableHeader(table, "Rol", headerFont, Element.ALIGN_CENTER);
        addTableHeader(table, "Nombres", headerFont, Element.ALIGN_CENTER);
        addTableValue(table, "Cirujano", valueFont, Element.ALIGN_LEFT, true);
        addTableValue(table, safeText(cirujano), valueFont, Element.ALIGN_LEFT, false);
        addTableValue(table, "Ayudante", valueFont, Element.ALIGN_LEFT, true);
        addTableValue(table, safeText(ayudante), valueFont, Element.ALIGN_LEFT, false);
        addTableValue(table, "Anestesi\u00f3logo", valueFont, Element.ALIGN_LEFT, true);
        addTableValue(table, safeText(anestesiologo), valueFont, Element.ALIGN_LEFT, false);
        addTableValue(table, "Instrumentista", valueFont, Element.ALIGN_LEFT, true);
        addTableValue(table, safeText(instrumentista), valueFont, Element.ALIGN_LEFT, false);
        addTableValue(table, "Circulante", valueFont, Element.ALIGN_LEFT, true);
        addTableValue(table, safeText(circulante), valueFont, Element.ALIGN_LEFT, false);
        doc.add(table);
    }

    private void addDraftSection(Document doc,
                                 String title,
                                 String content,
                                 Font sectionFont,
                                 Font headerFont,
                                 Font valueFont) throws DocumentException {
        addSectionBanner(doc, title + " (Nota actual)", sectionFont);
        PdfPTable table = new PdfPTable(new float[]{1f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(8f);
        addTableHeader(table, "Contenido", headerFont, Element.ALIGN_LEFT);
        addTableValue(table, safeText(content), valueFont, Element.ALIGN_LEFT, false);
        doc.add(table);
    }

    private void addEntriesSection(Document doc,
                                   String title,
                                   List<NotaPdfItem> entries,
                                   Font sectionFont,
                                   Font headerFont,
                                   Font valueFont) throws DocumentException {
        if (entries == null || entries.isEmpty()) {
            return;
        }

        List<NotaPdfItem> ordered = new ArrayList<>();
        for (NotaPdfItem item : entries) {
            if (item == null) continue;
            String t = asStr(item.title()).trim();
            String c = asStr(item.content()).trim();
            if (t.isBlank() && c.isBlank()) continue;
            ordered.add(item);
        }
        if (ordered.isEmpty()) {
            return;
        }
        ordered.sort(Comparator.comparing(NotaPdfItem::when, Comparator.nullsLast(Comparator.naturalOrder())));

        addSectionBanner(doc, title + " (Entradas guardadas)", sectionFont);

        PdfPTable table = new PdfPTable(new float[]{1.4f, 3.6f, 1.2f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(8f);
        addTableHeader(table, "T\u00edtulo", headerFont, Element.ALIGN_CENTER);
        addTableHeader(table, "Contenido", headerFont, Element.ALIGN_CENTER);
        addTableHeader(table, "Fecha", headerFont, Element.ALIGN_CENTER);

        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (NotaPdfItem item : ordered) {
            addTableValue(table, nz2(item.title(), "Sin t\u00edtulo"), valueFont, Element.ALIGN_LEFT, true);
            addTableValue(table, safeText(item.content()), valueFont, Element.ALIGN_LEFT, false);
            String when = item.when() != null ? item.when().format(f) : "-";
            addTableValue(table, when, valueFont, Element.ALIGN_CENTER, false);
        }
        doc.add(table);
    }

    private void addEvolucionImagesSection(Document doc,
                                           List<NotaOperatoriaCuentaDocumento> docs,
                                           Font sectionFont,
                                           Font valueFont) throws DocumentException {
        if (docs == null || docs.isEmpty()) {
            return;
        }

        List<NotaOperatoriaCuentaDocumento> imageDocs = docs.stream()
                .filter(Objects::nonNull)
                .filter(d -> {
                    String mime = asStr(d.getMimeType()).toLowerCase(Locale.ROOT);
                    return mime.startsWith("image/");
                })
                .collect(Collectors.toList());

        if (imageDocs.isEmpty()) {
            return;
        }

        addSectionBanner(doc, "Im\u00e1genes adjuntas de evoluci\u00f3n", sectionFont);

        for (NotaOperatoriaCuentaDocumento d : imageDocs) {
            String titulo = asStr(d.getTitulo()).trim();
            if (titulo.isBlank()) {
                titulo = asStr(d.getNombreOriginal()).trim();
            }
            Paragraph p = new Paragraph("\u2022 " + safeText(titulo), valueFont);
            p.setSpacingBefore(4f);
            p.setSpacingAfter(4f);
            doc.add(p);

            try {
                byte[] bytes = archivoStorageService.descargarDocumentoNotaOperatoriaCuenta(d);
                Image img = Image.getInstance(bytes);
                img.scaleToFit(500f, 360f);
                img.setAlignment(Element.ALIGN_LEFT);
                doc.add(img);
            } catch (Exception ignored) {
            }
        }
    }

    private void addOperatoriaAdjuntosSection(Document doc,
                                              List<NotaOperatoriaCuentaDocumento> docs,
                                              Font sectionFont,
                                              Font valueFont) throws DocumentException {
        if (docs == null || docs.isEmpty()) {
            return;
        }

        List<NotaOperatoriaCuentaDocumento> validDocs = docs.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (validDocs.isEmpty()) {
            return;
        }

        addSectionBanner(doc, "Adjuntos de notas operatorias", sectionFont);

        List<NotaOperatoriaCuentaDocumento> nonImageDocs = validDocs.stream()
                .filter(d -> {
                    String mime = asStr(d.getMimeType()).toLowerCase(Locale.ROOT);
                    return !mime.startsWith("image/");
                })
                .collect(Collectors.toList());

        for (NotaOperatoriaCuentaDocumento d : nonImageDocs) {
            String titulo = asStr(d.getTitulo()).trim();
            if (titulo.isBlank()) {
                titulo = asStr(d.getNombreOriginal()).trim();
            }
            String tipo = asStr(d.getTipo()).trim();
            String texto = tipo.isBlank()
                    ? "[Documento] " + safeText(titulo)
                    : "[Documento] " + safeText(titulo) + " (" + safeText(tipo) + ")";
            Paragraph p = new Paragraph("\u2022 " + texto, valueFont);
            p.setSpacingBefore(3f);
            p.setSpacingAfter(3f);
            doc.add(p);
        }

        List<NotaOperatoriaCuentaDocumento> imageDocs = validDocs.stream()
                .filter(d -> {
                    String mime = asStr(d.getMimeType()).toLowerCase(Locale.ROOT);
                    return mime.startsWith("image/");
                })
                .collect(Collectors.toList());

        for (NotaOperatoriaCuentaDocumento d : imageDocs) {
            String titulo = asStr(d.getTitulo()).trim();
            if (titulo.isBlank()) {
                titulo = asStr(d.getNombreOriginal()).trim();
            }
            Paragraph p = new Paragraph("\u2022 [Imagen] " + safeText(titulo), valueFont);
            p.setSpacingBefore(4f);
            p.setSpacingAfter(4f);
            doc.add(p);

            try {
                byte[] bytes = archivoStorageService.descargarDocumentoNotaOperatoriaCuenta(d);
                Image img = Image.getInstance(bytes);
                img.scaleToFit(500f, 360f);
                img.setAlignment(Element.ALIGN_LEFT);
                doc.add(img);
            } catch (Exception ignored) {
            }
        }
    }

    private void addSectionBanner(Document doc, String title, Font font) throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100f);
        banner.setSpacingBefore(6f);
        banner.setSpacingAfter(4f);
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6f);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(PdfEstiloInstitucional.COLOR_BANNER);
        banner.addCell(cell);
        doc.add(banner);
    }

    private PdfPCell metaCell(String text, Font font, boolean label) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setPadding(5f);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        c.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        if (label) c.setBackgroundColor(PdfEstiloInstitucional.COLOR_LABEL_INFO);
        return c;
    }

    private void addTableHeader(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6f);
        cell.setBackgroundColor(PdfEstiloInstitucional.COLOR_HEADER_TABLA);
        cell.setBorderColor(PdfEstiloInstitucional.COLOR_HEADER_TABLA_BORDE);
        table.addCell(cell);
    }

    private void addTableValue(PdfPTable table, String text, Font font, int alignment, boolean emphasize) {
        addTableValue(table, text, font, alignment, emphasize, 1);
    }

    private void addTableValue(PdfPTable table, String text, Font font, int alignment, boolean emphasize, int colspan) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        cell.setPadding(5f);
        cell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        cell.setColspan(Math.max(1, colspan));
        if (emphasize) cell.setBackgroundColor(PdfEstiloInstitucional.COLOR_CELDA_RESALTADA);
        table.addCell(cell);
    }

    private CalProcedimiento construirProcedimientoDesdeCuenta(NotaOperatoriaCuenta cuenta) {
        CalProcedimiento p = new CalProcedimiento();
        p.setFechaHora(cuenta.getUpdatedAt() != null ? cuenta.getUpdatedAt() : LocalDateTime.now());
        p.setDxPreOp(cuenta.getDxPreOp());
        p.setDxPostOp(cuenta.getDxPostOp());
        p.setPosicionPaciente(cuenta.getPosicionPaciente());
        p.setIncisionCirugia(cuenta.getIncisionCirugia());
        p.setNotaProcedimiento(cuenta.getNotaProcedimiento());
        p.setNotaHallazgos(cuenta.getNotaHallazgos());
        p.setNotaCierre(cuenta.getNotaCierre());
        p.setNotaComplicaciones(cuenta.getNotaComplicaciones());
        p.setNotaEvolucion(cuenta.getNotaEvolucion());
        p.setEquipoCirujano(cuenta.getEquipoCirujano());
        p.setEquipoAyudante(cuenta.getEquipoAyudante());
        p.setEquipoAnestesiologo(cuenta.getEquipoAnestesiologo());
        p.setEquipoInstrumentista(cuenta.getEquipoInstrumentista());
        p.setEquipoCirculante(cuenta.getEquipoCirculante());
        p.setCirujano(firstTeamMember(cuenta.getEquipoCirujano()));
        p.setPrimerAyudante(firstTeamMember(cuenta.getEquipoAyudante()));
        p.setAnestesiologo(firstTeamMember(cuenta.getEquipoAnestesiologo()));
        p.setEnfermeria(firstTeamMember(cuenta.getEquipoInstrumentista()));
        p.setTituloCirugiaSnapshot("Procedimiento");

        if (cuenta.getHabitacionId() != null) {
            try {
                GmHabitacion h = gmHabitacionService.getOrThrow(cuenta.getHabitacionId());
                if (h.getPacienteNombre() != null && !h.getPacienteNombre().trim().isBlank()) {
                    p.setPacienteNombreSnapshot(h.getPacienteNombre().trim());
                }
                p.setPacienteEdadSnapshot(h.getPacienteEdad());
                if (h.getTituloProcedimiento() != null && !h.getTituloProcedimiento().trim().isBlank()) {
                    p.setTituloCirugiaSnapshot(h.getTituloProcedimiento().trim());
                }
            } catch (Exception ignored) {
            }
        }

        return p;
    }

    private String resolvePacienteNombre(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String paciente = nz2(p.getPacienteNombreSnapshot(), "");
        if (!paciente.isBlank()) return paciente;
        if (cuenta != null && cuenta.getHabitacionId() != null) {
            try {
                GmHabitacion h = gmHabitacionService.getOrThrow(cuenta.getHabitacionId());
                if (h.getPacienteNombre() != null && !h.getPacienteNombre().trim().isBlank()) {
                    return h.getPacienteNombre().trim();
                }
            } catch (Exception ignored) {
            }
        }
        return "(Sin nombre)";
    }

    private String resolvePacienteEdad(CalProcedimiento p) {
        return p.getPacienteEdadSnapshot() == null ? "-" : p.getPacienteEdadSnapshot() + " a\u00f1os";
    }

    private String resolveDxPreOp(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getDxPreOp()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getDxPreOp()).trim() : fromCuenta;
    }

    private String resolveDxPostOp(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getDxPostOp()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getDxPostOp()).trim() : fromCuenta;
    }

    private String resolvePosicionPaciente(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getPosicionPaciente()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getPosicionPaciente()).trim() : fromCuenta;
    }

    private String resolveIncisionCirugia(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getIncisionCirugia()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getIncisionCirugia()).trim() : fromCuenta;
    }

    private String resolveDraftProcedimiento(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getNotaProcedimiento()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getNotaProcedimiento()).trim() : fromCuenta;
    }

    private String resolveDraftHallazgos(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getNotaHallazgos()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getNotaHallazgos()).trim() : fromCuenta;
    }

    private String resolveDraftCierre(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getNotaCierre()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getNotaCierre()).trim() : fromCuenta;
    }

    private String resolveDraftComplicaciones(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getNotaComplicaciones()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getNotaComplicaciones()).trim() : fromCuenta;
    }

    private String resolveDraftEvolucion(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? asStr(cuenta.getNotaEvolucion()).trim() : "";
        return fromCuenta.isBlank() ? asStr(p.getNotaEvolucion()).trim() : fromCuenta;
    }

    private String resolveEquipoCirujano(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? normalizeTeamField(cuenta.getEquipoCirujano(), "") : "";
        return fromCuenta.isBlank()
                ? normalizeTeamField(p.getEquipoCirujano(), p.getCirujano())
                : fromCuenta;
    }

    private String resolveEquipoAyudante(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? normalizeTeamField(cuenta.getEquipoAyudante(), "") : "";
        return fromCuenta.isBlank()
                ? normalizeTeamField(p.getEquipoAyudante(), joinNonBlankLines(p.getPrimerAyudante(), p.getSegundoAyudante()))
                : fromCuenta;
    }

    private String resolveEquipoAnestesiologo(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? normalizeTeamField(cuenta.getEquipoAnestesiologo(), "") : "";
        return fromCuenta.isBlank()
                ? normalizeTeamField(p.getEquipoAnestesiologo(), p.getAnestesiologo())
                : fromCuenta;
    }

    private String resolveEquipoInstrumentista(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? normalizeTeamField(cuenta.getEquipoInstrumentista(), "") : "";
        return fromCuenta.isBlank()
                ? normalizeTeamField(p.getEquipoInstrumentista(), p.getEnfermeria())
                : fromCuenta;
    }

    private String resolveEquipoCirculante(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String fromCuenta = cuenta != null ? normalizeTeamField(cuenta.getEquipoCirculante(), "") : "";
        return fromCuenta.isBlank()
                ? normalizeTeamField(p.getEquipoCirculante(), "")
                : fromCuenta;
    }

    private List<NotaPdfItem> toPdfItemsFromCirugia(List<CirugiaNotaEntry> entries) {
        List<NotaPdfItem> out = new ArrayList<>();
        if (entries == null) return out;
        for (CirugiaNotaEntry e : entries) {
            if (e == null) continue;
            out.add(new NotaPdfItem(
                    nz2(e.getTitulo(), "Sin t\u00edtulo"),
                    nz2(e.getContenido(), ""),
                    e.getCreatedAt() != null ? e.getCreatedAt() : e.getUpdatedAt()
            ));
        }
        return out;
    }

    private List<NotaPdfItem> toPdfItemsFromCuenta(List<NotaOperatoriaCuentaEntry> entries) {
        List<NotaPdfItem> out = new ArrayList<>();
        if (entries == null) return out;
        for (NotaOperatoriaCuentaEntry e : entries) {
            if (e == null) continue;
            out.add(new NotaPdfItem(
                    nz2(e.getTitulo(), "Sin t\u00edtulo"),
                    nz2(e.getContenido(), ""),
                    e.getCreatedAt() != null ? e.getCreatedAt() : e.getUpdatedAt()
            ));
        }
        return out;
    }

    private String buildNotaOperatoriaFilename(CalProcedimiento p, NotaOperatoriaCuenta cuenta) {
        String paciente = normalizeFileToken(resolvePacienteNombre(p, cuenta), "Paciente");
        String diagnosticoFuente = resolveDxPostOp(p, cuenta);
        if (diagnosticoFuente.isBlank()) diagnosticoFuente = resolveDxPreOp(p, cuenta);
        if (diagnosticoFuente.isBlank()) diagnosticoFuente = nz2(p.getTituloCirugiaSnapshot(), "Diagn\u00f3stico");
        String diagnostico = normalizeFileToken(diagnosticoFuente, "Diagn\u00f3stico");
        LocalDate fecha = p.getFechaHora() != null ? p.getFechaHora().toLocalDate() : LocalDate.now();
        String fechaToken = fecha.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return safeFilename("NotasOperatorias" + paciente + diagnostico + fechaToken + ".pdf");
    }

    private String normalizeFileToken(String value, String fallback) {
        String in = value == null ? "" : value.trim();
        if (in.isBlank()) return fallback;
        String normalized = Normalizer.normalize(in, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^A-Za-z0-9]+", "");
        if (normalized.isBlank()) return fallback;
        return normalized.length() > 40 ? normalized.substring(0, 40) : normalized;
    }

    private String safeText(String value) {
        String t = value == null ? "" : value.trim();
        return t.isBlank() ? "-" : t;
    }

    private String normalizeTeamField(String raw, String fallback) {
        String candidate = asStr(raw).replace("\r", "\n");
        if (candidate.isBlank()) {
            candidate = asStr(fallback).replace("\r", "\n");
        }
        return Arrays.stream(candidate.split("\\n"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .collect(Collectors.joining("\n"));
    }

    private String joinNonBlankLines(String... values) {
        if (values == null || values.length == 0) {
            return "";
        }
        return Arrays.stream(values)
                .map(v -> v == null ? "" : v)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining("\n"));
    }

    private String firstTeamMember(String raw) {
        String normalized = normalizeTeamField(raw, "");
        if (normalized.isBlank()) {
            return null;
        }
        int line = normalized.indexOf('\n');
        return line < 0 ? normalized : normalized.substring(0, line).trim();
    }

    private String secondTeamMember(String raw) {
        String normalized = normalizeTeamField(raw, "");
        if (normalized.isBlank()) {
            return null;
        }
        String[] lines = normalized.split("\\n");
        return lines.length > 1 ? lines[1].trim() : null;
    }

    private byte[] readLogoPngBytes() throws IOException {
        return new ClassPathResource("static/img/logo-multimedica-quiche.png").getInputStream().readAllBytes();
    }

    private record NotaPdfItem(String title, String content, LocalDateTime when) {}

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
                .orElseThrow(() -> new RuntimeException("Cirug\u00eda no encontrada"));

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
        public String pacienteEdad;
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
            r.paciente = nombre;
            r.pacienteEdad = (edad != null && edad > 0) ? ("Edad: " + edad + " a\u00f1os") : null;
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

                r.paciente = nombre;
                r.pacienteEdad = (edad != null && edad > 0) ? ("Edad: " + edad + " a\u00f1os") : null;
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


