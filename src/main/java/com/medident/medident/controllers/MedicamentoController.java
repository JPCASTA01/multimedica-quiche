package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.HistorialEnvioInventario;
import com.medident.medident.model.InventarioRequerimiento;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InventarioPadreHijoService;
import com.medident.medident.services.InventarioRequerimientoService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/medicamentos")
public class MedicamentoController {

    private static final Logger log = LoggerFactory.getLogger(MedicamentoController.class);

    private static final String SHEET_IMPORT = "medicamentos_import";
    private static final String FILE_INTERNA = "plantilla_farmacia_interna.xlsx";
    private static final String FILE_PUBLICO = "plantilla_farmacia_externa.xlsx";
    private static final String FILE_ENFERMERIA = "plantilla_inventario_enfermeria.xlsx";
    private static final int INVENTORY_PAGE_SIZE = 20;

    private final MedicamentoRepository medicamentoRepository;
    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlertaStockDescartadaRepository alertaStockDescartadaRepository;
    private final InventarioPadreHijoService inventarioPadreHijoService;
    private final InventarioRequerimientoService inventarioRequerimientoService;
    private final com.medident.medident.services.InventarioHistorialService inventarioHistorialService;

    public MedicamentoController(MedicamentoRepository medicamentoRepository,
                                 ProveedorRepository proveedorRepository,
                                 UsuarioRepository usuarioRepository,
                                 AlertaStockDescartadaRepository alertaStockDescartadaRepository,
                                 InventarioPadreHijoService inventarioPadreHijoService,
                                 InventarioRequerimientoService inventarioRequerimientoService,
                                 com.medident.medident.services.InventarioHistorialService inventarioHistorialService) {
        this.medicamentoRepository = medicamentoRepository;
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
        this.alertaStockDescartadaRepository = alertaStockDescartadaRepository;
        this.inventarioPadreHijoService = inventarioPadreHijoService;
        this.inventarioRequerimientoService = inventarioRequerimientoService;
        this.inventarioHistorialService = inventarioHistorialService;
    }

    @GetMapping
    public String selectorFarmacia(org.springframework.ui.Model model,
                                   @AuthenticationPrincipal UserDetails userDetails) {

        model.addAttribute("pageTitle", "Inventario General");

        boolean esAdmin = false;
        boolean puedeInterna = false;
        boolean puedeEnfermeria = false;
        boolean puedePublica = false;
        boolean puedeSala = false;
        boolean puedeUsoPacienteInterno = false;
        boolean puedeCarritoRojo = false;
        boolean puedeInsumos = false;
        boolean puedeLaboratorios = false;

        if (userDetails != null) {
            Usuario usuario = obtenerUsuarioAutenticado(userDetails);

            if (usuario != null) {
                esAdmin = usuario.esAdmin();

                if (esAdmin) {
                    puedeInterna = true;
                    puedeEnfermeria = true;
                    puedePublica = true;
                    puedeSala = true;
                    puedeUsoPacienteInterno = true;
                    puedeCarritoRojo = true;
                    puedeInsumos = true;
                    puedeLaboratorios = true;
                } else {
                    puedeInterna = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_FARMACIA_INTERNA);
                    puedeEnfermeria = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_ENFERMERIA);
                    puedePublica = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_FARMACIA_PUBLICA);
                    puedeSala = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_SALA_OPERACIONES);
                    puedeUsoPacienteInterno = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_USO_PACIENTE_INTERNO);
                    puedeCarritoRojo = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_CARRITO_ROJO);
                    puedeInsumos = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_HOSPITALIZACION_INSUMOS);
                    puedeLaboratorios = usuario.tieneModulo(com.medident.medident.model.ModuloSistema.INV_LABORATORIOS);
                }
            }
        }

        model.addAttribute("esAdminInventario", esAdmin);
        model.addAttribute("puedeVerInvInterna", puedeInterna);
        model.addAttribute("puedeVerInvEnfermeria", puedeEnfermeria);
        model.addAttribute("puedeVerInvPublica", puedePublica);
        model.addAttribute("puedeVerInvSala", puedeSala);
        model.addAttribute("puedeVerInvUsoPacienteInterno", puedeUsoPacienteInterno);
        model.addAttribute("puedeVerInvCarritoRojo", puedeCarritoRojo);
        model.addAttribute("puedeVerInvInsumos", puedeInsumos);
        model.addAttribute("puedeVerInvLaboratorios", puedeLaboratorios);

        model.addAttribute("sinSubmodulosInventario",
                !puedeInterna
                        && !puedeEnfermeria
                        && !puedePublica
                        && !puedeSala
                        && !puedeUsoPacienteInterno
                        && !puedeCarritoRojo
                        && !puedeInsumos
                        && !puedeLaboratorios);

        return "medicamentos/selector";
    }

    @GetMapping("/interna")
    public String listarInterna(@RequestParam(required = false) String buscar,
                                @RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "20") int size,
                                org.springframework.ui.Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {
        return renderListaPorTipo(model, userDetails, TipoFarmacia.INTERNA, buscar, page, size);
    }

    @GetMapping("/publico")
    public String listarPublico(@RequestParam(required = false) String buscar,
                                @RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "20") int size,
                                org.springframework.ui.Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {
        return renderListaPorTipo(model, userDetails, TipoFarmacia.PUBLICO, buscar, page, size);
    }

    @GetMapping("/interna/historial")
    public String historialInterna(org.springframework.ui.Model model,
                                   @RequestParam(defaultValue = "1") int page,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        var historial = inventarioHistorialService.listar(usuario, "general", page);
        model.addAttribute("historialEnvios", historial.getContent());
        model.addAttribute("historialPage", historial);
        model.addAttribute("scope", "general");
        model.addAttribute("nombreInventario", "Farmacia General");
        model.addAttribute("esAdmin", usuario != null && usuario.esAdmin());
        model.addAttribute("pageTitle", "Historial de envios");
        return "medicamentos/interna-historial";
    }

    @PostMapping("/interna/requerimientos")
    public String crearRequerimiento(
            @RequestParam HistorialEnvioInventarioDestino destino,
            @RequestParam String personaRecibe,
            @RequestParam(name = "medicamentoIds", required = false) List<Long> medicamentoIds,
            @RequestParam(name = "cantidades", required = false) List<Integer> cantidades,
            @RequestParam String idempotencyKey,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes ra) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        try {
            InventarioRequerimiento requerimiento = inventarioRequerimientoService.crear(
                    clinicaId,
                    destino,
                    personaRecibe,
                    medicamentoIds,
                    cantidades,
                    idempotencyKey,
                    usuario
            );
            ra.addFlashAttribute(
                    "msgOk",
                    "Requerimiento #" + requerimiento.getId() + " enviado correctamente."
            );
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("msgError", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            Optional<InventarioRequerimiento> existente =
                    inventarioRequerimientoService.buscarPorIdempotencia(clinicaId, idempotencyKey);
            if (existente.isPresent()) {
                ra.addFlashAttribute(
                        "msgOk",
                        "Requerimiento #" + existente.get().getId() + " ya había sido enviado."
                );
            } else {
                log.error("Conflicto guardando requerimiento. ClinicaId={}", clinicaId, e);
                ra.addFlashAttribute("msgError", "No se pudo guardar el requerimiento.");
            }
        } catch (Exception e) {
            log.error("Error enviando requerimiento. ClinicaId={}", clinicaId, e);
            ra.addFlashAttribute("msgError", "No se pudo completar el requerimiento.");
        }
        return redirectPorTipo(TipoFarmacia.INTERNA);
    }

    @GetMapping("/interna/requerimientos/{numero}")
    @ResponseBody
    public ResponseEntity<InventarioRequerimientoService.ResumenRequerimiento> resumenRequerimiento(
            @PathVariable Long numero,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        return ResponseEntity.of(inventarioRequerimientoService.obtenerResumen(clinicaId, numero));
    }

    @PostMapping("/interna/requerimientos/{numero}/editar")
    public String editarRequerimiento(
            @PathVariable Long numero,
            @RequestParam(name = "medicamentoIds", required = false) List<Long> medicamentoIds,
            @RequestParam(name = "cantidades", required = false) List<Integer> cantidades,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes ra) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        try {
            InventarioRequerimientoService.ResultadoActualizacion resultado =
                    inventarioRequerimientoService.editar(
                            clinicaId, numero, medicamentoIds, cantidades, usuario);
            if (resultado.eliminado()) {
                ra.addFlashAttribute(
                        "msgOk",
                        "Requerimiento #" + numero + " eliminado y artículos devueltos a Farmacia General."
                );
            } else {
                ra.addFlashAttribute(
                        "msgOk",
                        "Requerimiento #" + numero + " actualizado correctamente."
                );
            }
            log.info("Requerimiento actualizado. Numero={}, ClinicaId={}, Usuario={}, Eliminado={}, Total={}",
                    numero,
                    clinicaId,
                    usuario != null ? usuario.getUsername() : "-",
                    resultado.eliminado(),
                    resultado.cantidadTotal());
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("msgError", e.getMessage());
        } catch (Exception e) {
            log.error("Error editando requerimiento. Numero={}, ClinicaId={}", numero, clinicaId, e);
            ra.addFlashAttribute("msgError", "No se pudo actualizar el requerimiento.");
        }
        return "redirect:/medicamentos/interna/historial";
    }

    @PostMapping("/interna/requerimientos/{numero}/eliminar")
    public String eliminarRequerimiento(
            @PathVariable Long numero,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes ra) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        try {
            inventarioRequerimientoService.eliminar(clinicaId, numero, usuario);
            ra.addFlashAttribute(
                    "msgOk",
                    "Requerimiento #" + numero + " eliminado y artículos devueltos a Farmacia General."
            );
            log.info("Requerimiento eliminado. Numero={}, ClinicaId={}, Usuario={}",
                    numero, clinicaId, usuario != null ? usuario.getUsername() : "-");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("msgError", e.getMessage());
        } catch (Exception e) {
            log.error("Error eliminando requerimiento. Numero={}, ClinicaId={}", numero, clinicaId, e);
            ra.addFlashAttribute("msgError", "No se pudo eliminar el requerimiento.");
        }
        return "redirect:/medicamentos/interna/historial";
    }

    @PostMapping("/{id}/agregar-stock")
    public String agregarStock(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                               @PathVariable Long id,
                               @RequestParam Integer cantidadAgregar,
                               @RequestParam TipoFarmacia tipoFarmacia,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes ra) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        Medicamento medicamento = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId).orElse(null);

        if (medicamento == null || medicamento.getTipoFarmacia() != tipoFarmacia) {
            ra.addFlashAttribute("msgError", "No se encontró el registro solicitado.");
            return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
        }

        int cantidad = cantidadAgregar != null ? cantidadAgregar : 0;
        if (cantidad <= 0) {
            ra.addFlashAttribute("msgError", "La cantidad a agregar debe ser mayor a 0.");
            return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
        }

        int stockActual = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        medicamento.setStockActual(stockActual + cantidad);
        medicamentoRepository.save(medicamento);
        limpiarDescarteSiYaNoHayAlerta(medicamento);

        ra.addFlashAttribute("msgOk", "Stock actualizado correctamente.");
        return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
    }

    @PostMapping("/{id}/enviar-inventario")
    public String enviarInventario(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                   @PathVariable Long id,
                                   @RequestParam Integer cantidadEnviar,
                                   @RequestParam HistorialEnvioInventarioDestino destino,
                                   @RequestParam String personaRecibe,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   RedirectAttributes ra) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        try {
            inventarioPadreHijoService.enviarDesdeInterna(
                    clinicaId,
                    id,
                    cantidadEnviar != null ? cantidadEnviar : 0,
                    destino,
                    personaRecibe,
                    usuario
            );
            ra.addFlashAttribute("msgOk", "Envio realizado correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("msgError", e.getMessage());
        } catch (Exception e) {
            log.error("Error enviando medicamento a inventario hijo. MedicamentoId={}, ClinicaId={}", id, clinicaId, e);
            ra.addFlashAttribute("msgError", "No se pudo completar el envio al inventario seleccionado.");
        }
        ra.addFlashAttribute("mostrarResultadoEnvio", true);
        return navigation.redirect(rutaPorTipo(TipoFarmacia.INTERNA), "buscar");
    }

    @PostMapping("/actualizar-minimos")
    public String actualizarMinimos(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                    @RequestParam TipoFarmacia tipoFarmacia,
                                    @RequestParam(name = "itemIds", required = false) List<Long> itemIds,
                                    @RequestParam(name = "minimos", required = false) List<Integer> minimos,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    RedirectAttributes ra) {
        if (tipoFarmacia != TipoFarmacia.INTERNA && tipoFarmacia != TipoFarmacia.PUBLICO) {
            return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
        }
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        if (itemIds == null || minimos == null || itemIds.isEmpty() || minimos.isEmpty()) {
            return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
        }
        int total = Math.min(itemIds.size(), minimos.size());
        for (int i = 0; i < total; i++) {
            Long itemId = itemIds.get(i);
            Integer minimo = minimos.get(i);
            if (itemId == null) continue;
            Medicamento m = medicamentoRepository.findByIdAndClinica_Id(itemId, clinicaId).orElse(null);
            if (m == null || m.getTipoFarmacia() != tipoFarmacia) continue;
            m.setStockMinimo(minimo != null ? Math.max(minimo, 0) : 0);
            medicamentoRepository.save(m);
        }
        ra.addFlashAttribute("msgOk", "Minimos actualizados correctamente.");
        return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                @RequestParam("modo") ImportMode modo,
                                @RequestParam("file") MultipartFile file,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes ra) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("msgError", "Selecciona un archivo Excel válido.");
            return redirectPorTipo(tipoFarmacia);
        }

        String originalName = safe(file.getOriginalFilename());
        if (!originalName.toLowerCase().endsWith(".xlsx")) {
            ra.addFlashAttribute("msgError", "El archivo debe ser .xlsx");
            return redirectPorTipo(tipoFarmacia);
        }

        String expectedFileName = expectedFileName(tipoFarmacia);
        if (!originalName.equalsIgnoreCase(expectedFileName)) {
            ra.addFlashAttribute("msgError",
                    "Archivo incorrecto. Para " + tituloPorTipo(tipoFarmacia) +
                            " debes usar exactamente: " + expectedFileName);
            return redirectPorTipo(tipoFarmacia);
        }

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Clinica clinica = usuario.getClinica();

        if (clinica == null || clinica.getId() == null) {
            ra.addFlashAttribute("msgError", "El usuario autenticado no tiene clínica asignada.");
            return redirectPorTipo(tipoFarmacia);
        }

        log.info("Iniciando importación de Excel. Usuario={}, ClinicaId={}, TipoFarmacia={}, Modo={}, Archivo={}, Size={} bytes",
                usuario.getUsername(),
                clinica.getId(),
                tipoFarmacia,
                modo,
                file.getOriginalFilename(),
                file.getSize());

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {

            List<MedicamentoImportDto> items = leerExcel(workbook);

            int creados = 0;
            int actualizados = 0;
            int ignorados = 0;

            for (MedicamentoImportDto dto : items) {
                String nombreRaw = safe(dto.nombre);
                if (nombreRaw.isBlank()) {
                    ignorados++;
                    continue;
                }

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
                    m.setPresentacion(!safe(dto.presentacion).isBlank() ? dto.presentacion.trim() : null);
                    creados++;
                }

                if (dto.stockActual != null) {
                    Integer current = (m.getStockActual() != null) ? m.getStockActual() : 0;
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
                    try {
                        m.setFechaVencimiento(LocalDate.parse(dto.fechaVencimiento.trim()));
                    } catch (DateTimeParseException e) {
                        throw new RuntimeException("Fecha inválida para el medicamento '" + nombreRaw + "': " + dto.fechaVencimiento + ". Usa formato YYYY-MM-DD.");
                    }
                }

                if (dto.activo != null) m.setActivo(dto.activo);

                if (dto.proveedorId != null) {
                    Proveedor p = proveedorRepository.findById(dto.proveedorId).orElse(null);
                    m.setProveedor(p);
                }

                medicamentoRepository.save(m);
                sincronizarEspejosSiInterna(m);
                limpiarDescarteSiYaNoHayAlerta(m);
            }

            log.info("Importación completada. Usuario={}, ClinicaId={}, TipoFarmacia={}, Modo={}, Creados={}, Actualizados={}, Ignorados={}",
                    usuario.getUsername(),
                    clinica.getId(),
                    tipoFarmacia,
                    modo,
                    creados,
                    actualizados,
                    ignorados);

            ra.addFlashAttribute("msgOk",
                    "Importación Excel completa (" + tipoFarmacia + "). Modo: " + modo +
                            " | Creados: " + creados +
                            " | Actualizados: " + actualizados +
                            " | Ignorados: " + ignorados);

        } catch (Exception e) {
            log.error("Error importando Excel. Usuario={}, ClinicaId={}, TipoFarmacia={}, Modo={}, Archivo={}",
                    usuario.getUsername(),
                    clinica.getId(),
                    tipoFarmacia,
                    modo,
                    file.getOriginalFilename(),
                    e);

            ra.addFlashAttribute("msgError", "No se pudo importar el Excel: " + e.getMessage());
        }

        return redirectPorTipo(tipoFarmacia);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           @RequestParam TipoFarmacia tipoFarmacia,
                           @AuthenticationPrincipal UserDetails userDetails,
                           RedirectAttributes ra) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        Medicamento medicamento = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clínica."));

        validarGestionInventario(obtenerUsuarioAutenticado(userDetails), medicamento.getTipoFarmacia());
        try {
            inventarioPadreHijoService.retirarMedicamento(clinicaId, medicamento.getId());
            ra.addFlashAttribute("msgOk", "Medicamento eliminado correctamente.");
        } catch (Exception e) {
            log.error("Error eliminando medicamento. MedicamentoId={}, ClinicaId={}", id, clinicaId, e);
            ra.addFlashAttribute("msgError", "No se pudo eliminar el medicamento.");
        }

        return redirectPorTipo(tipoFarmacia);
    }

    @PostMapping("/alertas/{inventarioOrigen}/{referenciaId}/descartar")
    public String descartarAlerta(@PathVariable String inventarioOrigen,
                                  @PathVariable Long referenciaId,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("msgError", "No es posible esta accion sin Administrador.");
            return redirectBackOrTipo(request, TipoFarmacia.INTERNA);
        }
        Long clinicaId = usuario.getClinica().getId();

        AlertaStockDescartada.InventarioOrigen origen = parseInventarioOrigen(inventarioOrigen);

        if (origen != AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
                && origen != AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO) {
            ra.addFlashAttribute("msgError", "Este descarte no corresponde al módulo de farmacia.");
            return redirectBackOrTipo(request, TipoFarmacia.INTERNA);
        }

        Medicamento medicamento = medicamentoRepository.findByIdAndClinica_Id(referenciaId, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clínica."));

        if (!coincideOrigenConTipoFarmacia(origen, medicamento.getTipoFarmacia())) {
            ra.addFlashAttribute("msgError", "La alerta no coincide con el inventario del medicamento.");
            return redirectBackOrTipo(request, medicamento.getTipoFarmacia());
        }

        int stockActual = (medicamento.getStockActual() != null) ? medicamento.getStockActual() : 0;
        int stockMinimo = (medicamento.getStockMinimo() != null) ? medicamento.getStockMinimo() : 0;

        if (stockActual > stockMinimo || stockMinimo <= 0 || !medicamento.isActivo()) {
            limpiarDescarte(origen, medicamento.getId());
            ra.addFlashAttribute("msgError", "Ese medicamento ya no tiene una alerta activa.");
            return redirectBackOrTipo(request, medicamento.getTipoFarmacia());
        }

        String alertaKey = AlertaStockDescartada.buildAlertaKey(origen, medicamento.getId());

        AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                .orElseGet(AlertaStockDescartada::new);

        alerta.setAlertaKey(alertaKey);
        alerta.setInventarioOrigen(origen);
        alerta.setReferenciaId(medicamento.getId());
        alerta.setUsuario(usuario);
        alerta.setNombreItemSnapshot(medicamento.getNombre());
        alerta.setPresentacionSnapshot(medicamento.getPresentacion());
        alerta.setStockActualSnapshot(stockActual);
        alerta.setStockMinimoSnapshot(stockMinimo);

        alertaStockDescartadaRepository.save(alerta);

        ra.addFlashAttribute("msgOk", "Alerta descartada correctamente.");
        return redirectBackOrTipo(request, medicamento.getTipoFarmacia());
    }

    @PostMapping("/alertas/{inventarioOrigen}/descartar-todas")
    public String descartarTodasLasAlertasFarmacia(@PathVariable String inventarioOrigen,
                                                   @AuthenticationPrincipal UserDetails userDetails,
                                                   HttpServletRequest request,
                                                   RedirectAttributes ra) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("msgError", "No es posible esta accion sin Administrador.");
            return redirectBackOrTipo(request, TipoFarmacia.INTERNA);
        }

        AlertaStockDescartada.InventarioOrigen origen = parseInventarioOrigen(inventarioOrigen);
        TipoFarmacia tipoFarmacia = (origen == AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO)
                ? TipoFarmacia.PUBLICO
                : TipoFarmacia.INTERNA;

        if (origen != AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
                && origen != AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO) {
            ra.addFlashAttribute("msgError", "Este descarte no corresponde al modulo de farmacia.");
            return redirectBackOrTipo(request, tipoFarmacia);
        }

        Long clinicaId = usuario.getClinica().getId();
        List<Medicamento> medicamentos = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tipoFarmacia);
        int descartadas = 0;

        for (Medicamento medicamento : medicamentos) {
            if (medicamento == null || medicamento.getId() == null || !medicamento.isActivo()) {
                continue;
            }
            int stockActual = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
            int stockMinimo = medicamento.getStockMinimo() != null ? medicamento.getStockMinimo() : 0;
            if (stockMinimo <= 0 || stockActual > stockMinimo) {
                limpiarDescarte(origen, medicamento.getId());
                continue;
            }

            String alertaKey = AlertaStockDescartada.buildAlertaKey(origen, medicamento.getId());
            AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                    .orElseGet(AlertaStockDescartada::new);

            alerta.setAlertaKey(alertaKey);
            alerta.setInventarioOrigen(origen);
            alerta.setReferenciaId(medicamento.getId());
            alerta.setUsuario(usuario);
            alerta.setNombreItemSnapshot(medicamento.getNombre());
            alerta.setPresentacionSnapshot(medicamento.getPresentacion());
            alerta.setStockActualSnapshot(stockActual);
            alerta.setStockMinimoSnapshot(stockMinimo);
            alertaStockDescartadaRepository.save(alerta);
            descartadas++;
        }

        if (descartadas == 0) {
            ra.addFlashAttribute("msgError", "No habia alertas activas para descartar.");
        } else {
            ra.addFlashAttribute("msgOk", "Alertas descartadas: " + descartadas + ".");
        }
        return redirectBackOrTipo(request, tipoFarmacia);
    }

    public enum ImportMode { REPLACE, ADD }

    @GetMapping("/template-excel")
    public ResponseEntity<byte[]> descargarPlantillaExcel(@RequestParam("tipoFarmacia") TipoFarmacia tipoFarmacia) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            String titulo = "Plantilla de Importación - " + tituloPorTipo(tipoFarmacia);
            String archivo = expectedFileName(tipoFarmacia);

            Sheet sheet = workbook.createSheet(SHEET_IMPORT);
            CreationHelper creationHelper = workbook.getCreationHelper();

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);
            CellStyle dateStyle = buildDateStyle(workbook, creationHelper);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue(titulo);
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Usa exactamente este archivo y esta estructura para importar datos.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));

            Row header = sheet.createRow(3);
            String[] headers = {
                    "Nombre",
                    "Presentación",
                    "Stock Actual",
                    "Stock Mínimo",
                    "Costo",
                    "Precio Venta",
                    "% Ganancia",
                    "Lote",
                    "Fecha Vencimiento",
                    "Activo",
                    "Proveedor ID",
                    "Proveedor Nombre"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Row sample = sheet.createRow(4);
            createCell(sample, 0, "Ejemplo medicamento", textStyle);
            createCell(sample, 1, "Caja x 20 tabletas", textStyle);
            createCell(sample, 2, 25, numberStyle);
            createCell(sample, 3, 10, numberStyle);
            createCell(sample, 4, 12.50, numberStyle);
            createCell(sample, 5, 18.00, numberStyle);
            createCell(sample, 6, 44.00, numberStyle);
            createCell(sample, 7, "L-2026-001", textStyle);

            Cell dateCell = sample.createCell(8);
            dateCell.setCellValue(java.sql.Date.valueOf(LocalDate.now().plusMonths(12)));
            dateCell.setCellStyle(dateStyle);

            createCell(sample, 9, "SI", textStyle);
            createCell(sample, 10, "", textStyle);
            createCell(sample, 11, "", textStyle);

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + archivo)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar la plantilla Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportarExcel(@RequestParam("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                                @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            String titulo = "Exportación de Inventario - " + tituloPorTipo(tipoFarmacia);
            String archivo = (tipoFarmacia == TipoFarmacia.INTERNA)
                    ? "inventario_farmacia_interna.xlsx"
                    : "inventario_farmacia_externa.xlsx";

            Sheet sheet = workbook.createSheet(SHEET_IMPORT);
            CreationHelper creationHelper = workbook.getCreationHelper();

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);
            CellStyle moneyStyle = buildMoneyStyle(workbook);
            CellStyle dateStyle = buildDateStyle(workbook, creationHelper);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue(titulo);
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Clínica: " + usuario.getClinica().getNombre() + " | Fecha: " + LocalDate.now());
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));

            Row header = sheet.createRow(3);
            String[] headers = {
                    "Nombre",
                    "Presentación",
                    "Stock Actual",
                    "Stock Mínimo",
                    "Costo",
                    "Precio Venta",
                    "% Ganancia",
                    "Lote",
                    "Fecha Vencimiento",
                    "Activo",
                    "Proveedor ID",
                    "Proveedor Nombre"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            List<Medicamento> medicamentos = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tipoFarmacia);

            int rowIndex = 4;
            for (Medicamento m : medicamentos) {
                Row row = sheet.createRow(rowIndex++);

                createCell(row, 0, safe(m.getNombre()), textStyle);
                createCell(row, 1, safe(m.getPresentacion()), textStyle);
                createCell(row, 2, m.getStockActual() != null ? m.getStockActual() : 0, numberStyle);
                createCell(row, 3, m.getStockMinimo() != null ? m.getStockMinimo() : 0, numberStyle);
                createCell(row, 4, m.getCosto() != null ? m.getCosto().doubleValue() : 0d, moneyStyle);
                createCell(row, 5, m.getPrecioVenta() != null ? m.getPrecioVenta().doubleValue() : 0d, moneyStyle);
                createCell(row, 6, m.getPorcentajeGanancia() != null ? m.getPorcentajeGanancia().doubleValue() : 0d, numberStyle);
                createCell(row, 7, safe(m.getLote()), textStyle);

                Cell dateCell = row.createCell(8);
                if (m.getFechaVencimiento() != null) {
                    dateCell.setCellValue(java.sql.Date.valueOf(m.getFechaVencimiento()));
                } else {
                    dateCell.setCellValue("");
                }
                dateCell.setCellStyle(dateStyle);

                createCell(row, 9, m.isActivo() ? "SI" : "NO", textStyle);
                createCell(row, 10, m.getProveedor() != null && m.getProveedor().getId() != null ? m.getProveedor().getId() : 0L, numberStyle);
                createCell(row, 11, m.getProveedor() != null ? safe(m.getProveedor().getNombre()) : "", textStyle);
            }

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + archivo)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo exportar el Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/{tipo}/pdf")
    public String pdfInventario(@PathVariable("tipo") String tipo,
                                org.springframework.ui.Model model,
                                @AuthenticationPrincipal UserDetails userDetails) {

        TipoFarmacia tf = parseTipoDesdeSlug(tipo);

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario.getClinica().getId();

        List<Medicamento> medicamentos = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tf);

        model.addAttribute("titulo", (tf == TipoFarmacia.INTERNA) ? "Inventario - Farmacia General" : "Inventario - Farmacia Externa");
        model.addAttribute("tipoFarmacia", tf);
        model.addAttribute("clinicaNombre", usuario.getClinica().getNombre());
        model.addAttribute("fecha", LocalDate.now());
        model.addAttribute("medicamentos", medicamentos);

        return "medicamentos/inventario-pdf";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) TipoFarmacia tipoFarmacia,
                        org.springframework.ui.Model model,
                        @AuthenticationPrincipal UserDetails userDetails) {

        if (tipoFarmacia == null) return "redirect:/medicamentos";

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        model.addAttribute("medicamento", new Medicamento());
        model.addAttribute("proveedores", proveedorRepository.findAll());
        model.addAttribute("tipoFarmacia", tipoFarmacia);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFarmacia));
        model.addAttribute("rutaVolver", rutaPorTipo(tipoFarmacia));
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
        sincronizarEspejosSiInterna(medicamento);
        limpiarTodasLasAlertasDelMedicamento(medicamento);

        return redirectPorTipo(tipoFarmacia);
    }

    @GetMapping("/{id}/editar")
    public String editar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                         @PathVariable Long id,
                         @RequestParam(required = false) TipoFarmacia tipoFarmacia,
                         org.springframework.ui.Model model,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        Medicamento medicamento = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clinica."));

        TipoFarmacia tipoFinal = (tipoFarmacia != null) ? tipoFarmacia : medicamento.getTipoFarmacia();

        model.addAttribute("medicamento", medicamento);
        model.addAttribute("proveedores", proveedorRepository.findAll());
        model.addAttribute("tipoFarmacia", tipoFinal);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFinal));
        model.addAttribute("rutaVolver", navigation.url(rutaPorTipo(tipoFinal), "buscar"));

        return "medicamentos/editar";
    }

    @PostMapping("/{id}")
    public String actualizar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                             @PathVariable Long id,
                             @ModelAttribute Medicamento form,
                             @RequestParam(required = false) Long proveedorId,
                             @RequestParam TipoFarmacia tipoFarmacia,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        Medicamento actual = medicamentoRepository.findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado o no pertenece a tu clinica."));

        if (actual.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");

        Usuario operador = obtenerUsuarioAutenticado(userDetails);
        validarGestionInventario(operador, actual.getTipoFarmacia());
        validarGestionInventario(operador, tipoFarmacia);
        TipoFarmacia tipoAnterior = actual.getTipoFarmacia();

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
        if (tipoFarmacia == TipoFarmacia.INTERNA) {
            sincronizarEspejosSiInterna(actual);
        } else if (tipoAnterior == TipoFarmacia.INTERNA) {
            inventarioPadreHijoService.eliminarEspejosDeMaestroInterno(clinicaId, actual.getId());
        }

        if (tipoAnterior != tipoFarmacia) {
            limpiarDescarte(convertirOrigen(tipoAnterior), actual.getId());
        }
        limpiarDescarteSiYaNoHayAlerta(actual);

        return navigation.redirect(rutaPorTipo(tipoFarmacia), "buscar");
    }

    @GetMapping("/suggest")
    @ResponseBody
    public List<SugerenciaMedicamento> sugerir(@RequestParam TipoFarmacia tipoFarmacia,
                                               @RequestParam("q") String q,
                                               @AuthenticationPrincipal UserDetails userDetails) {
        if (q == null) return List.of();
        String texto = q.trim().toLowerCase();
        if (texto.length() < 2) return List.of();

        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);
        List<Medicamento> encontrados = medicamentoRepository.buscarEnInventario(clinicaId, tipoFarmacia, texto);

        return encontrados.stream()
                .limit(8)
                .map(m -> new SugerenciaMedicamento(
                        m.getId(),
                        m.getNombre(),
                        m.getPresentacion(),
                        m.getStockActual() != null ? m.getStockActual() : 0
                ))
                .toList();
    }

    public static class SugerenciaMedicamento {
        public Long id;
        public String nombre;
        public String presentacion;
        public Integer stockActual;

        public SugerenciaMedicamento(Long id, String nombre, String presentacion, Integer stockActual) {
            this.id = id;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.stockActual = stockActual;
        }
    }

    public record HistorialEnvioView(
            LocalDateTime fechaEnvio,
            Long ordenId,
            boolean requerimiento,
            Long requerimientoNumero,
            String medicamentoNombre,
            String medicamentoPresentacion,
            Integer cantidad,
            String personaRecibe,
            HistorialEnvioInventarioDestino destino
    ) {
        private static HistorialEnvioView desdeEnvio(HistorialEnvioInventario envio) {
            return new HistorialEnvioView(
                    envio.getFechaEnvio(),
                    envio.getId(),
                    false,
                    null,
                    envio.getMedicamentoNombre(),
                    envio.getMedicamentoPresentacion(),
                    envio.getCantidad(),
                    envio.getPersonaRecibe(),
                    envio.getDestino()
            );
        }

        private static HistorialEnvioView desdeRequerimiento(InventarioRequerimiento requerimiento) {
            return new HistorialEnvioView(
                    requerimiento.getFechaEnvio(),
                    requerimiento.getId(),
                    true,
                    requerimiento.getId(),
                    "Requerimiento #" + requerimiento.getId(),
                    "VARIOS",
                    requerimiento.getCantidadTotal(),
                    requerimiento.getPersonaRecibe(),
                    requerimiento.getDestino()
            );
        }
    }

    private String renderListaPorTipo(org.springframework.ui.Model model,
                                      UserDetails userDetails,
                                      TipoFarmacia tipoFarmacia,
                                      String buscar,
                                      int page,
                                      int size) {
        Long clinicaId = obtenerClinicaIdDesdeUsuario(userDetails);

        int currentPage = Math.max(1, page);
        int pageSize = INVENTORY_PAGE_SIZE;
        Pageable pageable = PageRequest.of(
                currentPage - 1,
                pageSize,
                Sort.by(Sort.Direction.ASC, "nombre").and(Sort.by(Sort.Direction.ASC, "id"))
        );

        Page<Medicamento> medicamentosPage;
        if (buscar != null && !buscar.isBlank()) {
            medicamentosPage = medicamentoRepository.buscarEnInventario(
                    clinicaId,
                    tipoFarmacia,
                    buscar.trim(),
                    pageable
            );
        } else {
            medicamentosPage = medicamentoRepository.findByClinica_IdAndTipoFarmacia(
                    clinicaId,
                    tipoFarmacia,
                    pageable
            );
        }

        if (currentPage > Math.max(1, medicamentosPage.getTotalPages())) {
            currentPage = Math.max(1, medicamentosPage.getTotalPages());
            Pageable lastPage = PageRequest.of(currentPage - 1, pageSize, pageable.getSort());
            medicamentosPage = buscar != null && !buscar.isBlank()
                    ? medicamentoRepository.buscarEnInventario(clinicaId, tipoFarmacia, buscar.trim(), lastPage)
                    : medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, tipoFarmacia, lastPage);
        }

        model.addAttribute("medicamentos", medicamentosPage.getContent());
        model.addAttribute("tipoFarmacia", tipoFarmacia);
        model.addAttribute("tituloFarmacia", tituloPorTipo(tipoFarmacia));
        model.addAttribute("buscar", (buscar != null) ? buscar : "");
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, medicamentosPage.getTotalPages()));
        model.addAttribute("totalItems", medicamentosPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", querySuffix("buscar", buscar));
        model.addAttribute("rutaListado", rutaPorTipo(tipoFarmacia));
        model.addAttribute("rutaPdf", "/medicamentos/" + slugPorTipo(tipoFarmacia) + "/pdf");
        model.addAttribute("tipoFarmaciaSlug", slugPorTipo(tipoFarmacia));
        model.addAttribute("rutaHistorial", "/medicamentos/interna/historial");

        return (tipoFarmacia == TipoFarmacia.PUBLICO)
                ? "medicamentos/publico"
                : "medicamentos/interna";
    }

    private String querySuffix(String nombre, String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return "&" + nombre + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    private static final int IMPORT_HEADER_ROW_INDEX = 3;
    private static final int IMPORT_SAMPLE_ROW_INDEX = 4;
    private static final int IMPORT_DATA_START_ROW_INDEX = 5;

    private List<MedicamentoImportDto> leerExcel(Workbook workbook) {
        Sheet sheet = workbook.getSheet(SHEET_IMPORT);
        if (sheet == null) {
            sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
        }
        if (sheet == null) {
            throw new RuntimeException("No se encontró ninguna hoja en el archivo Excel.");
        }

        DataFormatter formatter = new DataFormatter();
        List<MedicamentoImportDto> items = new ArrayList<>();

        for (int rowIndex = IMPORT_DATA_START_ROW_INDEX; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || filaVacia(row, formatter)) {
                continue;
            }

            try {
                MedicamentoImportDto dto = new MedicamentoImportDto();
                dto.nombre = getString(row, 0, formatter);
                dto.presentacion = getString(row, 1, formatter);
                dto.stockActual = getInteger(row, 2, formatter);
                dto.stockMinimo = getInteger(row, 3, formatter);
                dto.costo = getBigDecimal(row, 4, formatter);
                dto.precioVenta = getBigDecimal(row, 5, formatter);
                dto.porcentajeGanancia = getBigDecimal(row, 6, formatter);
                dto.lote = getString(row, 7, formatter);
                dto.fechaVencimiento = getDateString(row, 8, formatter);
                dto.activo = getBoolean(row, 9, formatter);
                dto.proveedorId = getLong(row, 10, formatter);

                if (safe(dto.nombre).isBlank()) {
                    continue;
                }

                items.add(dto);
            } catch (Exception e) {
                throw new RuntimeException("Error en la fila " + (rowIndex + 1) + ": " + e.getMessage(), e);
            }
        }

        return items;
    }

    private boolean filaVacia(Row row, DataFormatter formatter) {
        for (int i = 0; i <= 10; i++) {
            if (!safe(getString(row, i, formatter)).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String getString(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        String value = formatter.formatCellValue(cell);
        return safe(value).isBlank() ? null : value.trim();
    }

    private Integer getInteger(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).intValue();
        } catch (Exception e) {
            throw new RuntimeException("Valor numérico inválido en columna " + (index + 1) + ": " + value);
        }
    }

    private Long getLong(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).longValue();
        } catch (Exception e) {
            throw new RuntimeException("Valor entero inválido en columna " + (index + 1) + ": " + value);
        }
    }

    private BigDecimal getBigDecimal(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value));
        } catch (Exception e) {
            throw new RuntimeException("Valor decimal inválido en columna " + (index + 1) + ": " + value);
        }
    }

    private Boolean getBoolean(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;

        String v = value.trim().toLowerCase();
        if ("true".equals(v) || "1".equals(v) || "si".equals(v) || "sí".equals(v) || "activo".equals(v)) return true;
        if ("false".equals(v) || "0".equals(v) || "no".equals(v) || "inactivo".equals(v)) return false;

        throw new RuntimeException("Valor inválido para activo: " + value);
    }

    private String getDateString(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;

        if (DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }

        String value = formatter.formatCellValue(cell);
        return safe(value).isBlank() ? null : value.trim();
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
        return switch (tipoFarmacia) {
            case INTERNA -> "Farmacia General";
            case PUBLICO -> "Farmacia al Público";
            case ENFERMERIA -> "Inventario de Enfermería";
        };
    }

    private void sincronizarEspejosSiInterna(Medicamento medicamento) {
        if (medicamento == null || medicamento.getId() == null || medicamento.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            return;
        }
        Long clinicaId = medicamento.getClinica() != null ? medicamento.getClinica().getId() : null;
        inventarioPadreHijoService.sincronizarDesdeMaestroInterno(clinicaId, medicamento.getId());
    }

    private String redirectPorTipo(TipoFarmacia tipoFarmacia) {
        return "redirect:" + rutaPorTipo(tipoFarmacia);
    }

    private String redirectBackOrTipo(HttpServletRequest request, TipoFarmacia tipoFarmacia) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        return redirectPorTipo(tipoFarmacia);
    }

    private AlertaStockDescartada.InventarioOrigen convertirOrigen(TipoFarmacia tipoFarmacia) {
        return (tipoFarmacia == TipoFarmacia.INTERNA)
                ? AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
                : AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO;
    }

    private boolean coincideOrigenConTipoFarmacia(AlertaStockDescartada.InventarioOrigen origen,
                                                  TipoFarmacia tipoFarmacia) {
        return convertirOrigen(tipoFarmacia) == origen;
    }

    private AlertaStockDescartada.InventarioOrigen parseInventarioOrigen(String inventarioOrigen) {
        try {
            return AlertaStockDescartada.InventarioOrigen.valueOf(inventarioOrigen.toUpperCase());
        } catch (Exception e) {
            throw new RuntimeException("Origen de inventario inválido: " + inventarioOrigen);
        }
    }

    private void limpiarDescarteSiYaNoHayAlerta(Medicamento medicamento) {
        int stockActual = (medicamento.getStockActual() != null) ? medicamento.getStockActual() : 0;
        int stockMinimo = (medicamento.getStockMinimo() != null) ? medicamento.getStockMinimo() : 0;

        if (stockActual > stockMinimo || stockMinimo <= 0 || !medicamento.isActivo()) {
            limpiarDescarte(convertirOrigen(medicamento.getTipoFarmacia()), medicamento.getId());
        }
    }

    private void validarGestionInventario(Usuario usuario, TipoFarmacia tipo) {
        com.medident.medident.model.ModuloSistema modulo = switch (tipo) {
            case INTERNA -> com.medident.medident.model.ModuloSistema.INV_FARMACIA_INTERNA;
            case PUBLICO -> com.medident.medident.model.ModuloSistema.INV_FARMACIA_PUBLICA;
            case ENFERMERIA -> com.medident.medident.model.ModuloSistema.INV_ENFERMERIA;
        };
        if (usuario == null || (!usuario.esAdmin() && !usuario.tieneModulo(modulo))) {
            throw new org.springframework.security.access.AccessDeniedException("No tienes permiso para gestionar este inventario.");
        }
    }

    private void limpiarTodasLasAlertasDelMedicamento(Medicamento medicamento) {
        limpiarDescarte(AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA, medicamento.getId());
        limpiarDescarte(AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO, medicamento.getId());
        limpiarDescarte(AlertaStockDescartada.InventarioOrigen.ENFERMERIA, medicamento.getId());
    }

    private void limpiarDescarte(AlertaStockDescartada.InventarioOrigen origen, Long referenciaId) {
        String alertaKey = AlertaStockDescartada.buildAlertaKey(origen, referenciaId);
        alertaStockDescartadaRepository.deleteByAlertaKey(alertaKey);
    }

    private static String safe(String s) {
        return (s == null) ? "" : s.trim();
    }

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

    private static String cleanNumeric(String value) {
        return value.replace(",", "").trim();
    }

    private String expectedFileName(TipoFarmacia tipoFarmacia) {
        return switch (tipoFarmacia) {
            case INTERNA -> FILE_INTERNA;
            case PUBLICO -> FILE_PUBLICO;
            case ENFERMERIA -> FILE_ENFERMERIA;
        };
    }

    private String rutaPorTipo(TipoFarmacia tipoFarmacia) {
        return "/medicamentos/" + slugPorTipo(tipoFarmacia);
    }

    private String slugPorTipo(TipoFarmacia tipoFarmacia) {
        return switch (tipoFarmacia) {
            case INTERNA -> "interna";
            case PUBLICO -> "publico";
            case ENFERMERIA -> "enfermeria";
        };
    }

    private TipoFarmacia parseTipoDesdeSlug(String tipo) {
        if ("publico".equalsIgnoreCase(tipo)) {
            return TipoFarmacia.PUBLICO;
        }
        if ("enfermeria".equalsIgnoreCase(tipo)) {
            return TipoFarmacia.ENFERMERIA;
        }
        return TipoFarmacia.INTERNA;
    }

    private CellStyle buildTitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildSubtitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.GREY_80_PERCENT.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle buildTextStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildNumberStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
        return style;
    }

    private CellStyle buildMoneyStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));
        return style;
    }

    private CellStyle buildDateStyle(Workbook workbook, CreationHelper creationHelper) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setDataFormat(creationHelper.createDataFormat().getFormat("yyyy-mm-dd"));
        return style;
    }

    private void createCell(Row row, int index, String value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, int value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, long value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, double value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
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
        public String fechaVencimiento;
        public Boolean activo;
        public Long proveedorId;
    }
}
