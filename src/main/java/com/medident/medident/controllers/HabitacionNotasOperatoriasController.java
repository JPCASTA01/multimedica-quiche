package com.medident.medident.controllers;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.NotaOperatoriaCuenta;
import com.medident.medident.model.NotaOperatoriaCuentaDocumento;
import com.medident.medident.model.NotaOperatoriaCuentaEntry;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaDocumentoRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaEntryRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.ArchivoStorageService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.NotaOperatoriaCuentaService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequestMapping("/gastos-medicos/habitaciones")
public class HabitacionNotasOperatoriasController {

    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;
    private final NotaOperatoriaCuentaRepository cuentaRepository;
    private final NotaOperatoriaCuentaEntryRepository entryRepository;
    private final NotaOperatoriaCuentaDocumentoRepository documentoRepository;
    private final NotaOperatoriaCuentaService notaCuentaService;
    private final ArchivoStorageService archivoStorageService;
    private final CalProcedimientoRepository procedimientoRepository;

    public HabitacionNotasOperatoriasController(
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService,
            NotaOperatoriaCuentaRepository cuentaRepository,
            NotaOperatoriaCuentaEntryRepository entryRepository,
            NotaOperatoriaCuentaDocumentoRepository documentoRepository,
            NotaOperatoriaCuentaService notaCuentaService,
            ArchivoStorageService archivoStorageService,
            CalProcedimientoRepository procedimientoRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.gmHabitacionService = gmHabitacionService;
        this.cuentaRepository = cuentaRepository;
        this.entryRepository = entryRepository;
        this.documentoRepository = documentoRepository;
        this.notaCuentaService = notaCuentaService;
        this.archivoStorageService = archivoStorageService;
        this.procedimientoRepository = procedimientoRepository;
    }

    @GetMapping("/{habitacionId}/notas-operatorias")
    public String abrirNotasDesdeHabitacion(@PathVariable Long habitacionId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        GmHabitacion habitacion = gmHabitacionService.asegurarCuentaActivaUuid(habitacionId);
        NotaOperatoriaCuenta cuenta = notaCuentaService.ensureCuentaActiva(usuario.getClinica().getId(), habitacion);
        return "redirect:/gastos-medicos/habitaciones/notas-cuenta/" + cuenta.getId();
    }

    @GetMapping("/notas-cuenta/{cuentaId}")
    public String ver(@PathVariable Long cuentaId, Model model, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Notas operatorias de habitacion no encontradas"));

        model.addAttribute("activeKey", "gastos-medicos");
        model.addAttribute("cuenta", cuenta);
        model.addAttribute("entriesPro", entryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.PROCEDIMIENTO));
        model.addAttribute("entriesHal", entryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.HALLAZGOS));
        model.addAttribute("entriesCom", entryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.COMPLICACIONES));
        model.addAttribute("entriesEvo", entryRepository.findByCuenta_IdAndCampoOrderByUpdatedAtDesc(cuentaId, NotaOperatoriaCuentaEntry.Campo.EVOLUCION));
        model.addAttribute("docs", documentoRepository.findByCuenta_IdAndCuenta_Clinica_IdOrderByUploadedAtDesc(cuentaId, clinicaId));

        model.addAttribute("dxPreOp", asStr(cuenta.getDxPreOp()));
        model.addAttribute("dxPostOp", asStr(cuenta.getDxPostOp()));
        model.addAttribute("posicionPaciente", asStr(cuenta.getPosicionPaciente()));
        model.addAttribute("incisionCirugia", asStr(cuenta.getIncisionCirugia()));
        GmHabitacion habitacion = null;
        if (cuenta.getHabitacionId() != null) {
            try {
                habitacion = gmHabitacionService.getOrThrow(cuenta.getHabitacionId());
            } catch (Exception ignored) {
                habitacion = null;
            }
        }
        model.addAttribute("pacienteNombreCuenta", habitacion != null ? asStr(habitacion.getPacienteNombre()) : "");
        model.addAttribute("pacienteEdadCuenta", habitacion != null ? habitacion.getPacienteEdad() : null);
        model.addAttribute("pacienteDiagnosticoCuenta", habitacion != null ? asStr(habitacion.getTituloProcedimiento()) : "");

        CalProcedimiento principalCirugia = null;
        if (cuenta.getCirugiaPrincipalId() != null) {
            principalCirugia = procedimientoRepository.findByIdAndClinica_Id(cuenta.getCirugiaPrincipalId(), clinicaId).orElse(null);
        }
        model.addAttribute("cuentaCirugiaPrincipal", principalCirugia);
        return "gastos-medicos/habitaciones/notas-cuenta";
    }

    @GetMapping("/notas-cuenta/entry/{entryId}")
    @ResponseBody
    public Map<String, Object> getEntry(@PathVariable Long entryId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuentaEntry e = entryRepository.findByIdAndCuenta_Clinica_Id(entryId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada"));

        return Map.of(
                "id", e.getId(),
                "titulo", asStr(e.getTitulo()),
                "contenido", asStr(e.getContenido()),
                "campo", e.getCampo() != null ? e.getCampo().name() : ""
        );
    }

    @PostMapping("/notas-cuenta/{cuentaId}/entry/create")
    @ResponseBody
    @Transactional
    public Map<String, Object> createEntry(@PathVariable Long cuentaId,
                                           @RequestBody Map<String, Object> payload,
                                           Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada"));

        NotaOperatoriaCuentaEntry.Campo campo = NotaOperatoriaCuentaEntry.Campo.from(asStr(payload.get("campo")));
        if (campo == null) {
            throw new RuntimeException("Campo de nota invalido");
        }

        String titulo = asStr(payload.get("titulo"));
        if (titulo.isBlank()) titulo = "Sin titulo";

        NotaOperatoriaCuentaEntry e = new NotaOperatoriaCuentaEntry();
        e.setCuenta(cuenta);
        e.setCampo(campo);
        e.setTitulo(titulo);
        e.setContenido(asStr(payload.get("contenido")));
        e.setCreatedAt(LocalDateTime.now());
        e.setUpdatedAt(LocalDateTime.now());
        e.setCreatedBy(usuario.getUsername());

        entryRepository.save(e);

        return Map.of(
                "id", e.getId(),
                "titulo", e.getTitulo(),
                "campo", e.getCampo().name()
        );
    }

    @PostMapping("/notas-cuenta/entry/{entryId}/delete")
    @ResponseBody
    @Transactional
    public Map<String, Object> deleteEntry(@PathVariable Long entryId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuentaEntry e = entryRepository.findByIdAndCuenta_Clinica_Id(entryId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Entrada no encontrada"));

        entryRepository.deleteById(e.getId());
        entryRepository.flush();
        return Map.of("ok", true);
    }

    @PostMapping("/notas-cuenta/{cuentaId}/autosave")
    @ResponseBody
    @Transactional
    public Map<String, Object> autosave(@PathVariable Long cuentaId,
                                        @RequestBody Map<String, Object> payload,
                                        Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada"));

        notaCuentaService.actualizarDraft(
                cuenta,
                asStr(payload.get("dxPreOp")),
                asStr(payload.get("dxPostOp")),
                asStr(payload.get("posicionPaciente")),
                asStr(payload.get("incisionCirugia")),
                asStr(payload.get("notaProcedimiento")),
                asStr(payload.get("notaHallazgos")),
                asStr(payload.get("notaComplicaciones")),
                asStr(payload.get("notaEvolucion"))
        );

        return Map.of("ok", true, "savedAt", LocalDateTime.now().toString());
    }

    @PostMapping("/notas-cuenta/{cuentaId}/docs/upload")
    public String uploadDoc(@PathVariable Long cuentaId,
                            @RequestParam("tipo") String tipo,
                            @RequestParam("file") MultipartFile file,
                            Principal principal) throws Exception {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada"));

        archivoStorageService.guardarDocumentoNotaOperatoriaCuenta(cuenta, tipo, file, usuario.getUsername());
        return "redirect:/gastos-medicos/habitaciones/notas-cuenta/" + cuentaId;
    }

    @GetMapping("/notas-cuenta/docs/{docId}/download")
    public ResponseEntity<ByteArrayResource> downloadDoc(@PathVariable Long docId, Principal principal) throws Exception {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuentaDocumento doc = documentoRepository.findByIdAndCuenta_Clinica_Id(docId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        byte[] bytes = archivoStorageService.descargarDocumentoNotaOperatoriaCuenta(doc);
        String contentType = (doc.getMimeType() != null && !doc.getMimeType().isBlank())
                ? doc.getMimeType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFilename(doc.getNombreOriginal()) + "\"")
                .body(new ByteArrayResource(bytes));
    }

    @PostMapping("/notas-cuenta/docs/{docId}/delete")
    public String deleteDoc(@PathVariable Long docId, Principal principal) throws Exception {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuentaDocumento doc = documentoRepository.findByIdAndCuenta_Clinica_Id(docId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        Long cuentaId = doc.getCuenta().getId();
        archivoStorageService.eliminarDocumentoNotaOperatoriaCuenta(doc, usuario.getUsername());
        documentoRepository.delete(doc);

        return "redirect:/gastos-medicos/habitaciones/notas-cuenta/" + cuentaId;
    }

    @GetMapping("/notas-cuenta/{cuentaId}/pdf")
    public String pdf(@PathVariable Long cuentaId, Principal principal) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        NotaOperatoriaCuenta cuenta = cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada"));

        if (cuenta.getCirugiaPrincipalId() != null) {
            return "redirect:/cirugias/" + cuenta.getCirugiaPrincipalId() + "/pdf";
        }
        return "redirect:/gastos-medicos/habitaciones/notas-cuenta/" + cuentaId;
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String asStr(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private static String safeFilename(String v) {
        String name = (v == null || v.isBlank()) ? "archivo" : v;
        return name.replace("\"", "");
    }
}
