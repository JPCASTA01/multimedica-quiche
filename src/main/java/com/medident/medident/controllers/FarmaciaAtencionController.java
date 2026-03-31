package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Base64;

@Controller
@RequestMapping("/farmacia")
public class FarmaciaAtencionController {

    private final MedicamentoRepository medicamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CajaFarmaciaRepository cajaFarmaciaRepository;
    private final VentaFarmaciaRepository ventaFarmaciaRepository;
    private final CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository;
    private final PasswordEncoder passwordEncoder;

    public FarmaciaAtencionController(MedicamentoRepository medicamentoRepository,
                                      UsuarioRepository usuarioRepository,
                                      CajaFarmaciaRepository cajaFarmaciaRepository,
                                      VentaFarmaciaRepository ventaFarmaciaRepository,
                                      CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository,
                                      PasswordEncoder passwordEncoder) {
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.cajaFarmaciaRepository = cajaFarmaciaRepository;
        this.ventaFarmaciaRepository = ventaFarmaciaRepository;
        this.cuentaBancariaFarmaciaRepository = cuentaBancariaFarmaciaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================
    // VIEW
    // =========================
    @GetMapping("/atencion")
    public String atencion(@RequestParam(value = "fecha", required = false) String fechaStr,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        Long clinicaId = clinicaId(usuarioActual);
        LocalDate fechaSeleccionada = parseDateOrToday(fechaStr);
        LocalDate hoy = LocalDate.now();

        CajaFarmacia caja = findCajaHoy(clinicaId);

        // Blindaje por nulls viejos en BD
        if (caja != null) {
            caja.setTotalEfectivo(nz(caja.getTotalEfectivo()));
            caja.setTotalTarjeta(nz(caja.getTotalTarjeta()));
            caja.setTotalTransferencia(nz(caja.getTotalTransferencia()));
            caja.setEfectivoInicial(nz(caja.getEfectivoInicial()));
        }

        // ✅ Top 10 inicial para no listar todo el inventario
        List<Medicamento> meds = medicamentoRepository.findAll().stream()
                .filter(Objects::nonNull)
                .filter(m -> m.getTipoFarmacia() == TipoFarmacia.PUBLICO)
                .filter(m -> Boolean.TRUE.equals(m.isActivo()))
                .sorted(Comparator.comparing(m -> safe(m.getNombre()).toLowerCase()))
                .limit(10)
                .toList();

        ResumenFarmaciaDia resumen = construirResumenDia(clinicaId, fechaSeleccionada);

        model.addAttribute("caja", caja);
        model.addAttribute("medicamentos", meds);

        model.addAttribute("fechaSeleccionada", fechaSeleccionada);
        model.addAttribute("fechaSeleccionadaIso", fechaSeleccionada.toString());
        model.addAttribute("fechaSeleccionadaTexto", fechaSeleccionada.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        model.addAttribute("esFechaHoy", hoy.equals(fechaSeleccionada));
        model.addAttribute("resumenDia", resumen);

        return "farmacia/atencion";
    }

    // =========================
    // SUGGEST (LIVE SEARCH)
    // =========================
    @GetMapping("/atencion/suggest")
    @ResponseBody
    public List<SugMedicamento> suggest(@RequestParam("q") String q,
                                        @AuthenticationPrincipal UserDetails userDetails) {
        usuario(userDetails);

        String texto = (q == null) ? "" : q.trim();
        if (texto.length() < 2) return List.of();

        String qLower = texto.toLowerCase();

        // Sin clinicaId: buscamos sobre todo el inventario PUBLICO (filtrado por activo)
        return medicamentoRepository.findAll().stream()
                .filter(Objects::nonNull)
                .filter(m -> m.getTipoFarmacia() == TipoFarmacia.PUBLICO)
                .filter(m -> Boolean.TRUE.equals(m.isActivo()))
                .filter(m -> safe(m.getNombre()).toLowerCase().contains(qLower)
                        || safe(m.getPresentacion()).toLowerCase().contains(qLower))
                .sorted(Comparator.comparing(m -> safe(m.getNombre()).toLowerCase()))
                .limit(30)
                .map(m -> new SugMedicamento(
                        m.getId(),
                        m.getNombre(),
                        m.getPresentacion(),
                        m.getPrecioVenta() == null ? BigDecimal.ZERO : m.getPrecioVenta(),
                        m.getStockActual() == null ? 0 : m.getStockActual()
                ))
                .toList();
    }

    // =========================
    // CAJA: ABRIR
    // =========================
    @PostMapping("/caja/abrir")
    @ResponseBody
    @Transactional
    public Map<String, Object> abrirCaja(@RequestBody AbrirCajaRequest req,
                                         @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        BigDecimal monto = (req == null || req.montoInicial == null) ? BigDecimal.ZERO : req.montoInicial;
        if (monto.compareTo(BigDecimal.ZERO) < 0) throw new RuntimeException("Monto inválido.");

        CajaFarmacia caja = findOrCreateCajaHoy(usuarioActual);

        // ✅ Reiniciar acumulados al abrir (y asegurar no-null)
        caja.setTotalEfectivo(BigDecimal.ZERO);
        caja.setTotalTarjeta(BigDecimal.ZERO);
        caja.setTotalTransferencia(BigDecimal.ZERO);

        caja.setEfectivoInicial(monto);
        caja.setAbierta(true);
        caja.setAbiertaAt(LocalDateTime.now());
        caja.setCerradaAt(null);

        cajaFarmaciaRepository.save(caja);
        return cajaToResponse(caja);
    }

    // =========================
    // VENTA: COBRAR
    // =========================
    @PostMapping("/venta/cobrar")
    @ResponseBody
    @Transactional
    public Map<String, Object> cobrar(@RequestBody CobroRequest req,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        CajaFarmacia caja = findCajaHoy(clinicaId(usuarioActual));
        if (caja == null) throw new RuntimeException("No hay caja creada hoy.");
        if (!caja.isAbierta()) throw new RuntimeException("Caja cerrada. Debes abrir cuenta.");

        // Blindaje nulls
        caja.setTotalEfectivo(nz(caja.getTotalEfectivo()));
        caja.setTotalTarjeta(nz(caja.getTotalTarjeta()));
        caja.setTotalTransferencia(nz(caja.getTotalTransferencia()));
        caja.setEfectivoInicial(nz(caja.getEfectivoInicial()));

        boolean hayMeds = (req != null && req.items != null && !req.items.isEmpty());
        boolean hayInsumos = (req != null && req.insumos != null && !req.insumos.isEmpty());
        if (!hayMeds && !hayInsumos) throw new RuntimeException("Carrito vacío.");

        MetodoPagoFarmacia mp = (req == null || req.metodoPago == null) ? MetodoPagoFarmacia.EFECTIVO : req.metodoPago;

        // ✅ Transferencia: exigir cuenta activa
        CuentaBancariaFarmacia cuentaSel = null;
        if (mp == MetodoPagoFarmacia.TRANSFERENCIA) {
            if (req.cuentaBancariaId == null) throw new RuntimeException("Selecciona una cuenta bancaria para Transferencia.");
            cuentaSel = cuentaBancariaFarmaciaRepository.findById(req.cuentaBancariaId)
                    .orElseThrow(() -> new RuntimeException("Cuenta bancaria inválida."));
            if (!Boolean.TRUE.equals(cuentaSel.isActivo())) throw new RuntimeException("La cuenta bancaria está desactivada.");
        }

        Clinica clinica = usuarioActual.getClinica();
        if (clinica == null && caja.getClinica() != null) {
            clinica = caja.getClinica();
        }
        if (clinica == null) {
            clinica = usuarioRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .filter(Usuario::isActivo)
                    .map(Usuario::getClinica)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("No se encontró una clínica activa para registrar la venta."));
        }

        VentaFarmacia venta = new VentaFarmacia();
        venta.setClinica(clinica);
        venta.setCaja(caja);
        venta.setFechaHora(LocalDateTime.now());
        venta.setMetodoPago(mp);
        venta.setCliente(safe(req.cliente));
        venta.setNit(safe(req.nit));

        // ✅ Tarjeta / Transferencia: exigir número de transacción y guardar voucher opcional
        if (mp == MetodoPagoFarmacia.TARJETA || mp == MetodoPagoFarmacia.TRANSFERENCIA) {
            String tx = safe(req.numeroTransaccion);
            if (tx.isEmpty()) throw new RuntimeException("Debe ingresar el número de transacción.");
            venta.setNumeroTransaccion(tx);

            if (req.voucherBase64 != null && !req.voucherBase64.isBlank()) {
                try {
                    byte[] imagen = Base64.getDecoder().decode(req.voucherBase64);
                    venta.setVoucherImagen(imagen);
                    venta.setVoucherNombreArchivo(safe(req.voucherNombreArchivo));
                    venta.setVoucherTipoContenido(safe(req.voucherTipoContenido));
                } catch (IllegalArgumentException ex) {
                    throw new RuntimeException("Voucher inválido (Base64).", ex);
                }
            }
        }

        if (venta.getDetalles() == null) venta.setDetalles(new ArrayList<>());

        BigDecimal total = BigDecimal.ZERO;
        List<Map<String, Object>> resumenItems = new ArrayList<>();

        // =========================
        // 1) MEDICAMENTOS
        // =========================
        if (req.items != null) {
            for (ItemCobro it : req.items) {
                if (it == null || it.medicamentoId == null) continue;

                int cant = (it.cantidad == null || it.cantidad <= 0) ? 1 : it.cantidad;

                Medicamento m = medicamentoRepository.findById(it.medicamentoId)
                        .orElseThrow(() -> new RuntimeException("Medicamento no encontrado."));

                if (m.getTipoFarmacia() != TipoFarmacia.PUBLICO) {
                    throw new RuntimeException("Solo se vende inventario externo.");
                }
                if (!Boolean.TRUE.equals(m.isActivo())) {
                    throw new RuntimeException("Medicamento inactivo: " + m.getNombre());
                }

                int stock = m.getStockActual() == null ? 0 : m.getStockActual();
                if (stock < cant) throw new RuntimeException("Stock insuficiente para: " + m.getNombre());

                BigDecimal pu = (m.getPrecioVenta() == null) ? BigDecimal.ZERO : m.getPrecioVenta();
                BigDecimal sub = pu.multiply(BigDecimal.valueOf(cant));
                total = total.add(sub);

                // Descontar stock
                m.setStockActual(stock - cant);
                medicamentoRepository.save(m);

                VentaFarmaciaDetalle det = new VentaFarmaciaDetalle();
                det.setVenta(venta);
                det.setMedicamento(m);
                det.setNombreSnapshot(m.getNombre());
                det.setPresentacionSnapshot(m.getPresentacion());
                det.setPrecioUnitario(pu);
                det.setCantidad(cant);
                det.setSubtotal(sub);
                venta.getDetalles().add(det);

                Map<String, Object> ri = new LinkedHashMap<>();
                ri.put("nombre", m.getNombre());
                ri.put("presentacion", m.getPresentacion());
                ri.put("cantidad", cant);
                ri.put("precioUnitario", pu);
                ri.put("subtotal", sub);
                resumenItems.add(ri);
            }
        }

        // =========================
        // 2) INSUMOS / HOSPITALIZACIÓN
        // =========================
        if (req.insumos != null) {
            for (InsumoCobro ins : req.insumos) {
                if (ins == null) continue;

                int cant = (ins.cantidad == null || ins.cantidad <= 0) ? 1 : ins.cantidad;
                String titulo = safe(ins.titulo);
                if (titulo.isEmpty()) titulo = "Insumo";

                BigDecimal costo = (ins.costo == null) ? BigDecimal.ZERO : ins.costo;
                if (costo.compareTo(BigDecimal.ZERO) < 0) costo = BigDecimal.ZERO;

                BigDecimal sub = costo.multiply(BigDecimal.valueOf(cant));
                total = total.add(sub);

                VentaFarmaciaDetalle det = new VentaFarmaciaDetalle();
                det.setVenta(venta);
                det.setMedicamento(null);
                det.setNombreSnapshot(titulo);
                det.setPresentacionSnapshot("Insumo/Hospitalización");
                det.setPrecioUnitario(costo);
                det.setCantidad(cant);
                det.setSubtotal(sub);
                venta.getDetalles().add(det);

                Map<String, Object> ri = new LinkedHashMap<>();
                ri.put("nombre", titulo);
                ri.put("presentacion", "Insumo/Hospitalización");
                ri.put("cantidad", cant);
                ri.put("precioUnitario", costo);
                ri.put("subtotal", sub);
                resumenItems.add(ri);
            }
        }

        venta.setTotal(total);
        VentaFarmacia saved = ventaFarmaciaRepository.save(venta);

        // ✅ Actualizar caja según método
        if (mp == MetodoPagoFarmacia.EFECTIVO) {
            caja.setTotalEfectivo(nz(caja.getTotalEfectivo()).add(total));
        } else if (mp == MetodoPagoFarmacia.TARJETA) {
            caja.setTotalTarjeta(nz(caja.getTotalTarjeta()).add(total));
        } else if (mp == MetodoPagoFarmacia.TRANSFERENCIA) {
            caja.setTotalTransferencia(nz(caja.getTotalTransferencia()).add(total));
        }
        cajaFarmaciaRepository.save(caja);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ventaId", saved.getId());
        resp.put("fechaHora", saved.getFechaHora().toString());
        resp.put("cliente", saved.getCliente());
        resp.put("nit", saved.getNit());
        resp.put("metodoPago", saved.getMetodoPago().name());
        resp.put("numeroTransaccion", saved.getNumeroTransaccion());
        resp.put("total", saved.getTotal());
        resp.put("items", resumenItems);
        resp.put("caja", cajaToResponse(caja));
        resp.put("pdfUrl", "/farmacia/venta/" + saved.getId() + "/pdf");

        if (cuentaSel != null) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", cuentaSel.getId());
            c.put("banco", cuentaSel.getBanco());
            c.put("tipo", cuentaSel.getTipo());
            c.put("nombre", cuentaSel.getNombre());
            c.put("numeroCuenta", cuentaSel.getNumeroCuenta());
            resp.put("cuentaBancaria", c);
        }

        return resp;
    }

    // =========================
    // VENTA: ELIMINAR (CONFIRM VIEW)
    // =========================
    @GetMapping("/venta/{id}/eliminar")
    @Transactional(Transactional.TxType.REQUIRED)
    public String eliminarVentaView(@PathVariable Long id,
                                    Model model,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);

        VentaFarmacia v = ventaFarmaciaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada."));

        if (v.getDetalles() != null) v.getDetalles().size();

        String clinicaNombre = (u.getClinica() != null) ? safe(u.getClinica().getNombre()) : "MEDIDENT";

        model.addAttribute("clinicaNombre", clinicaNombre);
        model.addAttribute("venta", v);
        model.addAttribute("detalles", v.getDetalles());

        return "farmacia/venta-eliminar";
    }

    // =========================
    // VENTA: ELIMINAR (POST)
    // =========================
    @PostMapping("/venta/{id}/eliminar")
    @Transactional
    public String eliminarVenta(@PathVariable Long id,
                                @RequestParam("pin") String pin,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes ra) {
        usuario(userDetails);
        validarPinAdmin(pin);

        VentaFarmacia v = ventaFarmaciaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada."));

        // Inicializar detalles si lazy
        if (v.getDetalles() != null) v.getDetalles().size();

        BigDecimal total = nz(v.getTotal());
        MetodoPagoFarmacia mp = (v.getMetodoPago() == null) ? MetodoPagoFarmacia.EFECTIVO : v.getMetodoPago();

        // 1) Devolver stock (solo medicamentos)
        if (v.getDetalles() != null) {
            for (VentaFarmaciaDetalle d : v.getDetalles()) {
                if (d == null) continue;
                Medicamento m = d.getMedicamento();
                if (m == null || m.getId() == null) continue;

                int cant = (d.getCantidad() == null || d.getCantidad() < 0) ? 0 : d.getCantidad();

                Medicamento fresh = medicamentoRepository.findById(m.getId())
                        .orElse(null);

                if (fresh != null) {
                    int stock = (fresh.getStockActual() == null) ? 0 : fresh.getStockActual();
                    fresh.setStockActual(stock + cant);
                    medicamentoRepository.save(fresh);
                }
            }
        }

        // 2) Ajustar caja si existe
        CajaFarmacia caja = v.getCaja();
        if (caja != null && caja.getId() != null) {
            CajaFarmacia cajaFresh = cajaFarmaciaRepository.findById(caja.getId()).orElse(null);
            if (cajaFresh != null) {
                cajaFresh.setTotalEfectivo(nz(cajaFresh.getTotalEfectivo()));
                cajaFresh.setTotalTarjeta(nz(cajaFresh.getTotalTarjeta()));
                cajaFresh.setTotalTransferencia(nz(cajaFresh.getTotalTransferencia()));

                if (mp == MetodoPagoFarmacia.EFECTIVO) {
                    cajaFresh.setTotalEfectivo(clampNonNegative(nz(cajaFresh.getTotalEfectivo()).subtract(total)));
                } else if (mp == MetodoPagoFarmacia.TARJETA) {
                    cajaFresh.setTotalTarjeta(clampNonNegative(nz(cajaFresh.getTotalTarjeta()).subtract(total)));
                } else if (mp == MetodoPagoFarmacia.TRANSFERENCIA) {
                    cajaFresh.setTotalTransferencia(clampNonNegative(nz(cajaFresh.getTotalTransferencia()).subtract(total)));
                }

                cajaFarmaciaRepository.save(cajaFresh);
            }
        }

        // 3) Eliminar venta (asumiendo cascade en detalles)
        ventaFarmaciaRepository.delete(v);

        ra.addFlashAttribute("ok", "Venta eliminada. Stock y caja actualizados.");
        return "redirect:/historial-financiero/farmacia";
    }

    private static BigDecimal clampNonNegative(BigDecimal v) {
        if (v == null) return BigDecimal.ZERO;
        return v.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : v;
    }

    // =========================
    // CAJA: CERRAR
    // =========================
    @PostMapping("/caja/cerrar")
    @ResponseBody
    @Transactional
    public Map<String, Object> cerrarCaja(@RequestBody CerrarCajaRequest req,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        CajaFarmacia caja = findCajaHoy(clinicaId(usuarioActual));
        if (caja == null) throw new RuntimeException("No hay caja creada hoy.");
        if (!caja.isAbierta()) throw new RuntimeException("La caja ya está cerrada.");

        validarPinAdmin(req == null ? null : req.pin);

        BigDecimal efectivoContado = nz(req == null ? null : req.efectivoContado);
        BigDecimal tarjetaContado = nz(req == null ? null : req.tarjetaContado);
        BigDecimal transferenciaContado = nz(req == null ? null : req.transferenciaContado);

        if (efectivoContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("El efectivo contado no puede ser negativo.");
        }
        if (tarjetaContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("El monto de tarjeta no puede ser negativo.");
        }
        if (transferenciaContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("El monto de transferencia no puede ser negativo.");
        }

        BigDecimal efectivoEsperado = nz(caja.getEfectivoInicial()).add(nz(caja.getTotalEfectivo()));
        BigDecimal tarjetaEsperado = nz(caja.getTotalTarjeta());
        BigDecimal transferenciaEsperado = nz(caja.getTotalTransferencia());

        caja.setEfectivoContado(efectivoContado);
        caja.setTarjetaContado(tarjetaContado);
        caja.setTransferenciaContado(transferenciaContado);

        caja.setDesfaseEfectivo(efectivoContado.subtract(efectivoEsperado));
        caja.setDesfaseTarjeta(tarjetaContado.subtract(tarjetaEsperado));
        caja.setDesfaseTransferencia(transferenciaContado.subtract(transferenciaEsperado));

        caja.setAbierta(false);
        caja.setCerradaAt(LocalDateTime.now());
        cajaFarmaciaRepository.save(caja);

        return cajaToResponse(caja);
    }

    // =========================
    // EXPORTAR TOTALES DEL DÍA (EXCEL)
    // =========================
    @GetMapping("/atencion/exportar-totales")
    @Transactional(Transactional.TxType.REQUIRED)
    public ResponseEntity<byte[]> exportarTotalesDelDia(@RequestParam(value = "fecha", required = false) String fechaStr,
                                                        @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        Long clinicaId = clinicaId(usuarioActual);
        LocalDate fechaSeleccionada = parseDateOrToday(fechaStr);
        CajaFarmacia caja = findCajaPorFecha(clinicaId, fechaSeleccionada);
        ResumenFarmaciaDia resumen = construirResumenDia(clinicaId, fechaSeleccionada);

        List<VentaFarmacia> ventasDelDia = resumen.ventas();

        BigDecimal totalEfectivo = resumen.totalEfectivo();
        BigDecimal totalTarjeta = resumen.totalTarjeta();
        BigDecimal totalTransferencia = resumen.totalTransferencia();

        BigDecimal efectivoInicial = caja != null ? nz(caja.getEfectivoInicial()) : BigDecimal.ZERO;
        BigDecimal efectivoEsperado = efectivoInicial.add(totalEfectivo);
        BigDecimal totalGeneral = resumen.totalVentas();

        String nombreClinica = "MEDIDENT";
        if (caja != null && caja.getClinica() != null && !safe(caja.getClinica().getNombre()).isEmpty()) {
            nombreClinica = safe(caja.getClinica().getNombre());
        } else {
            nombreClinica = usuarioRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .filter(Usuario::isActivo)
                    .map(Usuario::getClinica)
                    .filter(Objects::nonNull)
                    .map(Clinica::getNombre)
                    .map(FarmaciaAtencionController::safe)
                    .filter(s -> !s.isEmpty())
                    .findFirst()
                    .orElse("MEDIDENT");
        }

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Totales del día");

            DataFormat dataFormat = wb.createDataFormat();

            Font titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleFont.setColor(IndexedColors.WHITE.getIndex());

            Font subtitleFont = wb.createFont();
            subtitleFont.setBold(true);
            subtitleFont.setFontHeightInPoints((short) 11);

            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            Font valueFont = wb.createFont();
            valueFont.setBold(true);

            Font totalFont = wb.createFont();
            totalFont.setBold(true);
            totalFont.setFontHeightInPoints((short) 12);
            totalFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle titleStyle = wb.createCellStyle();
            titleStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setFont(titleFont);

            CellStyle subtitleStyle = wb.createCellStyle();
            subtitleStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            subtitleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            subtitleStyle.setAlignment(HorizontalAlignment.LEFT);
            subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            subtitleStyle.setFont(subtitleFont);

            CellStyle sectionHeaderStyle = wb.createCellStyle();
            sectionHeaderStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            sectionHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            sectionHeaderStyle.setAlignment(HorizontalAlignment.CENTER);
            sectionHeaderStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            sectionHeaderStyle.setFont(headerFont);
            sectionHeaderStyle.setBorderTop(BorderStyle.THIN);
            sectionHeaderStyle.setBorderBottom(BorderStyle.THIN);
            sectionHeaderStyle.setBorderLeft(BorderStyle.THIN);
            sectionHeaderStyle.setBorderRight(BorderStyle.THIN);

            CellStyle labelStyle = wb.createCellStyle();
            labelStyle.setAlignment(HorizontalAlignment.LEFT);
            labelStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            labelStyle.setBorderTop(BorderStyle.THIN);
            labelStyle.setBorderBottom(BorderStyle.THIN);
            labelStyle.setBorderLeft(BorderStyle.THIN);
            labelStyle.setBorderRight(BorderStyle.THIN);

            CellStyle moneyStyle = wb.createCellStyle();
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            moneyStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            moneyStyle.setDataFormat(dataFormat.getFormat("\"Q.\" #,##0.00"));
            moneyStyle.setBorderTop(BorderStyle.THIN);
            moneyStyle.setBorderBottom(BorderStyle.THIN);
            moneyStyle.setBorderLeft(BorderStyle.THIN);
            moneyStyle.setBorderRight(BorderStyle.THIN);

            CellStyle moneyStrongStyle = wb.createCellStyle();
            moneyStrongStyle.cloneStyleFrom(moneyStyle);
            moneyStrongStyle.setFont(valueFont);

            CellStyle totalLabelStyle = wb.createCellStyle();
            totalLabelStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            totalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            totalLabelStyle.setAlignment(HorizontalAlignment.LEFT);
            totalLabelStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            totalLabelStyle.setFont(totalFont);
            totalLabelStyle.setBorderTop(BorderStyle.THIN);
            totalLabelStyle.setBorderBottom(BorderStyle.THIN);
            totalLabelStyle.setBorderLeft(BorderStyle.THIN);
            totalLabelStyle.setBorderRight(BorderStyle.THIN);

            CellStyle totalMoneyStyle = wb.createCellStyle();
            totalMoneyStyle.cloneStyleFrom(totalLabelStyle);
            totalMoneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            totalMoneyStyle.setDataFormat(dataFormat.getFormat("\"Q.\" #,##0.00"));

            int rowIdx = 0;

            Row titleRow = sheet.createRow(rowIdx++);
            titleRow.setHeightInPoints(26);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("RESUMEN DE TOTALES - FARMACIA AL PÚBLICO");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 1));

            Row subRow1 = sheet.createRow(rowIdx++);
            Cell subCell1 = subRow1.createCell(0);
            subCell1.setCellValue("Clínica: " + nombreClinica);
            subCell1.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 1));

            Row subRow2 = sheet.createRow(rowIdx++);
            Cell subCell2 = subRow2.createCell(0);
            subCell2.setCellValue("Fecha: " + fechaSeleccionada.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            subCell2.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 1));

            rowIdx++;

            Row sec1 = sheet.createRow(rowIdx++);
            Cell sec1c1 = sec1.createCell(0);
            sec1c1.setCellValue("RESUMEN DE INGRESOS");
            sec1c1.setCellStyle(sectionHeaderStyle);
            Cell sec1c2 = sec1.createCell(1);
            sec1c2.setCellStyle(sectionHeaderStyle);

            Row r1 = sheet.createRow(rowIdx++);
            Cell r1c1 = r1.createCell(0);
            r1c1.setCellValue("Ventas en efectivo");
            r1c1.setCellStyle(labelStyle);
            Cell r1c2 = r1.createCell(1);
            r1c2.setCellValue(totalEfectivo.doubleValue());
            r1c2.setCellStyle(moneyStrongStyle);

            Row r2 = sheet.createRow(rowIdx++);
            Cell r2c1 = r2.createCell(0);
            r2c1.setCellValue("Ventas con tarjeta");
            r2c1.setCellStyle(labelStyle);
            Cell r2c2 = r2.createCell(1);
            r2c2.setCellValue(totalTarjeta.doubleValue());
            r2c2.setCellStyle(moneyStrongStyle);

            Row r3 = sheet.createRow(rowIdx++);
            Cell r3c1 = r3.createCell(0);
            r3c1.setCellValue("Ventas por transferencia");
            r3c1.setCellStyle(labelStyle);
            Cell r3c2 = r3.createCell(1);
            r3c2.setCellValue(totalTransferencia.doubleValue());
            r3c2.setCellStyle(moneyStrongStyle);

            Row r4 = sheet.createRow(rowIdx++);
            Cell r4c1 = r4.createCell(0);
            r4c1.setCellValue("Cantidad de ventas del día");
            r4c1.setCellStyle(labelStyle);
            Cell r4c2 = r4.createCell(1);
            r4c2.setCellValue(ventasDelDia.size());
            r4c2.setCellStyle(labelStyle);

            rowIdx++;

            Row sec2 = sheet.createRow(rowIdx++);
            Cell sec2c1 = sec2.createCell(0);
            sec2c1.setCellValue("DATOS DE CAJA");
            sec2c1.setCellStyle(sectionHeaderStyle);
            Cell sec2c2 = sec2.createCell(1);
            sec2c2.setCellStyle(sectionHeaderStyle);

            Row r5 = sheet.createRow(rowIdx++);
            Cell r5c1 = r5.createCell(0);
            r5c1.setCellValue("Efectivo inicial");
            r5c1.setCellStyle(labelStyle);
            Cell r5c2 = r5.createCell(1);
            r5c2.setCellValue(efectivoInicial.doubleValue());
            r5c2.setCellStyle(moneyStyle);

            Row r6 = sheet.createRow(rowIdx++);
            Cell r6c1 = r6.createCell(0);
            r6c1.setCellValue("Efectivo esperado en caja");
            r6c1.setCellStyle(labelStyle);
            Cell r6c2 = r6.createCell(1);
            r6c2.setCellValue(efectivoEsperado.doubleValue());
            r6c2.setCellStyle(moneyStrongStyle);

            rowIdx++;

            Row totalRow = sheet.createRow(rowIdx++);
            totalRow.setHeightInPoints(22);

            Cell totalLabelCell = totalRow.createCell(0);
            totalLabelCell.setCellValue("TOTAL GENERAL DEL DÍA");
            totalLabelCell.setCellStyle(totalLabelStyle);

            Cell totalValueCell = totalRow.createCell(1);
            totalValueCell.setCellValue(totalGeneral.doubleValue());
            totalValueCell.setCellStyle(totalMoneyStyle);

            sheet.setColumnWidth(0, 9000);
            sheet.setColumnWidth(1, 5000);

            wb.write(out);

            String filename = "farmacia_totales_" + fechaSeleccionada + ".xlsx";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());

        } catch (IOException e) {
            throw new RuntimeException("No se pudo generar el Excel de totales del día.", e);
        }
    }

    // =========================
    // CUENTAS BANCARIAS (TRANSFERENCIA)
    // =========================
    @GetMapping("/transferencia/cuentas")
    @ResponseBody
    public List<Map<String, Object>> listarCuentas(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);

        Long clinicaId = clinicaId(usuarioActual);

        List<CuentaBancariaFarmacia> list = cuentaBancariaFarmaciaRepository
                .findByClinica_IdAndActivoTrueOrderByIdAsc(clinicaId);

        List<Map<String, Object>> out = new ArrayList<>();
        for (CuentaBancariaFarmacia c : list) {
            if (c == null) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("banco", c.getBanco());
            m.put("tipo", c.getTipo());
            m.put("nombre", c.getNombre());
            m.put("numeroCuenta", c.getNumeroCuenta());
            m.put("activo", c.isActivo());
            out.add(m);
        }
        return out;
    }

    @PostMapping("/transferencia/cuentas")
    @ResponseBody
    @Transactional
    public Map<String, Object> crearCuenta(@RequestBody CuentaBancariaReq req,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);
        validarPinAdmin(req == null ? null : req.pin);

        CuentaBancariaFarmacia c = new CuentaBancariaFarmacia();
        c.setBanco(safe(req.banco));
        c.setTipo(safe(req.tipo));
        c.setNombre(safe(req.nombre));
        c.setNumeroCuenta(safe(req.numeroCuenta));
        c.setActivo(true);

        Clinica clinica = usuarioActual.getClinica();
        if (clinica == null) {
            clinica = usuarioRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .filter(Usuario::isActivo)
                    .map(Usuario::getClinica)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("No se encontró una clínica activa para guardar la cuenta bancaria."));
        }
        c.setClinica(clinica);

        if (c.getBanco().isEmpty() || c.getTipo().isEmpty() || c.getNombre().isEmpty() || c.getNumeroCuenta().isEmpty()) {
            throw new RuntimeException("Completa todos los campos de la cuenta.");
        }

        cuentaBancariaFarmaciaRepository.save(c);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        resp.put("id", c.getId());
        return resp;
    }

    @PutMapping("/transferencia/cuentas/{id}")
    @ResponseBody
    @Transactional
    public Map<String, Object> editarCuenta(@PathVariable Long id,
                                            @RequestBody CuentaBancariaReq req,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);
        validarPinAdmin(req == null ? null : req.pin);

        Long clinicaId = clinicaId(usuarioActual);

        CuentaBancariaFarmacia c = cuentaBancariaFarmaciaRepository
                .findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada."));

        c.setBanco(safe(req.banco));
        c.setTipo(safe(req.tipo));
        c.setNombre(safe(req.nombre));
        c.setNumeroCuenta(safe(req.numeroCuenta));

        if (c.getClinica() == null) {
            c.setClinica(usuarioActual.getClinica());
        }

        if (c.getBanco().isEmpty() || c.getTipo().isEmpty() || c.getNombre().isEmpty() || c.getNumeroCuenta().isEmpty()) {
            throw new RuntimeException("Completa todos los campos de la cuenta.");
        }

        cuentaBancariaFarmaciaRepository.save(c);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        resp.put("id", c.getId());
        return resp;
    }

    @DeleteMapping("/transferencia/cuentas/{id}")
    @ResponseBody
    @Transactional
    public Map<String, Object> eliminarCuenta(@PathVariable Long id,
                                              @RequestParam("pin") String pin,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuarioActual = usuario(userDetails);
        validarPinAdmin(pin);

        Long clinicaId = clinicaId(usuarioActual);

        CuentaBancariaFarmacia c = cuentaBancariaFarmaciaRepository
                .findByIdAndClinica_Id(id, clinicaId)
                .orElseThrow(() -> new RuntimeException("Cuenta no encontrada."));

        cuentaBancariaFarmaciaRepository.delete(c);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        return resp;
    }

    // =========================
    // PDF
    // =========================
    @GetMapping("/venta/{id}/pdf")
    @Transactional(Transactional.TxType.REQUIRED)
    public String ventaPdf(@PathVariable Long id,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);

        VentaFarmacia v = ventaFarmaciaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada."));

        // inicializar detalles si lazy
        if (v.getDetalles() != null) v.getDetalles().size();

        // Si tu template usa clinicaNombre, dejamos fallback
        String clinicaNombre = (u.getClinica() != null) ? safe(u.getClinica().getNombre()) : "MEDIDENT";

        model.addAttribute("clinicaNombre", clinicaNombre);
        model.addAttribute("venta", v);
        model.addAttribute("detalles", v.getDetalles());
        return "farmacia/venta-pdf";
    }

    // =========================
    // VOUCHER (IMAGEN)
    // =========================
    @GetMapping("/venta/{id}/voucher")
    @Transactional(Transactional.TxType.REQUIRED)
    public ResponseEntity<byte[]> descargarVoucher(@PathVariable Long id,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        usuario(userDetails);

        VentaFarmacia v = ventaFarmaciaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada."));

        byte[] bytes = v.getVoucherImagen();
        if (bytes == null || bytes.length == 0) throw new RuntimeException("La venta no tiene voucher.");

        String contentType = safe(v.getVoucherTipoContenido());
        if (contentType.isEmpty()) contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;

        String filename = safe(v.getVoucherNombreArchivo());
        if (filename.isEmpty()) {
            String ext = "bin";
            if (contentType.equalsIgnoreCase(MediaType.IMAGE_JPEG_VALUE)) ext = "jpg";
            else if (contentType.equalsIgnoreCase(MediaType.IMAGE_PNG_VALUE)) ext = "png";
            filename = "voucher-venta-" + v.getId() + "." + ext;
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename.replace("\"", "") + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(bytes.length)
                .body(bytes);
    }

    // =========================
    // DTOs
    // =========================
    public static class SugMedicamento {
        public Long id;
        public String nombre;
        public String presentacion;
        public BigDecimal precioVenta;
        public Integer stock;

        public SugMedicamento(Long id, String nombre, String presentacion, BigDecimal precioVenta, Integer stock) {
            this.id = id;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.precioVenta = precioVenta;
            this.stock = stock;
        }
    }

    public static class AbrirCajaRequest { public BigDecimal montoInicial; }
    public static class CerrarCajaRequest {
        public String pin;
        public BigDecimal efectivoContado;
        public BigDecimal tarjetaContado;
        public BigDecimal transferenciaContado;
    }

    public static class CobroRequest {
        public String cliente;
        public String nit;
        public MetodoPagoFarmacia metodoPago;
        public Long cuentaBancariaId;
        public List<ItemCobro> items;
        public List<InsumoCobro> insumos;

        public String numeroTransaccion;
        public String voucherBase64;
        public String voucherNombreArchivo;
        public String voucherTipoContenido;
    }

    public static class InsumoCobro {
        public Long insumoId;
        public String titulo;
        public BigDecimal costo;
        public Integer cantidad;
    }

    public static class ItemCobro {
        public Long medicamentoId;
        public Integer cantidad;
    }

    public static class CuentaBancariaReq {
        public String pin;
        public String banco;
        public String tipo;
        public String nombre;
        public String numeroCuenta;
    }

    // =========================
    // Helpers
    // =========================
    private record ResumenFarmaciaDia(
            LocalDate fecha,
            List<VentaFarmacia> ventas,
            BigDecimal totalVentas,
            BigDecimal totalEfectivo,
            BigDecimal totalTarjeta,
            BigDecimal totalTransferencia
    ) {}

    private ResumenFarmaciaDia construirResumenDia(Long clinicaId, LocalDate fecha) {
        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = LocalDateTime.of(fecha, LocalTime.of(23, 59, 59, 999_999_999));

        List<VentaFarmacia> ventas = ventaFarmaciaRepository
                .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(clinicaId, desde, hasta);

        BigDecimal totalVentas = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalTarjeta = BigDecimal.ZERO;
        BigDecimal totalTransferencia = BigDecimal.ZERO;

        if (ventas != null) {
            for (VentaFarmacia venta : ventas) {
                if (venta == null) continue;

                BigDecimal totalVenta = nz(venta.getTotal());
                totalVentas = totalVentas.add(totalVenta);

                MetodoPagoFarmacia metodo = venta.getMetodoPago() == null
                        ? MetodoPagoFarmacia.EFECTIVO
                        : venta.getMetodoPago();

                if (metodo == MetodoPagoFarmacia.EFECTIVO) {
                    totalEfectivo = totalEfectivo.add(totalVenta);
                } else if (metodo == MetodoPagoFarmacia.TARJETA) {
                    totalTarjeta = totalTarjeta.add(totalVenta);
                } else if (metodo == MetodoPagoFarmacia.TRANSFERENCIA) {
                    totalTransferencia = totalTransferencia.add(totalVenta);
                }
            }
        }

        return new ResumenFarmaciaDia(
                fecha,
                ventas == null ? List.of() : ventas,
                totalVentas,
                totalEfectivo,
                totalTarjeta,
                totalTransferencia
        );
    }

    private Map<String, Object> cajaToResponse(CajaFarmacia caja) {
        Map<String, Object> m = new LinkedHashMap<>();

        BigDecimal efectivoEsperado = nz(caja.getEfectivoInicial()).add(nz(caja.getTotalEfectivo()));
        BigDecimal tarjetaEsperado = nz(caja.getTotalTarjeta());
        BigDecimal transferenciaEsperado = nz(caja.getTotalTransferencia());

        m.put("id", caja.getId());
        m.put("fecha", caja.getFecha() == null ? null : caja.getFecha().toString());
        m.put("abierta", caja.isAbierta());

        m.put("efectivoInicial", nz(caja.getEfectivoInicial()));
        m.put("totalEfectivo", nz(caja.getTotalEfectivo()));
        m.put("totalTarjeta", nz(caja.getTotalTarjeta()));
        m.put("totalTransferencia", nz(caja.getTotalTransferencia()));

        m.put("efectivoEsperado", efectivoEsperado);
        m.put("tarjetaEsperado", tarjetaEsperado);
        m.put("transferenciaEsperado", transferenciaEsperado);

        m.put("efectivoContado", nz(caja.getEfectivoContado()));
        m.put("tarjetaContado", nz(caja.getTarjetaContado()));
        m.put("transferenciaContado", nz(caja.getTransferenciaContado()));

        m.put("desfaseEfectivo", nz(caja.getDesfaseEfectivo()));
        m.put("desfaseTarjeta", nz(caja.getDesfaseTarjeta()));
        m.put("desfaseTransferencia", nz(caja.getDesfaseTransferencia()));

        m.put("abiertaAt", caja.getAbiertaAt() == null ? null : caja.getAbiertaAt().toString());
        m.put("cerradaAt", caja.getCerradaAt() == null ? null : caja.getCerradaAt().toString());

        return m;
    }

    private Usuario usuario(UserDetails ud) {
        if (ud == null || ud.getUsername() == null) throw new RuntimeException("No autenticado.");
        return usuarioRepository.findByUsername(ud.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private void validarPinAdmin(String pin) {
        String p = safe(pin).trim();
        if (p.isEmpty()) {
            throw new RuntimeException("La contraseña del administrador es obligatoria.");
        }

        List<Usuario> admins = usuarioRepository.findAll().stream()
                .filter(Objects::nonNull)
                .filter(Usuario::isActivo)
                .filter(u -> {
                    String rol = safe(u.getRol()).trim();
                    String username = safe(u.getUsername()).trim();

                    return "ADMIN".equalsIgnoreCase(rol)
                            || "ROLE_ADMIN".equalsIgnoreCase(rol)
                            || "admin".equalsIgnoreCase(username);
                })
                .toList();

        if (admins.isEmpty()) {
            throw new RuntimeException("No hay un usuario administrador activo configurado.");
        }

        boolean hayAdminConPass = false;

        for (Usuario admin : admins) {
            String stored = admin.getPassword();
            if (stored == null || stored.isBlank()) {
                continue;
            }

            hayAdminConPass = true;

            try {
                if (passwordEncoder.matches(p, stored)) {
                    return;
                }
            } catch (Exception ignored) {
            }

            String stripped = stripEncoderPrefix(stored);
            if (!stripped.equals(stored)) {
                try {
                    if (passwordEncoder.matches(p, stripped)) {
                        return;
                    }
                } catch (Exception ignored) {
                }
            }

            if (p.equals(stored) || p.equals(stripped)) {
                return;
            }
        }

        if (!hayAdminConPass) {
            throw new RuntimeException("El administrador activo no tiene una contraseña válida configurada.");
        }

        throw new RuntimeException("La contraseña del administrador no es correcta.");
    }

    private Long clinicaId(Usuario usuario) {
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new RuntimeException("No se encontró una clínica activa para farmacia.");
        }
        return usuario.getClinica().getId();
    }

    private LocalDate parseDateOrToday(String fechaStr) {
        try {
            return (fechaStr == null || fechaStr.isBlank())
                    ? LocalDate.now()
                    : LocalDate.parse(fechaStr.trim());
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }

    private CajaFarmacia findCajaHoy(Long clinicaId) {
        return findCajaPorFecha(clinicaId, LocalDate.now());
    }

    private CajaFarmacia findCajaPorFecha(Long clinicaId, LocalDate fecha) {
        if (clinicaId == null || fecha == null) return null;
        return cajaFarmaciaRepository.findByClinica_IdAndFecha(clinicaId, fecha).orElse(null);
    }

    private CajaFarmacia findOrCreateCajaHoy(Usuario usuarioActual) {
        Long clinicaId = clinicaId(usuarioActual);
        CajaFarmacia caja = findCajaHoy(clinicaId);
        if (caja != null) return caja;

        Clinica clinica = usuarioActual.getClinica();
        if (clinica == null) {
            clinica = usuarioRepository.findAll().stream()
                    .filter(Objects::nonNull)
                    .filter(Usuario::isActivo)
                    .map(Usuario::getClinica)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("No se encontró una clínica activa para crear la caja de farmacia."));
        }

        CajaFarmacia c = new CajaFarmacia();
        c.setClinica(clinica);
        c.setFecha(LocalDate.now());
        c.setAbierta(false);

        c.setEfectivoInicial(BigDecimal.ZERO);
        c.setTotalEfectivo(BigDecimal.ZERO);
        c.setTotalTarjeta(BigDecimal.ZERO);
        c.setTotalTransferencia(BigDecimal.ZERO);

        c.setEfectivoContado(BigDecimal.ZERO);
        c.setTarjetaContado(BigDecimal.ZERO);
        c.setTransferenciaContado(BigDecimal.ZERO);

        c.setDesfaseEfectivo(BigDecimal.ZERO);
        c.setDesfaseTarjeta(BigDecimal.ZERO);
        c.setDesfaseTransferencia(BigDecimal.ZERO);

        return cajaFarmaciaRepository.save(c);
    }

    private static String safe(String s) { return (s == null) ? "" : s.trim(); }

    private static String stripEncoderPrefix(String stored) {
        if (stored == null) return "";
        String s = stored.trim();
        if (s.startsWith("{") && s.contains("}")) {
            int idx = s.indexOf('}');
            if (idx >= 0 && idx + 1 < s.length()) return s.substring(idx + 1);
        }
        return s;
    }

    private static BigDecimal nz(BigDecimal v) {
        return (v == null) ? BigDecimal.ZERO : v;
    }
}