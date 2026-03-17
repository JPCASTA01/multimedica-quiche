package com.medident.medident.controllers;

import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmHonorarioMedicoItem;
import com.medident.medident.model.Insumo;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.services.GmFarmaciaInternaService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.GmMovimientoCuentaService;
import com.medident.medident.model.Paciente;
import com.medident.medident.repositories.PacienteRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;

@Controller
@RequestMapping("/gastos-medicos/habitaciones")
public class GastosMedicosHabitacionesController {

    private final GmHabitacionService habitacionService;
    private final GmFarmaciaInternaService farmaciaInternaService;
    private final InsumoRepository insumoRepository;
    private final GmMovimientoCuentaService movimientoCuentaService;
    private final PacienteRepository pacienteRepository;

    private static final String VIEWS_BASE = "gastos-medicos/habitaciones";
    private static final String PAGOS_SESSION_KEY_PREFIX = "gm_pagos_";
    private static final String RESUMEN_SESSION_KEY_PREFIX = "gm_resumen_";

    // Session keys (por habitacion)
    private static final String INSUMOS_SESSION_KEY_PREFIX = "gm_insumos_";

    public GastosMedicosHabitacionesController(
            GmHabitacionService habitacionService,
            GmFarmaciaInternaService farmaciaInternaService,
            InsumoRepository insumoRepository,
            GmMovimientoCuentaService movimientoCuentaService,
            PacienteRepository pacienteRepository
    ) {
        this.habitacionService = habitacionService;
        this.farmaciaInternaService = farmaciaInternaService;
        this.insumoRepository = insumoRepository;
        this.movimientoCuentaService = movimientoCuentaService;
        this.pacienteRepository = pacienteRepository;
    }

    // =========================
    // LISTA
    // =========================
    @GetMapping
    public String lista(Model model) {
        model.addAttribute("habitaciones", habitacionService.listar());
        return VIEWS_BASE + "/lista";
    }

    // =========================
    // NUEVA HABITACION
    // =========================
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("modo", "nuevo");
        model.addAttribute("habitacion", new GmHabitacion());
        return VIEWS_BASE + "/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("modo", "editar");
        model.addAttribute("habitacion", habitacionService.getOrThrow(id));
        return VIEWS_BASE + "/form";
    }

    // =========================
    // GUARDAR (POST BASE) - ARREGLA 405
    // =========================
    @PostMapping
    public String guardarBase(
            @RequestParam(required = false) Long id,
            @RequestParam(required = false) String nombre,
            RedirectAttributes ra
    ) {
        try {
            String n = trimOrNull(nombre);

            if (id != null) {
                habitacionService.actualizar(id, n);
                ra.addFlashAttribute("success", "Habitación actualizada.");
                return "redirect:/gastos-medicos/habitaciones/" + id;
            }

            habitacionService.crear(n);
            ra.addFlashAttribute("success", "Habitación creada.");
            return "redirect:/gastos-medicos/habitaciones";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            if (id != null) return "redirect:/gastos-medicos/habitaciones/" + id + "/editar";
            return "redirect:/gastos-medicos/habitaciones/nueva";
        }
    }

    // =========================
    // DETALLE
    // =========================
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, HttpSession session, Model model) {
        GmHabitacion habitacion = habitacionService.getOrThrow(id);

        // Insumos (session)
        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        BigDecimal totalInsumos = calcTotalInsumos(insumos);

        List<PagoParcial> pagos = getPagosFromSession(session, id);
        BigDecimal totalPagado = calcTotalPagado(pagos);

        model.addAttribute("habitacion", habitacion);
        model.addAttribute("insumosAgregados", insumos);
        model.addAttribute("totalInsumos", totalInsumos);

        model.addAttribute("pagosParciales", pagos);
        model.addAttribute("totalPagado", totalPagado);

        return VIEWS_BASE + "/detalle";
    }

    // =========================
    // PACIENTE (GUARDAR + BLOQUEO)
    // =========================
    @PostMapping("/{id}/paciente")
    public String guardarPaciente(
            @PathVariable Long id,
            @RequestParam(required = false, name = "gmTipoPaciente") String gmTipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String planTratamiento,
            RedirectAttributes ra
    ) {
        Integer edadParsed = parseIntegerOrNull(pacienteEdad);

        try {
            GmHabitacion actual = habitacionService.getOrThrow(id);

            String dpiActual = trimOrNull(actual.getPacienteDpi());
            String nombreActual = trimOrNull(actual.getPacienteNombre());
            boolean yaTienePaciente = (dpiActual != null) || (nombreActual != null);

            String modo = trimOrNull(gmTipoPaciente);
            if (modo != null) {
                modo = modo.toUpperCase(Locale.ROOT);
            }

            String nombreFinal = trimOrNull(pacienteNombre);
            Integer edadFinal = edadParsed;
            String dpiFinal = trimOrNull(pacienteDpi);
            String telefonoFinal = trimOrNull(pacienteTelefono);
            String correoFinal = trimOrNull(pacienteCorreo);

            if ("REGISTRADO".equals(modo)) {
                if (pacienteId == null) {
                    ra.addFlashAttribute("error", "Selecciona un paciente registrado.");
                    return redirectDetalle(id, "paciente");
                }

                Paciente p = pacienteRepository.findById(pacienteId)
                        .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado."));

                String nombres = trimOrNull(p.getNombres());
                String apellidos = trimOrNull(p.getApellidos());
                nombreFinal = joinNombre(nombres, apellidos);
                edadFinal = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
                dpiFinal = trimOrNull(p.getDpi());
                telefonoFinal = trimOrNull(p.getTelefono());
                correoFinal = trimOrNull(p.getEmail());
            }

            if (yaTienePaciente) {
                if (dpiActual != null && dpiFinal != null && !dpiActual.equalsIgnoreCase(dpiFinal)) {
                    ra.addFlashAttribute("error",
                            "Esta habitación ya tiene un paciente guardado. Para cambiarlo, primero finaliza/limpia la habitación.");
                    return redirectDetalle(id, "paciente");
                }

                habitacionService.guardarPaciente(
                        id,
                        actual.getPacienteNombre(),
                        actual.getPacienteEdad(),
                        actual.getPacienteDpi(),
                        actual.getPacienteTelefono(),
                        actual.getPacienteCorreo(),
                        trimOrNull(tituloProcedimiento),
                        trimOrNull(planTratamiento)
                );

                ra.addFlashAttribute("success", "Paciente ya asignado. Se actualizó diagnóstico/plan.");
                return redirectDetalle(id, "paciente");
            }

            habitacionService.guardarPaciente(
                    id,
                    nombreFinal,
                    edadFinal,
                    dpiFinal,
                    telefonoFinal,
                    correoFinal,
                    trimOrNull(tituloProcedimiento),
                    trimOrNull(planTratamiento)
            );

            ra.addFlashAttribute("success", "Paciente guardado.");
            return redirectDetalle(id, "paciente");

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "paciente");
        }
    }

    @PostMapping("/{id}/paciente/autoguardar")
    @ResponseBody
    public Map<String, Object> autoguardarDiagnosticoPlan(
            @PathVariable Long id,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String diagnostico,
            @RequestParam(required = false) String planTratamiento
    ) {
        Map<String, Object> out = new LinkedHashMap<>();

        try {
            GmHabitacion actual = habitacionService.getOrThrow(id);

            String diag = trimOrNull(tituloProcedimiento);
            if (diag == null) {
                diag = trimOrNull(diagnostico);
            }

            habitacionService.guardarPaciente(
                    id,
                    actual.getPacienteNombre(),
                    actual.getPacienteEdad(),
                    actual.getPacienteDpi(),
                    actual.getPacienteTelefono(),
                    actual.getPacienteCorreo(),
                    diag,
                    trimOrNull(planTratamiento)
            );

            out.put("ok", true);
            out.put("message", "Cambios guardados.");
            return out;

        } catch (Exception ex) {
            out.put("ok", false);
            out.put("message", ex.getMessage() == null ? "No se pudieron guardar los cambios." : ex.getMessage());
            return out;
        }
    }


    // =========================
    // AGENDAR PROCEDIMIENTO -> NUEVO PROCEDIMIENTO
    // =========================
    @GetMapping("/{id}/agendar-procedimiento")
    public String agendarProcedimiento(@PathVariable Long id) {
        String returnTo = "/gastos-medicos/habitaciones/" + id + "#paciente";
        return "redirect:/citas/nuevo-procedimiento?habitacionId=" + id + "&returnTo=" + urlEncode(returnTo);
    }

    // =========================
    // HOSPITALIZACION E INSUMOS (SESSION)
    // =========================
    @PostMapping("/{id}/hospitalizacion-insumos/agregar")
    public String agregarInsumos(
            @PathVariable Long id,
            @RequestParam(value = "insumoIds", required = false) List<Long> insumoIds,
            @RequestParam(value = "medicamentoIds", required = false) List<Long> medicamentoIds,
            HttpSession session,
            RedirectAttributes ra
    ) {
        List<Long> ids = (insumoIds != null && !insumoIds.isEmpty()) ? insumoIds : medicamentoIds;

        if (ids == null || ids.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona uno o más insumos antes de agregar.");
            return redirectDetalle(id, "insumos");
        }

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        int added = 0;

        for (Long anyId : ids) {
            if (anyId == null) continue;

            // Si ya existe en la lista, incrementa cantidad
            InsumoAgregado existing = null;
            for (InsumoAgregado x : insumos) {
                if (x != null && (
                        (x.insumoId != null && x.insumoId.equals(anyId)) ||
                                (x.insumoId == null && x.medicamentoId != null && x.medicamentoId.equals(anyId))
                )) {
                    existing = x;
                    break;
                }
            }

            if (existing != null) {
                int qty = (existing.cantidad == null ? 0 : existing.cantidad);
                existing.cantidad = qty + 1;
                added++;
                continue;
            }

            InsumoAgregado x = new InsumoAgregado();
            x.id = UUID.randomUUID().toString();
            x.cantidad = 1;

            // Caso A: Insumo real (costo)
            if (insumoIds != null && !insumoIds.isEmpty()) {
                Insumo insumo = insumoRepository.findById(anyId)
                        .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));

                x.insumoId = insumo.getId();
                x.nombre = safe(insumo.getTitulo());
                x.presentacion = safe(insumo.getDescripcion());
                x.precio = (insumo.getCosto() == null ? BigDecimal.ZERO : insumo.getCosto());

            } else {
                // Caso B (legacy): Medicamento (precioVenta)
                Medicamento m = farmaciaInternaService.obtener(anyId);
                x.medicamentoId = m.getId();
                x.nombre = safe(m.getNombre());
                x.presentacion = safe(m.getPresentacion());
                x.precio = (m.getPrecioVenta() == null ? BigDecimal.ZERO : m.getPrecioVenta());
            }

            insumos.add(x);
            added++;
        }

        session.setAttribute(insumosSessionKey(id), insumos);

        if (added > 0) ra.addFlashAttribute("success", "Insumos agregados: " + added + ".");
        else ra.addFlashAttribute("error", "No se pudo agregar ningún insumo.");

        return redirectDetalle(id, "insumos");
    }

    @PostMapping("/{id}/hospitalizacion-insumos/{insumoId}/eliminar")
    public String eliminarInsumo(
            @PathVariable Long id,
            @PathVariable String insumoId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        boolean removed = insumos.removeIf(x -> x != null && Objects.equals(x.id, insumoId));
        session.setAttribute(insumosSessionKey(id), insumos);

        if (removed) ra.addFlashAttribute("success", "Insumo eliminado.");
        else ra.addFlashAttribute("error", "No se encontró el insumo para eliminar.");

        return redirectDetalle(id, "insumos");
    }

    // =========================
    // FARMACIA INTERNA
    // =========================
    @PostMapping("/{id}/gastos-farmacia/agregar")
    public String agregarGastoFarmacia(
            @PathVariable Long id,
            @RequestParam(value = "inventarioOrigen", required = false) String inventarioOrigen,
            @RequestParam(value = "medicamentoId", required = false) Long medicamentoId,
            @RequestParam(value = "itemId", required = false) Long itemId,
            @RequestParam(value = "medicamento", required = false) Long medicamento,
            @RequestParam(value = "medicamento_id", required = false) Long medicamento_id,
            @RequestParam(value = "cantidad", required = false) Integer cantidad,
            @RequestParam(value = "qty", required = false) Integer qty,
            RedirectAttributes ra
    ) {
        Long medId = firstNonNull(medicamentoId, itemId, medicamento, medicamento_id);
        Integer cant = firstNonNullInt(cantidad, qty);
        int realQty = (cant == null || cant <= 0) ? 1 : cant;

        if (medId == null) {
            ra.addFlashAttribute("error", "Selecciona un item de la lista antes de agregar.");
            return redirectDetalle(id, "farmacia");
        }

        try {
            habitacionService.agregarGastoFarmacia(id, inventarioOrigen, medId, realQty);
            ra.addFlashAttribute("success", "Item agregado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }

        return redirectDetalle(id, "farmacia");
    }

    private static Long firstNonNull(Long... vals) {
        if (vals == null) return null;
        for (Long v : vals) if (v != null) return v;
        return null;
    }

    private static Integer firstNonNullInt(Integer... vals) {
        if (vals == null) return null;
        for (Integer v : vals) if (v != null) return v;
        return null;
    }

    @PostMapping("/{id}/gastos-farmacia/{itemId}/eliminar")
    public String eliminarGastoFarmacia(
            @PathVariable Long id,
            @PathVariable Long itemId,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.eliminarGastoFarmacia(id, itemId);
            ra.addFlashAttribute("success", "Item eliminado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "farmacia");
    }

    // =========================
    // HONORARIOS
    // =========================
    @PostMapping("/{id}/honorarios/agregar")
    public String agregarHonorario(
            @PathVariable Long id,
            @RequestParam(required = false) String doctorNombre,
            @RequestParam(required = false) String cargo,
            @RequestParam(required = false) BigDecimal monto,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.agregarHonorarioMedico(
                    id,
                    trimOrNull(doctorNombre),
                    trimOrNull(cargo),
                    (monto == null ? BigDecimal.ZERO : monto)
            );
            ra.addFlashAttribute("success", "Honorario agregado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    @PostMapping("/{id}/honorarios/{itemId}/eliminar")
    public String eliminarHonorario(
            @PathVariable Long id,
            @PathVariable Long itemId,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.eliminarHonorarioMedico(id, itemId);
            ra.addFlashAttribute("success", "Honorario eliminado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    // =========================
    // GUARDAR COSTO/DIAS
    // =========================
    @PostMapping("/{id}/totales/habitacion")
    public String guardarHabitacion(
            @PathVariable Long id,
            @RequestParam(value = "costoHabitacion", required = false) BigDecimal costoHabitacion,
            @RequestParam(value = "diasHabitacion", required = false) Integer diasHabitacion,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.guardarCostoHabitacion(id, costoHabitacion, diasHabitacion);
            ra.addFlashAttribute("success", "Costo de habitacion guardado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "totales");
    }

    // =========================
    // PAGOS PARCIALES (SESSION)
    // =========================
    @PostMapping("/{id}/pagos/parcial")
    public String registrarPagoParcial(
            @PathVariable Long id,
            @RequestParam(value = "monto", required = false) BigDecimal monto,
            HttpSession session,
            RedirectAttributes ra
    ) {
        BigDecimal m = (monto == null) ? BigDecimal.ZERO : monto;
        if (m.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("error", "El monto del pago debe ser mayor a 0.");
            return redirectDetalle(id, "finalizar");
        }

        // Asegura habitación válida (por si pasan un id raro)
        habitacionService.getOrThrow(id);

        List<PagoParcial> pagos = getPagosFromSession(session, id);

        PagoParcial p = new PagoParcial();
        p.id = UUID.randomUUID().toString();
        p.monto = m;
        p.fechaEpoch = System.currentTimeMillis();

        pagos.add(p);
        session.setAttribute(pagosSessionKey(id), pagos);

        ra.addFlashAttribute("success", "Pago parcial registrado: Q. " + m);
        return redirectDetalle(id, "finalizar");
    }

    // =========================
    // FINALIZAR -> RESUMEN (session + PDF) + HISTÓRICO (DB)
    // =========================
    @PostMapping("/{id}/finalizar")
    public String finalizar(
            @PathVariable Long id,
            @RequestParam(value = "costoHabitacion", required = false) BigDecimal costoHabitacion,
            @RequestParam(value = "diasHabitacion", required = false) Integer diasHabitacion,
            HttpSession session,
            RedirectAttributes ra
    ) {
        try {
            BigDecimal costo = (costoHabitacion == null) ? BigDecimal.ZERO : costoHabitacion;
            int dias = (diasHabitacion == null || diasHabitacion < 0) ? 0 : diasHabitacion;

            habitacionService.guardarCostoHabitacion(id, costo, dias);

            GmHabitacion h = habitacionService.getOrThrow(id);

            List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
            BigDecimal totalInsumos = calcTotalInsumos(insumos);

            ResumenCuenta resumen = buildResumen(h, costo, dias, insumos, totalInsumos);
            session.setAttribute(resumenSessionKey(id), resumen);

            // ✅ Histórico real: guardamos movimientos SOLO al finalizar
            registrarMovimientosCierre(h, costo, dias, insumos);

            habitacionService.finalizar(id);

            // Limpieza de session de esa habitación
            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));

            ra.addFlashAttribute("success", "Cuenta finalizada. Resumen generado.");
            return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

    /**
     * Registra movimientos al cerrar.
     * - Intenta registrar detalle por hospitalización/insumos/farmacia/honorarios.
     * - Si NO registró nada (lazy/vacío/0), hace fallback con totales de la habitación.
     */
    private void registrarMovimientosCierre(GmHabitacion h, BigDecimal costoPorDia, int dias, List<InsumoAgregado> insumos) {
        if (h == null) return;

        int registrados = 0;

        // 1) Hospitalización
        BigDecimal c = nz(costoPorDia);
        if (dias > 0 && c.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal totalHosp = c.multiply(BigDecimal.valueOf(dias));
            movimientoCuentaService.registrar(
                    TipoMovimientoCuenta.HOSPITALIZACION,
                    totalHosp,
                    "Hospitalización: Q. " + c + " x " + dias + " día(s)",
                    h
            );
            if (totalHosp.compareTo(BigDecimal.ZERO) > 0) registrados++;
        }

        // 2) Insumos (session)
        if (insumos != null) {
            for (InsumoAgregado it : insumos) {
                if (it == null) continue;
                BigDecimal pu = nz(it.precio);
                int qty = (it.cantidad == null) ? 0 : it.cantidad;
                if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

                BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
                String desc = (safe(it.nombre) + " " + safe(it.presentacion)).trim();
                if (!desc.isBlank()) desc = desc + " x" + qty;

                movimientoCuentaService.registrar(TipoMovimientoCuenta.INSUMO, sub, desc, h);
                if (sub.compareTo(BigDecimal.ZERO) > 0) registrados++;
            }
        }

        // 3) Farmacia (lista en habitación)
        if (h.getGastosFarmacia() != null) {
            for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
                if (it == null) continue;
                BigDecimal pu = nz(it.getPrecioUnitario());
                int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
                if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

                BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
                String desc = (safe(it.getNombre()) + " " + safe(it.getPresentacion())).trim();
                if (!desc.isBlank()) desc = desc + " x" + qty;

                movimientoCuentaService.registrar(TipoMovimientoCuenta.FARMACIA, sub, desc, h);
                if (sub.compareTo(BigDecimal.ZERO) > 0) registrados++;
            }
        }

        // 4) Honorarios (lista en habitación)
        if (h.getHonorariosMedicos() != null) {
            for (GmHonorarioMedicoItem it : h.getHonorariosMedicos()) {
                if (it == null) continue;
                BigDecimal m = nz(it.getMonto());
                if (m.compareTo(BigDecimal.ZERO) <= 0) continue;

                String desc = (safe(it.getDoctorNombre()) + " - " + safe(it.getCargo())).trim();
                movimientoCuentaService.registrar(TipoMovimientoCuenta.HONORARIO, m, desc, h);
                if (m.compareTo(BigDecimal.ZERO) > 0) registrados++;
            }
        }

        // 5) FALLBACK: si no registró nada, guardamos resúmenes usando totales numéricos
        if (registrados == 0) {
            BigDecimal totalCuenta = nz(h.getTotalCuenta());
            BigDecimal totalFarmacia = nz(h.getTotalGastosFarmacia());
            BigDecimal totalHonorarios = nz(h.getTotalHonorariosMedicos());

            BigDecimal totalHospInsumos = totalCuenta.subtract(totalFarmacia).subtract(totalHonorarios);
            if (totalHospInsumos.compareTo(BigDecimal.ZERO) < 0) totalHospInsumos = BigDecimal.ZERO;

            movimientoCuentaService.registrar(
                    TipoMovimientoCuenta.FARMACIA,
                    totalFarmacia,
                    "Resumen Farmacia (cierre)",
                    h
            );

            movimientoCuentaService.registrar(
                    TipoMovimientoCuenta.HOSPITALIZACION,
                    totalHospInsumos,
                    "Resumen Hospitalización + Insumos (cierre)",
                    h
            );

            movimientoCuentaService.registrar(
                    TipoMovimientoCuenta.HONORARIO,
                    totalHonorarios,
                    "Resumen Honorarios (cierre)",
                    h
            );
        }
    }

    // =========================
    // RESUMEN
    // =========================
    @GetMapping("/{id}/resumen")
    public String verResumen(@PathVariable Long id, HttpSession session, Model model) {
        Object obj = session.getAttribute(resumenSessionKey(id));
        if (obj instanceof ResumenCuenta resumen) {
            model.addAttribute("resumen", resumen);
            model.addAttribute("id", id);
            return VIEWS_BASE + "/resumen";
        }
        return redirectDetalle(id, "finalizar");
    }

    @GetMapping("/{id}/resumen/parcial/pdf")
    public String resumenParcialPdf(@PathVariable Long id, HttpSession session, Model model) {

        // Tomamos el estado actual (SIN finalizar)
        GmHabitacion h = habitacionService.getOrThrow(id);

        BigDecimal costo = (h.getCostoHabitacion() == null) ? BigDecimal.ZERO : h.getCostoHabitacion();
        int dias = (h.getDiasHabitacion() == null || h.getDiasHabitacion() < 0) ? 0 : h.getDiasHabitacion();

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        BigDecimal totalInsumos = calcTotalInsumos(insumos);

        ResumenCuenta resumen = buildResumen(h, costo, dias, insumos, totalInsumos);
        model.addAttribute("resumen", resumen);

        return VIEWS_BASE + "/resumen-pdf";
    }

    @GetMapping("/{id}/resumen/pdf")
    public String resumenPdf(@PathVariable Long id, HttpSession session, Model model) {
        Object obj = session.getAttribute(resumenSessionKey(id));
        if (obj instanceof ResumenCuenta resumen) {
            model.addAttribute("resumen", resumen);
            return VIEWS_BASE + "/resumen-pdf";
        }
        return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";
    }

    // =========================
    // ELIMINAR
    // =========================
    @PostMapping("/{id}/eliminar")
    public String eliminarHabitacion(@PathVariable Long id, RedirectAttributes ra, HttpSession session) {
        try {
            habitacionService.eliminar(id);
            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));
            ra.addFlashAttribute("success", "Habitacion eliminada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gastos-medicos/habitaciones";
    }

    // =========================
    // HELPERS
    // =========================
    private String joinNombre(String nombres, String apellidos) {
        String n = trimOrNull(nombres);
        String a = trimOrNull(apellidos);

        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;

        return n + " " + a;
    }

    private static String redirectDetalle(Long id, String anchor) {
        return "redirect:/gastos-medicos/habitaciones/" + id + (anchor == null ? "" : ("#" + anchor));
    }

    private static String resumenSessionKey(Long id) {
        return RESUMEN_SESSION_KEY_PREFIX + id;
    }

    private static String insumosSessionKey(Long id) {
        return INSUMOS_SESSION_KEY_PREFIX + id;
    }

    private static String pagosSessionKey(Long id) {
        return PAGOS_SESSION_KEY_PREFIX + id;
    }

    private static List<PagoParcial> getPagosFromSession(HttpSession session, Long id) {
        Object obj = session.getAttribute(pagosSessionKey(id));
        if (obj instanceof List<?> list) {
            List<PagoParcial> out = new ArrayList<>();
            for (Object x : list) if (x instanceof PagoParcial pp) out.add(pp);
            return out;
        }
        return new ArrayList<>();
    }

    private static BigDecimal calcTotalPagado(List<PagoParcial> pagos) {
        BigDecimal total = BigDecimal.ZERO;
        if (pagos == null) return total;
        for (PagoParcial p : pagos) {
            if (p == null) continue;
            total = total.add(nz(p.monto));
        }
        return total;
    }

    private static String trimOrNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }

    private static String safe(String v) {
        return v == null ? "" : v;
    }

    private static Integer parseIntegerOrNull(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    private static List<InsumoAgregado> getInsumosFromSession(HttpSession session, Long id) {
        Object obj = session.getAttribute(insumosSessionKey(id));
        List<InsumoAgregado> out = new ArrayList<>();

        if (!(obj instanceof List<?> list)) {
            return out;
        }

        for (Object x : list) {
            if (x == null) continue;

            if (x instanceof InsumoAgregado ia) {
                out.add(ia);
                continue;
            }

            InsumoAgregado mapped = new InsumoAgregado();
            mapped.setId(readStringField(x, "id"));
            mapped.setInsumoId(readLongField(x, "insumoId"));
            mapped.setMedicamentoId(readLongField(x, "medicamentoId"));
            mapped.setNombre(readStringField(x, "nombre"));
            mapped.setPresentacion(readStringField(x, "presentacion"));
            mapped.setPrecio(readBigDecimalField(x, "precio"));
            mapped.setCantidad(readIntegerField(x, "cantidad"));

            if (mapped.getNombre() != null || mapped.getInsumoId() != null || mapped.getMedicamentoId() != null) {
                out.add(mapped);
            }
        }

        return out;
    }

    private static String readStringField(Object obj, String field) {
        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        return null;
    }

    private static Long readLongField(Object obj, String field) {
        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.longValue();
            return Long.parseLong(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.longValue();
            return Long.parseLong(String.valueOf(v));
        } catch (Exception ignored) {
        }

        return null;
    }

    private static Integer readIntegerField(Object obj, String field) {
        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.intValue();
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.intValue();
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
        }

        return null;
    }

    private static BigDecimal readBigDecimalField(Object obj, String field) {
        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return BigDecimal.ZERO;
            if (v instanceof BigDecimal bd) return bd;
            return new BigDecimal(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return BigDecimal.ZERO;
            if (v instanceof BigDecimal bd) return bd;
            return new BigDecimal(String.valueOf(v));
        } catch (Exception ignored) {
        }

        return BigDecimal.ZERO;
    }


    private static BigDecimal calcTotalInsumos(List<InsumoAgregado> insumos) {
        BigDecimal total = BigDecimal.ZERO;
        if (insumos == null) return total;
        for (InsumoAgregado x : insumos) {
            if (x == null) continue;
            BigDecimal pu = nz(x.precio);
            int qty = (x.cantidad == null ? 0 : x.cantidad);
            if (qty <= 0) continue;
            total = total.add(pu.multiply(BigDecimal.valueOf(qty)));
        }
        return total;
    }

    // ✅ ÚNICA nz() y STATIC (para que compile con helpers static)
    private static BigDecimal nz(BigDecimal v) {
        return (v == null) ? BigDecimal.ZERO : v;
    }

    private static ResumenCuenta buildResumen(
            GmHabitacion h,
            BigDecimal costoPorDia,
            int diasHabitacion,
            List<InsumoAgregado> insumosAgregados,
            BigDecimal totalInsumos
    ) {
        ResumenCuenta r = new ResumenCuenta();

        r.habitacionNombre = (h.getNombre() == null ? "" : h.getNombre());
        r.estadoAntes = (h.getEstado() == null ? "" : h.getEstado().name());

        r.pacienteNombre = (h.getPacienteNombre() == null ? "" : h.getPacienteNombre());
        r.pacienteEdad = (h.getPacienteEdad() == null ? 0 : h.getPacienteEdad());
        r.pacienteDpi = (h.getPacienteDpi() == null ? "" : h.getPacienteDpi());
        r.pacienteCorreo = (h.getPacienteCorreo() == null ? "" : h.getPacienteCorreo());
        r.pacienteTelefono = (h.getPacienteTelefono() == null ? "" : h.getPacienteTelefono());
        r.tituloProcedimiento = (h.getTituloProcedimiento() == null ? "" : h.getTituloProcedimiento());

        r.costoPorDia = nz(costoPorDia);
        r.diasHabitacion = diasHabitacion;

        List<GmGastoFarmaciaItem> gf = (h.getGastosFarmacia() == null) ? List.of() : h.getGastosFarmacia();
        r.farmacia = new ArrayList<>();
        BigDecimal totalFarm = BigDecimal.ZERO;
        for (GmGastoFarmaciaItem it : gf) {
            if (it == null) continue;
            ResumenFarmaciaItem x = new ResumenFarmaciaItem();
            x.nombre = it.getNombre();
            x.presentacion = it.getPresentacion();
            x.precioUnitario = nz(it.getPrecioUnitario());
            x.cantidad = (it.getCantidad() == null ? 0 : it.getCantidad());
            x.subtotal = x.precioUnitario.multiply(BigDecimal.valueOf((long) x.cantidad));
            totalFarm = totalFarm.add(x.subtotal);
            r.farmacia.add(x);
        }
        r.totalFarmacia = totalFarm;

        List<GmHonorarioMedicoItem> hm = (h.getHonorariosMedicos() == null) ? List.of() : h.getHonorariosMedicos();
        r.honorarios = new ArrayList<>();
        BigDecimal totalHon = BigDecimal.ZERO;
        for (GmHonorarioMedicoItem it : hm) {
            if (it == null) continue;
            ResumenHonorarioItem x = new ResumenHonorarioItem();
            x.doctorNombre = it.getDoctorNombre();
            x.cargo = it.getCargo();
            x.monto = nz(it.getMonto());
            totalHon = totalHon.add(x.monto);
            r.honorarios.add(x);
        }
        r.totalHonorarios = totalHon;

        // Insumos
        r.insumos = new ArrayList<>();
        if (insumosAgregados != null) {
            for (InsumoAgregado it : insumosAgregados) {
                if (it == null) continue;
                ResumenInsumoItem x = new ResumenInsumoItem();
                x.nombre = it.nombre;
                x.precioUnitario = nz(it.precio);
                x.cantidad = (it.cantidad == null ? 0 : it.cantidad);
                x.subtotal = x.precioUnitario.multiply(BigDecimal.valueOf((long) x.cantidad));
                r.insumos.add(x);
            }
        }
        r.totalInsumos = nz(totalInsumos);

        r.totalHabitacion = nz(r.costoPorDia).multiply(BigDecimal.valueOf(Math.max(0, r.diasHabitacion)));
        r.totalIntervencion = r.totalFarmacia.add(r.totalHonorarios).add(r.totalInsumos).add(r.totalHabitacion);

        return r;
    }

    // =========================
    // DTO RESUMEN (para Thymeleaf)
    // =========================
    public static class ResumenCuenta {
        private String habitacionNombre;
        private String estadoAntes;

        private String pacienteNombre;
        private Integer pacienteEdad;
        private String pacienteDpi;
        private String pacienteCorreo;
        private String pacienteTelefono;

        private String tituloProcedimiento;

        private BigDecimal totalFarmacia;
        private BigDecimal totalHonorarios;
        private BigDecimal totalInsumos;
        private BigDecimal costoPorDia;
        private Integer diasHabitacion;
        private BigDecimal totalHabitacion;
        private BigDecimal totalIntervencion;

        private List<ResumenFarmaciaItem> farmacia;
        private List<ResumenHonorarioItem> honorarios;
        private List<ResumenInsumoItem> insumos;

        public String getHabitacionNombre() {
            return habitacionNombre;
        }

        public String getEstadoAntes() {
            return estadoAntes;
        }

        public String getPacienteNombre() {
            return pacienteNombre;
        }

        public Integer getPacienteEdad() {
            return pacienteEdad;
        }

        public String getPacienteDpi() {
            return pacienteDpi;
        }

        public String getPacienteCorreo() {
            return pacienteCorreo;
        }

        public String getPacienteTelefono() {
            return pacienteTelefono;
        }

        public String getTituloProcedimiento() {
            return tituloProcedimiento;
        }

        public BigDecimal getTotalFarmacia() {
            return totalFarmacia;
        }

        public BigDecimal getTotalHonorarios() {
            return totalHonorarios;
        }

        public BigDecimal getTotalInsumos() {
            return totalInsumos;
        }

        public BigDecimal getCostoPorDia() {
            return costoPorDia;
        }

        public Integer getDiasHabitacion() {
            return diasHabitacion;
        }

        public BigDecimal getTotalHabitacion() {
            return totalHabitacion;
        }

        public BigDecimal getTotalIntervencion() {
            return totalIntervencion;
        }

        public List<ResumenFarmaciaItem> getFarmacia() {
            return farmacia;
        }

        public List<ResumenHonorarioItem> getHonorarios() {
            return honorarios;
        }

        public List<ResumenInsumoItem> getInsumos() {
            return insumos;
        }
    }

    public static class ResumenFarmaciaItem {
        private String nombre;
        private String presentacion;
        private BigDecimal precioUnitario;
        private Integer cantidad;
        private BigDecimal subtotal;

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public BigDecimal getPrecioUnitario() {
            return precioUnitario;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }
    }

    public static class ResumenHonorarioItem {
        private String doctorNombre;
        private String cargo;
        private BigDecimal monto;

        public String getDoctorNombre() {
            return doctorNombre;
        }

        public String getCargo() {
            return cargo;
        }

        public BigDecimal getMonto() {
            return monto;
        }
    }

    public static class ResumenInsumoItem {
        private String nombre;
        private BigDecimal precioUnitario;
        private Integer cantidad;
        private BigDecimal subtotal;

        public String getNombre() {
            return nombre;
        }

        public BigDecimal getPrecioUnitario() {
            return precioUnitario;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }
    }

    // =========================
    // PAGO PARCIAL (session)
    // =========================
    public static class PagoParcial {
        private String id;
        private BigDecimal monto;
        private Long fechaEpoch;

        public String getId() {
            return id;
        }

        public BigDecimal getMonto() {
            return monto;
        }

        public Long getFechaEpoch() {
            return fechaEpoch;
        }
    }

    // =========================
    // ITEMS (session)
    // =========================
    public static class InsumoAgregado {
        private String id;
        private Long insumoId;
        private Long medicamentoId;
        private String nombre;
        private String presentacion;
        private BigDecimal precio;
        private Integer cantidad;

        public String getId() {
            return id;
        }

        public Long getInsumoId() {
            return insumoId;
        }

        public Long getMedicamentoId() {
            return medicamentoId;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public void setId(String id) {
            this.id = id;
        }

        public void setInsumoId(Long insumoId) {
            this.insumoId = insumoId;
        }

        public void setMedicamentoId(Long medicamentoId) {
            this.medicamentoId = medicamentoId;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public void setPresentacion(String presentacion) {
            this.presentacion = presentacion;
        }

        public void setPrecio(BigDecimal precio) {
            this.precio = precio;
        }

        public void setCantidad(Integer cantidad) {
            this.cantidad = cantidad;
        }
    }
}
