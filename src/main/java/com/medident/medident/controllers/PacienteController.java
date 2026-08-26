package com.medident.medident.controllers;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import com.medident.medident.services.PacienteArchivoStorageService;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.nio.file.Files;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class PacienteController {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialMedicoRepository historialMedicoRepository;
    private final HistoriaClinicaRepository historiaClinicaRepository;
    private final ImagenPacienteRepository imagenPacienteRepository;
    private final PacienteArchivoStorageService pacienteArchivoStorageService;
    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository calProcedimientoRepository;
    private final NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository;
    private final DoctorRepository doctorRepository;
    private final RecetaRepository recetaRepository;
    private final CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository;

    private final Path uploadRoot = Paths.get("uploads");

    public PacienteController(PacienteRepository pacienteRepository,
                              UsuarioRepository usuarioRepository,
                              HistorialMedicoRepository historialMedicoRepository,
                              HistoriaClinicaRepository historiaClinicaRepository,
                              ImagenPacienteRepository imagenPacienteRepository,
                              PacienteArchivoStorageService pacienteArchivoStorageService,
                              CitaRepository citaRepository,
                              CalProcedimientoRepository calProcedimientoRepository,
                              NotaOperatoriaCuentaRepository notaOperatoriaCuentaRepository,
                              DoctorRepository doctorRepository,
                              RecetaRepository recetaRepository,
                              CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository) {
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialMedicoRepository = historialMedicoRepository;
        this.historiaClinicaRepository = historiaClinicaRepository;
        this.imagenPacienteRepository = imagenPacienteRepository;
        this.pacienteArchivoStorageService = pacienteArchivoStorageService;
        this.citaRepository = citaRepository;
        this.calProcedimientoRepository = calProcedimientoRepository;
        this.notaOperatoriaCuentaRepository = notaOperatoriaCuentaRepository;
        this.doctorRepository = doctorRepository;
        this.recetaRepository = recetaRepository;
        this.cobroCuentaHospitalariaRepository = cobroCuentaHospitalariaRepository;
    }

    // ========= LISTA DE PACIENTES (CON BUSCADOR) =========
    @GetMapping("/pacientes")
    public String listarPacientes(@RequestParam(required = false) String buscar,
                                  @RequestParam(required = false) Long selectedId,
                                  @RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "20") int size,
                                  Model model) {
        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));

        Page<Paciente> pacientesPage = obtenerPacientesFiltrados(buscar, pageable);

        model.addAttribute("pacientes", pacientesPage.getContent());
        model.addAttribute("buscar", buscar);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, pacientesPage.getTotalPages()));
        model.addAttribute("totalItems", pacientesPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildPacientesQuerySuffix(buscar));
        model.addAttribute("esAdmin", getUsuarioActual().esAdmin());
        Long selectedPatientId = resolveSelectedPatientId(selectedId, pacientesPage.getContent());
        model.addAttribute("selectedPatientId", selectedPatientId);
        return "pacientes/lista";
    }

    @GetMapping("/pacientes/duplicados")
    public String revisarDuplicados(@RequestParam(required = false) String buscar, Model model) {
        Usuario usuario = getUsuarioActual();
        if (!usuario.esAdmin()) {
            model.addAttribute("esAdmin", false);
            return "redirect:/pacientes";
        }

        Long clinicaId = (usuario.getClinica() != null) ? usuario.getClinica().getId() : null;

        List<Paciente> base = (clinicaId != null)
                ? pacienteRepository.findByClinica_IdOrderByIdAsc(clinicaId)
                : pacienteRepository.findAll();

        List<DuplicadoRevisionRow> rows = construirRevisionDuplicados(base);

        String filtro = normalizarTextoComparacionInterna(buscar);
        if (filtro != null) {
            rows = rows.stream()
                    .filter(r ->
                            normalizarTextoComparacionInterna(r.nombreA()).contains(filtro)
                                    || normalizarTextoComparacionInterna(r.nombreB()).contains(filtro)
                                    || normalizarTextoComparacionInterna(r.coincidencia()).contains(filtro)
                                    || normalizarTextoComparacionInterna(r.dpiA()).contains(filtro)
                                    || normalizarTextoComparacionInterna(r.dpiB()).contains(filtro)
                    )
                    .toList();
        }

        model.addAttribute("rows", rows);
        model.addAttribute("buscar", buscar);
        model.addAttribute("esAdmin", true);
        model.addAttribute("activeTab", "pacientes");
        model.addAttribute("activePacienteTab", "duplicados");
        return "pacientes/duplicados";
    }

    @PostMapping("/pacientes/duplicados/unificar")
    @Transactional
    public String unificarPacientesDuplicados(@RequestParam Long conservarId,
                                              @RequestParam Long eliminarId,
                                              RedirectAttributes ra) {
        Usuario usuarioActual = getUsuarioActual();
        if (usuarioActual == null || !usuarioActual.esAdmin()) {
            ra.addFlashAttribute("errMsg", "No es posible esta accion sin Administrador.");
            return "redirect:/pacientes";
        }

        if (Objects.equals(conservarId, eliminarId)) {
            ra.addFlashAttribute("errMsg", "Selecciona dos pacientes distintos para unificar.");
            return "redirect:/pacientes/duplicados";
        }

        Paciente conservar = getPacienteDeClinicaOrThrow(conservarId);
        Paciente eliminar = getPacienteDeClinicaOrThrow(eliminarId);

        Long clinicaConservar = (conservar.getClinica() != null) ? conservar.getClinica().getId() : null;
        Long clinicaEliminar = (eliminar.getClinica() != null) ? eliminar.getClinica().getId() : null;
        if (!Objects.equals(clinicaConservar, clinicaEliminar)) {
            ra.addFlashAttribute("errMsg", "No se puede unificar pacientes de clínicas distintas.");
            return "redirect:/pacientes/duplicados";
        }

        String dpiConservar = normalizarDpi(conservar.getDpi());
        String dpiEliminar = normalizarDpi(eliminar.getDpi());
        if (dpiConservar != null && dpiEliminar != null && !dpiConservar.equalsIgnoreCase(dpiEliminar)) {
            ra.addFlashAttribute("errMsg", "No se puede unificar: los pacientes tienen DPI distintos.");
            return "redirect:/pacientes/duplicados";
        }

        fusionarDatosBasicosPaciente(conservar, eliminar);
        moverReferenciasPacienteDuplicado(conservar, eliminar, clinicaConservar);

        pacienteRepository.save(conservar);
        pacienteRepository.delete(eliminar);

        ra.addFlashAttribute("okMsg", "Pacientes unificados correctamente. Se conservó el expediente #" + conservar.getId() + ".");
        return "redirect:/pacientes/duplicados";
    }

    @PostMapping("/pacientes/duplicados/eliminar")
    @Transactional
    public String eliminarPacienteDuplicado(@RequestParam Long pacienteId, RedirectAttributes ra) {
        Usuario usuarioActual = getUsuarioActual();
        if (usuarioActual == null || !usuarioActual.esAdmin()) {
            ra.addFlashAttribute("errMsg", "No es posible esta accion sin Administrador.");
            return "redirect:/pacientes";
        }

        Paciente paciente = getPacienteDeClinicaOrThrow(pacienteId);
        Long clinicaId = (paciente.getClinica() != null) ? paciente.getClinica().getId() : null;

        if (tieneRelacionClinicaActiva(paciente.getId(), clinicaId)) {
            ra.addFlashAttribute("errMsg", "No se pudo eliminar: este paciente tiene datos clínicos asociados. Usa la opción Unificar.");
            return "redirect:/pacientes/duplicados";
        }

        try {
            if (paciente.isTieneFotoPerfil()) {
                pacienteArchivoStorageService.eliminarFotoPerfil(
                        paciente,
                        usuarioActual.getUsername()
                );
            }
        } catch (Exception ignored) {
            // Si falla la limpieza de foto, no bloqueamos la eliminación del registro.
        }

        pacienteRepository.delete(paciente);
        ra.addFlashAttribute("okMsg", "Paciente duplicado eliminado correctamente.");
        return "redirect:/pacientes/duplicados";
    }

    @GetMapping("/pacientes/excel")
    public ResponseEntity<byte[]> exportarPacientesExcel(@RequestParam(required = false) String buscar) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            List<Paciente> pacientes = obtenerPacientesFiltrados(buscar);
            Sheet sheet = workbook.createSheet("Pacientes");

            // ===== Estilos =====
            DataFormat dataFormat = workbook.createDataFormat();

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            org.apache.poi.ss.usermodel.Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);
            subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            org.apache.poi.ss.usermodel.Font subtitleFont = workbook.createFont();
            subtitleFont.setFontHeightInPoints((short) 11);
            subtitleStyle.setFont(subtitleFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            textStyle.setBorderTop(BorderStyle.THIN);
            textStyle.setBorderBottom(BorderStyle.THIN);
            textStyle.setBorderLeft(BorderStyle.THIN);
            textStyle.setBorderRight(BorderStyle.THIN);
            textStyle.setWrapText(true);

            CellStyle centeredStyle = workbook.createCellStyle();
            centeredStyle.cloneStyleFrom(textStyle);
            centeredStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle dateInfoStyle = workbook.createCellStyle();
            dateInfoStyle.cloneStyleFrom(textStyle);
            dateInfoStyle.setDataFormat(dataFormat.getFormat("dd/mm/yyyy hh:mm"));

            // ===== Titulo =====
            Row rowTitulo = sheet.createRow(0);
            rowTitulo.setHeightInPoints(24);
            Cell tituloCell = rowTitulo.createCell(0);
            tituloCell.setCellValue("Listado de Pacientes");
            tituloCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

            Row rowSubtitulo = sheet.createRow(1);
            rowSubtitulo.setHeightInPoints(20);
            Cell subtituloCell = rowSubtitulo.createCell(0);

            String filtro = (buscar != null && !buscar.isBlank())
                    ? "Filtro aplicado: " + buscar.trim() + " | Generado: " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            subtituloCell.setCellValue(filtro);
            subtituloCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 5));

            // ===== Encabezados =====
            int headerRowIndex = 3;
            Row headerRow = sheet.createRow(headerRowIndex);
            headerRow.setHeightInPoints(22);

            String[] headers = {"ID", "Nombre completo", "Edad", "DPI", "Telefono", "Email"};

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // ===== Datos =====
            int rowIdx = headerRowIndex + 1;
            for (Paciente p : pacientes) {
                Row row = sheet.createRow(rowIdx++);

                Cell c0 = row.createCell(0);
                c0.setCellValue(p.getId() != null ? p.getId() : 0);
                c0.setCellStyle(centeredStyle);

                Cell c1 = row.createCell(1);
                c1.setCellValue((safe(p.getNombres()) + " " + safe(p.getApellidos())).trim());
                c1.setCellStyle(textStyle);

                Cell c2 = row.createCell(2);
                Integer edad = calcularEdadPaciente(p);
                if (edad != null) {
                    c2.setCellValue(edad);
                } else {
                    c2.setCellValue("-");
                }
                c2.setCellStyle(centeredStyle);

                Cell c3 = row.createCell(3);
                c3.setCellValue(safe(p.getDpi()));
                c3.setCellStyle(textStyle);

                Cell c4 = row.createCell(4);
                c4.setCellValue(safe(p.getTelefono()));
                c4.setCellStyle(textStyle);

                Cell c5 = row.createCell(5);
                c5.setCellValue(safe(p.getEmail()));
                c5.setCellStyle(textStyle);
            }

            // ===== Ajustes visuales =====
            sheet.createFreezePane(0, 4);
            sheet.setAutoFilter(new CellRangeAddress(headerRowIndex, Math.max(headerRowIndex, rowIdx - 1), 0, 5));

            sheet.setColumnWidth(0, 12 * 256);
            sheet.setColumnWidth(1, 32 * 256);
            sheet.setColumnWidth(2, 10 * 256);
            sheet.setColumnWidth(3, 22 * 256);
            sheet.setColumnWidth(4, 18 * 256);
            sheet.setColumnWidth(5, 30 * 256);

            workbook.write(out);

            String nombreArchivo = "pacientes_" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) +
                    ".xlsx";

            HttpHeaders headersHttp = new HttpHeaders();
            headersHttp.setContentType(MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            ));
            headersHttp.set(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + nombreArchivo + "\"");

            return ResponseEntity.ok()
                    .headers(headersHttp)
                    .body(out.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    private Page<Paciente> obtenerPacientesFiltrados(String buscar, Pageable pageable) {
        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);
        String textoNormalizado = normalizarBusquedaPaciente(buscar);

        Page<Paciente> coincidenciaExactaPage = buscarCoincidenciaExactaPacientePage(clinicaId, textoNormalizado, pageable);
        if (coincidenciaExactaPage != null) {
            return coincidenciaExactaPage;
        }

        if (clinicaId == null) {
            if (textoNormalizado != null) {
                return pacienteRepository.searchNormalized(textoNormalizado, pageable);
            }
            return pacienteRepository.findAll(pageable);
        }

        if (textoNormalizado != null) {
            return pacienteRepository.searchByClinica(clinicaId, textoNormalizado, pageable);
        }
        return pacienteRepository.findByClinica_Id(clinicaId, pageable);
    }

    private String buildPacientesQuerySuffix(String buscar) {
        String value = safe(buscar);
        if (value.isBlank()) {
            return "";
        }
        return "&buscar=" + URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private List<Paciente> obtenerPacientesFiltrados(String buscar) {
        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);
        String textoNormalizado = normalizarBusquedaPaciente(buscar);

        List<Paciente> coincidenciaExacta = buscarCoincidenciaExactaPaciente(clinicaId, textoNormalizado);
        if (coincidenciaExacta != null) {
            return coincidenciaExacta;
        }

        List<Paciente> pacientes;
        if (clinicaId == null) {
            if (textoNormalizado != null) {
                pacientes = pacienteRepository.searchNormalized(textoNormalizado);
            } else {
                pacientes = pacienteRepository.findAll();
            }
        } else {
            if (textoNormalizado != null) {
                pacientes = pacienteRepository.searchByClinica(clinicaId, textoNormalizado);
            } else {
                pacientes = pacienteRepository.findByClinica_IdOrderByIdAsc(clinicaId);
            }
        }

        pacientes.sort(Comparator.comparing(Paciente::getId, Comparator.nullsLast(Long::compareTo)));
        return pacientes;
    }

    private Integer calcularEdadPaciente(Paciente paciente) {
        if (paciente == null) return null;
        if (paciente.getEdad() != null) return paciente.getEdad();
        if (paciente.getFechaNacimiento() != null) {
            return java.time.Period.between(
                    paciente.getFechaNacimiento(),
                    LocalDate.now()
            ).getYears();
        }
        return null;
    }

    // ========= SUGGEST (BUSCADOR EN VIVO - PACIENTE REGISTRADO) =========
    @GetMapping("/pacientes/suggest")
    @ResponseBody
    public List<SugPaciente> suggestPacientes(@RequestParam("q") String q) {

        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);

        String texto = (q == null) ? "" : q.trim();
        if (texto.length() < 2) return List.of();
        String textoNormalizado = normalizarBusquedaPaciente(texto);
        if (textoNormalizado == null) return List.of();

        List<Paciente> encontrados;
        if (clinicaId == null) {
            encontrados = pacienteRepository
                    .findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCaseOrDpiContainingIgnoreCase(
                            texto, texto, texto
                    );
        } else {
            encontrados = pacienteRepository.searchByClinica(clinicaId, textoNormalizado);
        }

        return encontrados.stream()
                .limit(50)
                .map(p -> new SugPaciente(
                        p.getId(),
                        buildPacienteLabel(p),
                        safe(p.getTelefono()),
                        safe(p.getDpi())
                ))
                .toList();
    }

    // ========= JSON (PARA AUTOLLENAR FORMULARIOS) =========
    @GetMapping("/pacientes/{id}/json")
    @ResponseBody
    public PacienteJson pacienteJson(@PathVariable Long id) {
        Paciente p = getPacienteDeClinicaOrThrow(id);

        return new PacienteJson(
                p.getId(),
                safe(p.getNombres()),
                safe(p.getApellidos()),
                p.getEdad(),
                safe(p.getTelefono()),
                safe(p.getDpi()),
                safe(p.getNit()),
                safe(p.getEmail()),
                safe(p.getDireccion())
        );
    }

    @GetMapping("/pacientes/{id}/dashboard-resumen")
    @ResponseBody
    public DashboardResumen dashboardResumen(@PathVariable Long id) {
        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(id).orElse(null);

        String alergias = historia != null ? safe(historia.getAntecedentesAlergicos()) : "";
        String diagnostico = historia != null ? safe(historia.getImpresionClinica()) : "";
        String cronicos = historia != null ? safe(historia.getAntecedentesMedicos()) : "";
        String motivo = historia != null ? safe(historia.getMotivoConsulta()) : "";

        HistorialMedico ultimaAtencion = getUltimaAtencion(id);
        LocalDateTime ultimaAtencionFecha = ultimaAtencion != null ? ultimaAtencion.getFechaCreacion() : null;
        String ultimaAtencionMotivo = extraerMotivoAtencion(ultimaAtencion);

        List<Cita> citas = getCitasPacientePorClinica(id);
        long citasPendientes = citas.stream()
                .filter(c -> c.getEstado() == EstadoCita.PENDIENTE)
                .count();
        LocalDateTime proximaCita = citas.stream()
                .map(Cita::getFechaHora)
                .filter(Objects::nonNull)
                .filter(f -> !f.isBefore(LocalDateTime.now()))
                .min(LocalDateTime::compareTo)
                .orElse(null);

        int totalAtenciones = historialMedicoRepository.findByPacienteId(id).size();
        int totalRecetas = recetaRepository.findByPacienteId(id).size();

        List<String> alertas = new ArrayList<>();
        if (!alergias.isBlank()) alertas.add("Alergias registradas");
        if (!cronicos.isBlank()) alertas.add("Antecedentes medicos registrados");
        if (proximaCita == null && totalAtenciones > 0) alertas.add("Sin proxima cita programada");

        String riesgo;
        if (!alergias.isBlank() && !cronicos.isBlank()) {
            riesgo = "ALTO";
        } else if (!alergias.isBlank() || !cronicos.isBlank()) {
            riesgo = "MEDIO";
        } else {
            riesgo = "BAJO";
        }

        return new DashboardResumen(
                paciente.getId(),
                buildPacienteNombre(paciente),
                valueOrDash(safe(paciente.getDpi())),
                valueOrDash(safe(paciente.getTelefono())),
                valueOrDash(safe(paciente.getEmail())),
                calcularEdadPaciente(paciente),
                valueOrDash(alergias),
                valueOrDash(diagnostico),
                valueOrDash(motivo),
                valueOrDash(ultimaAtencionMotivo),
                ultimaAtencionFecha,
                proximaCita,
                totalAtenciones,
                totalRecetas,
                (int) citasPendientes,
                riesgo,
                alertas
        );
    }

    @GetMapping("/pacientes/{id}/dashboard-timeline")
    @ResponseBody
    public List<DashboardTimelineItem> dashboardTimeline(@PathVariable Long id,
                                                         @RequestParam(defaultValue = "20") int limit) {
        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        int maxItems = Math.max(5, Math.min(limit, 60));
        Long pacienteId = paciente.getId();

        List<DashboardTimelineItem> events = new ArrayList<>();

        for (HistorialMedico atencion : historialMedicoRepository.findByPacienteId(pacienteId)) {
            if (atencion.getFechaCreacion() == null) continue;
            events.add(new DashboardTimelineItem(
                    "ATENCION",
                    valueOrDash(extraerMotivoAtencion(atencion)),
                    valueOrDash(extraerDoctorAtencion(atencion.getDescripcion())),
                    atencion.getFechaCreacion(),
                    "/pacientes/" + pacienteId + "/consultas/" + atencion.getId()
            ));
        }

        for (Cita cita : getCitasPacientePorClinica(pacienteId)) {
            if (cita.getFechaHora() == null) continue;
            events.add(new DashboardTimelineItem(
                    "CITA",
                    valueOrDash(cita.getMotivo()),
                    valueOrDash(cita.getEstado() != null ? cita.getEstado().name() : ""),
                    cita.getFechaHora(),
                    "/citas/calendario?view=dia&fecha=" + cita.getFechaHora().toLocalDate()
            ));
        }

        for (Receta receta : recetaRepository.findByPacienteId(pacienteId)) {
            if (receta.getFechaCreacion() == null) continue;
            events.add(new DashboardTimelineItem(
                    "RECETA",
                    "Receta medica emitida",
                    valueOrDash(receta.getDoctor() != null ? receta.getDoctor().getNombreCompleto() : ""),
                    receta.getFechaCreacion().atStartOfDay(),
                    "/recetas/" + receta.getId() + "/pdf"
            ));
        }

        events.sort(Comparator.comparing(DashboardTimelineItem::fechaHora).reversed());
        if (events.size() > maxItems) {
            return events.subList(0, maxItems);
        }
        return events;
    }

    public record PosibleDuplicadoPaciente(
            Long id,
            String nombreCompleto,
            String dpi,
            String telefono,
            String email,
            String fechaNacimiento,
            Integer edad,
            String coincidencia
    ) {}

    private String buildPacienteLabel(Paciente p) {
        String nombre = (safe(p.getNombres()) + " " + safe(p.getApellidos())).trim();
        String dpi = safe(p.getDpi());
        if (!dpi.isBlank()) return nombre + " — DPI: " + dpi;
        return nombre;
    }

    private List<PosibleDuplicadoPaciente> buscarPosiblesDuplicados(
            Long clinicaId,
            String nombres,
            String apellidos,
            String dpi,
            String telefono,
            String email,
            LocalDate fechaNacimiento,
            Integer edad
    ) {
        if (clinicaId == null) return List.of();

        java.util.LinkedHashMap<Long, PosibleDuplicadoPaciente> mapa = new java.util.LinkedHashMap<>();

        if (dpi != null) {
            pacienteRepository.findDuplicadosPorDpi(clinicaId, dpi)
                    .forEach(p -> mapa.put(p.getId(), toPosibleDuplicado(p, "Mismo DPI")));
        }

        if (nombres != null && apellidos != null) {
            pacienteRepository.findDuplicadosPorNombreCompleto(clinicaId, nombres, apellidos)
                    .forEach(p -> mapa.putIfAbsent(p.getId(), toPosibleDuplicado(p, "Mismo nombre completo")));

            if (telefono != null) {
                pacienteRepository.findDuplicadosPorNombreYTelefono(clinicaId, nombres, apellidos, telefono)
                        .forEach(p -> mapa.put(p.getId(), toPosibleDuplicado(p, "Nombre completo + teléfono")));
            }

            if (email != null) {
                pacienteRepository.findDuplicadosPorNombreYEmail(clinicaId, nombres, apellidos, email)
                        .forEach(p -> mapa.put(p.getId(), toPosibleDuplicado(p, "Nombre completo + email")));
            }

            if (fechaNacimiento != null) {
                pacienteRepository.findDuplicadosPorNombreYFechaNacimiento(clinicaId, nombres, apellidos, fechaNacimiento)
                        .forEach(p -> mapa.put(p.getId(), toPosibleDuplicado(p, "Nombre completo + fecha de nacimiento")));
            }

            if (edad != null) {
                pacienteRepository.findDuplicadosPorNombreYEdad(clinicaId, nombres, apellidos, edad)
                        .forEach(p -> mapa.putIfAbsent(p.getId(), toPosibleDuplicado(p, "Nombre completo + edad")));
            }
        }

        return mapa.values().stream().limit(10).toList();
    }

    private Paciente buscarDuplicadoEstrictoPorIdentidad(
            Long clinicaId,
            String nombres,
            String apellidos,
            Integer edad,
            String dpi
    ) {
        String dpiNorm = normalizarDpi(dpi);
        if (dpiNorm != null) {
            if (clinicaId != null) {
                Optional<Paciente> porDpiClinica = pacienteRepository.findByDpiAndClinica_Id(dpiNorm, clinicaId);
                if (porDpiClinica.isPresent()) {
                    return porDpiClinica.get();
                }
            } else {
                Optional<Paciente> porDpi = pacienteRepository.findByDpi(dpiNorm);
                if (porDpi.isPresent()) {
                    return porDpi.get();
                }
            }
        }

        if (clinicaId == null || nombres == null || apellidos == null || edad == null || edad < 0) {
            return null;
        }

        List<Paciente> porNombreEdad = pacienteRepository.findDuplicadosPorNombreYEdad(
                clinicaId,
                nombres,
                apellidos,
                edad
        );
        return porNombreEdad.isEmpty() ? null : porNombreEdad.get(0);
    }

    private PosibleDuplicadoPaciente toPosibleDuplicado(Paciente p, String coincidencia) {
        return new PosibleDuplicadoPaciente(
                p.getId(),
                (safe(p.getNombres()) + " " + safe(p.getApellidos())).trim(),
                safe(p.getDpi()),
                safe(p.getTelefono()),
                safe(p.getEmail()),
                p.getFechaNacimiento() != null ? p.getFechaNacimiento().toString() : "",
                p.getEdadCalculada() != null ? p.getEdadCalculada() : p.getEdad(),
                coincidencia
        );
    }

    private String normalizarTextoBasico(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }

    private String normalizarDpi(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", "");
        return out.isBlank() ? null : out;
    }

    private String normalizarTelefono(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }

    private String normalizarEmail(String value) {
        if (value == null) return null;
        String out = value.trim().toLowerCase();
        return out.isBlank() ? null : out;
    }

    private String safe(String s) {
        return (s == null) ? "" : s.trim();
    }

    // DTOs simples para UI
    public record SugPaciente(Long id, String label, String telefono, String dpi) {}
    public record PacienteJson(Long id, String nombres, String apellidos, Integer edad,
                               String telefono, String dpi, String nit, String email, String direccion) {}
    public record DashboardResumen(
            Long pacienteId,
            String nombreCompleto,
            String dpi,
            String telefono,
            String email,
            Integer edad,
            String alergias,
            String impresionClinica,
            String motivoConsulta,
            String ultimaAtencionMotivo,
            LocalDateTime ultimaAtencionFecha,
            LocalDateTime proximaCitaFecha,
            Integer totalAtenciones,
            Integer totalRecetas,
            Integer citasPendientes,
            String riesgo,
            List<String> alertas
    ) {}
    public record DashboardTimelineItem(
            String tipo,
            String titulo,
            String detalle,
            LocalDateTime fechaHora,
            String url
    ) {}

    // ========= NUEVO PACIENTE =========
    @GetMapping("/pacientes/nuevo")
    public String mostrarFormularioNuevoPaciente(Model model) {
        model.addAttribute("paciente", new Paciente());
        return "pacientes/nuevo";
    }

    @PostMapping("/pacientes")
    public String guardarNuevoPaciente(
            @RequestParam String nombres,
            @RequestParam String apellidos,
            @RequestParam(required = false) Integer edad,
            @RequestParam(required = false) String fechaNacimiento,
            @RequestParam(required = false) String lugarNacimiento,
            @RequestParam(required = false) String direccion,
            @RequestParam(required = false) String estadoCivil,
            @RequestParam(required = false) String ocupacion,
            @RequestParam(required = false) String religion,
            @RequestParam(required = false) String dpi,
            @RequestParam(required = false) String nit,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String email,
            @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
            @RequestParam(name = "confirmarDuplicado", required = false, defaultValue = "false") boolean confirmarDuplicado,
            RedirectAttributes ra,
            Model model
    ) {

        Usuario usuarioActual = getUsuarioActual();
        Clinica clinica = usuarioActual.getClinica();

        Paciente paciente = new Paciente();
        paciente.setNombres(nombres);
        paciente.setApellidos(apellidos);
        paciente.setEdad(edad);

        LocalDate fechaNacimientoValue = null;
        if (fechaNacimiento != null && !fechaNacimiento.isBlank()) {
            fechaNacimientoValue = LocalDate.parse(fechaNacimiento);
            paciente.setFechaNacimiento(fechaNacimientoValue);
        }

        paciente.setLugarNacimiento(lugarNacimiento);
        paciente.setDireccion(direccion);
        paciente.setEstadoCivil(estadoCivil);
        paciente.setOcupacion(ocupacion);
        paciente.setReligion(religion);
        paciente.setDpi(dpi);
        paciente.setNit(nit);
        paciente.setTelefono(telefono);
        paciente.setEmail(email);
        paciente.setClinica(clinica);

        String nombresNorm = normalizarTextoBasico(nombres);
        String apellidosNorm = normalizarTextoBasico(apellidos);
        String dpiNorm = normalizarDpi(dpi);
        String telefonoNorm = normalizarTelefono(telefono);
        String emailNorm = normalizarEmail(email);

        if (nombresNorm == null) {
            model.addAttribute("paciente", paciente);
            model.addAttribute("errMsg", "Debes ingresar los nombres del paciente.");
            return "pacientes/nuevo";
        }
        if (apellidosNorm == null) {
            model.addAttribute("paciente", paciente);
            model.addAttribute("errMsg", "Debes ingresar los apellidos del paciente.");
            return "pacientes/nuevo";
        }
        if (edad == null || edad < 0) {
            model.addAttribute("paciente", paciente);
            model.addAttribute("errMsg", "Debes ingresar la edad del paciente.");
            return "pacientes/nuevo";
        }

        Paciente duplicadoEstricto = buscarDuplicadoEstrictoPorIdentidad(
                clinica != null ? clinica.getId() : null,
                nombresNorm,
                apellidosNorm,
                edad,
                dpiNorm
        );
        if (duplicadoEstricto != null) {
            model.addAttribute("paciente", paciente);
            model.addAttribute("duplicadosDetectados", List.of(toPosibleDuplicado(
                    duplicadoEstricto,
                    normalizarDpi(duplicadoEstricto.getDpi()) != null ? "Mismo DPI" : "Nombre completo + edad"
            )));
            model.addAttribute("mostrarAlertaDuplicados", true);
            model.addAttribute("errMsg", "Este paciente ya existe. Usa \"Paciente registrado\" para evitar duplicados.");
            return "pacientes/nuevo";
        }

        try {
            paciente.setNombres(nombresNorm);
            paciente.setApellidos(apellidosNorm);
            paciente.setDpi(dpiNorm);
            paciente.setTelefono(telefonoNorm);
            paciente.setEmail(emailNorm);

            paciente = pacienteRepository.save(paciente);

            if (fotoPerfil != null && !fotoPerfil.isEmpty()) {
                pacienteArchivoStorageService.guardarFotoPerfil(
                        paciente,
                        fotoPerfil,
                        usuarioActual.getUsername()
                );
            }

            ra.addFlashAttribute("okMsg", "Paciente creado correctamente.");
            return "redirect:/pacientes/" + paciente.getId() + "/atencion";

        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("errMsg", "Ya existe un paciente registrado con ese DPI.");
            return "redirect:/pacientes/nuevo?error=dpi";
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("errMsg", ex.getMessage());
            return "redirect:/pacientes/nuevo";
        }
    }

    public record DuplicadoRevisionRow(
            Long idA,
            String nombreA,
            String dpiA,
            Long idB,
            String nombreB,
            String dpiB,
            String coincidencia
    ) {}

    private List<DuplicadoRevisionRow> construirRevisionDuplicados(List<Paciente> pacientes) {
        LinkedHashMap<String, List<Paciente>> porDpi = new LinkedHashMap<>();
        LinkedHashMap<String, List<Paciente>> porNombreTelefono = new LinkedHashMap<>();
        LinkedHashMap<String, List<Paciente>> porNombreCorreo = new LinkedHashMap<>();
        LinkedHashMap<String, List<Paciente>> porNombreEdad = new LinkedHashMap<>();

        for (Paciente p : pacientes) {
            if (p == null || p.getId() == null) continue;

            String nombres = normalizarTextoComparacionInterna(p.getNombres());
            String apellidos = normalizarTextoComparacionInterna(p.getApellidos());
            String nombreKey = (nombres == null || apellidos == null) ? null : (nombres + "|" + apellidos);

            String dpi = normalizarTextoComparacionInterna(normalizarDpi(p.getDpi()));
            if (dpi != null) {
                porDpi.computeIfAbsent(dpi, k -> new ArrayList<>()).add(p);
            }

            String tel = normalizarTextoComparacionInterna(normalizarTelefono(p.getTelefono()));
            if (nombreKey != null && tel != null) {
                porNombreTelefono.computeIfAbsent(nombreKey + "|" + tel, k -> new ArrayList<>()).add(p);
            }

            String email = normalizarTextoComparacionInterna(normalizarEmail(p.getEmail()));
            if (nombreKey != null && email != null) {
                porNombreCorreo.computeIfAbsent(nombreKey + "|" + email, k -> new ArrayList<>()).add(p);
            }

            Integer edad = p.getEdadCalculada() != null ? p.getEdadCalculada() : p.getEdad();
            if (nombreKey != null && edad != null && edad >= 0) {
                porNombreEdad.computeIfAbsent(nombreKey + "|" + edad, k -> new ArrayList<>()).add(p);
            }
        }

        List<DuplicadoRevisionRow> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        agregarDuplicadosDesdeMapa(porDpi, "Mismo DPI", out, seen);
        agregarDuplicadosDesdeMapa(porNombreTelefono, "Nombre + Apellidos + Telefono", out, seen);
        agregarDuplicadosDesdeMapa(porNombreCorreo, "Nombre + Apellidos + Correo", out, seen);
        agregarDuplicadosDesdeMapa(porNombreEdad, "Nombre + Apellidos + Edad", out, seen);

        out.sort(Comparator
                .comparing(DuplicadoRevisionRow::coincidencia, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DuplicadoRevisionRow::nombreA, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    private void agregarDuplicadosDesdeMapa(
            LinkedHashMap<String, List<Paciente>> mapa,
            String coincidencia,
            List<DuplicadoRevisionRow> out,
            Set<String> seen
    ) {
        for (List<Paciente> grupo : mapa.values()) {
            if (grupo == null || grupo.size() < 2) continue;

            for (int i = 0; i < grupo.size(); i++) {
                for (int j = i + 1; j < grupo.size(); j++) {
                    Paciente a = grupo.get(i);
                    Paciente b = grupo.get(j);
                    if (a == null || b == null || a.getId() == null || b.getId() == null) continue;

                    Long min = Math.min(a.getId(), b.getId());
                    Long max = Math.max(a.getId(), b.getId());
                    String key = coincidencia + ":" + min + ":" + max;
                    if (!seen.add(key)) continue;

                    out.add(new DuplicadoRevisionRow(
                            a.getId(),
                            (safe(a.getNombres()) + " " + safe(a.getApellidos())).trim(),
                            safe(a.getDpi()),
                            b.getId(),
                            (safe(b.getNombres()) + " " + safe(b.getApellidos())).trim(),
                            safe(b.getDpi()),
                            coincidencia
                    ));
                }
            }
        }
    }

    private String normalizarTextoComparacionInterna(String valor) {
        if (valor == null) return null;
        String clean = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
        return clean.isBlank() ? null : clean;
    }

    private String normalizarBusquedaPaciente(String valor) {
        String clean = normalizarTextoComparacionInterna(valor);
        if (clean == null) return null;
        String sinEspacios = clean.replace(" ", "");
        return sinEspacios.isBlank() ? null : sinEspacios;
    }

    private Page<Paciente> buscarCoincidenciaExactaPacientePage(Long clinicaId, String textoNormalizado, Pageable pageable) {
        List<Paciente> coincidencias = buscarCoincidenciaExactaPaciente(clinicaId, textoNormalizado);
        if (coincidencias == null) {
            return null;
        }
        return new org.springframework.data.domain.PageImpl<>(coincidencias, pageable, coincidencias.size());
    }

    private List<Paciente> buscarCoincidenciaExactaPaciente(Long clinicaId, String textoNormalizado) {
        if (textoNormalizado == null || !textoNormalizado.matches("\\d+")) {
            return null;
        }

        if (clinicaId != null) {
            Optional<Paciente> porDpi = pacienteRepository.findByDpiAndClinica_Id(textoNormalizado, clinicaId);
            if (porDpi.isPresent()) {
                return List.of(porDpi.get());
            }

            try {
                Optional<Paciente> porId = pacienteRepository.findByIdAndClinica_Id(Long.parseLong(textoNormalizado), clinicaId);
                if (porId.isPresent()) {
                    return List.of(porId.get());
                }
            } catch (NumberFormatException ignored) {
                return null;
            }
            return null;
        }

        Optional<Paciente> porDpi = pacienteRepository.findByDpi(textoNormalizado);
        if (porDpi.isPresent()) {
            return List.of(porDpi.get());
        }

        try {
            return pacienteRepository.findById(Long.parseLong(textoNormalizado))
                    .map(List::of)
                    .orElse(null);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void fusionarDatosBasicosPaciente(Paciente destino, Paciente origen) {
        if (destino == null || origen == null) return;

        destino.setNombres(firstNonBlank(destino.getNombres(), origen.getNombres()));
        destino.setApellidos(firstNonBlank(destino.getApellidos(), origen.getApellidos()));
        destino.setDpi(firstNonBlank(destino.getDpi(), origen.getDpi()));
        destino.setTelefono(firstNonBlank(destino.getTelefono(), origen.getTelefono()));
        destino.setEmail(firstNonBlank(destino.getEmail(), origen.getEmail()));
        destino.setNit(firstNonBlank(destino.getNit(), origen.getNit()));
        destino.setDireccion(firstNonBlank(destino.getDireccion(), origen.getDireccion()));
        destino.setLugarNacimiento(firstNonBlank(destino.getLugarNacimiento(), origen.getLugarNacimiento()));
        destino.setEstadoCivil(firstNonBlank(destino.getEstadoCivil(), origen.getEstadoCivil()));
        destino.setOcupacion(firstNonBlank(destino.getOcupacion(), origen.getOcupacion()));
        destino.setReligion(firstNonBlank(destino.getReligion(), origen.getReligion()));

        if (destino.getEdad() == null && origen.getEdad() != null && origen.getEdad() >= 0) {
            destino.setEdad(origen.getEdad());
        }
        if (destino.getFechaNacimiento() == null && origen.getFechaNacimiento() != null) {
            destino.setFechaNacimiento(origen.getFechaNacimiento());
        }

        if (!destino.isTieneFotoPerfil() && origen.isTieneFotoPerfil()) {
            destino.setFotoPerfilPath(origen.getFotoPerfilPath());
            destino.setFotoPerfilNombreOriginal(origen.getFotoPerfilNombreOriginal());
            destino.setFotoPerfilActualizadaEn(origen.getFotoPerfilActualizadaEn());
        }
    }

    private void moverReferenciasPacienteDuplicado(Paciente destino, Paciente origen, Long clinicaId) {
        List<Cita> citas = (clinicaId != null)
                ? citaRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, origen.getId())
                : citaRepository.findAll().stream()
                .filter(c -> c.getPaciente() != null && Objects.equals(c.getPaciente().getId(), origen.getId()))
                .toList();
        if (!citas.isEmpty()) {
            citas.forEach(c -> c.setPaciente(destino));
            citaRepository.saveAll(citas);
        }

        List<CalProcedimiento> procedimientos = (clinicaId != null)
                ? calProcedimientoRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, origen.getId())
                : calProcedimientoRepository.findAll().stream()
                .filter(p -> p.getPaciente() != null && Objects.equals(p.getPaciente().getId(), origen.getId()))
                .toList();
        if (!procedimientos.isEmpty()) {
            String nombreDestino = (safe(destino.getNombres()) + " " + safe(destino.getApellidos())).trim();
            for (CalProcedimiento procedimiento : procedimientos) {
                procedimiento.setPaciente(destino);
                if (!nombreDestino.isBlank()) {
                    procedimiento.setPacienteNombreSnapshot(nombreDestino);
                }
                if (destino.getEdadCalculada() != null) {
                    procedimiento.setPacienteEdadSnapshot(destino.getEdadCalculada());
                }
                if (!safe(destino.getDpi()).isBlank()) {
                    procedimiento.setPacienteDpiSnapshot(destino.getDpi());
                }
            }
            calProcedimientoRepository.saveAll(procedimientos);
        }

        List<HistorialMedico> historial = historialMedicoRepository.findByPacienteId(origen.getId());
        if (!historial.isEmpty()) {
            historial.forEach(h -> h.setPaciente(destino));
            historialMedicoRepository.saveAll(historial);
        }

        List<ImagenPaciente> imagenes = imagenPacienteRepository.findAll().stream()
                .filter(img -> img.getPaciente() != null && Objects.equals(img.getPaciente().getId(), origen.getId()))
                .toList();
        if (!imagenes.isEmpty()) {
            imagenes.forEach(img -> img.setPaciente(destino));
            imagenPacienteRepository.saveAll(imagenes);
        }

        List<Receta> recetas = recetaRepository.findByPacienteId(origen.getId());
        if (!recetas.isEmpty()) {
            recetas.forEach(r -> r.setPaciente(destino));
            recetaRepository.saveAll(recetas);
        }

        HistoriaClinica historiaDestino = historiaClinicaRepository.findByPacienteId(destino.getId()).orElse(null);
        HistoriaClinica historiaOrigen = historiaClinicaRepository.findByPacienteId(origen.getId()).orElse(null);
        if (historiaDestino == null && historiaOrigen != null) {
            historiaOrigen.setPaciente(destino);
            historiaClinicaRepository.save(historiaOrigen);
        } else if (historiaDestino != null && historiaOrigen != null) {
            fusionarHistoriaClinica(historiaDestino, historiaOrigen);
            historiaClinicaRepository.save(historiaDestino);
            historiaClinicaRepository.delete(historiaOrigen);
        }

        List<CobroCuentaHospitalaria> cobros = (clinicaId != null)
                ? cobroCuentaHospitalariaRepository.findByClinica_IdAndPacienteIdOrderByFechaHoraDesc(clinicaId, origen.getId())
                : cobroCuentaHospitalariaRepository.findAll().stream()
                .filter(c -> Objects.equals(c.getPacienteId(), origen.getId()))
                .toList();
        if (!cobros.isEmpty()) {
            String nombreDestino = (safe(destino.getNombres()) + " " + safe(destino.getApellidos())).trim();
            for (CobroCuentaHospitalaria cobro : cobros) {
                cobro.setPacienteId(destino.getId());
                if (!nombreDestino.isBlank()) {
                    cobro.setPacienteNombre(nombreDestino);
                }
                if (!safe(destino.getDpi()).isBlank()) {
                    cobro.setPacienteDpi(destino.getDpi());
                }
                if (destino.getEdadCalculada() != null) {
                    cobro.setPacienteEdad(destino.getEdadCalculada());
                }
            }
            cobroCuentaHospitalariaRepository.saveAll(cobros);
        }
    }

    private void fusionarHistoriaClinica(HistoriaClinica destino, HistoriaClinica origen) {
        if (destino == null || origen == null) return;

        destino.setMotivoConsulta(firstNonBlank(destino.getMotivoConsulta(), origen.getMotivoConsulta()));
        destino.setEnfermedadActual(firstNonBlank(destino.getEnfermedadActual(), origen.getEnfermedadActual()));
        destino.setAntecedentesMedicos(firstNonBlank(destino.getAntecedentesMedicos(), origen.getAntecedentesMedicos()));
        destino.setAntecedentesQuirurgicos(firstNonBlank(destino.getAntecedentesQuirurgicos(), origen.getAntecedentesQuirurgicos()));
        destino.setAntecedentesAlergicos(firstNonBlank(destino.getAntecedentesAlergicos(), origen.getAntecedentesAlergicos()));
        destino.setAntecedentesTraumaticos(firstNonBlank(destino.getAntecedentesTraumaticos(), origen.getAntecedentesTraumaticos()));
        destino.setAntecedentesGinecobstetricos(firstNonBlank(destino.getAntecedentesGinecobstetricos(), origen.getAntecedentesGinecobstetricos()));
        destino.setAntecedentesViciosHabitos(firstNonBlank(destino.getAntecedentesViciosHabitos(), origen.getAntecedentesViciosHabitos()));
        destino.setRevisionSistemas(firstNonBlank(destino.getRevisionSistemas(), origen.getRevisionSistemas()));
        destino.setExamenPA(firstNonBlank(destino.getExamenPA(), origen.getExamenPA()));
        destino.setExamenFc(firstNonBlank(destino.getExamenFc(), origen.getExamenFc()));
        destino.setExamenFr(firstNonBlank(destino.getExamenFr(), origen.getExamenFr()));
        destino.setExamenT(firstNonBlank(destino.getExamenT(), origen.getExamenT()));
        destino.setExamenSo2(firstNonBlank(destino.getExamenSo2(), origen.getExamenSo2()));
        destino.setExamenFisicoDescripcion(firstNonBlank(destino.getExamenFisicoDescripcion(), origen.getExamenFisicoDescripcion()));
        destino.setImpresionClinica(firstNonBlank(destino.getImpresionClinica(), origen.getImpresionClinica()));
        destino.setPlanAccion(firstNonBlank(destino.getPlanAccion(), origen.getPlanAccion()));
    }

    private boolean tieneRelacionClinicaActiva(Long pacienteId, Long clinicaId) {
        if (pacienteId == null) return false;

        boolean tieneCitas = (clinicaId != null)
                ? !citaRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, pacienteId).isEmpty()
                : citaRepository.findAll().stream()
                .anyMatch(c -> c.getPaciente() != null && Objects.equals(c.getPaciente().getId(), pacienteId));
        if (tieneCitas) return true;

        boolean tieneProcedimientos = (clinicaId != null)
                ? !calProcedimientoRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, pacienteId).isEmpty()
                : calProcedimientoRepository.findAll().stream()
                .anyMatch(p -> p.getPaciente() != null && Objects.equals(p.getPaciente().getId(), pacienteId));
        if (tieneProcedimientos) return true;

        if (!historialMedicoRepository.findByPacienteId(pacienteId).isEmpty()) return true;
        if (historiaClinicaRepository.findByPacienteId(pacienteId).isPresent()) return true;
        if (!recetaRepository.findByPacienteId(pacienteId).isEmpty()) return true;

        boolean tieneImagenes = imagenPacienteRepository.findAll().stream()
                .anyMatch(img -> img.getPaciente() != null && Objects.equals(img.getPaciente().getId(), pacienteId));
        if (tieneImagenes) return true;

        boolean tieneCobros = (clinicaId != null)
                ? !cobroCuentaHospitalariaRepository.findByClinica_IdAndPacienteIdOrderByFechaHoraDesc(clinicaId, pacienteId).isEmpty()
                : cobroCuentaHospitalariaRepository.findAll().stream()
                .anyMatch(c -> Objects.equals(c.getPacienteId(), pacienteId));
        return tieneCobros;
    }

    // ========= INFO COMPLETA =========
    @GetMapping("/pacientes/{id}/info")
    public String infoPaciente(@PathVariable Long id,
                               @RequestParam(required = false, defaultValue = "false") boolean edit,
                               Model model) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(id)
                .orElseGet(() -> new HistoriaClinica(paciente));

        HistorialMedico ultima = getUltimaAtencion(paciente.getId());
        LocalDateTime ultimaFecha = (ultima != null ? ultima.getFechaCreacion() : null);

        model.addAttribute("paciente", paciente);
        model.addAttribute("historiaClinica", historia);

        model.addAttribute("ultimaAtencion", ultima);
        model.addAttribute("ultimaAtencionFecha", ultimaFecha);
        model.addAttribute("hasAtencion", ultimaFecha != null);

        model.addAttribute("editMode", edit);

        model.addAttribute("activeTab", "info");
        model.addAttribute("activePacienteTab", "info");

        return "pacientes/info";
    }

    @PostMapping("/pacientes/{id}/info")
    public String actualizarInfoPaciente(@PathVariable Long id,
                                         @RequestParam String nombres,
                                         @RequestParam String apellidos,
                                         @RequestParam(required = false) Integer edad,
                                         @RequestParam(required = false) String fechaNacimiento,
                                         @RequestParam(required = false) String lugarNacimiento,
                                         @RequestParam(required = false) String direccion,
                                         @RequestParam(required = false) String estadoCivil,
                                         @RequestParam(required = false) String ocupacion,
                                         @RequestParam(required = false) String religion,
                                         @RequestParam(required = false) String dpi,
                                         @RequestParam(required = false) String nit,
                                         @RequestParam(required = false) String telefono,
                                         @RequestParam(required = false) String email,
                                         @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
                                         @RequestParam(name = "eliminarFotoPerfil", required = false, defaultValue = "false") boolean eliminarFotoPerfil,
                                         RedirectAttributes ra) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        Usuario usuarioActual = getUsuarioActual();

        paciente.setNombres(nombres);
        paciente.setApellidos(apellidos);
        paciente.setEdad(edad);

        if (fechaNacimiento != null && !fechaNacimiento.isBlank()) {
            paciente.setFechaNacimiento(LocalDate.parse(fechaNacimiento));
        } else {
            paciente.setFechaNacimiento(null);
        }

        paciente.setLugarNacimiento(lugarNacimiento);
        paciente.setDireccion(direccion);
        paciente.setEstadoCivil(estadoCivil);
        paciente.setOcupacion(ocupacion);
        paciente.setReligion(religion);
        paciente.setDpi(dpi);
        paciente.setNit(nit);
        paciente.setTelefono(telefono);
        paciente.setEmail(email);

        try {
            pacienteRepository.save(paciente);

            if (eliminarFotoPerfil && paciente.isTieneFotoPerfil()) {
                pacienteArchivoStorageService.eliminarFotoPerfil(
                        paciente,
                        usuarioActual.getUsername()
                );
            }

            if (fotoPerfil != null && !fotoPerfil.isEmpty()) {
                pacienteArchivoStorageService.guardarFotoPerfil(
                        paciente,
                        fotoPerfil,
                        usuarioActual.getUsername()
                );
            }

            ra.addFlashAttribute("okMsg", "Información del paciente actualizada correctamente.");
            return "redirect:/pacientes/" + id + "/info";

        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("errMsg", "Ya existe un paciente registrado con ese DPI.");
            return "redirect:/pacientes/" + id + "/info?edit=true";
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("errMsg", ex.getMessage());
            return "redirect:/pacientes/" + id + "/info?edit=true";
        }
    }

    @GetMapping("/pacientes/{id}/foto-perfil")
    public ResponseEntity<byte[]> verFotoPerfilPaciente(@PathVariable Long id) throws IOException {
        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        if (!paciente.isTieneFotoPerfil()) {
            return ResponseEntity.notFound().build();
        }

        byte[] bytes = pacienteArchivoStorageService.descargarFotoPerfil(paciente);
        String contentType = pacienteArchivoStorageService.detectarContentTypeFotoPerfil(paciente);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(bytes);
    }

    // ========= HISTORIAL (LISTA) =========
    @GetMapping("/pacientes/{id}/historial")
    @Transactional(readOnly = true)
    public String historialPaciente(@PathVariable Long id, Model model) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);

        List<AtencionMedicaHistorialItem> atencionesMedicas = new java.util.ArrayList<>();
        List<ConsultaHistorialItem> consultasMedicas = new java.util.ArrayList<>();
        List<CirugiaHistorialItem> cirugias = new java.util.ArrayList<>();
        List<CuentaHospitalariaHistorialItem> cuentasHospitalarias = new java.util.ArrayList<>();

        if (clinicaId != null) {
            atencionesMedicas = historialMedicoRepository
                    .findByPacienteId(id)
                    .stream()
                    .sorted(Comparator.comparing(HistorialMedico::getFechaCreacion,
                            Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                    .map(h -> new AtencionMedicaHistorialItem(
                            h.getId(),
                            h.getFechaCreacion(),
                            extraerMotivoConsulta(h.getDescripcion(), h.getTitulo()),
                            resolveDoctorAtencionEnHistorial(h)
                    ))
                    .collect(Collectors.toList());

            consultasMedicas = citaRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, id)
                    .stream()
                    .map(cita -> new ConsultaHistorialItem(
                            cita.getId(),
                            cita.getFechaHora(),
                            extraerMotivoConsultaDesdeCita(cita.getMotivo()),
                            valueOrDash(firstNonBlank(
                                    cita.getDoctorAsignado(),
                                    cita.getDoctorAgenda() != null ? cita.getDoctorAgenda().getNombreConTitulo() : "",
                                    cita.getDoctor() != null ? cita.getDoctor().getNombreCompleto() : ""
                            )),
                            valueOrDash(cita.getDoctorSuplente())
                    ))
                    .collect(Collectors.toList());

            List<CalProcedimiento> procedimientosPaciente = calProcedimientoRepository
                    .findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, id);

            java.util.Set<Long> notasCuentaVinculadas = procedimientosPaciente.stream()
                    .map(CalProcedimiento::getNotaOperatoriaCuentaId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            cirugias = procedimientosPaciente
                    .stream()
                    .map(c -> new CirugiaHistorialItem(
                            c.getId(),
                            c.getFechaHora(),
                            valueOrDash(firstNonBlank(c.getTituloCirugiaSnapshot(), c.getDxPostOp(), c.getDxPreOp())),
                            resolveCirugiaDoctorPrincipal(c),
                            "/cirugias/" + c.getId() + "#notaProcedimiento",
                            "/cirugias/" + c.getId() + "#notaEvolucion"
                    ))
                    .collect(Collectors.toCollection(java.util.ArrayList::new));

            List<CobroCuentaHospitalaria> cobrosHospitalarios = cobroCuentaHospitalariaRepository
                    .findByClinica_IdAndPacienteIdOrderByFechaHoraDesc(clinicaId, id)
                    .stream()
                    .collect(Collectors.toCollection(java.util.ArrayList::new));

            // Compatibilidad: recupera cobros antiguos que quedaron sin pacienteId,
            // pero sí tienen datos que coinciden con el paciente actual.
            List<CobroCuentaHospitalaria> cobrosSinPacienteId = cobroCuentaHospitalariaRepository
                    .findByClinica_IdOrderByFechaHoraDesc(clinicaId)
                    .stream()
                    .filter(c -> c != null && !Objects.equals(c.getPacienteId(), id))
                    .filter(c -> coincideCobroSinPacienteIdConPaciente(c, paciente))
                    .toList();

            java.util.LinkedHashMap<Long, CobroCuentaHospitalaria> cobrosUnicos = new java.util.LinkedHashMap<>();
            for (CobroCuentaHospitalaria c : cobrosHospitalarios) {
                if (c != null && c.getId() != null) {
                    cobrosUnicos.put(c.getId(), c);
                }
            }
            for (CobroCuentaHospitalaria c : cobrosSinPacienteId) {
                if (c != null && c.getId() != null) {
                    cobrosUnicos.putIfAbsent(c.getId(), c);
                }
            }

            cuentasHospitalarias = cobrosUnicos.values().stream()
                    .sorted(Comparator.comparing(
                            CobroCuentaHospitalaria::getFechaHora,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ).reversed())
                    .map(c -> new CuentaHospitalariaHistorialItem(
                            c.getId(),
                            c.getFechaHora(),
                            valueOrDash(c.getDiagnostico()),
                            c.getTotal() != null ? c.getTotal() : java.math.BigDecimal.ZERO,
                            c.getModulo() != null ? c.getModulo().name() : "",
                            buildHistorialCuentaPdfUrl(c)
                    ))
                    .collect(Collectors.toList());

            java.util.Map<Long, List<NotaOperatoriaCuenta>> notasFinalizadasPorHabitacion = new java.util.HashMap<>();

            for (CobroCuentaHospitalaria cobro : cobrosUnicos.values()) {
                if (cobro == null
                        || cobro.getHabitacionId() == null
                        || cobro.getModulo() != CobroCuentaHospitalaria.ModuloCuentaHospitalaria.GASTOS_MEDICOS) {
                    continue;
                }

                List<NotaOperatoriaCuenta> notasHabitacion = notasFinalizadasPorHabitacion.computeIfAbsent(
                        cobro.getHabitacionId(),
                        habitacionId -> notaOperatoriaCuentaRepository
                                .findByClinica_IdAndHabitacionIdAndFinalizadaTrueAndCirugiaPrincipalIdIsNullOrderByFinalizadaAtDesc(
                                        clinicaId,
                                        habitacionId
                                )
                );

                NotaOperatoriaCuenta notaCoincidente = resolveNotaCuentaDesdeCobro(cobro, notasHabitacion, notasCuentaVinculadas);
                if (notaCoincidente == null || notaCoincidente.getId() == null) {
                    continue;
                }

                notasCuentaVinculadas.add(notaCoincidente.getId());
                cirugias.add(new CirugiaHistorialItem(
                        null,
                        resolveNotaOperatoriaCuentaFecha(notaCoincidente, cobro),
                        valueOrDash(firstNonBlank(
                                notaCoincidente.getDxPostOp(),
                                notaCoincidente.getDxPreOp(),
                                notaCoincidente.getNotaEvolucion(),
                                cobro.getDiagnostico()
                        )),
                        "Pendiente",
                        "/gastos-medicos/habitaciones/notas-cuenta/" + notaCoincidente.getId(),
                        "/gastos-medicos/habitaciones/notas-evolucion-cuenta/" + notaCoincidente.getId()
                ));
            }

            cirugias.sort(Comparator.comparing(
                    CirugiaHistorialItem::getFecha,
                    Comparator.nullsLast(Comparator.naturalOrder())
            ).reversed());
        }

        model.addAttribute("paciente", paciente);
        model.addAttribute("atencionesMedicas", atencionesMedicas);
        model.addAttribute("consultasMedicas", consultasMedicas);
        model.addAttribute("cirugias", cirugias);
        model.addAttribute("cuentasHospitalarias", cuentasHospitalarias);

        model.addAttribute("activeTab", "historial");
        model.addAttribute("activePacienteTab", "historial");

        return "pacientes/historial";
    }

    @PostMapping("/pacientes/{id}/historial/{notaId}/eliminar")
    public String eliminarHistorial(@PathVariable Long id,
                                    @PathVariable Long notaId) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        HistorialMedico nota = historialMedicoRepository.findById(notaId)
                .orElseThrow(() -> new RuntimeException("Nota de historial no encontrada"));

        if (nota.getPaciente() == null || nota.getPaciente().getId() == null || !nota.getPaciente().getId().equals(paciente.getId())) {
            throw new RuntimeException("La nota no pertenece al paciente indicado");
        }

        historialMedicoRepository.delete(nota);
        return "redirect:/pacientes/" + id + "/historial";
    }

    @GetMapping("/pacientes/{id}/historial/{notaId}")
    public String detalleHistorial(@PathVariable Long id,
                                   @PathVariable Long notaId,
                                   Model model) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        HistorialMedico nota = historialMedicoRepository.findById(notaId)
                .orElseThrow(() -> new RuntimeException("Nota de historial no encontrada"));

        if (nota.getPaciente() == null || nota.getPaciente().getId() == null || !nota.getPaciente().getId().equals(id)) {
            throw new RuntimeException("La nota no pertenece al paciente indicado");
        }

        ResumenAtencion resumen = parseResumenAtencion(nota.getDescripcion());

        List<ArchivoView> labs = resumen.labs.stream()
                .map(this::buildArchivoView)
                .collect(Collectors.toList());

        List<ArchivoView> varias = resumen.varias.stream()
                .map(this::buildArchivoView)
                .collect(Collectors.toList());

        String fechaNotaFmt = "";
        if (nota.getFechaCreacion() != null) {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            fechaNotaFmt = nota.getFechaCreacion().format(fmt);
        }

        model.addAttribute("paciente", paciente);
        model.addAttribute("nota", nota);
        model.addAttribute("fechaNotaFmt", fechaNotaFmt);

        model.addAttribute("resumen", resumen);
        model.addAttribute("labs", labs);
        model.addAttribute("varias", varias);

        model.addAttribute("historial", nota);
        model.addAttribute("laboratorios", labs);
        model.addAttribute("imagenes", varias);

        model.addAttribute("activeTab", "historial");
        model.addAttribute("activePacienteTab", "historial");

        return "pacientes/historial-detalle";
    }

    // ========= ATENCION =========
    @GetMapping("/pacientes/{id}/atencion")
    public String atenderPaciente(@PathVariable Long id,
                                  @RequestParam(required = false, defaultValue = "historia") String tab,
                                  Model model) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(id).orElse(null);
        if (historia == null) historia = new HistoriaClinica(paciente);

        LocalDateTime desde = getFechaInicioAtencionActual(paciente.getId());

        List<ImagenPaciente> labsAll = imagenPacienteRepository.findByPacienteIdAndTipo(id, TipoImagen.LABORATORIO);
        List<ImagenPaciente> variasAll = imagenPacienteRepository.findByPacienteIdAndTipo(id, TipoImagen.VARIA);

        List<ImagenPaciente> laboratorios = filtrarPorFecha(labsAll, desde);
        List<ImagenPaciente> imagenesVarias = filtrarPorFecha(variasAll, desde);

        model.addAttribute("paciente", paciente);
        model.addAttribute("historiaClinica", historia);

        model.addAttribute("laboratorios", laboratorios);
        model.addAttribute("imagenesVarias", imagenesVarias);
        model.addAttribute("doctoresAtencion", doctorRepository.findByActivoTrueOrderByNombreAsc());

        model.addAttribute("tab", normalizarTab(tab));

        model.addAttribute("activeTab", "atencion");
        model.addAttribute("activePacienteTab", "atencion");

        return "pacientes/atencion";
    }

    @GetMapping("/pacientes/{id}/post-guardar")
    public String postGuardarPaciente(@PathVariable Long id, Model model) {
        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        model.addAttribute("paciente", paciente);
        return "pacientes/post-guardar";
    }

    private String redirectAtencion(Long id, String tab) {
        if (tab == null || tab.isBlank()) return "redirect:/pacientes/" + id + "/atencion";
        String enc = URLEncoder.encode(tab, StandardCharsets.UTF_8);
        return "redirect:/pacientes/" + id + "/atencion?tab=" + enc;
    }

    // ========= ELIMINAR PACIENTE =========
    @PostMapping("/pacientes/{id}/eliminar")
    public String eliminarPaciente(@PathVariable Long id, RedirectAttributes ra) {
        Usuario usuarioActual = getUsuarioActual();
        if (usuarioActual == null || !usuarioActual.esAdmin()) {
            ra.addFlashAttribute("errMsg", "No es posible esta accion sin Administrador.");
            return "redirect:/pacientes";
        }

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        try {
            if (paciente.isTieneFotoPerfil()) {
                pacienteArchivoStorageService.eliminarFotoPerfil(
                        paciente,
                        usuarioActual.getUsername()
                );
            }
        } catch (Exception ignored) {
            // No detenemos la eliminación completa del paciente si falla la foto
        }

        // 1) Eliminar imágenes (BD + archivo)
        for (TipoImagen tipo : TipoImagen.values()) {
            List<ImagenPaciente> imgs = imagenPacienteRepository.findByPacienteIdAndTipo(id, tipo);
            for (ImagenPaciente img : imgs) {
                try {
                    pacienteArchivoStorageService.eliminarAdjunto(
                            img,
                            usuarioActual.getUsername(),
                            uploadRoot
                    );
                } catch (IOException ignored) {
                    // No detenemos la eliminación si un archivo no existe o falla
                }
            }
            if (!imgs.isEmpty()) {
                imagenPacienteRepository.deleteAll(imgs);
            }
        }

        // 2) Eliminar historial médico
        List<HistorialMedico> notas = historialMedicoRepository.findByPacienteId(id);
        if (notas != null && !notas.isEmpty()) {
            historialMedicoRepository.deleteAll(notas);
        }

        // 3) Eliminar historia clínica (si existe)
        historiaClinicaRepository.findByPacienteId(id).ifPresent(historiaClinicaRepository::delete);

        // 4) Eliminar paciente
        pacienteRepository.delete(paciente);

        ra.addFlashAttribute("okMsg", "Paciente eliminado correctamente.");
        return "redirect:/pacientes";
    }

    /**
     * Si por alguna razón llega un GET /pacientes/{id}/eliminar (por ejemplo URL pegada),
     * evitamos 404 y no eliminamos por GET.
     */
    @GetMapping("/pacientes/{id}/eliminar")
    public String eliminarPacienteGet(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("errMsg", "Para eliminar un paciente, usa el botón Eliminar.");
        return "redirect:/pacientes";
    }

    // ----- Datos generales (Atencion) -----
    @PostMapping("/pacientes/{id}/datos-generales")
    public String actualizarDatosGenerales(@PathVariable Long id,
                                           @RequestParam String nombres,
                                           @RequestParam String apellidos,
                                           @RequestParam(required = false) Integer edad,
                                           @RequestParam(required = false) String fechaNacimiento,
                                           @RequestParam(required = false) String lugarNacimiento,
                                           @RequestParam(required = false) String direccion,
                                           @RequestParam(required = false) String estadoCivil,
                                           @RequestParam(required = false) String ocupacion,
                                           @RequestParam(required = false) String religion,
                                           @RequestParam(required = false) String dpi,
                                           @RequestParam(required = false) String nit,
                                           @RequestParam(required = false) String telefono,
                                           @RequestParam(required = false) String email,
                                           @RequestParam(required = false) Long doctorAtencionId,
                                           @RequestParam(required = false) String accion,
                                           @RequestParam(required = false) String tab) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        paciente.setNombres(nombres);
        paciente.setApellidos(apellidos);
        paciente.setEdad(edad);

        if (fechaNacimiento != null && !fechaNacimiento.isBlank()) {
            paciente.setFechaNacimiento(LocalDate.parse(fechaNacimiento));
        } else {
            paciente.setFechaNacimiento(null);
        }

        paciente.setLugarNacimiento(lugarNacimiento);
        paciente.setDireccion(direccion);
        paciente.setEstadoCivil(estadoCivil);
        paciente.setOcupacion(ocupacion);
        paciente.setReligion(religion);
        paciente.setDpi(dpi);
        paciente.setNit(nit);
        paciente.setTelefono(telefono);
        paciente.setEmail(email);

        pacienteRepository.save(paciente);

        if ("finalizar".equalsIgnoreCase(accion)) {
            finalizarAtencion(paciente, doctorAtencionId);
            return "redirect:/pacientes/" + id + "/post-guardar";
        }

        return redirectAtencion(id, tab);
    }

    // ----- Historia clinica -----
    @PostMapping("/pacientes/{id}/historia-clinica")
    public String guardarHistoriaClinica(@PathVariable Long id,
                                         @RequestParam(required = false) String motivoConsulta,
                                         @RequestParam(required = false) String enfermedadActual,
                                         @RequestParam(required = false) String antecedentesMedicos,
                                         @RequestParam(required = false) String antecedentesQuirurgicos,
                                         @RequestParam(required = false) String antecedentesAlergicos,
                                         @RequestParam(required = false) String antecedentesTraumaticos,
                                         @RequestParam(required = false) String antecedentesGinecobstetricos,
                                         @RequestParam(required = false) String antecedentesViciosHabitos,
                                         @RequestParam(required = false) String revisionSistemas,
                                         @RequestParam(required = false) String examenPA,
                                         @RequestParam(required = false) String examenFc,
                                         @RequestParam(required = false) String examenFr,
                                         @RequestParam(required = false) String examenT,
                                         @RequestParam(required = false) String examenSo2,
                                         @RequestParam(required = false) String examenFisicoDescripcion,
                                         @RequestParam(required = false) String impresionClinica,
                                         @RequestParam(required = false) Long doctorAtencionId,
                                         @RequestParam(required = false) String accion,
                                         @RequestParam(required = false) String tab) {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);

        HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(id)
                .orElse(new HistoriaClinica(paciente));

        historia.setMotivoConsulta(motivoConsulta);
        historia.setEnfermedadActual(enfermedadActual);
        historia.setAntecedentesMedicos(antecedentesMedicos);
        historia.setAntecedentesQuirurgicos(antecedentesQuirurgicos);
        historia.setAntecedentesAlergicos(antecedentesAlergicos);
        historia.setAntecedentesTraumaticos(antecedentesTraumaticos);
        historia.setAntecedentesGinecobstetricos(antecedentesGinecobstetricos);
        historia.setAntecedentesViciosHabitos(antecedentesViciosHabitos);
        historia.setRevisionSistemas(revisionSistemas);

        historia.setExamenPA(examenPA);
        historia.setExamenFc(examenFc);
        historia.setExamenFr(examenFr);
        historia.setExamenT(examenT);
        historia.setExamenSo2(examenSo2);

        historia.setExamenFisicoDescripcion(examenFisicoDescripcion);
        historia.setImpresionClinica(impresionClinica);

        historiaClinicaRepository.save(historia);

        if ("finalizar".equalsIgnoreCase(accion)) {
            finalizarAtencion(paciente, doctorAtencionId);
            return "redirect:/pacientes/" + id + "/post-guardar";
        }

        return redirectAtencion(id, tab);
    }

    // ----- Laboratorios -----
    @PostMapping("/pacientes/{id}/laboratorios")
    public String subirLaboratorio(@PathVariable Long id,
                                   @RequestParam(required = false) String titulo,
                                   @RequestParam("archivo") MultipartFile archivo,
                                   @RequestParam(required = false) Long doctorAtencionId,
                                   @RequestParam(required = false) String accion,
                                   @RequestParam(required = false) String tab) throws IOException {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        Usuario usuarioActual = getUsuarioActual();

        if (archivo != null && !archivo.isEmpty()) {
            pacienteArchivoStorageService.guardarLaboratorio(
                    paciente,
                    titulo,
                    archivo,
                    usuarioActual.getUsername()
            );
        }

        if ("finalizar".equalsIgnoreCase(accion)) {
            finalizarAtencion(paciente, doctorAtencionId);
            return "redirect:/pacientes/" + id + "/post-guardar";
        }

        return redirectAtencion(id, tab);
    }

    // ----- Imagenes varias + Plan -----
    @PostMapping("/pacientes/{id}/imagenes-varias")
    public String subirImagenVarIa(@PathVariable Long id,
                                   @RequestParam(required = false) String titulo,
                                   @RequestParam(name = "archivo", required = false) MultipartFile archivo,
                                   @RequestParam(required = false) String planAccion,
                                   @RequestParam(required = false) Long doctorAtencionId,
                                   @RequestParam(required = false) String accion,
                                   @RequestParam(required = false) String tab) throws IOException {

        Paciente paciente = getPacienteDeClinicaOrThrow(id);
        Usuario usuarioActual = getUsuarioActual();

        HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(id)
                .orElse(new HistoriaClinica(paciente));
        historia.setPlanAccion(planAccion);
        historiaClinicaRepository.save(historia);

        if (archivo != null && !archivo.isEmpty()) {
            pacienteArchivoStorageService.guardarImagenVaria(
                    paciente,
                    titulo,
                    archivo,
                    usuarioActual.getUsername()
            );
        }

        if ("finalizar".equalsIgnoreCase(accion)) {
            finalizarAtencion(paciente, doctorAtencionId);
            return "redirect:/pacientes/" + id + "/post-guardar";
        }

        return redirectAtencion(id, tab);
    }

    // ----- Ver imagen -----
    @GetMapping("/imagenes-paciente/{imagenId}")
    public ResponseEntity<byte[]> verImagenPaciente(@PathVariable Long imagenId) throws IOException {

        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);

        ImagenPaciente imagen = imagenPacienteRepository.findById(imagenId)
                .orElseThrow(() -> new RuntimeException("Imagen no encontrada"));

        if (clinicaId != null) {
            if (imagen.getPaciente() == null || imagen.getPaciente().getClinica() == null
                    || !clinicaId.equals(imagen.getPaciente().getClinica().getId())) {
                return ResponseEntity.status(403).build();
            }
        }

        byte[] bytes = pacienteArchivoStorageService.descargarAdjunto(imagen, uploadRoot);
        String contentType = pacienteArchivoStorageService.detectarContentType(imagen, uploadRoot);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(bytes);
    }

    @PostMapping("/pacientes/{pacienteId}/imagenes-paciente/{imagenId}/eliminar")
    public String eliminarImagenPaciente(@PathVariable Long pacienteId,
                                         @PathVariable Long imagenId,
                                         @RequestParam(required = false) String tab) {

        Paciente paciente = getPacienteDeClinicaOrThrow(pacienteId);
        Usuario usuarioActual = getUsuarioActual();

        imagenPacienteRepository.findById(imagenId).ifPresent(imagen -> {
            if (imagen.getPaciente() == null || !paciente.getId().equals(imagen.getPaciente().getId())) return;

            try {
                pacienteArchivoStorageService.eliminarAdjunto(
                        imagen,
                        usuarioActual.getUsername(),
                        uploadRoot
                );
            } catch (IOException e) {
                e.printStackTrace();
            }
            imagenPacienteRepository.delete(imagen);
        });

        return redirectAtencion(pacienteId, tab);
    }

    // =========================================================
    // ====================== PDF (NUEVO) =======================
    // =========================================================

    // ✅ PDF SOLO de una nota (historial seleccionado)
    @GetMapping("/pacientes/{id}/historial/{notaId}/pdf")
    public ResponseEntity<byte[]> generarPdfHistorial(@PathVariable Long id, @PathVariable Long notaId) {
        try {
            Paciente paciente = getPacienteDeClinicaOrThrow(id);

            HistorialMedico nota = historialMedicoRepository.findById(notaId)
                    .orElseThrow(() -> new RuntimeException("Nota de historial no encontrada"));

            if (nota.getPaciente() == null || nota.getPaciente().getId() == null || !nota.getPaciente().getId().equals(paciente.getId())) {
                throw new RuntimeException("La nota no pertenece al paciente indicado");
            }

            byte[] pdfBytes = buildPdfFromNota(paciente, nota);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);

            String nombreCompleto = (nvl(paciente.getNombres()) + " " + nvl(paciente.getApellidos())).trim();
            LocalDate fecha = (nota.getFechaCreacion() != null ? nota.getFechaCreacion().toLocalDate() : LocalDate.now());
            String filename = sanitizeFilename(nombreCompleto) + "_" + fecha + ".pdf";

            headers.setContentDispositionFormData("attachment", filename);

            return ResponseEntity.ok().headers(headers).body(pdfBytes);

        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/pacientes/{pacienteId}/consultas/{consultaId}")
    public String detalleConsultaFinalizada(@PathVariable Long pacienteId,
                                            @PathVariable Long consultaId,
                                            Model model) {

        Paciente paciente = getPacienteDeClinicaOrThrow(pacienteId);

        HistorialMedico consulta = historialMedicoRepository
                .findByIdAndPacienteId(consultaId, pacienteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consulta no encontrada."));

        String medicoNombre = valueOrDash(firstNonBlank(
                extraerDoctorAtencion(consulta.getDescripcion()),
                consulta.getMedico() != null ? consulta.getMedico().getNombreCompleto() : ""
        ));

        model.addAttribute("paciente", paciente);
        model.addAttribute("consulta", consulta);
        model.addAttribute("medicoNombre", medicoNombre);

        model.addAttribute("activeTab", "historial");
        model.addAttribute("activePacienteTab", "historial");

        return "pacientes/consulta-detalle";
    }

    // (Opcional) compatibilidad si alguien pega /pacientes/{id}/pdf:
    // genera el PDF de la ultima atencion. (ya no lo mostramos en UI)
    @GetMapping("/pacientes/{id}/pdf")
    public ResponseEntity<byte[]> generarPdfUltimaAtencion(@PathVariable Long id) {
        try {
            Paciente paciente = getPacienteDeClinicaOrThrow(id);
            HistorialMedico ultima = getUltimaAtencion(id);
            if (ultima == null) return ResponseEntity.notFound().build();

            byte[] pdfBytes = buildPdfFromNota(paciente, ultima);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);

            String nombreCompleto = (nvl(paciente.getNombres()) + " " + nvl(paciente.getApellidos())).trim();
            LocalDate fecha = (ultima.getFechaCreacion() != null ? ultima.getFechaCreacion().toLocalDate() : LocalDate.now());
            String filename = sanitizeFilename(nombreCompleto) + "_" + fecha + ".pdf";

            headers.setContentDispositionFormData("attachment", filename);
            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    private byte[] buildPdfFromNota(Paciente paciente, HistorialMedico nota) throws Exception {

        ResumenAtencion resumen = parseResumenAtencion(nota.getDescripcion());

        List<ArchivoView> labs = resumen.labs.stream()
                .map(this::buildArchivoView)
                .collect(Collectors.toList());

        List<ArchivoView> varias = resumen.varias.stream()
                .map(this::buildArchivoView)
                .collect(Collectors.toList());

        Document document = new Document(PageSize.LETTER, 50, 50, 55, 55);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = PdfWriter.getInstance(document, baos);
        writer.setPageEvent(new PageBorderEvent(4.25f));

        document.open();
        PdfEstiloInstitucional.addLogoSiDisponible(document, 130f, 54f, Element.ALIGN_LEFT);

        Font title = PdfEstiloInstitucional.titulo(16);
        Font subtitle = PdfEstiloInstitucional.subtitulo(11);
        Font section = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, PdfEstiloInstitucional.COLOR_BANNER);
        Font normal = PdfEstiloInstitucional.normal(11);
        Font bold = PdfEstiloInstitucional.negrita(11);

        String nombreCompleto = (nvl(paciente.getNombres()) + " " + nvl(paciente.getApellidos())).trim();

        Paragraph pTitle = new Paragraph(nombreCompleto, title);
        pTitle.setAlignment(Element.ALIGN_CENTER);
        document.add(pTitle);

        String fechaStr = "";
        if (nota.getFechaCreacion() != null) {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            fechaStr = nota.getFechaCreacion().format(fmt);
        }

        Paragraph pSub = new Paragraph("Atencion medica" + (fechaStr.isBlank() ? "" : " - " + fechaStr), subtitle);
        pSub.setAlignment(Element.ALIGN_CENTER);
        document.add(pSub);

        String doctorPdf = firstNonBlank(
                extraerDoctorAtencion(nota.getDescripcion()),
                nota.getMedico() != null ? nota.getMedico().getNombreCompleto() : ""
        );
        if (!doctorPdf.isBlank()) {
            Paragraph pDoc = new Paragraph("Medico: " + doctorPdf, subtitle);
            pDoc.setAlignment(Element.ALIGN_CENTER);
            document.add(pDoc);
        }

        document.add(new Paragraph(" "));

        // Encabezado compacto (sin vacios)
        addSectionTitle(document, "Resumen", section);

        PdfPTable head = keyValueTable();
        addKVIfNotBlank(head, "ID paciente", String.valueOf(paciente.getId()), bold, normal);

        String dpi = !resumen.getDpi().isBlank() ? resumen.getDpi() : nvl(paciente.getDpi());
        String tel = !resumen.getTelefono().isBlank() ? resumen.getTelefono() : nvl(paciente.getTelefono());
        String dir = !resumen.getDireccion().isBlank() ? resumen.getDireccion() : nvl(paciente.getDireccion());

        addKVIfNotBlank(head, "DPI", dpi, bold, normal);
        addKVIfNotBlank(head, "Telefono", tel, bold, normal);
        addKVIfNotBlank(head, "Direccion", dir, bold, normal);

        document.add(head);

        // Historia clinica (solo keys con datos)
        addSectionTitle(document, "Historia clinica", section);

        boolean hayHistoria = (resumen.getHistoria() != null && !resumen.getHistoria().isEmpty());
        boolean hayExamen = (resumen.getExamen() != null && !resumen.getExamen().isEmpty());

        if (!hayHistoria && !hayExamen) {
            document.add(new Paragraph("No se registraron datos clinicos en esta atencion.", normal));
        } else {

            if (hayHistoria) {
                for (var e : resumen.getHistoria().entrySet()) {
                    String k = e.getKey();
                    String v = e.getValue();
                    if (v == null || v.isBlank()) continue;
                    addBlock(document, k, v, bold, normal);
                }
            }

            if (hayExamen) {
                document.add(new Paragraph("Examen fisico (valores)", bold));
                PdfPTable ef = keyValueTable();
                for (var e : resumen.getExamen().entrySet()) {
                    if (e.getValue() == null || e.getValue().isBlank()) continue;
                    addKVIfNotBlank(ef, e.getKey(), e.getValue(), bold, normal);
                }
                document.add(ef);
            }
        }

        // Laboratorios adjuntos
        addSectionTitle(document, "Laboratorios (adjuntos)", section);
        if (labs == null || labs.isEmpty()) {
            document.add(new Paragraph("No se cargaron laboratorios en esta atencion.", normal));
        } else {
            for (ArchivoView a : labs) {
                document.add(new Paragraph("Titulo: " + nvl(a.getTitulo()), bold));
                if (a.getFecha() != null && !a.getFecha().isBlank()) {
                    document.add(new Paragraph("Fecha: " + a.getFecha(), normal));
                }

                ImagenPaciente imgDb = imagenPacienteRepository.findById(a.getId()).orElse(null);
                if (imgDb != null && imgDb.getNombreArchivo() != null) {
                    if (a.isEsImagen()) {
                        try {
                            byte[] imageBytes = pacienteArchivoStorageService.descargarAdjunto(imgDb, uploadRoot);
                            Image img = Image.getInstance(imageBytes);
                            img.scaleToFit(500f, 400f);
                            img.setAlignment(Element.ALIGN_CENTER);
                            document.add(img);
                        } catch (Exception e) {
                            document.add(new Paragraph("[No se pudo renderizar el adjunto.]", normal));
                        }
                    } else {
                        document.add(new Paragraph("Adjunto: /imagenes-paciente/" + a.getId(), normal));
                    }
                } else {
                    document.add(new Paragraph("Adjunto: /imagenes-paciente/" + a.getId(), normal));
                }

                document.add(new Paragraph(" "));
            }
        }

        // Imagenes varias adjuntas
        addSectionTitle(document, "Imagenes / Plan (adjuntos)", section);
        if (varias == null || varias.isEmpty()) {
            document.add(new Paragraph("No se cargaron imagenes varias en esta atencion.", normal));
        } else {
            for (ArchivoView a : varias) {
                document.add(new Paragraph("Titulo: " + nvl(a.getTitulo()), bold));
                if (a.getFecha() != null && !a.getFecha().isBlank()) {
                    document.add(new Paragraph("Fecha: " + a.getFecha(), normal));
                }

                ImagenPaciente imgDb = imagenPacienteRepository.findById(a.getId()).orElse(null);
                if (imgDb != null && imgDb.getNombreArchivo() != null) {
                    Path imgPath = uploadRoot.resolve(imgDb.getNombreArchivo());
                    if (Files.exists(imgPath) && a.isEsImagen()) {
                        try {
                            Image img = Image.getInstance(Files.readAllBytes(imgPath));
                            img.scaleToFit(500f, 400f);
                            img.setAlignment(Element.ALIGN_CENTER);
                            document.add(img);
                        } catch (Exception e) {
                            document.add(new Paragraph("[No se pudo renderizar el adjunto.]", normal));
                        }
                    } else {
                        document.add(new Paragraph("Adjunto: /imagenes-paciente/" + a.getId(), normal));
                    }
                } else {
                    document.add(new Paragraph("Adjunto: /imagenes-paciente/" + a.getId(), normal));
                }

                document.add(new Paragraph(" "));
            }
        }

        document.close();
        return baos.toByteArray();
    }

    private String sanitizeFilename(String input) {
        if (input == null) return "paciente";
        String s = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        s = s.replaceAll("[^a-zA-Z0-9\\-_ ]", "");
        s = s.trim().replaceAll("\\s+", "_");
        s = s.replaceAll("_+", "_");
        if (s.isBlank()) return "paciente";
        return s;
    }

    // =========================================================
    // =============== FINALIZAR ATENCION =======================
    // =========================================================
    private void finalizarAtencion(Paciente paciente, Long doctorAtencionId) {
        try {
            Usuario usuarioActual = getUsuarioActual();
            String doctorAtencion = resolveDoctorAtencionNombre(doctorAtencionId, usuarioActual);

            LocalDateTime desde = getFechaInicioAtencionActual(paciente.getId());
            LocalDateTime ahora = LocalDateTime.now();

            HistoriaClinica historia = historiaClinicaRepository.findByPacienteId(paciente.getId()).orElse(null);

            List<ImagenPaciente> labsAll = imagenPacienteRepository.findByPacienteIdAndTipo(paciente.getId(), TipoImagen.LABORATORIO);
            List<ImagenPaciente> variasAll = imagenPacienteRepository.findByPacienteIdAndTipo(paciente.getId(), TipoImagen.VARIA);

            List<ImagenPaciente> labsActual = filtrarPorFecha(labsAll, desde);
            List<ImagenPaciente> variasActual = filtrarPorFecha(variasAll, desde);

            String titulo = "Atencion medica - " + ahora.toLocalDate();
            String descripcion = construirResumenAtencion(paciente, historia, labsActual, variasActual, doctorAtencion);

            HistorialMedico nota = new HistorialMedico();
            nota.setPaciente(paciente);
            nota.setMedico(usuarioActual);
            nota.setFechaCreacion(ahora);
            nota.setTitulo(titulo);
            nota.setDescripcion(descripcion);

            historialMedicoRepository.save(nota);

            if (historia != null) {
                limpiarHistoriaClinica(historia);
                historiaClinicaRepository.save(historia);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String construirResumenAtencion(Paciente p,
                                            HistoriaClinica h,
                                            List<ImagenPaciente> labs,
                                            List<ImagenPaciente> varias,
                                            String doctorAtencion) {

        StringBuilder sb = new StringBuilder();

        sb.append("PACIENTE: ").append(nvl(p.getNombres())).append(" ").append(nvl(p.getApellidos())).append("\n");
        sb.append("DPI: ").append(nvl(p.getDpi())).append(" | TELEFONO: ").append(nvl(p.getTelefono())).append("\n");
        sb.append("DOCTOR_ATENCION: ").append(nvl(doctorAtencion)).append("\n");
        sb.append("DIRECCION: ").append(nvl(p.getDireccion())).append("\n\n");

        sb.append("=== HISTORIA CLINICA ===\n");
        if (h == null) {
            sb.append("No hay historia clinica registrada.\n\n");
        } else {
            addLinea(sb, "Motivo de consulta", h.getMotivoConsulta());
            addLinea(sb, "Enfermedad actual", h.getEnfermedadActual());

            addLinea(sb, "Antecedentes medicos", h.getAntecedentesMedicos());
            addLinea(sb, "Antecedentes quirurgicos", h.getAntecedentesQuirurgicos());
            addLinea(sb, "Antecedentes alergicos", h.getAntecedentesAlergicos());
            addLinea(sb, "Antecedentes traumaticos", h.getAntecedentesTraumaticos());
            addLinea(sb, "Antecedentes ginecobstetricos", h.getAntecedentesGinecobstetricos());
            addLinea(sb, "Vicios y habitos", h.getAntecedentesViciosHabitos());
            addLinea(sb, "Revision por sistemas", h.getRevisionSistemas());

            sb.append("\n--- Examen fisico (valores) ---\n");
            addLinea(sb, "PA", h.getExamenPA());
            addLinea(sb, "FC", h.getExamenFc());
            addLinea(sb, "FR", h.getExamenFr());
            addLinea(sb, "T", h.getExamenT());
            addLinea(sb, "SO2", h.getExamenSo2());

            sb.append("\n");
            addLinea(sb, "Examen fisico - descripcion", h.getExamenFisicoDescripcion());
            addLinea(sb, "Impresion clinica", h.getImpresionClinica());
            addLinea(sb, "Plan de accion", h.getPlanAccion());
            sb.append("\n");
        }

        sb.append("=== LABORATORIOS (ATENCION) ===\n");
        if (labs == null || labs.isEmpty()) {
            sb.append("No se cargaron laboratorios.\n\n");
        } else {
            for (ImagenPaciente img : labs) {
                sb.append("- ").append(nvl(img.getTitulo()));
                if (img.getFechaSubida() != null) sb.append(" (").append(img.getFechaSubida()).append(")");
                sb.append(" | Ver: /imagenes-paciente/").append(img.getId()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("=== IMAGENES VARIAS (ATENCION) ===\n");
        if (varias == null || varias.isEmpty()) {
            sb.append("No se cargaron imagenes varias.\n");
        } else {
            for (ImagenPaciente img : varias) {
                sb.append("- ").append(nvl(img.getTitulo()));
                if (img.getFechaSubida() != null) sb.append(" (").append(img.getFechaSubida()).append(")");
                sb.append(" | Ver: /imagenes-paciente/").append(img.getId()).append("\n");
            }
        }

        return sb.toString();
    }

    private void addLinea(StringBuilder sb, String k, String v) {
        if (v == null || v.isBlank()) return;
        sb.append(k).append(": ").append(v).append("\n");
    }

    private void limpiarHistoriaClinica(HistoriaClinica h) {
        h.setMotivoConsulta(null);
        h.setEnfermedadActual(null);
        h.setAntecedentesMedicos(null);
        h.setAntecedentesQuirurgicos(null);
        h.setAntecedentesAlergicos(null);
        h.setAntecedentesTraumaticos(null);
        h.setAntecedentesGinecobstetricos(null);
        h.setAntecedentesViciosHabitos(null);
        h.setRevisionSistemas(null);

        h.setExamenPA(null);
        h.setExamenFc(null);
        h.setExamenFr(null);
        h.setExamenT(null);
        h.setExamenSo2(null);

        h.setExamenFisicoDescripcion(null);
        h.setImpresionClinica(null);

        h.setPlanAccion(null);
    }

    private LocalDateTime getFechaInicioAtencionActual(Long pacienteId) {
        HistorialMedico ultima = getUltimaAtencion(pacienteId);
        return (ultima != null && ultima.getFechaCreacion() != null) ? ultima.getFechaCreacion() : null;
    }

    private HistorialMedico getUltimaAtencion(Long pacienteId) {
        List<HistorialMedico> notas = historialMedicoRepository.findByPacienteId(pacienteId);
        if (notas == null || notas.isEmpty()) return null;

        return notas.stream()
                .filter(n -> n.getFechaCreacion() != null)
                .max(Comparator.comparing(HistorialMedico::getFechaCreacion))
                .orElse(null);
    }

    private List<ImagenPaciente> filtrarPorFecha(List<ImagenPaciente> lista, LocalDateTime desde) {
        if (lista == null) return List.of();
        return lista.stream()
                .filter(Objects::nonNull)
                .filter(img -> {
                    if (desde == null) return true;
                    if (img.getFechaSubida() == null) return false;
                    return !img.getFechaSubida().isBefore(desde);
                })
                .sorted(Comparator.comparing(ImagenPaciente::getFechaSubida, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .collect(Collectors.toList());
    }

    private String normalizarTab(String tab) {
        if (tab == null) return "historia";
        tab = tab.trim().toLowerCase();

        return switch (tab) {
            case "historia", "labs", "plan", "datos" -> tab;
            default -> "historia";
        };
    }

    private Usuario getUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario actual no encontrado"));
    }

    private Paciente getPacienteDeClinicaOrThrow(Long pacienteId) {
        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null);

        if (clinicaId == null) {
            return pacienteRepository.findById(pacienteId)
                    .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));
        }

        return pacienteRepository.findByIdAndClinica_Id(pacienteId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));
    }

    // ===== Helpers PDF =====
    private void addSectionTitle(Document document, String text, Font font) throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100f);
        banner.setSpacingBefore(6f);
        banner.setSpacingAfter(6f);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6f);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(PdfEstiloInstitucional.COLOR_BANNER);
        banner.addCell(cell);
        document.add(banner);
    }

    private PdfPTable keyValueTable() throws DocumentException {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.setWidths(new float[]{1f, 2.2f});
        t.setSpacingAfter(10f);
        return t;
    }

    private void addKVIfNotBlank(PdfPTable t, String k, String v, Font bold, Font normal) {
        if (v == null || v.isBlank()) return;
        addKV(t, k, v, bold, normal);
    }

    private void addKV(PdfPTable t, String k, String v, Font bold, Font normal) {
        PdfPCell c1 = new PdfPCell(new Phrase(k, bold));
        c1.setBorder(Rectangle.BOX);
        c1.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        c1.setBackgroundColor(PdfEstiloInstitucional.COLOR_LABEL_INFO);
        c1.setPadding(6f);

        PdfPCell c2 = new PdfPCell(new Phrase(nvl(v), normal));
        c2.setBorder(Rectangle.BOX);
        c2.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        c2.setPadding(6f);

        t.addCell(c1);
        t.addCell(c2);
    }

    private void addBlock(Document document, String title, String body, Font bold, Font normal) throws DocumentException {
        if (body == null || body.isBlank()) return;
        document.add(new Paragraph(title + ":", bold));
        document.add(new Paragraph(nvl(body), normal));
        document.add(new Paragraph(" "));
    }

    private String nvl(String text) {
        return text != null ? text : "";
    }

    private static class PageBorderEvent extends PdfPageEventHelper {
        private final float lineWidth;

        PageBorderEvent(float lineWidth) {
            this.lineWidth = lineWidth;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            Rectangle page = document.getPageSize();

            float inset = 18f;

            cb.saveState();
            cb.setLineWidth(lineWidth);
            cb.setColorStroke(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
            cb.rectangle(
                    page.getLeft(inset),
                    page.getBottom(inset),
                    page.getRight(inset) - page.getLeft(inset),
                    page.getTop(inset) - page.getBottom(inset)
            );
            cb.stroke();
            cb.restoreState();
        }
    }

    // ===================== HELPERS DETALLE HISTORIAL =====================

    public static class ArchivoItem {
        private String titulo;
        private String fecha;
        private Long imagenId;

        public ArchivoItem(String titulo, String fecha, Long imagenId) {
            this.titulo = titulo;
            this.fecha = fecha;
            this.imagenId = imagenId;
        }

        public String getTitulo() { return titulo; }
        public String getFecha() { return fecha; }
        public Long getImagenId() { return imagenId; }
    }

    public static class ArchivoView {
        private Long id;
        private String titulo;
        private String fecha;
        private boolean esImagen;

        public ArchivoView(Long id, String titulo, String fecha, boolean esImagen) {
            this.id = id;
            this.titulo = titulo;
            this.fecha = fecha;
            this.esImagen = esImagen;
        }

        public Long getId() { return id; }
        public String getTitulo() { return titulo; }
        public String getFecha() { return fecha; }
        public String getFechaSubida() { return fecha; }
        public boolean isEsImagen() { return esImagen; }
    }

    public static class ResumenAtencion {

        private String nombrePaciente = "";
        private String dpi = "";
        private String telefono = "";
        private String direccion = "";

        private java.util.LinkedHashMap<String, String> historia = new java.util.LinkedHashMap<>();
        private java.util.LinkedHashMap<String, String> examen = new java.util.LinkedHashMap<>();

        private java.util.List<ArchivoItem> labs = new java.util.ArrayList<>();
        private java.util.List<ArchivoItem> varias = new java.util.ArrayList<>();

        public String getNombrePaciente() { return nombrePaciente; }
        public String getDpi() { return dpi; }
        public String getTelefono() { return telefono; }
        public String getDireccion() { return direccion; }

        public java.util.LinkedHashMap<String, String> getHistoria() { return historia; }
        public java.util.LinkedHashMap<String, String> getExamen() { return examen; }

        public java.util.List<ArchivoItem> getLabs() { return labs; }
        public java.util.List<ArchivoItem> getVarias() { return varias; }

        public void setNombrePaciente(String v) { this.nombrePaciente = v; }
        public void setDpi(String v) { this.dpi = v; }
        public void setTelefono(String v) { this.telefono = v; }
        public void setDireccion(String v) { this.direccion = v; }
    }

    private ResumenAtencion parseResumenAtencion(String descripcion) {

        ResumenAtencion r = new ResumenAtencion();
        if (descripcion == null) return r;

        String[] lines = descripcion.split("\\R");

        enum Sec { NONE, HISTORIA, LABS, VARIAS }
        Sec sec = Sec.NONE;

        java.util.Set<String> examKeys = java.util.Set.of("PA", "FC", "FR", "T", "SO2");

        java.util.regex.Pattern pFile = java.util.regex.Pattern.compile(
                "^\\-\\s*(.*?)\\s*(?:\\((.*?)\\))?\\s*\\|\\s*Ver:\\s*/imagenes\\-paciente/(\\d+)\\s*$"
        );

        for (String raw : lines) {
            if (raw == null) continue;
            String line = raw.trim();
            if (line.isBlank()) continue;

            if (line.startsWith("PACIENTE:")) {
                r.setNombrePaciente(line.replace("PACIENTE:", "").trim());
                continue;
            }

            if (line.startsWith("DPI:")) {
                String tmp = line.replace("DPI:", "").trim();
                String[] parts = tmp.split("\\|");
                if (parts.length > 0) r.setDpi(parts[0].trim());

                for (String p : parts) {
                    String t = p.trim();
                    if (t.startsWith("TELEFONO:")) {
                        r.setTelefono(t.replace("TELEFONO:", "").trim());
                    }
                }
                continue;
            }

            if (line.startsWith("DIRECCION:")) {
                r.setDireccion(line.replace("DIRECCION:", "").trim());
                continue;
            }

            if (line.startsWith("=== HISTORIA CLINICA")) {
                sec = Sec.HISTORIA;
                continue;
            }

            if (line.startsWith("=== LABORATORIOS")) {
                sec = Sec.LABS;
                continue;
            }

            if (line.startsWith("=== IMAGENES VARIAS")) {
                sec = Sec.VARIAS;
                continue;
            }

            if (sec == Sec.HISTORIA) {
                int idx = line.indexOf(":");
                if (idx > 0) {
                    String k = line.substring(0, idx).trim();
                    String v = line.substring(idx + 1).trim();

                    if (!k.isBlank() && !v.isBlank()) {
                        if (examKeys.contains(k.toUpperCase())) {
                            r.getExamen().put(k.toUpperCase(), v);
                        } else {
                            r.getHistoria().put(k, v);
                        }
                    }
                }
                continue;
            }

            if (sec == Sec.LABS || sec == Sec.VARIAS) {
                java.util.regex.Matcher m = pFile.matcher(line);
                if (m.find()) {
                    String titulo = safe(m.group(1));
                    String fecha = safe(m.group(2));
                    Long imgId = Long.parseLong(m.group(3));

                    ArchivoItem item = new ArchivoItem(
                            titulo.isBlank() ? "Archivo" : titulo,
                            fecha,
                            imgId
                    );

                    if (sec == Sec.LABS) r.getLabs().add(item);
                    else r.getVarias().add(item);
                }
            }
        }

        return r;
    }

    private ArchivoView buildArchivoView(ArchivoItem item) {
        boolean esImagen = true;

        ImagenPaciente img = imagenPacienteRepository.findById(item.getImagenId()).orElse(null);
        if (img != null && img.getNombreArchivo() != null) {
            esImagen = isImageFile(img.getNombreArchivo());
        } else {
            esImagen = true;
        }

        return new ArchivoView(
                item.getImagenId(),
                item.getTitulo(),
                item.getFecha(),
                esImagen
        );
    }

    private boolean isImageFile(String path) {
        String p = path.toLowerCase();
        return p.endsWith(".png") || p.endsWith(".jpg") || p.endsWith(".jpeg")
                || p.endsWith(".gif") || p.endsWith(".webp") || p.endsWith(".bmp");
    }

    // ===================== HISTORIAL: DTO + parser =====================

    public static class HistorialListItem {
        private final Long id;
        private final LocalDateTime fechaCreacion;
        private final String motivoConsulta;
        private final String medico;

        public HistorialListItem(Long id, LocalDateTime fechaCreacion, String motivoConsulta, String medico) {
            this.id = id;
            this.fechaCreacion = fechaCreacion;
            this.motivoConsulta = motivoConsulta;
            this.medico = medico;
        }

        public Long getId() { return id; }
        public LocalDateTime getFechaCreacion() { return fechaCreacion; }
        public String getMotivoConsulta() { return motivoConsulta; }
        public String getMedico() { return medico; }
    }

    private String extraerMotivoConsulta(String descripcion, String fallback) {
        if (descripcion == null || descripcion.isBlank()) return (fallback != null ? fallback : "-");

        String[] lines = descripcion.split("\\R");
        for (String raw : lines) {
            if (raw == null) continue;
            String line = raw.trim();
            if (line.isBlank()) continue;

            String lower = line.toLowerCase();
            if (lower.startsWith("motivo de consulta:")) {
                int idx = line.indexOf(":");
                if (idx >= 0 && idx + 1 < line.length()) {
                    String val = line.substring(idx + 1).trim();
                    if (!val.isBlank()) return val;
                }
            }
        }

        return (fallback != null && !fallback.isBlank()) ? fallback : "-";
    }

    private String extraerMotivoConsultaDesdeCita(String motivo) {
        String value = safe(motivo);
        if (value.isBlank()) {
            return "-";
        }

        int idx = value.indexOf(" - ");
        if (idx >= 0 && idx + 3 < value.length()) {
            String out = value.substring(idx + 3).trim();
            return out.isBlank() ? value : out;
        }

        return value;
    }

    private String extraerDoctorAtencion(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            return "";
        }
        String[] lines = descripcion.split("\\R");
        for (String raw : lines) {
            if (raw == null) continue;
            String line = raw.trim();
            if (line.isBlank()) continue;
            if (!line.toUpperCase(Locale.ROOT).startsWith("DOCTOR_ATENCION:")) continue;
            int idx = line.indexOf(':');
            if (idx < 0 || idx + 1 >= line.length()) return "";
            String value = line.substring(idx + 1).trim();
            return value.isBlank() ? "" : value;
        }
        return "";
    }

    private String resolveDoctorAtencionNombre(Long doctorAtencionId, Usuario usuarioActual) {
        if (doctorAtencionId != null) {
            Optional<Doctor> doctorOpt = doctorRepository.findById(doctorAtencionId);
            if (doctorOpt.isPresent() && doctorOpt.get().isActivo()) {
                String doctorNombre = safe(doctorOpt.get().getNombreConTitulo());
                if (!doctorNombre.isBlank()) {
                    return doctorNombre;
                }
            }
        }
        if (usuarioActual != null) {
            String fallbackUsuario = safe(usuarioActual.getNombreCompleto());
            if (!fallbackUsuario.isBlank()) {
                return fallbackUsuario;
            }
        }
        return "No consignado";
    }

    private String resolveDoctorAtencionEnHistorial(HistorialMedico historial) {
        if (historial == null) {
            return "-";
        }
        String doctorAtencion = extraerDoctorAtencion(historial.getDescripcion());
        if (!doctorAtencion.isBlank()) {
            return doctorAtencion;
        }
        if (historial.getMedico() != null) {
            return valueOrDash(historial.getMedico().getNombreCompleto());
        }
        return "-";
    }

    private String resolveCirugiaDoctorPrincipal(CalProcedimiento cirugia) {
        if (cirugia == null) {
            return "-";
        }
        if (cirugia.getCirujanoDoctor() != null) {
            String fromDoctor = safe(cirugia.getCirujanoDoctor().getNombreConTitulo());
            if (!fromDoctor.isBlank()) {
                return fromDoctor;
            }
        }
        String cirujanoRaw = safe(cirugia.getCirujano());
        if (cirujanoRaw.isBlank()) {
            return "-";
        }
        String[] cuts = cirujanoRaw.split("\\s*(,|\\||/|;|\\n|\\r)\\s*");
        if (cuts.length > 0) {
            String principal = safe(cuts[0]);
            if (!principal.isBlank()) {
                return principal;
            }
        }
        return cirujanoRaw;
    }

    private Long resolveSelectedPatientId(Long selectedId, List<Paciente> pacientes) {
        if (selectedId != null) {
            try {
                getPacienteDeClinicaOrThrow(selectedId);
                return selectedId;
            } catch (RuntimeException ignored) {
                // Si no es de la clinica actual, dejamos el dashboard en modo vista general.
            }
        }
        return null;
    }

    private String buildPacienteNombre(Paciente paciente) {
        if (paciente == null) return "-";
        String nombre = (safe(paciente.getNombres()) + " " + safe(paciente.getApellidos())).trim();
        return nombre.isBlank() ? "-" : nombre;
    }

    private List<Cita> getCitasPacientePorClinica(Long pacienteId) {
        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = usuarioActual.getClinica() != null ? usuarioActual.getClinica().getId() : null;
        if (clinicaId == null) {
            return List.of();
        }
        return citaRepository.findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(clinicaId, pacienteId);
    }

    private String extraerMotivoAtencion(HistorialMedico nota) {
        if (nota == null) return "";
        ResumenAtencion resumen = parseResumenAtencion(nota.getDescripcion());
        String motivo = safe(resumen.getHistoria().get("Motivo de consulta"));
        if (!motivo.isBlank()) return motivo;
        return safe(nota.getTitulo());
    }

    private String valueOrDash(String value) {
        String out = safe(value);
        return out.isBlank() ? "-" : out;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            String out = safe(value);
            if (!out.isBlank()) {
                return out;
            }
        }
        return "";
    }

    private boolean coincideCobroSinPacienteIdConPaciente(CobroCuentaHospitalaria cobro, Paciente paciente) {
        if (cobro == null || paciente == null) {
            return false;
        }

        String dpiPaciente = normalizarSoloDigitos(paciente.getDpi());
        String dpiCobro = normalizarSoloDigitos(cobro.getPacienteDpi());

        if (dpiPaciente != null && dpiCobro != null) {
            return dpiPaciente.equals(dpiCobro);
        }

        String nombrePaciente = normalizarTextoComparacion(joinNombrePaciente(paciente.getNombres(), paciente.getApellidos()));
        String nombreCobro = normalizarTextoComparacion(cobro.getPacienteNombre());

        return nombrePaciente != null
                && nombreCobro != null
                && nombrePaciente.equals(nombreCobro);
    }

    private String joinNombrePaciente(String nombres, String apellidos) {
        String n = safe(nombres);
        String a = safe(apellidos);
        String full = (n + " " + a).trim();
        return full.isBlank() ? null : full;
    }

    private String normalizarTextoComparacion(String value) {
        String input = safe(value);
        if (input.isBlank()) {
            return null;
        }
        String out = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
        return out.isBlank() ? null : out;
    }

    private String normalizarSoloDigitos(String value) {
        String input = safe(value);
        if (input.isBlank()) {
            return null;
        }
        String out = input.replaceAll("\\D+", "");
        return out.isBlank() ? null : out;
    }

    private String buildHistorialCuentaPdfUrl(CobroCuentaHospitalaria cobro) {
        if (cobro == null || cobro.getHabitacionId() == null) {
            return "";
        }

        String resumenUuid = safe(cobro.getResumenUuid());
        String pacienteNombre = safe(cobro.getPacienteNombre());
        String diagnostico = safe(cobro.getDiagnostico());

        java.time.LocalDate fecha = cobro.getFechaHora() != null
                ? cobro.getFechaHora().toLocalDate()
                : java.time.LocalDate.now();

        String basePath;
        if (cobro.getModulo() == CobroCuentaHospitalaria.ModuloCuentaHospitalaria.CIRUGIA_MENOR) {
            basePath = "/gastos-medicos/historial/cirugia-menor/resumen/pdf";
        } else if (cobro.getModulo() == CobroCuentaHospitalaria.ModuloCuentaHospitalaria.EMERGENCIA) {
            basePath = "/gastos-medicos/historial/emergencia/resumen/pdf";
        } else {
            basePath = "/gastos-medicos/historial/resumen/pdf";
        }

        StringBuilder sb = new StringBuilder(basePath);
        sb.append("?habitacionId=").append(cobro.getHabitacionId());
        sb.append("&periodo=dia");
        sb.append("&desde=").append(fecha);
        sb.append("&hasta=").append(fecha);

        if (!resumenUuid.isBlank()) {
            sb.append("&resumenUuid=").append(urlEncode(resumenUuid));
        }
        if (!pacienteNombre.isBlank()) {
            sb.append("&pacienteNombre=").append(urlEncode(pacienteNombre));
        }
        if (cobro.getPacienteEdad() != null) {
            sb.append("&pacienteEdad=").append(cobro.getPacienteEdad());
        }
        if (!diagnostico.isBlank()) {
            sb.append("&diagnostico=").append(urlEncode(diagnostico));
        }

        return sb.toString();
    }

    private NotaOperatoriaCuenta resolveNotaCuentaDesdeCobro(CobroCuentaHospitalaria cobro,
                                                             List<NotaOperatoriaCuenta> candidatas,
                                                             java.util.Set<Long> yaIncluidas) {
        if (cobro == null || candidatas == null || candidatas.isEmpty()) {
            return null;
        }

        LocalDateTime fechaCobro = cobro.getFechaHora();
        NotaOperatoriaCuenta mejor = null;
        long mejorDelta = Long.MAX_VALUE;

        for (NotaOperatoriaCuenta nota : candidatas) {
            if (nota == null || nota.getId() == null || yaIncluidas.contains(nota.getId())) {
                continue;
            }

            LocalDateTime fechaNota = resolveNotaOperatoriaCuentaFecha(nota, cobro);
            if (fechaCobro == null || fechaNota == null) {
                if (mejor == null) {
                    mejor = nota;
                }
                continue;
            }

            long deltaMin = Math.abs(java.time.Duration.between(fechaCobro, fechaNota).toMinutes());
            if (deltaMin < mejorDelta) {
                mejorDelta = deltaMin;
                mejor = nota;
            }
        }

        return mejor;
    }

    private LocalDateTime resolveNotaOperatoriaCuentaFecha(NotaOperatoriaCuenta nota, CobroCuentaHospitalaria cobro) {
        if (nota == null) {
            return cobro != null ? cobro.getFechaHora() : null;
        }
        if (nota.getFinalizadaAt() != null) {
            return nota.getFinalizadaAt();
        }
        if (nota.getUpdatedAt() != null) {
            return nota.getUpdatedAt();
        }
        if (nota.getCreatedAt() != null) {
            return nota.getCreatedAt();
        }
        return cobro != null ? cobro.getFechaHora() : null;
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return value;
        }
    }

    public static class AtencionMedicaHistorialItem {
        private final Long id;
        private final LocalDateTime fecha;
        private final String motivo;
        private final String doctor;

        public AtencionMedicaHistorialItem(Long id,
                                           LocalDateTime fecha,
                                           String motivo,
                                           String doctor) {
            this.id = id;
            this.fecha = fecha;
            this.motivo = motivo;
            this.doctor = doctor;
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getFecha() {
            return fecha;
        }

        public String getMotivo() {
            return motivo;
        }

        public String getDoctor() {
            return doctor;
        }
    }

    public static class ConsultaHistorialItem {
        private final Long id;
        private final LocalDateTime fecha;
        private final String motivo;
        private final String doctorAsignado;
        private final String doctorSuplente;

        public ConsultaHistorialItem(Long id,
                                     LocalDateTime fecha,
                                     String motivo,
                                     String doctorAsignado,
                                     String doctorSuplente) {
            this.id = id;
            this.fecha = fecha;
            this.motivo = motivo;
            this.doctorAsignado = doctorAsignado;
            this.doctorSuplente = doctorSuplente;
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getFecha() {
            return fecha;
        }

        public String getMotivo() {
            return motivo;
        }

        public String getDoctorAsignado() {
            return doctorAsignado;
        }

        public String getDoctorSuplente() {
            return doctorSuplente;
        }
    }

    public static class CirugiaHistorialItem {
        private final Long id;
        private final LocalDateTime fecha;
        private final String diagnostico;
        private final String doctor;
        private final String operatoriaUrl;
        private final String evolucionUrl;

        public CirugiaHistorialItem(Long id,
                                    LocalDateTime fecha,
                                    String diagnostico,
                                    String doctor,
                                    String operatoriaUrl,
                                    String evolucionUrl) {
            this.id = id;
            this.fecha = fecha;
            this.diagnostico = diagnostico;
            this.doctor = doctor;
            this.operatoriaUrl = operatoriaUrl;
            this.evolucionUrl = evolucionUrl;
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getFecha() {
            return fecha;
        }

        public String getDiagnostico() {
            return diagnostico;
        }

        public String getDoctor() {
            return doctor;
        }

        public String getOperatoriaUrl() {
            return operatoriaUrl;
        }

        public String getEvolucionUrl() {
            return evolucionUrl;
        }
    }

    public static class CuentaHospitalariaHistorialItem {
        private final Long id;
        private final LocalDateTime fecha;
        private final String diagnostico;
        private final java.math.BigDecimal total;
        private final String modulo;
        private final String pdfUrl;

        public CuentaHospitalariaHistorialItem(Long id,
                                               LocalDateTime fecha,
                                               String diagnostico,
                                               java.math.BigDecimal total,
                                               String modulo,
                                               String pdfUrl) {
            this.id = id;
            this.fecha = fecha;
            this.diagnostico = diagnostico;
            this.total = total;
            this.modulo = modulo;
            this.pdfUrl = pdfUrl;
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getFecha() {
            return fecha;
        }

        public String getDiagnostico() {
            return diagnostico;
        }

        public java.math.BigDecimal getTotal() {
            return total;
        }

        public String getModulo() {
            return modulo;
        }

        public String getPdfUrl() {
            return pdfUrl;
        }

        public String getModuloLabel() {
            if ("CIRUGIA_MENOR".equalsIgnoreCase(modulo)) {
                return "Cirugía Menor";
            }
            if ("EMERGENCIA".equalsIgnoreCase(modulo)) {
                return "Emergencia";
            }
            if ("GASTOS_MEDICOS".equalsIgnoreCase(modulo)) {
                return "Habitación";
            }
            return "Hospitalario";
        }
    }

}
