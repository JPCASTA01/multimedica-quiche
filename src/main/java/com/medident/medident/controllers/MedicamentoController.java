package com.medident.medident.controllers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/medicamentos")
public class MedicamentoController {

    private final MedicamentoRepository medicamentoRepository;
    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public MedicamentoController(MedicamentoRepository medicamentoRepository,
                                 ProveedorRepository proveedorRepository,
                                 UsuarioRepository usuarioRepository,
                                 ObjectMapper objectMapper) {
        this.medicamentoRepository = medicamentoRepository;
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    // ===== SELECTOR (Interna / Publico) =====
    @GetMapping
    public String selectorFarmacia(Model model) {
        model.addAttribute("pageTitle", "Farmacia");
        return "medicamentos/selector";
    }

    // ===== LISTAS =====
    @GetMapping("/interna")
    public String listarInterna(@RequestParam(required = false) String buscar,
                                Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {
        return renderListaPorTipo(model, userDetails, TipoFarmacia.INTERNA, buscar);
    }

    @GetMapping("/publico")
    public String listarPublico(@RequestParam(required = false) String buscar,
                                Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {
        return renderListaPorTipo(model, userDetails, TipoFarmacia.PUBLICO, buscar);
    }

    // ✅ IMPORTANTE:
    // Ya NO existe @GetMapping("/insumos") aquí.
    // Esa ruta la maneja InsumoController en /medicamentos/insumos

    // ===== IMPORT JSON (AMBOS) =====
    @PostMapping("/import-json")
    public String importarJson(@RequestParam("tipoFarmacia") TipoFarmacia tipoFarmacia,
                               @RequestParam("modo") ImportMode modo,
                               @RequestParam("file") MultipartFile file,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes ra) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("msgError", "Selecciona un archivo JSON válido.");
            return redirectPorTipo(tipoFarmacia);
        }

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Clinica clinica = usuario.getClinica();

        if (clinica == null || clinica.getId() == null) {
            ra.addFlashAttribute("msgError", "El usuario autenticado no tiene clínica asignada.");
            return redirectPorTipo(tipoFarmacia);
        }

        try (InputStream is = file.getInputStream()) {

            List<MedicamentoImportDto> items = objectMapper.readValue(is, new TypeReference<>() {});
            int creados = 0;
            int actualizados = 0;
            int ignorados = 0;

            for (MedicamentoImportDto dto : items) {
                String nombreRaw = safe(dto.nombre);
                if (nombreRaw.isBlank()) { ignorados++; continue; }

                String nombre = normalize(nombreRaw);
                String presentacion = normalizeNullable(dto.presentacion);

                Optional<Medicamento> opt = medicamentoRepository.findForImport(
                        clinica.getId(),
                        tipoFarmacia,
                        nombre,
                        presentacion
                );

                Medicamento m;
                if (opt.isPresent()) {
                    m = opt.get();
                    actualizados++;
                } else {
                    m = new Medicamento();
                    m.setClinica(clinica);
                    m.setTipoFarmacia(tipoFarmacia);
                    m.setNombre(nombreRaw.trim());
                    m.setPresentacion((dto.presentacion != null && !dto.presentacion.trim().isEmpty()) ? dto.presentacion.trim() : null);
                    creados++;
                }

                if (dto.stockActual != null) {
                    Integer current = m.getStockActual() != null ? m.getStockActual() : 0;
                    if (modo == ImportMode.ADD) {
                        m.setStockActual(current + dto.stockActual);
                    } else {
                        m.setStockActual(dto.stockActual);
                    }
                }

                if (dto.stockMinimo != null) m.setStockMinimo(dto.stockMinimo);
                if (dto.costo != null) m.setCosto(dto.costo);
                if (dto.precioVenta != null) m.setPrecioVenta(dto.precioVenta);
                if (dto.porcentajeGanancia != null) m.setPorcentajeGanancia(dto.porcentajeGanancia);
                if (dto.lote != null) m.setLote(dto.lote);

                if (dto.fechaVencimiento != null && !dto.fechaVencimiento.isBlank()) {
                    m.setFechaVencimiento(LocalDate.parse(dto.fechaVencimiento.trim()));
                }
                if (dto.activo != null) m.setActivo(dto.activo);

                if (dto.proveedorId != null) {
                    Proveedor p = proveedorRepository.findById(dto.proveedorId).orElse(null);
                    m.setProveedor(p);
                }

                medicamentoRepository.save(m);
            }

            ra.addFlashAttribute("msgOk",
                    "Importación completa (" + tipoFarmacia + "). Modo: " + modo +
                            " | Creados: " + creados +
                            " | Actualizados: " + actualizados +
                            " | Ignorados: " + ignorados);

        } catch (Exception e) {
            ra.addFlashAttribute("msgError", "No se pudo importar el JSON: " + e.getMessage());
        }

        return redirectPorTipo(tipoFarmacia);
    }

    public enum ImportMode { REPLACE, ADD }

    // ===== PDF INVENTARIO =====
    @GetMapping("/{tipo}/pdf")
    public String pdfInventario(@PathVariable("tipo") String tipo,
                                Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {

        TipoFarmacia tf = "publico".equalsIgnoreCase(tipo) ? TipoFarmacia.PUBLICO : TipoFarmacia.INTERNA;

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario.getClinica().getId();

        List<Medicamento> medicamentos = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tf);

        model.addAttribute("titulo", (tf == TipoFarmacia.INTERNA) ? "Inventario - Farmacia Interna" : "Inventario - Farmacia Externa");
        model.addAttribute("tipoFarmacia", tf);
        model.addAttribute("clinicaNombre", usuario.getClinica().getNombre());
        model.addAttribute("fecha", LocalDate.now());
        model.addAttribute("medicamentos", medicamentos);

        return "medicamentos/inventario-pdf";
    }

    // ===== NUEVO / GUARDAR =====
    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) TipoFarmacia tipoFarmacia,
                        Model model,
                        @AuthenticationPrincipal UserDetails userDetails) {

        if (tipoFarmacia == null) return "redirect:/medicamentos";

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        model.addAttribute("medicamento", new Medicamento());
        model.addAttribute("proveedores", proveedorRepository.findAll());
        model.addAttribute("tipoFarmacia", tipoFarmacia);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFarmacia));
        model.addAttribute("clinicaId", clinicaId);

        return "medicamentos/nuevo";
    }

    @PostMapping
    public String guardarNuevo(@ModelAttribute Medicamento medicamento,
                               @RequestParam(required = false) Long proveedorId,
                               @RequestParam TipoFarmacia tipoFarmacia,
                               @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Clinica clinica = usuario.getClinica();

        if (clinica == null || clinica.getId() == null) {
            throw new RuntimeException("El usuario autenticado no tiene clinica asignada.");
        }

        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(tipoFarmacia);

        if (proveedorId != null) {
            Proveedor proveedor = proveedorRepository.findById(proveedorId).orElse(null);
            medicamento.setProveedor(proveedor);
        } else {
            medicamento.setProveedor(null);
        }

        medicamentoRepository.save(medicamento);
        return redirectPorTipo(tipoFarmacia);
    }

    // ===== EDITAR / ACTUALIZAR =====
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         @RequestParam(required = false) TipoFarmacia tipoFarmacia,
                         Model model,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        Medicamento medicamento = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clinica."));

        TipoFarmacia tipoFinal = (tipoFarmacia != null) ? tipoFarmacia : medicamento.getTipoFarmacia();

        model.addAttribute("medicamento", medicamento);
        model.addAttribute("proveedores", proveedorRepository.findAll());
        model.addAttribute("tipoFarmacia", tipoFinal);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFinal));

        return "medicamentos/editar";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute Medicamento form,
                             @RequestParam(required = false) Long proveedorId,
                             @RequestParam TipoFarmacia tipoFarmacia,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        Medicamento actual = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clinica."));

        actual.setNombre(form.getNombre());
        actual.setPresentacion(form.getPresentacion());
        actual.setStockActual(form.getStockActual());
        actual.setStockMinimo(form.getStockMinimo());
        actual.setCosto(form.getCosto());
        actual.setPrecioVenta(form.getPrecioVenta());
        actual.setPorcentajeGanancia(form.getPorcentajeGanancia());
        actual.setLote(form.getLote());
        actual.setFechaVencimiento(form.getFechaVencimiento());
        actual.setActivo(form.isActivo());

        actual.setTipoFarmacia(tipoFarmacia);

        if (proveedorId != null) {
            Proveedor proveedor = proveedorRepository.findById(proveedorId).orElse(null);
            actual.setProveedor(proveedor);
        } else {
            actual.setProveedor(null);
        }

        medicamentoRepository.save(actual);
        return redirectPorTipo(tipoFarmacia);
    }

    // ===== AUTOCOMPLETE =====
    @GetMapping("/suggest")
    @ResponseBody
    public List<SugerenciaMedicamento> sugerir(
            @RequestParam TipoFarmacia tipoFarmacia,
            @RequestParam("q") String q,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (q == null) return List.of();
        String texto = q.trim().toLowerCase();
        if (texto.length() < 2) return List.of();

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        List<Medicamento> encontrados = medicamentoRepository.buscarEnInventario(clinicaId, tipoFarmacia, texto);

        return encontrados.stream()
                .limit(8)
                .map(m -> new SugerenciaMedicamento(m.getId(), m.getNombre(), m.getPresentacion()))
                .toList();
    }

    public static class SugerenciaMedicamento {
        public Long id;
        public String nombre;
        public String presentacion;

        public SugerenciaMedicamento(Long id, String nombre, String presentacion) {
            this.id = id;
            this.nombre = nombre;
            this.presentacion = presentacion;
        }
    }

    // ===== HELPERS =====
    private String renderListaPorTipo(Model model, UserDetails userDetails, TipoFarmacia tipoFarmacia, String buscar) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        List<Medicamento> medicamentos;
        if (buscar != null && !buscar.isBlank()) {
            medicamentos = medicamentoRepository.buscarEnInventario(clinicaId, tipoFarmacia, buscar.trim());
        } else {
            medicamentos = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tipoFarmacia);
        }

        model.addAttribute("medicamentos", medicamentos);
        model.addAttribute("tipoFarmacia", tipoFarmacia);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFarmacia));
        model.addAttribute("buscar", (buscar != null) ? buscar : "");

        return (tipoFarmacia == TipoFarmacia.INTERNA)
                ? "medicamentos/interna"
                : "medicamentos/publico";
    }

    private Long obtenerClinicaIdDesdeUsuario(UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new RuntimeException("El usuario autenticado no tiene clinica asignada.");
        }
        return usuario.getClinica().getId();
    }

    private Usuario obtenerUsuarioAutenticado(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            throw new RuntimeException("No autenticado.");
        }
        return usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado en BD."));
    }

    private String tituloPorTipo(TipoFarmacia tipoFarmacia) {
        return (tipoFarmacia == TipoFarmacia.INTERNA) ? "Farmacia Interna" : "Farmacia Externa";
    }

    private String redirectPorTipo(TipoFarmacia tipoFarmacia) {
        return (tipoFarmacia == TipoFarmacia.INTERNA)
                ? "redirect:/medicamentos/interna"
                : "redirect:/medicamentos/publico";
    }

    private static String safe(String s) { return (s == null) ? "" : s.trim(); }

    private static String normalize(String s) {
        String t = safe(s).toLowerCase();
        t = t.replaceAll("\\s+", " ");
        return t;
    }

    private static String normalizeNullable(String s) {
        String t = safe(s);
        if (t.isBlank()) return "";
        t = t.toLowerCase().replaceAll("\\s+", " ");
        return t;
    }

    private static class MedicamentoImportDto {
        public String nombre;
        public String presentacion;
        public Integer stockActual;
        public Integer stockMinimo;
        public BigDecimal costo;
        public BigDecimal precioVenta;
        public BigDecimal porcentajeGanancia;
        public String lote;
        public String fechaVencimiento; // yyyy-MM-dd
        public Boolean activo;
        public Long proveedorId;
    }
}
