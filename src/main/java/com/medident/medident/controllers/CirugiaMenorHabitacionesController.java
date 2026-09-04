package com.medident.medident.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.CobroCuentaHospitalaria;
import com.medident.medident.model.CobroCuentaHospitalariaPagoDetalle;
import com.medident.medident.model.CuentaBancariaFarmacia;
import com.medident.medident.model.Doctor;
import com.medident.medident.model.CmGastoFarmaciaItem;
import com.medident.medident.model.CmHabitacion;
import com.medident.medident.model.CmHonorarioMedicoItem;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.model.Insumo;
import com.medident.medident.model.Laboratorio;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.MetodoPagoHospitalario;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.CuentaBancariaFarmaciaRepository;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.LaboratorioRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.AuditTrailService;
import com.medident.medident.services.AuditoriaHelper;
import com.medident.medident.services.CirugiaMenorHabitacionService;
import com.medident.medident.services.FarmaciaCuentaAccessPolicy;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.GmMovimientoCuentaService;
import com.medident.medident.services.HonorarioDoctorMatcherService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/cirugia-menor")
public class CirugiaMenorHabitacionesController {

    private final CirugiaMenorHabitacionService habitacionService;
    private final MedicamentoRepository medicamentoRepository;
    private final InsumoRepository insumoRepository;
    private final GmMovimientoCuentaService movimientoCuentaService;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;
    private final LaboratorioRepository laboratorioRepository;
    private final GmMovimientoCuentaRepository movimientoRepo;
    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository;
    private final CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository;
    private final DoctorRepository doctorRepository;
    private final HonorarioDoctorMatcherService honorarioDoctorMatcherService;
    private final AuditTrailService auditTrailService;
    private final ObjectMapper objectMapper;

    private static final String VIEWS_BASE = "cirugia-menor";
    private static final String PAGOS_SESSION_KEY_PREFIX = "cm_pagos_";
    private static final String RESUMEN_SESSION_KEY_PREFIX = "cm_resumen_";
    private static final String IDEMPOTENCY_SESSION_KEY_PREFIX = "cm_idem_";

    public CirugiaMenorHabitacionesController(
            CirugiaMenorHabitacionService habitacionService,
            MedicamentoRepository medicamentoRepository,
            InsumoRepository insumoRepository,
            LaboratorioRepository laboratorioRepository,
            GmMovimientoCuentaService movimientoCuentaService,
            GmMovimientoCuentaRepository movimientoRepo,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService,
            GmResumenHistoricoRepository resumenHistoricoRepository,
            CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository,
            CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository,
            DoctorRepository doctorRepository,
            HonorarioDoctorMatcherService honorarioDoctorMatcherService,
            AuditTrailService auditTrailService
    ) {
        this.habitacionService = habitacionService;
        this.medicamentoRepository = medicamentoRepository;
        this.insumoRepository = insumoRepository;
        this.laboratorioRepository = laboratorioRepository;
        this.movimientoCuentaService = movimientoCuentaService;
        this.movimientoRepo = movimientoRepo;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.gmHabitacionService = gmHabitacionService;
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.cobroCuentaHospitalariaRepository = cobroCuentaHospitalariaRepository;
        this.cuentaBancariaFarmaciaRepository = cuentaBancariaFarmaciaRepository;
        this.doctorRepository = doctorRepository;
        this.honorarioDoctorMatcherService = honorarioDoctorMatcherService;
        this.auditTrailService = auditTrailService;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    // =========================
    // LISTA (HOME)
    // =========================
    @GetMapping({"", "/", "/habitaciones"})
    public String lista(@RequestParam(value = "fecha", required = false) String fechaStr, Model model) {
        model.addAttribute("habitaciones", habitacionService.listarHabitaciones());
        model.addAttribute("creditos", habitacionService.listarCreditosPorCerrar());
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
        bindResumenGeneralDia(model, fechaStr);
        return VIEWS_BASE + "/lista";
    }

    // =========================
    // NUEVA
    // =========================
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("modo", "nuevo");
        model.addAttribute("habitacion", habitacionService.nuevaHabitacionVacia());
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
        return VIEWS_BASE + "/form";
    }

    @PostMapping("/nueva")
    public String crear(@RequestParam(required = false) String aliasHabitacion,
                        @RequestParam(required = false) Boolean mostrarBotonEliminarEnLista,
                        RedirectAttributes ra) {
        try {
            boolean permitirEliminar = usuarioActualEsAdmin()
                    && Boolean.TRUE.equals(mostrarBotonEliminarEnLista);
            habitacionService.crear(trimOrNull(aliasHabitacion), null, permitirEliminar);
            CmHabitacion creada = habitacionService.listarHabitaciones().stream()
                    .max(Comparator.comparing(CmHabitacion::getId))
                    .orElse(null);
            auditTrailService.registrarCreacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "CREAR_HABITACION",
                    "CM_HABITACION",
                    creada != null ? creada.getId() : null,
                    AuditoriaHelper.labelCmHabitacion(creada),
                    "Se creó un nuevo espacio de atención en Cirugía Menor.",
                    auditTrailService.cambiosDeCreacion(
                            AuditoriaHelper.emBaseLabels(),
                            AuditoriaHelper.snapshotCmBase(creada)
                    )
            );
            ra.addFlashAttribute("success", "Habitación creada.");
            return "redirect:/cirugia-menor";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cirugia-menor/nueva";
        }
    }

    // =========================
// EDITAR
// =========================
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("modo", "editar");
            model.addAttribute("habitacion", habitacionService.getOrThrow(id));
            model.addAttribute("esAdmin", usuarioActualEsAdmin());
            return VIEWS_BASE + "/form";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cirugia-menor";
        }
    }

    // =========================
// GUARDAR BASE (crear/editar)
// =========================
    @PostMapping({"", "/habitaciones"})
    public String guardarBase(
            @RequestParam(required = false) Long id,
            @RequestParam(required = false) String aliasHabitacion,
            @RequestParam(required = false) Boolean mostrarBotonEliminarEnLista,
            RedirectAttributes ra
    ) {
        try {
            String alias = trimOrNull(aliasHabitacion);
            Boolean permitirEliminar = usuarioActualEsAdmin()
                    ? Boolean.TRUE.equals(mostrarBotonEliminarEnLista)
                    : null;

            if (id != null) {
                CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
                habitacionService.actualizarBase(id, alias, null, permitirEliminar);
                CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
                auditTrailService.registrarCambio(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "EDITAR_HABITACION",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(actual),
                        "Se actualizó la configuración base del espacio de Cirugía Menor.",
                        auditTrailService.diffCampos(
                                AuditoriaHelper.emBaseLabels(),
                                AuditoriaHelper.snapshotCmBase(anterior),
                                AuditoriaHelper.snapshotCmBase(actual)
                        )
                );
                ra.addFlashAttribute("success", "Habitación actualizada.");
                return "redirect:/cirugia-menor";
            }

            habitacionService.crear(alias, null, Boolean.TRUE.equals(permitirEliminar));
            CmHabitacion creada = habitacionService.listarHabitaciones().stream()
                    .max(Comparator.comparing(CmHabitacion::getId))
                    .orElse(null);
            auditTrailService.registrarCreacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "CREAR_HABITACION",
                    "CM_HABITACION",
                    creada != null ? creada.getId() : null,
                    AuditoriaHelper.labelCmHabitacion(creada),
                    "Se creó un nuevo espacio de atención en Cirugía Menor.",
                    auditTrailService.cambiosDeCreacion(
                            AuditoriaHelper.emBaseLabels(),
                            AuditoriaHelper.snapshotCmBase(creada)
                    )
            );
            ra.addFlashAttribute("success", "Habitación creada.");
            return "redirect:/cirugia-menor";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            if (id != null) return "redirect:/cirugia-menor/" + id + "/editar";
            return "redirect:/cirugia-menor/nueva";
        }
    }

    // =========================
    // DETALLE
    // =========================
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes ra) {
        try {
            CmHabitacion habitacion = habitacionService.getOrThrow(id);

            List<Medicamento> inventarioFarmaciaExterna =
                    medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.ENFERMERIA, "");

            List<CmHabitacion.CargoExtra> cargos = safeCargoList(habitacion.getCargosExtras());
            List<CmHabitacion.CargoExtra> insumos = filtrarCargos(cargos, "INSUMO");
            List<CmHabitacion.CargoExtra> laboratorios = filtrarCargos(cargos, "LABORATORIO");

            List<InsumoAgregado> insumosAgregados = insumos.stream()
                    .map(this::toInsumoAgregado)
                    .toList();

            List<InsumoAgregado> laboratoriosAgregados = laboratorios.stream()
                    .map(this::toInsumoAgregado)
                    .toList();

            List<PagoParcial> pagos = getPagosFromSession(session, id);
            BigDecimal totalPagado = calcTotalPagado(pagos);

            model.addAttribute("inventarioFarmaciaExterna", inventarioFarmaciaExterna);
            model.addAttribute("habitacionesGmDisponibles", gmHabitacionService.listarDisponibles());

            model.addAttribute("habitacion", habitacion);
            model.addAttribute("farmaciaHoras", buildFarmaciaHorasMap(habitacion.getGastosFarmacia()));
            model.addAttribute("farmaciaDias", buildItemDayMap(habitacion.getGastosFarmacia()));
            model.addAttribute("insumosAgregados", insumosAgregados);
            model.addAttribute("insumosHoras", buildStringIdHourMap(insumosAgregados));
            model.addAttribute("insumosDias", buildStringIdDayMap(insumosAgregados));
            model.addAttribute("laboratoriosAgregados", laboratoriosAgregados);
            model.addAttribute("laboratoriosHoras", buildStringIdHourMap(laboratoriosAgregados));
            model.addAttribute("laboratoriosDias", buildStringIdDayMap(laboratoriosAgregados));
            model.addAttribute("honorariosHoras", buildItemHourMap(habitacion.getHonorariosMedicos()));
            model.addAttribute("honorariosDias", buildItemDayMap(habitacion.getHonorariosMedicos()));
            model.addAttribute("totalInsumos", nz(habitacion.getTotalInsumos()));
            model.addAttribute("totalLaboratorios", nz(habitacion.getTotalLaboratorios()));
            model.addAttribute("totalFarmaciaGlobal", calcularTotalFarmaciaGlobal(habitacion));
            model.addAttribute("totalFarmaciaPublico", calcularTotalFarmaciaPublico(habitacion));
            model.addAttribute("pagosParciales", pagos);
            model.addAttribute("totalPagado", totalPagado);
            model.addAttribute("gmPuedeLimpiarHabitacion", usuarioActualEsAdmin());
            model.addAttribute("puedeUsarFarmaciaGeneral",
                    FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(getUsuarioActual()));

            return VIEWS_BASE + "/habitacion";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cirugia-menor";
        }
    }

    // =========================
    // API (JSON) - Farmacia Externa (PUBLICO)
    // =========================
    @GetMapping("/api/farmacia-externa/medicamentos")
    @ResponseBody
    public List<FarmaciaExternaItem> apiFarmaciaExterna(@RequestParam(required = false) String q) {
        String query = (q == null) ? "" : q.trim();

        List<Medicamento> list = medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.PUBLICO, query);
        if (list == null) list = new ArrayList<>();

        list.sort(Comparator.comparing(
                m -> Optional.ofNullable(m.getNombre()).orElse(""),
                String.CASE_INSENSITIVE_ORDER
        ));

        List<FarmaciaExternaItem> out = new ArrayList<>();
        int max = Math.min(10, list.size());

        for (int i = 0; i < max; i++) {
            Medicamento m = list.get(i);
            if (m == null || m.getId() == null) continue;

            FarmaciaExternaItem dto = new FarmaciaExternaItem();
            dto.id = m.getId();
            dto.nombre = m.getNombre();
            dto.presentacion = m.getPresentacion();
            dto.stockActual = (m.getStockActual() == null) ? 0 : m.getStockActual();
            dto.precioVenta = nz(m.getPrecioVenta());

            out.add(dto);
        }

        return out;
    }

    // =========================
    // ENCAMAMIENTO
    // =========================
    @PostMapping("/{id}/encamamiento")
    public String encamamiento(
            @PathVariable Long id,
            @RequestParam Long gmHabitacionId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion em = copyHabitacionEm(habitacionService.getOrThrow(id));

            gmHabitacionService.recibirDesdeCirugiaMenor(gmHabitacionId, em);
            // Los consumos ya fueron descontados en Cirugía Menor y se copian a GM
            // como cargos; el traslado no debe devolver ni descontar stock otra vez.
            habitacionService.limpiarSinDevolverStock(id);

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ENCAMAMIENTO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(em),
                    "Se encamó al paciente hacia Gastos Médicos.",
                    List.of(
                            auditTrailService.cambioSimple("habitacionDestino", "Habitación destino GM", null, gmHabitacionId, "TRASLADO"),
                            auditTrailService.cambioSimple("pacienteNombre", "Paciente trasladado", em.getPacienteNombre(), null, "TRASLADO")
                    )
            );

            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "LIMPIAR_CUENTA",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(em),
                    "Se liberó la cuenta de Cirugía Menor sin devolver inventario, después de persistir el traslado a GM.",
                    auditTrailService.cambiosDeCreacion(
                            AuditoriaHelper.emPacienteLabels(),
                            AuditoriaHelper.snapshotCmPaciente(em)
                    )
            );

            ra.addFlashAttribute("success", "Paciente encamado en Gastos Médicos correctamente.");
            return "redirect:/cirugia-menor";

        } catch (Exception ex) {
            auditTrailService.registrarError(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ENCAMAMIENTO",
                    "CM_HABITACION",
                    id,
                    "Cirugía Menor #" + id,
                    "Falló el encamamiento: " + safe(ex.getMessage()),
                    null
            );
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cirugia-menor/" + id;
        }
    }

    // =========================
    // API (JSON) - Pacientes
    // =========================
    @GetMapping("/api/pacientes")
    @ResponseBody
    public List<PacienteLite> apiPacientes(@RequestParam(required = false) String q) {
        String query = (q == null) ? "" : q.trim();
        if (query.isBlank()) return new ArrayList<>();

        Usuario usuarioActual = getUsuarioActual();
        if (usuarioActual == null || usuarioActual.getClinica() == null
                || usuarioActual.getClinica().getId() == null) {
            throw new IllegalStateException("El usuario no tiene clínica asignada.");
        }
        String queryNormalizada = normalizarTextoComparacion(query);
        if (queryNormalizada == null) return new ArrayList<>();

        List<Paciente> list = pacienteRepository
                .searchByClinica(usuarioActual.getClinica().getId(), queryNormalizada.replace(" ", ""));

        if (list == null) list = new ArrayList<>();

        list.sort(Comparator.comparing(
                p -> Optional.ofNullable(p.getNombres()).orElse(""),
                String.CASE_INSENSITIVE_ORDER
        ));

        List<PacienteLite> out = new ArrayList<>();
        int max = Math.min(50, list.size());

        for (int i = 0; i < max; i++) {
            Paciente p = list.get(i);
            if (p == null || p.getId() == null) continue;

            PacienteLite dto = new PacienteLite();
            dto.id = p.getId();
            dto.nombres = p.getNombres();
            dto.apellidos = p.getApellidos();
            dto.nombreCompleto = joinNombre(p.getNombres(), p.getApellidos());
            dto.dpi = p.getDpi();
            dto.telefono = p.getTelefono();
            dto.email = p.getEmail();
            dto.edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();

            out.add(dto);
        }

        return out;
    }

    // =========================
    // API (JSON) - Doctores
    // =========================
    @GetMapping("/api/doctores/roles")
    @ResponseBody
    public List<String> apiDoctoresRoles() {
        List<Doctor> doctores = doctorRepository.findByActivoTrueOrderByNombreAsc();
        List<String> roles = new ArrayList<>();

        for (Doctor doctor : doctores) {
            if (doctor == null) continue;
            String rol = trimOrNull(doctor.getEspecialidad());
            if (rol == null) continue;

            boolean yaExiste = roles.stream().anyMatch(r -> r.equalsIgnoreCase(rol));
            if (!yaExiste) {
                roles.add(rol);
            }
        }

        roles.sort(String.CASE_INSENSITIVE_ORDER);
        return roles;
    }

    @GetMapping("/api/doctores")
    @ResponseBody
    public List<DoctorLite> apiDoctores(
            @RequestParam(required = false) String rol,
            @RequestParam(required = false) String q
    ) {
        String rolFiltro = trimOrNull(rol);
        String query = trimOrNull(q);

        List<Doctor> doctores = doctorRepository.findByActivoTrueOrderByNombreAsc();
        List<DoctorLite> out = new ArrayList<>();

        for (Doctor doctor : doctores) {
            if (doctor == null || doctor.getId() == null) continue;

            String nombre = trimOrNull(doctor.getNombre());
            String especialidad = trimOrNull(doctor.getEspecialidad());

            if (rolFiltro != null && !"TODOS".equalsIgnoreCase(rolFiltro)) {
                if (especialidad == null || !especialidad.equalsIgnoreCase(rolFiltro)) {
                    continue;
                }
            }

            if (query != null) {
                String qLower = query.toLowerCase(Locale.ROOT);
                String nombreLower = nombre == null ? "" : nombre.toLowerCase(Locale.ROOT);
                String especialidadLower = especialidad == null ? "" : especialidad.toLowerCase(Locale.ROOT);
                if (!nombreLower.contains(qLower) && !especialidadLower.contains(qLower)) {
                    continue;
                }
            }

            DoctorLite dto = new DoctorLite();
            dto.id = doctor.getId();
            dto.nombre = nombre;
            dto.rol = especialidad;
            out.add(dto);
        }

        out.sort(Comparator.comparing(
                d -> d.nombre == null ? "" : d.nombre,
                String.CASE_INSENSITIVE_ORDER
        ));
        return out;
    }

    @GetMapping("/api/honorarios/coincidencia-doctor")
    @ResponseBody
    public HonorarioDoctorMatchResponse apiCoincidenciaHonorarioDoctor(
            @RequestParam(required = false) String doctorNombre
    ) {
        return buildHonorarioDoctorMatchResponse(
                honorarioDoctorMatcherService.buscarCoincidencias(doctorNombre)
        );
    }

    // =========================
    // PACIENTE
    // =========================
    @PostMapping("/{id}/paciente")
    public String guardarPaciente(
            @PathVariable Long id,
            @RequestParam(required = false, name = "tipoPaciente") String tipoPaciente,
            @RequestParam(required = false) String accionPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteEdadUnidad,
            @RequestParam(required = false) String pacienteEdadMeses,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String diagnostico,
            @RequestParam(required = false) String doctorAsignado,
            @RequestParam(required = false) String planTratamiento,
            @RequestParam(required = false) String fechaHoraIngreso,
            @RequestParam(required = false) String fechaHoraEgreso,
            RedirectAttributes ra
    ) {
        String modo = (tipoPaciente == null) ? "" : tipoPaciente.trim().toUpperCase(Locale.ROOT);
        String accion = trimOrNull(accionPaciente);
        if (accion != null) accion = accion.toUpperCase(Locale.ROOT);

        Integer edadParsed = parseIntegerOrNull(pacienteEdad);
        Integer edadMesesParsed = parseIntegerOrNull(pacienteEdadMeses);
        String edadUnidad = trimOrNull(pacienteEdadUnidad);
        if (edadUnidad != null) edadUnidad = edadUnidad.toUpperCase(Locale.ROOT);
        if ("MESES".equals(edadUnidad)) {
            edadMesesParsed = edadParsed;
            edadParsed = null;
        } else if (!"DIAS".equals(edadUnidad)) {
            edadMesesParsed = null;
        }
        LocalDateTime ingreso = parseDateTimeOrNull(fechaHoraIngreso);
        LocalDateTime egreso = parseDateTimeOrNull(fechaHoraEgreso);

        if (edadParsed != null && edadParsed < 0) {
            ra.addFlashAttribute("error", "La edad no puede ser negativa.");
            return redirectDetalle(id, "paciente");
        }
        if (edadMesesParsed != null && edadMesesParsed < 0) {
            ra.addFlashAttribute("error", "Los meses no pueden ser negativos.");
            return redirectDetalle(id, "paciente");
        }

        String diag = firstNonBlank(diagnostico, tituloProcedimiento);
        String plan = trimOrNull(planTratamiento);

        CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
        String dpiActual = trimOrNull(actual.getPacienteDpi());
        String nombreActual = trimOrNull(actual.getPacienteNombre());
        boolean yaTienePaciente = (dpiActual != null) || (nombreActual != null);
        Long pacienteIdFinal = pacienteId;

        // Hardening: si viene DPI de un paciente existente, tratarlo como REGISTRADO
        // para no disparar validacion/creacion de "Paciente nuevo" por desalineacion de UI.
        String dpiIngresado = trimOrNull(pacienteDpi);
        if (!yaTienePaciente && pacienteIdFinal == null && dpiIngresado != null) {
            Optional<Paciente> existentePorDpi = buscarPacientePorDpiEnClinica(dpiIngresado);
            if (existentePorDpi.isPresent()) {
                pacienteIdFinal = existentePorDpi.get().getId();
                accion = "CONFIRMAR_REGISTRADO";
            }
        }

        if (accion == null) {
            if (yaTienePaciente) {
                accion = "ACTUALIZAR_CUENTA";
            } else if (pacienteIdFinal != null || "REGISTRADO".equals(modo)) {
                accion = "CONFIRMAR_REGISTRADO";
            } else {
                accion = "GUARDAR_NUEVO";
            }
        }

        if ("GUARDAR_NUEVO".equals(accion) && pacienteIdFinal != null) {
            accion = "CONFIRMAR_REGISTRADO";
        }

        try {
            if ("ACTUALIZAR_CUENTA".equals(accion)) {
                if (!yaTienePaciente) {
                    ra.addFlashAttribute("error", "Primero debes guardar o confirmar un paciente para la cuenta.");
                    return redirectDetalle(id, "paciente");
                }

                habitacionService.guardarPaciente(
                        id,
                        trimOrNull(pacienteNombre) != null ? trimOrNull(pacienteNombre) : actual.getPacienteNombres(),
                        trimOrNull(pacienteApellidos) != null ? trimOrNull(pacienteApellidos) : actual.getPacienteApellidos(),
                        edadParsed,
                        edadMesesParsed,
                        trimOrNull(pacienteDpi) != null ? trimOrNull(pacienteDpi) : actual.getPacienteDpi(),
                        trimOrNull(pacienteTelefono) != null ? trimOrNull(pacienteTelefono) : actual.getPacienteTelefono(),
                        trimOrNull(pacienteCorreo) != null ? trimOrNull(pacienteCorreo) : actual.getPacienteCorreo(),
                        trimOrNull(diag),
                        trimOrNull(doctorAsignado),
                        plan,
                        ingreso,
                        egreso
                );

                CmHabitacion actualizado = copyHabitacionEm(habitacionService.getOrThrow(id));
                auditTrailService.registrarCambio(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "ACTUALIZAR_PACIENTE",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(actualizado),
                        "Se actualizaron datos clave del paciente en Cirugía Menor.",
                        auditTrailService.diffCampos(
                                AuditoriaHelper.emPacienteLabels(),
                                AuditoriaHelper.snapshotCmPaciente(actual),
                                AuditoriaHelper.snapshotCmPaciente(actualizado)
                        )
                );
                ra.addFlashAttribute("success", "Informacion del paciente actualizada en esta cuenta.");
                return redirectDetalle(id, "paciente");
            }

            if ("CONFIRMAR_REGISTRADO".equals(accion)) {
                if (pacienteIdFinal == null) {
                    pacienteIdFinal = resolverPacienteIdPorDatosHabitacion(
                            trimOrNull(pacienteDpi),
                            joinNombre(trimOrNull(pacienteNombre), trimOrNull(pacienteApellidos)),
                            trimOrNull(pacienteCorreo),
                            trimOrNull(pacienteTelefono)
                    );
                }
                if (pacienteIdFinal == null) {
                    ra.addFlashAttribute("error", "Selecciona un paciente registrado.");
                    return redirectDetalle(id, "paciente");
                }

                if (yaTienePaciente) {
                    ra.addFlashAttribute("error",
                            "Esta habitacion ya tiene un paciente guardado. Para cambiarlo, primero finaliza/limpia la habitacion.");
                    return redirectDetalle(id, "paciente");
                }

                Usuario usuarioActual = getUsuarioActual();
                Long clinicaId = usuarioActual != null && usuarioActual.getClinica() != null
                        ? usuarioActual.getClinica().getId()
                        : null;
                if (clinicaId == null) {
                    throw new IllegalStateException("El usuario no tiene clínica asignada.");
                }
                Paciente p = pacienteRepository.findByIdAndClinica_Id(pacienteIdFinal, clinicaId).orElse(null);
                if (p == null) {
                    ra.addFlashAttribute("error", "Paciente no encontrado.");
                    return redirectDetalle(id, "paciente");
                }

                Integer edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();

                habitacionService.guardarPaciente(
                        id,
                        trimOrNull(p.getNombres()),
                        trimOrNull(p.getApellidos()),
                        edad,
                        null,
                        trimOrNull(p.getDpi()),
                        trimOrNull(p.getTelefono()),
                        trimOrNull(p.getEmail()),
                        trimOrNull(diag),
                        trimOrNull(doctorAsignado),
                        plan,
                        ingreso,
                        egreso
                );

                CmHabitacion actualizado = copyHabitacionEm(habitacionService.getOrThrow(id));
                auditTrailService.registrarCambio(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "ASIGNAR_PACIENTE",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(actualizado),
                        "Se asign? un paciente registrado al espacio de Cirugía Menor.",
                        auditTrailService.diffCampos(
                                AuditoriaHelper.emPacienteLabels(),
                                AuditoriaHelper.snapshotCmPaciente(actual),
                                AuditoriaHelper.snapshotCmPaciente(actualizado)
                        )
                );

                ra.addFlashAttribute("success", "Paciente registrado asignado a la habitacion.");
                return redirectDetalle(id, "paciente");
            }

            String nombresRaw = trimOrNull(pacienteNombre);
            String apellidosRaw = trimOrNull(pacienteApellidos);

            if (nombresRaw == null && apellidosRaw != null) {
                nombresRaw = apellidosRaw;
                apellidosRaw = null;
            }

            if (nombresRaw == null) {
                ra.addFlashAttribute("error", "Ingresa los nombres del paciente.");
                return redirectDetalle(id, "paciente");
            }
            if (apellidosRaw == null) {
                ra.addFlashAttribute("error", "Ingresa los apellidos del paciente.");
                return redirectDetalle(id, "paciente");
            }
            if (edadParsed == null && edadMesesParsed == null) {
                ra.addFlashAttribute("error", "Debes ingresar edad en años o meses para el paciente.");
                return redirectDetalle(id, "paciente");
            }

            String nombresFinal = nombresRaw;
            String apellidosFinal = apellidosRaw;

            Paciente duplicado = buscarPacienteDuplicadoCirugiaMenor(
                    nombresFinal,
                    apellidosFinal,
                    edadComparableParaDuplicado(edadParsed, edadMesesParsed),
                    trimOrNull(pacienteDpi),
                    trimOrNull(pacienteTelefono),
                    trimOrNull(pacienteCorreo)
            );

            if (duplicado != null) {
                ra.addFlashAttribute("error", buildMensajeDuplicadoCirugiaMenor(duplicado));
                return redirectDetalle(id, "paciente");
            }

            habitacionService.guardarPaciente(
                    id,
                    trimOrNull(pacienteNombre),
                    trimOrNull(pacienteApellidos),
                    edadParsed,
                    edadMesesParsed,
                    trimOrNull(pacienteDpi),
                    trimOrNull(pacienteTelefono),
                    trimOrNull(pacienteCorreo),
                    trimOrNull(diag),
                    trimOrNull(doctorAsignado),
                    plan,
                    ingreso,
                    egreso
            );

            CmHabitacion actualizado = copyHabitacionEm(habitacionService.getOrThrow(id));
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ASIGNAR_PACIENTE",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actualizado),
                    "Se guard? un paciente nuevo en la cuenta de Cirugía Menor.",
                    auditTrailService.diffCampos(
                            AuditoriaHelper.emPacienteLabels(),
                            AuditoriaHelper.snapshotCmPaciente(actual),
                            AuditoriaHelper.snapshotCmPaciente(actualizado)
                    )
            );

            crearPacienteDesdeCirugiaMenor(
                    nombresFinal,
                    apellidosFinal,
                    edadParsed,
                    trimOrNull(pacienteDpi),
                    trimOrNull(pacienteTelefono),
                    trimOrNull(pacienteCorreo)
            );

            ra.addFlashAttribute("success", "Paciente guardado y creado en modulo Pacientes.");
            return redirectDetalle(id, "paciente");

        } catch (Exception ex) {
            ra.addFlashAttribute("error", (ex.getMessage() == null ? "Error guardando paciente." : ex.getMessage()));
            return redirectDetalle(id, "paciente");
        }
    }

    @PostMapping("/{id}/paciente/autoguardar")
    @ResponseBody
    public Map<String, Object> autoguardarDiagnosticoPlan(
            @PathVariable Long id,
            @RequestParam(required = false) String diagnostico,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String doctorAsignado,
            @RequestParam(required = false) String planTratamiento,
            @RequestParam(required = false) String fechaHoraIngreso,
            @RequestParam(required = false) String fechaHoraEgreso
    ) {
        Map<String, Object> out = new LinkedHashMap<>();

        try {
            CmHabitacion actual = habitacionService.getOrThrow(id);

            String diag = firstNonBlank(diagnostico, tituloProcedimiento);
            if (diag == null) diag = trimOrNull(actual.getDiagnostico());
            String doctor = trimOrNull(doctorAsignado);
            if (doctor == null) doctor = trimOrNull(actual.getDoctorAsignado());
            String plan = trimOrNull(planTratamiento);
            if (plan == null) plan = trimOrNull(actual.getPlanTratamiento());
            LocalDateTime ingreso = parseDateTimeOrNull(fechaHoraIngreso);
            LocalDateTime egreso = parseDateTimeOrNull(fechaHoraEgreso);

            habitacionService.guardarPaciente(
                    id,
                    actual.getPacienteNombres(),
                    actual.getPacienteApellidos(),
                    actual.getPacienteEdad(),
                    actual.getPacienteEdadMeses(),
                    actual.getPacienteDpi(),
                    actual.getPacienteTelefono(),
                    actual.getPacienteCorreo(),
                    trimOrNull(diag),
                    doctor,
                    plan,
                    ingreso != null ? ingreso : actual.getFechaHoraIngreso(),
                    egreso != null ? egreso : actual.getFechaHoraEgreso()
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
    // FARMACIA
    // =========================
    @PostMapping("/{id}/gastos-farmacia/agregar")
    public String agregarGastoFarmacia(
            @PathVariable Long id,
            @RequestParam(required = false) String inventarioOrigen,
            @RequestParam(required = false) Long medicamentoId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long medicamento,
            @RequestParam(required = false, name = "medicamento_id") Long medicamento_id,
            @RequestParam(required = false) Integer cantidad,
            @RequestParam(required = false) Integer qty,
            @RequestParam(value = "idempotencyKey", required = false) String idempotencyKey,
            @RequestParam(value = "confirmarDuplicado", defaultValue = "false") boolean confirmarDuplicado,
            HttpSession session,
            RedirectAttributes ra
    ) {
        if (!ensureIngresoCompleto(id, ra)) {
            return redirectDetalle(id, "farmacia");
        }

        Long medId = firstNonNull(medicamentoId, itemId, medicamento, medicamento_id);
        Integer cant = firstNonNullInt(cantidad, qty);
        int realQty = (cant == null || cant <= 0) ? 1 : cant;

        if (medId == null) {
            ra.addFlashAttribute("error", "Selecciona un item de la lista antes de agregar.");
            return redirectDetalle(id, "farmacia");
        }

        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        if (isDuplicateSubmission(session, id, "farmacia", normalizedKey)) {
            return redirectDetalle(id, "farmacia");
        }

        try {
            Usuario usuarioActual = getUsuarioActual();
            String origenNormalizado = FarmaciaCuentaAccessPolicy
                    .validarYNormalizarOrigenCuenta(usuarioActual, inventarioOrigen);
            Long clinicaId = usuarioActual != null && usuarioActual.getClinica() != null
                    ? usuarioActual.getClinica().getId()
                    : null;
            CmGastoFarmaciaItem existente = findExistingFarmaciaItem(
                    habitacionService.getOrThrow(id), origenNormalizado, medId);
            if (!confirmarDuplicado && existente != null) {
                ra.addFlashAttribute("showDuplicateItemModal", true);
                ra.addFlashAttribute("duplicateItemTitle", "Medicamento ya registrado");
                ra.addFlashAttribute("duplicateItemMessage", "Ya existe un registro de " + safe(existente.getNombre())
                        + " en la cuenta. Si continúas, se agregará una nueva línea con la cantidad indicada y la fecha y hora actuales.");
                ra.addFlashAttribute("duplicateItemConfirmLabel", "Sí, agregar otra dosis");
                ra.addFlashAttribute("duplicateItemAction", "/cirugia-menor/" + id + "/gastos-farmacia/agregar");
                ra.addFlashAttribute("duplicateItemSection", "#farmacia");
                ra.addFlashAttribute("duplicateItemIdempotencyKey", normalizedKey);
                ra.addFlashAttribute("duplicateItemInventarioOrigen", origenNormalizado);
                ra.addFlashAttribute("duplicateItemMedicamentoId", medId);
                ra.addFlashAttribute("duplicateItemCantidad", realQty);
                return redirectDetalle(id, "farmacia");
            }
            habitacionService.agregarFarmacia(id, origenNormalizado, medId, realQty, clinicaId);
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmGastoFarmaciaItem agregado = findLastEmFarmaciaItem(actual);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AGREGAR_FARMACIA",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se agregó un cargo de farmacia en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "farmaciaAgregada",
                            "Cargo farmacia agregado",
                            null,
                            AuditoriaHelper.describeCmFarmacia(agregado),
                            "ADICION"
                    ))
            );
            rememberSubmission(session, id, "farmacia", normalizedKey);
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }

        return redirectDetalle(id, "farmacia");
    }

    @PostMapping("/{id}/gastos-farmacia/{itemId}/cantidad")
    public String ajustarCantidadGastoFarmacia(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(value = "delta", required = false) Integer delta,
            RedirectAttributes ra
    ) {
        try {
            int cambio = delta == null ? 0 : delta;
            if (cambio == 0) {
                return redirectDetalle(id, "farmacia");
            }
            CmHabitacion anteriorCantidad = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmGastoFarmaciaItem itemAnterior = findEmFarmaciaItem(anteriorCantidad, itemId);
            habitacionService.ajustarCantidadFarmacia(id, itemId, cambio);
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmGastoFarmaciaItem itemActual = findEmFarmaciaItem(actual, itemId);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_FARMACIA",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se ajusto la cantidad de un cargo de farmacia en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "cantidadFarmacia",
                            "Cantidad farmacia",
                            itemAnterior != null ? itemAnterior.getCantidad() : null,
                            itemActual != null ? itemActual.getCantidad() : null,
                            cambio > 0 ? "INCREMENTO" : "DISMINUCION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "farmacia");
    }

    @PostMapping("/{id}/gastos-farmacia/{itemId}/eliminar")
    public String eliminarGastoFarmacia(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(value = "cantidadAEliminar", required = false) Integer cantidadAEliminar,
            @RequestParam(value = "eliminarTodo", defaultValue = "false") boolean eliminarTodo,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmGastoFarmaciaItem item = findEmFarmaciaItem(anterior, itemId);
            int actual = item != null && item.getCantidad() != null ? item.getCantidad() : 0;
            boolean eliminacionParcial = !eliminarTodo && cantidadAEliminar != null && cantidadAEliminar > 0 && cantidadAEliminar < actual;
            if (eliminacionParcial) {
                habitacionService.eliminarFarmaciaItem(id, itemId, cantidadAEliminar);
                CmHabitacion actualHabitacion = copyHabitacionEm(habitacionService.getOrThrow(id));
                CmGastoFarmaciaItem itemActual = findEmFarmaciaItem(actualHabitacion, itemId);
                auditTrailService.registrarCambio(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "REDUCIR_CANTIDAD_FARMACIA",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(actualHabitacion),
                        "Se redujo la cantidad de un cargo de farmacia en Cirugía Menor.",
                        List.of(auditTrailService.cambioSimple(
                                "cantidadFarmacia",
                                "Cantidad farmacia",
                                item != null ? item.getCantidad() : null,
                                itemActual != null ? itemActual.getCantidad() : null,
                                "DISMINUCION"
                        ))
                );
            } else {
                habitacionService.eliminarFarmaciaItem(id, itemId);
                auditTrailService.registrarEliminacion(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "ELIMINAR_FARMACIA",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(anterior),
                        "Se eliminó un cargo de farmacia en Cirugía Menor.",
                        List.of(auditTrailService.cambioSimple(
                                "farmaciaEliminada",
                                "Cargo farmacia eliminado",
                                AuditoriaHelper.describeCmFarmacia(item),
                                null,
                                "ELIMINACION"
                        ))
                );
            }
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
            @RequestParam(required = false) String modoHonorario,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) String doctorNombre,
            @RequestParam(required = false) String cargo,
            @RequestParam(required = false, defaultValue = "false") boolean confirmarHonorarioExterno,
            @RequestParam(required = false) BigDecimal monto,
            RedirectAttributes ra
    ) {
        if (!ensureIngresoCompleto(id, ra)) {
            return redirectDetalle(id, "honorarios");
        }

        try {
            String modo = trimOrNull(modoHonorario);
            boolean modoBd = "BD".equalsIgnoreCase(modo) || (doctorId != null && !"MANUAL".equalsIgnoreCase(modo));

            if (modoBd) {
                if (doctorId == null) {
                    throw new IllegalArgumentException("Selecciona un doctor de la base de datos.");
                }

                Doctor doctor = doctorRepository.findById(doctorId)
                        .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado en la base de datos."));

                habitacionService.agregarHonorarioMedico(
                        id,
                        doctor.getId(),
                        trimOrNull(doctor.getNombre()),
                        trimOrNull(doctor.getEspecialidad()),
                        CmHonorarioMedicoItem.ORIGEN_BASE_DOCTORES,
                        nz(monto)
                );
            } else {
                String nombreManual = trimOrNull(doctorNombre);
                if (nombreManual == null) {
                    throw new IllegalArgumentException("Ingresa el nombre para el honorario manual.");
                }

                HonorarioDoctorMatcherService.MatchResult matchResult =
                        honorarioDoctorMatcherService.buscarCoincidencias(nombreManual);
                if (!confirmarHonorarioExterno && matchResult.type() == HonorarioDoctorMatcherService.MatchType.UNIQUE) {
                    String nombreCoincidente = trimOrNull(matchResult.doctor().nombre());
                    throw new IllegalArgumentException(
                            "El nombre ingresado coincide con el doctor registrado "
                                    + (nombreCoincidente == null ? "en la base de datos." : "\"" + nombreCoincidente + "\". ")
                                    + "Confirma si deseas guardarlo como externo o agrégalo desde Doctores."
                    );
                }
                if (!confirmarHonorarioExterno && matchResult.type() == HonorarioDoctorMatcherService.MatchType.MULTIPLE) {
                    throw new IllegalArgumentException(
                            "El nombre ingresado coincide con varios doctores registrados. Selecciona el doctor correcto en Doctores o confirma que corresponde a un externo."
                    );
                }

                habitacionService.agregarHonorarioMedico(
                        id,
                        null,
                        nombreManual,
                        trimOrNull(cargo),
                        CmHonorarioMedicoItem.ORIGEN_MANUAL,
                        nz(monto)
                );
            }
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHonorarioMedicoItem agregado = findLastEmHonorario(actual);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AGREGAR_HONORARIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se agregó un honorario médico en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "honorarioAgregado",
                            "Honorario agregado",
                            null,
                            AuditoriaHelper.describeCmHonorario(agregado),
                            "ADICION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    @PostMapping("/{id}/honorarios/{itemId}/actualizar")
    public String actualizarHonorario(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(required = false) BigDecimal monto,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHonorarioMedicoItem itemAnterior = findEmHonorario(anterior, itemId);
            habitacionService.actualizarMontoHonorario(id, itemId, nz(monto));
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHonorarioMedicoItem itemActual = findEmHonorario(actual, itemId);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ACTUALIZAR_HONORARIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se actualizó el monto de un honorario médico en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "montoHonorario",
                            "Monto honorario",
                            itemAnterior != null ? itemAnterior.getMonto() : null,
                            itemActual != null ? itemActual.getMonto() : null,
                            "ACTUALIZACION"
                    ))
            );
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
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHonorarioMedicoItem item = findEmHonorario(anterior, itemId);
            habitacionService.eliminarHonorarioItem(id, itemId);
            auditTrailService.registrarEliminacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ELIMINAR_HONORARIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(anterior),
                    "Se eliminó un honorario médico en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "honorarioEliminado",
                            "Honorario eliminado",
                            AuditoriaHelper.describeCmHonorario(item),
                            null,
                            "ELIMINACION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    // =========================
    // INSUMOS
    // =========================
    @PostMapping("/{id}/insumos/agregar")
    public String agregarInsumos(
            @PathVariable Long id,
            @RequestParam(value = "insumoIds", required = false) List<Long> insumoIds,
            @RequestParam(value = "idempotencyKey", required = false) String idempotencyKey,
            @RequestParam(value = "confirmarDuplicado", defaultValue = "false") boolean confirmarDuplicado,
            HttpSession session,
            RedirectAttributes ra
    ) {
        if (!ensureIngresoCompleto(id, ra)) {
            return redirectDetalle(id, "insumos");
        }

        try {
            if (insumoIds == null || insumoIds.isEmpty()) {
                ra.addFlashAttribute("error", "Selecciona uno o más insumos antes de agregar.");
                return redirectDetalle(id, "insumos");
            }

            String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
            if (isDuplicateSubmission(session, id, "insumos", normalizedKey)) {
                return redirectDetalle(id, "insumos");
            }

            CmHabitacion actual = habitacionService.getOrThrow(id);
            List<String> duplicados = findExistingInsumoNames(actual, insumoIds);
            if (!confirmarDuplicado && !duplicados.isEmpty()) {
                ra.addFlashAttribute("showDuplicateItemModal", true);
                ra.addFlashAttribute("duplicateItemTitle", "Este insumo ya esta en la cuenta");
                ra.addFlashAttribute("duplicateItemMessage", "Si continuas, se sumara cantidad sobre el item existente: " + String.join(" | ", duplicados));
                ra.addFlashAttribute("duplicateItemAction", "/cirugia-menor/" + id + "/insumos/agregar");
                ra.addFlashAttribute("duplicateItemSection", "#insumos");
                ra.addFlashAttribute("duplicateItemIdempotencyKey", normalizedKey);
                ra.addFlashAttribute("duplicateItemInsumoIds", insumoIds);
                return redirectDetalle(id, "insumos");
            }

            List<String> agregados = new ArrayList<>();
            List<String> incrementados = new ArrayList<>();
            for (Long insumoId : insumoIds) {
                if (insumoId == null) continue;

                Insumo insumo = insumoRepository.findById(insumoId)
                        .orElseThrow(() -> new RuntimeException("Insumo no encontrado."));
                agregados.add(safe(insumo.getTitulo()));
                if (findExistingInsumoCargo(habitacionService.getOrThrow(id), safe(insumo.getTitulo()), safe(insumo.getDescripcion()), nz(insumo.getCosto())) != null) {
                    incrementados.add(safe(insumo.getTitulo()));
                }

                habitacionService.agregarCargoExtraInsumo(
                        id,
                        insumo.getId(),
                        safe(insumo.getTitulo()),
                        safe(insumo.getDescripcion()),
                        nz(insumo.getCosto()),
                        1
                );
            }

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AGREGAR_INSUMO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(habitacionService.getOrThrow(id)),
                    "Se agregaron insumos en Cirugía Menor.",
                    buildInsumoAuditCambios(agregados, incrementados)
            );
            rememberSubmission(session, id, "insumos", normalizedKey);

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }

        return redirectDetalle(id, "insumos");
    }

    @PostMapping("/{id}/hospitalizacion-insumos/{itemId}/eliminar")
    public String eliminarInsumo(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(value = "cantidadAEliminar", required = false) Integer cantidadAEliminar,
            @RequestParam(value = "eliminarTodo", defaultValue = "false") boolean eliminarTodo,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra item = findEmCargoExtra(anterior, itemId);
            int actual = item != null && item.getCantidad() != null ? item.getCantidad() : 0;
            boolean eliminacionParcial = !eliminarTodo && cantidadAEliminar != null && cantidadAEliminar > 0 && cantidadAEliminar < actual;
            if (eliminacionParcial) {
                habitacionService.eliminarCargoExtra(id, itemId, cantidadAEliminar);
                CmHabitacion actualHabitacion = copyHabitacionEm(habitacionService.getOrThrow(id));
                CmHabitacion.CargoExtra itemActual = findEmCargoExtra(actualHabitacion, itemId);
                auditTrailService.registrarCambio(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "REDUCIR_CANTIDAD_INSUMO",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(actualHabitacion),
                        "Se redujo la cantidad de un insumo en Cirugía Menor.",
                        List.of(auditTrailService.cambioSimple(
                                "cantidadInsumo",
                                "Cantidad insumo",
                                item != null ? item.getCantidad() : null,
                                itemActual != null ? itemActual.getCantidad() : null,
                                "DISMINUCION"
                        ))
                );
            } else {
                habitacionService.eliminarCargoExtra(id, itemId);
                auditTrailService.registrarEliminacion(
                        "CIRUGIA_MENOR",
                        "HABITACIONES",
                        "ELIMINAR_INSUMO",
                        "CM_HABITACION",
                        id,
                        AuditoriaHelper.labelCmHabitacion(anterior),
                        "Se eliminó un insumo en Cirugía Menor.",
                        List.of(auditTrailService.cambioSimple(
                                "insumoEliminado",
                                "Insumo eliminado",
                                AuditoriaHelper.describeCmCargo(item),
                                null,
                                "ELIMINACION"
                        ))
                );
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "insumos");
    }

    @PostMapping("/{id}/hospitalizacion-insumos/{itemId}/cantidad")
    public String ajustarCantidadInsumo(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(value = "cantidad", required = false) Integer cantidad,
            @RequestParam(value = "delta", required = false) Integer delta,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anteriorCantidad = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra itemAnterior = findEmCargoExtra(anteriorCantidad, itemId);
            if (itemAnterior == null) {
                ra.addFlashAttribute("error", "No se encontro el insumo a actualizar.");
                return redirectDetalle(id, "insumos");
            }

            int cambio;
            if (cantidad != null) {
                if (cantidad < 1) {
                    ra.addFlashAttribute("error", "La cantidad del insumo debe ser mayor o igual a 1.");
                    return redirectDetalle(id, "insumos");
                }
                int actual = itemAnterior.getCantidad() != null ? itemAnterior.getCantidad() : 0;
                cambio = cantidad - actual;
            } else {
                cambio = delta == null ? 0 : delta;
            }

            if (cambio == 0) {
                return redirectDetalle(id, "insumos");
            }
            habitacionService.ajustarCantidadCargoExtra(id, itemId, cambio);
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra itemActual = findEmCargoExtra(actual, itemId);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_INSUMO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se ajusto la cantidad de un insumo en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "cantidadInsumo",
                            "Cantidad insumo",
                            itemAnterior != null ? itemAnterior.getCantidad() : null,
                            itemActual != null ? itemActual.getCantidad() : null,
                            cambio > 0 ? "INCREMENTO" : "DISMINUCION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "insumos");
    }
    // =========================
    // LABORATORIOS
    // =========================
    @PostMapping("/{id}/laboratorios/agregar")
    public String agregarLaboratorios(
            @PathVariable Long id,
            @RequestParam(value = "laboratorioIds", required = false) List<Long> laboratorioIds,
            RedirectAttributes ra
    ) {
        if (!ensureIngresoCompleto(id, ra)) {
            return redirectDetalle(id, "laboratorios");
        }

        try {
            if (laboratorioIds == null || laboratorioIds.isEmpty()) {
                ra.addFlashAttribute("error", "Selecciona uno o más laboratorios antes de agregar.");
                return redirectDetalle(id, "laboratorios");
            }

            List<String> agregados = new ArrayList<>();
            for (Long laboratorioId : laboratorioIds) {
                if (laboratorioId == null) continue;

                Laboratorio lab = laboratorioRepository.findById(laboratorioId)
                        .orElseThrow(() -> new RuntimeException("Laboratorio no encontrado."));
                agregados.add(safe(lab.getNombre()));

                habitacionService.agregarCargoExtraLaboratorio(
                        id,
                        lab.getId(),
                        safe(lab.getNombre()),
                        safe(lab.getDescripcion()),
                        nz(lab.getPrecioVenta()),
                        1
                );
            }

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AGREGAR_LABORATORIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(habitacionService.getOrThrow(id)),
                    "Se agregaron laboratorios en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "laboratoriosAgregados",
                            "Laboratorios agregados",
                            null,
                            String.join(" | ", agregados),
                            "ADICION"
                    ))
            );

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }

        return redirectDetalle(id, "laboratorios");
    }

    @PostMapping("/{id}/laboratorios/{itemId}/eliminar")
    public String eliminarLaboratorio(
            @PathVariable Long id,
            @PathVariable Long itemId,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra item = findEmCargoExtra(anterior, itemId);
            habitacionService.eliminarCargoExtra(id, itemId);
            auditTrailService.registrarEliminacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ELIMINAR_LABORATORIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(anterior),
                    "Se eliminó un laboratorio en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "laboratorioEliminado",
                            "Laboratorio eliminado",
                            AuditoriaHelper.describeCmCargo(item),
                            null,
                            "ELIMINACION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "laboratorios");
    }

    @PostMapping("/{id}/laboratorios/{itemId}/cantidad")
    public String ajustarCantidadLaboratorio(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @RequestParam(value = "cantidad", required = false) Integer cantidad,
            @RequestParam(value = "delta", required = false) Integer delta,
            RedirectAttributes ra
    ) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra itemAnterior = findEmCargoExtra(anterior, itemId);
            if (itemAnterior == null) {
                ra.addFlashAttribute("error", "No se encontro el laboratorio a actualizar.");
                return redirectDetalle(id, "laboratorios");
            }

            int cambio;
            if (cantidad != null) {
                if (cantidad < 1) {
                    ra.addFlashAttribute("error", "La cantidad del laboratorio debe ser mayor o igual a 1.");
                    return redirectDetalle(id, "laboratorios");
                }
                int actual = itemAnterior.getCantidad() != null ? itemAnterior.getCantidad() : 0;
                cambio = cantidad - actual;
            } else {
                cambio = delta == null ? 0 : delta;
            }

            if (cambio == 0) {
                return redirectDetalle(id, "laboratorios");
            }

            habitacionService.ajustarCantidadCargoExtra(id, itemId, cambio);
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            CmHabitacion.CargoExtra itemActual = findEmCargoExtra(actual, itemId);
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_LABORATORIO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se ajusto la cantidad de un laboratorio en Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "cantidadLaboratorio",
                            "Cantidad laboratorio",
                            itemAnterior.getCantidad(),
                            itemActual != null ? itemActual.getCantidad() : null,
                            cambio > 0 ? "INCREMENTO" : "DISMINUCION"
                    ))
            );
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "laboratorios");
    }

    // =========================
    // PAGOS PARCIALES
    // =========================
    @PostMapping("/{id}/pagos/parcial")
    public String registrarPagoParcial(
            @PathVariable Long id,
            @RequestParam(value = "monto", required = false) BigDecimal monto,
            HttpSession session,
            RedirectAttributes ra
    ) {
        BigDecimal m = nz(monto);
        if (m.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("error", "El monto del pago debe ser mayor a 0.");
            return redirectDetalle(id, "finalizar");
        }

        habitacionService.getOrThrow(id);

        List<PagoParcial> pagos = getPagosFromSession(session, id);

        PagoParcial p = new PagoParcial();
        p.id = UUID.randomUUID().toString();
        p.monto = m;
        p.fechaEpoch = System.currentTimeMillis();

        pagos.add(p);
        session.setAttribute(pagosSessionKey(id), pagos);

        auditTrailService.registrarCambio(
                "CIRUGIA_MENOR",
                "HABITACIONES",
                "REGISTRAR_PAGO_PARCIAL",
                "CM_HABITACION",
                id,
                AuditoriaHelper.labelCmHabitacion(habitacionService.getOrThrow(id)),
                "Se registró un pago parcial en Cirugía Menor.",
                List.of(auditTrailService.cambioSimple(
                        "pagoParcial",
                        "Pago parcial",
                        null,
                        "Q. " + AuditoriaHelper.money(m),
                        "ADICION"
                ))
        );

        ra.addFlashAttribute("success", "Pago parcial registrado: Q. " + m);
        return redirectDetalle(id, "finalizar");
    }

    @PostMapping("/{id}/pagos/parcial/{pagoId}/eliminar")
    public String eliminarPagoParcial(
            @PathVariable Long id,
            @PathVariable String pagoId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        habitacionService.getOrThrow(id);

        List<PagoParcial> pagos = getPagosFromSession(session, id);
        PagoParcial eliminado = pagos.stream()
                .filter(x -> x != null && safeEquals(x.id, pagoId))
                .findFirst()
                .orElse(null);
        pagos.removeIf(x -> x != null && safeEquals(x.id, pagoId));
        session.setAttribute(pagosSessionKey(id), pagos);

        auditTrailService.registrarEliminacion(
                "CIRUGIA_MENOR",
                "HABITACIONES",
                "ELIMINAR_PAGO_PARCIAL",
                "CM_HABITACION",
                id,
                AuditoriaHelper.labelCmHabitacion(habitacionService.getOrThrow(id)),
                "Se eliminó un pago parcial en Cirugía Menor.",
                List.of(auditTrailService.cambioSimple(
                        "pagoParcialEliminado",
                        "Pago parcial eliminado",
                        eliminado != null ? ("Q. " + AuditoriaHelper.money(eliminado.monto)) : null,
                        null,
                        "ELIMINACION"
                ))
        );

        ra.addFlashAttribute("success", "Pago eliminado.");
        return redirectDetalle(id, "finalizar");
    }

    // =========================
    // FINALIZAR
    // =========================
    @PostMapping("/{id}/finalizar")
    public String finalizar(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!ensureEgresoCompleto(id, ra)) {
            return redirectDetalle(id, "finalizar");
        }

        try {
            CmHabitacion h = habitacionService.getOrThrow(id);

            ResumenCuenta resumen = buildResumen(h, session);
            resumen.tipoCierre = "FINALIZAR";
            resumen.resumenUuid = UUID.randomUUID().toString();
            session.setAttribute(resumenSessionKey(id), resumen);

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "GENERAR_CIERRE",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(h),
                    "Se generó el resumen previo al cierre de Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "totalCierre",
                            "Total de cierre",
                            null,
                            "Q. " + AuditoriaHelper.money(resumen.totalIntervencion),
                            "RESUMEN"
                    ))
            );

            ra.addFlashAttribute("success", "Resumen generado. Falta realizar el cobro para finalizar la cuenta.");
            return "redirect:/cirugia-menor/" + id + "/resumen";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

    // =========================
    // CREDITO
    // =========================
    @PostMapping("/{id}/credito")
    public String credito(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        try {
            CmHabitacion h = habitacionService.getOrThrow(id);

            ResumenCuenta resumen = buildResumen(h, session);
            resumen.tipoCierre = "CREDITO";
            resumen.resumenUuid = UUID.randomUUID().toString();
            session.setAttribute(resumenSessionKey(id), resumen);

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ENVIAR_A_CREDITO",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(h),
                    "Se generó el resumen para enviar la cuenta de Cirugía Menor a crédito.",
                    List.of(auditTrailService.cambioSimple(
                            "totalCredito",
                            "Total a crédito",
                            null,
                            "Q. " + AuditoriaHelper.money(resumen.totalIntervencion),
                            "CREDITO"
                    ))
            );

            ra.addFlashAttribute("success", "Resumen generado. Falta realizar el cobro para enviar la cuenta a crédito.");
            return "redirect:/cirugia-menor/" + id + "/resumen";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

    @PostMapping("/{id}/cobrar")
    @Transactional(rollbackFor = Exception.class)
    public String cobrarCierreCirugiaMenor(
            @PathVariable Long id,
            @RequestParam("metodoPago") MetodoPagoHospitalario metodoPago,
            @RequestParam(value = "numeroTransaccion", required = false) String numeroTransaccion,
            @RequestParam(value = "cuentaBancariaId", required = false) Long cuentaBancariaId,
            @RequestParam(value = "pagosMixtosJson", required = false) String pagosMixtosJson,
            @RequestParam(value = "voucher", required = false) MultipartFile voucher,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CmHabitacion snapshot = null;
        try {
            CmHabitacion h = habitacionService.getOrThrow(id);
            snapshot = copyHabitacionEm(h);

            Object obj = session.getAttribute(resumenSessionKey(id));
            if (!(obj instanceof ResumenCuenta resumen)) {
                ra.addFlashAttribute("error", "No se encontro un resumen pendiente de cobro.");
                return "redirect:/cirugia-menor/" + id + "/resumen";
            }

            if (trimOrNull(resumen.resumenUuid) == null) {
                resumen.resumenUuid = UUID.randomUUID().toString();
            }

            Usuario usuario = getUsuarioActual();
            if (usuario == null || usuario.getClinica() == null) {
                throw new IllegalStateException("No se pudo identificar la clinica del usuario actual.");
            }

            List<PagoSplitHospitalario> pagosAplicados = resolvePagosHospitalarios(
                    metodoPago,
                    numeroTransaccion,
                    cuentaBancariaId,
                    pagosMixtosJson,
                    voucher,
                    usuario.getClinica().getId(),
                    nz(resumen.totalIntervencion)
            );

            persistResumenHistoricoCirugiaMenor(h, resumen, resumen.resumenUuid);
            guardarCobroCuentaCirugiaMenor(
                    h,
                    resumen,
                    usuario,
                    pagosAplicados
            );

            habitacionService.registrarMovimientosCierre(id, movimientoCuentaService);

            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "COBRAR_CUENTA",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(h),
                    "Se registró el cobro y cierre operativo de la cuenta de Cirugía Menor.",
                    construirCambiosCobroCirugiaMenor(resumen, metodoPago, numeroTransaccion, pagosAplicados)
            );

            if ("CREDITO".equalsIgnoreCase(resumen.tipoCierre)) {
                habitacionService.enviarACredito(id);
            } else {
                habitacionService.finalizarCuenta(id);
            }

            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));

            ra.addFlashAttribute("success", "Cobro registrado correctamente.");
            return "redirect:/cirugia-menor";

        } catch (Exception ex) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            habitacionService.restaurarEnMemoriaTrasRollback(snapshot);
            auditTrailService.registrarError(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "COBRAR_CUENTA",
                    "CM_HABITACION",
                    id,
                    "Cirugía Menor #" + id,
                    "Falló el cobro de Cirugía Menor: " + safe(ex.getMessage()),
                    null
            );
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cirugia-menor/" + id + "/resumen";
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

        CmHabitacion h = habitacionService.getOrThrow(id);
        ResumenCuenta resumen = buildResumen(h, session);
        resumen.tipoCierre = (h.getEstado() == CmHabitacion.Estado.CREDITO_POR_CERRAR) ? "CREDITO" : "RESUMEN";

        model.addAttribute("resumen", resumen);
        model.addAttribute("id", id);
        return VIEWS_BASE + "/resumen";
    }

    @GetMapping("/{id}/resumen/parcial/pdf")
    public String resumenParcialPdf(@PathVariable Long id, HttpSession session, Model model) {
        CmHabitacion h = habitacionService.getOrThrow(id);
        ResumenCuenta resumen = buildResumen(h, session);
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

        CmHabitacion h = habitacionService.getOrThrow(id);
        ResumenCuenta resumen = buildResumen(h, session);
        resumen.tipoCierre = (h.getEstado() == CmHabitacion.Estado.CREDITO_POR_CERRAR) ? "CREDITO" : "RESUMEN";

        model.addAttribute("resumen", resumen);
        return VIEWS_BASE + "/resumen-pdf";
    }

    // =========================
    // ELIMINAR
    // =========================
    @PostMapping("/{id}/eliminar")
    public String eliminarHabitacion(@PathVariable Long id,
                                     @RequestParam(name = "forzar", defaultValue = "false") boolean forzar,
                                     RedirectAttributes ra,
                                     HttpSession session) {
        if (!usuarioActualEsAdmin()) {
            ra.addFlashAttribute("error", "No es posible realizar esta acción sin Administrador.");
            return "redirect:/cirugia-menor/" + id;
        }

        try {
            if (forzar) {
                habitacionService.limpiarSinDevolverStock(id);
            } else {
                habitacionService.limpiarDespuesDeEncamamiento(id);
            }
            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));
            if (forzar) {
                ra.addFlashAttribute("success", "Habitación limpiada en modo forzado. No se devolvió stock al inventario.");
            } else {
                ra.addFlashAttribute("success", "Habitación limpiada. La cuenta se descartó y el stock regresó al inventario.");
            }
        } catch (Exception ex) {
            if (!forzar) {
                ra.addFlashAttribute("error", ex.getMessage());
                ra.addFlashAttribute("forceCleanupDisponible", true);
                ra.addFlashAttribute("forceCleanupHabitacionId", id);
                ra.addFlashAttribute("forceCleanupMensaje", "No fue posible devolver uno o más items al inventario. Puedes forzar la limpieza sin devolver stock.");
            } else {
                ra.addFlashAttribute("error", ex.getMessage());
            }
        }
        return "redirect:/cirugia-menor/" + id;
    }

    @PostMapping("/{id}/eliminar-base")
    public String eliminarHabitacionBase(@PathVariable Long id, RedirectAttributes ra, HttpSession session) {
        if (!usuarioActualEsAdmin()) {
            ra.addFlashAttribute("error", "No es posible realizar esta acción sin Administrador.");
            return "redirect:/cirugia-menor";
        }

        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            habitacionService.eliminarSoloSiDisponible(id);
            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));
            auditTrailService.registrarEliminacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ELIMINAR_HABITACION_BASE",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(anterior),
                    "Se eliminó la habitación del catálogo base de Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple(
                            "nombre",
                            "Habitación",
                            anterior.getNombre(),
                            null,
                            "ELIMINACION"
                    ))
            );
            ra.addFlashAttribute("success", "Habitación eliminada de la lista.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cirugia-menor";
    }

    @PostMapping("/{id}/nota-importante")
    public String guardarNotaImportante(@PathVariable Long id,
                                        @RequestParam(value = "notaImportante", required = false) String notaImportante,
                                        RedirectAttributes ra) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            habitacionService.guardarNotaImportante(id, notaImportante);
            CmHabitacion actual = copyHabitacionEm(habitacionService.getOrThrow(id));
            auditTrailService.registrarCambio(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "GUARDAR_NOTA_IMPORTANTE",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(actual),
                    "Se actualizo la nota importante del espacio de Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple("notaImportante", "Nota importante", anterior.getNotaImportante(), actual.getNotaImportante(), "EDICION"))
            );
            ra.addFlashAttribute("success", "Nota importante actualizada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cirugia-menor";
    }

    @PostMapping("/{id}/nota-importante/eliminar")
    public String eliminarNotaImportante(@PathVariable Long id, RedirectAttributes ra) {
        try {
            CmHabitacion anterior = copyHabitacionEm(habitacionService.getOrThrow(id));
            habitacionService.eliminarNotaImportante(id);
            auditTrailService.registrarEliminacion(
                    "CIRUGIA_MENOR",
                    "HABITACIONES",
                    "ELIMINAR_NOTA_IMPORTANTE",
                    "CM_HABITACION",
                    id,
                    AuditoriaHelper.labelCmHabitacion(anterior),
                    "Se elimino la nota importante del espacio de Cirugía Menor.",
                    List.of(auditTrailService.cambioSimple("notaImportante", "Nota importante", anterior.getNotaImportante(), null, "ELIMINACION"))
            );
            ra.addFlashAttribute("success", "Nota importante eliminada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cirugia-menor";
    }

    // =========================
    // HELPERS
    // =========================
    private CmHabitacion copyHabitacionEm(CmHabitacion source) {
        try {
            return objectMapper.readValue(objectMapper.writeValueAsString(source), CmHabitacion.class);
        } catch (Exception ex) {
            return source;
        }
    }

    private CmHabitacion.CargoExtra findEmCargoExtra(CmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getCargosExtras() == null) {
            return null;
        }
        for (CmHabitacion.CargoExtra item : habitacion.getCargosExtras()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private CmGastoFarmaciaItem findEmFarmaciaItem(CmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return null;
        }
        for (CmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private CmGastoFarmaciaItem findExistingFarmaciaItem(CmHabitacion habitacion, String origen, Long medicamentoId) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null || medicamentoId == null) {
            return null;
        }
        String normalizedOrigen = normalizeFarmaciaOrigen(origen, "ENFERMERIA");
        for (CmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item == null) continue;
            if (!Objects.equals(item.getMedicamentoId(), medicamentoId)) continue;
            if (!Objects.equals(normalizeFarmaciaOrigen(item.getOrigen(), "ENFERMERIA"), normalizedOrigen)) continue;
            return item;
        }
        return null;
    }

    private CmGastoFarmaciaItem findLastEmFarmaciaItem(CmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null || habitacion.getGastosFarmacia().isEmpty()) {
            return null;
        }
        return habitacion.getGastosFarmacia().stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparing(CmGastoFarmaciaItem::getId))
                .orElse(null);
    }

    private CmHonorarioMedicoItem findEmHonorario(CmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getHonorariosMedicos() == null) {
            return null;
        }
        for (CmHonorarioMedicoItem item : habitacion.getHonorariosMedicos()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private CmHonorarioMedicoItem findLastEmHonorario(CmHabitacion habitacion) {
        if (habitacion == null || habitacion.getHonorariosMedicos() == null || habitacion.getHonorariosMedicos().isEmpty()) {
            return null;
        }
        return habitacion.getHonorariosMedicos().stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparing(CmHonorarioMedicoItem::getId))
                .orElse(null);
    }

    private List<com.medident.medident.dto.AuditoriaCambioItem> buildInsumoAuditCambios(List<String> agregados, List<String> incrementados) {
        List<com.medident.medident.dto.AuditoriaCambioItem> cambios = new ArrayList<>();
        if (agregados != null && !agregados.isEmpty()) {
            cambios.add(auditTrailService.cambioSimple("insumosAgregados", "Insumos agregados", null, String.join(" | ", agregados), "ADICION"));
        }
        if (incrementados != null && !incrementados.isEmpty()) {
            cambios.add(auditTrailService.cambioSimple("insumosIncrementados", "Insumos incrementados", null, String.join(" | ", incrementados), "INCREMENTO"));
        }
        return cambios;
    }

    private List<String> findExistingInsumoNames(CmHabitacion habitacion, List<Long> insumoIds) {
        List<String> duplicados = new ArrayList<>();
        if (habitacion == null || insumoIds == null) {
            return duplicados;
        }
        for (Long insumoId : insumoIds) {
            if (insumoId == null) continue;
            Insumo insumo = insumoRepository.findById(insumoId).orElse(null);
            if (insumo == null) continue;
            if (findExistingInsumoCargo(habitacion, safe(insumo.getTitulo()), safe(insumo.getDescripcion()), nz(insumo.getCosto())) != null) {
                duplicados.add(safe(insumo.getTitulo()));
            }
        }
        return duplicados;
    }

    private CmHabitacion.CargoExtra findExistingInsumoCargo(CmHabitacion habitacion, String nombre, String descripcion, BigDecimal precioUnitario) {
        if (habitacion == null || habitacion.getCargosExtras() == null) {
            return null;
        }
        for (CmHabitacion.CargoExtra cargo : habitacion.getCargosExtras()) {
            if (cargo == null || cargo.getTipo() != CmHabitacion.TipoCargoExtra.INSUMO) continue;
            if (!Objects.equals(trimOrNull(cargo.getNombre()), trimOrNull(nombre))) continue;
            if (!Objects.equals(trimOrNull(cargo.getDescripcion()), trimOrNull(descripcion))) continue;
            if (nz(cargo.getPrecioUnitario()).compareTo(nz(precioUnitario)) != 0) continue;
            return cargo;
        }
        return null;
    }

    private String normalizeFarmaciaOrigen(String raw, String defaultValue) {
        String limpio = trimOrNull(raw);
        if (limpio == null) {
            return defaultValue;
        }
        String normalized = limpio.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (normalized) {
            case "INTERNA", "FARMACIA_INTERNA" -> "INTERNA";
            case "ENFERMERIA", "INVENTARIO_ENFERMERIA" -> "ENFERMERIA";
            case "EXTERNA", "FARMACIA_EXTERNA", "PUBLICO" -> "EXTERNA";
            case "SALA_OPERACIONES", "SALA_DE_OPERACIONES", "QUIROFANO" -> "SALA_OPERACIONES";
            default -> defaultValue;
        };
    }

    private String normalizeIdempotencyKey(String raw) {
        String value = trimOrNull(raw);
        return value == null ? null : value;
    }

    private boolean isDuplicateSubmission(HttpSession session, Long roomId, String section, String key) {
        if (session == null || roomId == null || trimOrNull(section) == null || key == null) {
            return false;
        }
        Object raw = session.getAttribute(IDEMPOTENCY_SESSION_KEY_PREFIX + roomId + "_" + section);
        if (!(raw instanceof List<?> keys)) {
            return false;
        }
        return keys.contains(key);
    }

    private void rememberSubmission(HttpSession session, Long roomId, String section, String key) {
        if (session == null || roomId == null || trimOrNull(section) == null || key == null) {
            return;
        }
        String sessionKey = IDEMPOTENCY_SESSION_KEY_PREFIX + roomId + "_" + section;
        Object raw = session.getAttribute(sessionKey);
        List<String> keys = new ArrayList<>();
        if (raw instanceof List<?> stored) {
            for (Object value : stored) {
                if (value instanceof String text) {
                    keys.add(text);
                }
            }
        }
        if (!keys.contains(key)) {
            keys.add(key);
        }
        while (keys.size() > 25) {
            keys.remove(0);
        }
        session.setAttribute(sessionKey, keys);
    }

    private List<com.medident.medident.dto.AuditoriaCambioItem> construirCambiosCobroCirugiaMenor(ResumenCuenta resumen,
                                                                                                 MetodoPagoHospitalario metodoPago,
                                                                                                 String numeroTransaccion,
                                                                                                 List<PagoSplitHospitalario> pagosAplicados) {
        List<com.medident.medident.dto.AuditoriaCambioItem> cambios = new ArrayList<>();
        cambios.add(auditTrailService.cambioSimple("tipoCierre", "Tipo de cierre", null, resumen != null ? resumen.tipoCierre : null, "CIERRE"));
        cambios.add(auditTrailService.cambioSimple("metodoPago", "Metodo de pago", null, metodoPago, "COBRO"));
        cambios.add(auditTrailService.cambioSimple("numeroTransaccion", "Numero de transaccion", null, numeroTransaccion, "COBRO"));
        cambios.add(auditTrailService.cambioSimple("totalIntervencion", "Total cobrado", null, resumen != null ? resumen.totalIntervencion : null, "COBRO"));
        if (pagosAplicados != null && !pagosAplicados.isEmpty()) {
            List<String> pagos = new ArrayList<>();
            for (PagoSplitHospitalario pago : pagosAplicados) {
                if (pago == null) {
                    continue;
                }
                pagos.add(
                        pago.metodoPago
                                + " Q. " + AuditoriaHelper.money(pago.monto)
                                + " TX: " + auditTrailService.enmascararNumeroTransaccion(pago.numeroTransaccion)
                );
            }
            cambios.add(auditTrailService.cambioSimple("pagosAplicados", "Pagos aplicados", null, String.join(" | ", pagos), "COBRO"));
        }
        return cambios;
    }

    private Paciente buscarPacienteDuplicadoCirugiaMenor(
            String nombres,
            String apellidos,
            Integer edad,
            String dpi,
            String telefono,
            String correo
    ) {
        Usuario usuario = getUsuarioActual();
        Long clinicaId = (usuario != null && usuario.getClinica() != null) ? usuario.getClinica().getId() : null;
        List<Paciente> candidatos = (clinicaId != null)
                ? pacienteRepository.findByClinica_IdOrderByIdAsc(clinicaId)
                : pacienteRepository.findAll();

        String dpiNorm = trimOrNull(dpi);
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

        String nombreNorm = normalizarTextoComparacion(joinNombre(nombres, apellidos));
        String correoNorm = normalizarTextoComparacion(correo);
        String telefonoNorm = normalizarTelefono(telefono);

        if (nombreNorm == null) {
            return null;
        }

        for (Paciente p : candidatos) {
            if (p == null) continue;

            String nombrePaciente = normalizarTextoComparacion(joinNombre(p.getNombres(), p.getApellidos()));
            if (nombrePaciente == null || !nombrePaciente.equals(nombreNorm)) {
                continue;
            }

            if (edad != null && edad >= 0) {
                Integer edadPaciente = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
                if (edadPaciente != null && edadPaciente.equals(edad)) {
                    return p;
                }
            }

            String correoPaciente = normalizarTextoComparacion(p.getEmail());
            if (correoNorm != null && correoPaciente != null && correoNorm.equals(correoPaciente)) {
                return p;
            }

            String telefonoPaciente = normalizarTelefono(p.getTelefono());
            if (telefonoNorm != null && telefonoPaciente != null && telefonoNorm.equals(telefonoPaciente)) {
                return p;
            }
        }

        return null;
    }

    private String buildMensajeDuplicadoCirugiaMenor(Paciente paciente) {
        String nombre = joinNombre(
                trimOrNull(paciente.getNombres()),
                trimOrNull(paciente.getApellidos())
        );

        String dpi = trimOrNull(paciente.getDpi());

        if (dpi != null) {
            return "Ya existe un paciente registrado con este DPI (" + dpi + "). Cambia a \"Paciente registrado\" y selecciónalo.";
        }

        return "Ya existe un paciente muy similar en módulo Pacientes"
                + (nombre != null ? ": " + nombre : "")
                + ". Cambia a \"Paciente registrado\" y selecciónalo para evitar duplicados.";
    }

    private Paciente crearPacienteDesdeCirugiaMenor(
            String nombres,
            String apellidos,
            Integer edad,
            String dpi,
            String telefono,
            String correo
    ) {
        Paciente nuevo = new Paciente();
        nuevo.setNombres(trimOrNull(nombres));
        nuevo.setApellidos(trimOrNull(apellidos));
        nuevo.setDpi(trimOrNull(dpi));
        nuevo.setTelefono(trimOrNull(telefono));
        nuevo.setEmail(trimOrNull(correo));

        if (edad != null && edad >= 0) {
            nuevo.setEdad(edad);
        }

        Usuario u = getUsuarioActual();
        if (u != null && u.getClinica() != null) {
            try {
                nuevo.setClinica(u.getClinica());
            } catch (Exception ignored) {
            }
        }

        try {
            return pacienteRepository.save(nuevo);
        } catch (org.springframework.dao.DataIntegrityViolationException dup) {
            Paciente existente = buscarPacienteDuplicadoCirugiaMenor(
                    nombres,
                    apellidos,
                    (edad != null && edad >= 0) ? edad : null,
                    dpi,
                    telefono,
                    correo
            );
            if (existente != null) {
                return existente;
            }
            throw dup;
        }
    }

    private Integer edadComparableParaDuplicado(Integer edadAnios, Integer edadMeses) {
        if (edadAnios != null && edadAnios >= 0) {
            return edadAnios;
        }
        if (edadMeses != null && edadMeses >= 0) {
            return 0;
        }
        return null;
    }

    private String normalizarTextoComparacion(String valor) {
        String limpio = trimOrNull(valor);
        if (limpio == null) {
            return null;
        }

        String normalizado = java.text.Normalizer.normalize(limpio, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();

        return normalizado.isBlank() ? null : normalizado;
    }

    private HonorarioDoctorMatchResponse buildHonorarioDoctorMatchResponse(HonorarioDoctorMatcherService.MatchResult result) {
        HonorarioDoctorMatchResponse response = new HonorarioDoctorMatchResponse();
        HonorarioDoctorMatcherService.MatchType type =
                (result == null || result.type() == null) ? HonorarioDoctorMatcherService.MatchType.NONE : result.type();
        response.tipo = type.name();

        if (result != null && result.doctor() != null) {
            response.doctor = toDoctorLite(result.doctor());
        }
        if (result != null && result.coincidencias() != null) {
            for (HonorarioDoctorMatcherService.DoctorMatch doctor : result.coincidencias()) {
                DoctorLite dto = toDoctorLite(doctor);
                if (dto != null) {
                    response.coincidencias.add(dto);
                }
            }
        }
        return response;
    }

    private DoctorLite toDoctorLite(HonorarioDoctorMatcherService.DoctorMatch doctor) {
        if (doctor == null || doctor.id() == null) return null;
        DoctorLite dto = new DoctorLite();
        dto.id = doctor.id();
        dto.nombre = trimOrNull(doctor.nombre());
        dto.rol = trimOrNull(doctor.especialidad());
        return dto;
    }

    private String normalizarTelefono(String valor) {
        String limpio = trimOrNull(valor);
        if (limpio == null) {
            return null;
        }

        String soloDigitos = limpio.replaceAll("\\D+", "");
        return soloDigitos.isBlank() ? null : soloDigitos;
    }

    private Long resolverPacienteIdPorDatosHabitacion(
            String pacienteDpi,
            String pacienteNombre,
            String pacienteCorreo,
            String pacienteTelefono
    ) {
        String dpiNormalizado = trimOrNull(pacienteDpi);
        String nombreNormalizado = normalizarTextoComparacion(pacienteNombre);
        String correoNormalizado = normalizarTextoComparacion(pacienteCorreo);
        String telefonoNormalizado = normalizarTelefono(pacienteTelefono);

        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual != null && usuarioActual.getClinica() != null)
                ? usuarioActual.getClinica().getId()
                : null;

        List<Paciente> candidatos = (clinicaId != null)
                ? pacienteRepository.findByClinica_IdOrderByIdAsc(clinicaId)
                : pacienteRepository.findAll();

        if (dpiNormalizado != null) {
            if (clinicaId != null) {
                Optional<Paciente> paciente = pacienteRepository.findByDpiAndClinica_Id(dpiNormalizado, clinicaId);
                if (paciente.isPresent()) {
                    return paciente.get().getId();
                }
            } else {
                Optional<Paciente> paciente = pacienteRepository.findByDpi(dpiNormalizado);
                if (paciente.isPresent()) {
                    return paciente.get().getId();
                }
            }

            String dpiSoloDigitos = normalizarTelefono(dpiNormalizado);
            if (dpiSoloDigitos != null) {
                for (Paciente p : candidatos) {
                    if (p == null || p.getId() == null) continue;
                    String dpiPaciente = normalizarTelefono(p.getDpi());
                    if (dpiPaciente != null && dpiPaciente.equals(dpiSoloDigitos)) {
                        return p.getId();
                    }
                }
            }
        }

        List<Paciente> coincidenciasPorNombre = new ArrayList<>();
        List<Paciente> coincidenciasPorCorreo = new ArrayList<>();
        List<Paciente> coincidenciasPorTelefono = new ArrayList<>();

        for (Paciente p : candidatos) {
            if (p == null || p.getId() == null) continue;

            String nombreActual = normalizarTextoComparacion(joinNombre(p.getNombres(), p.getApellidos()));
            String correoActual = normalizarTextoComparacion(p.getEmail());
            String telefonoActual = normalizarTelefono(p.getTelefono());

            if (nombreNormalizado != null && nombreNormalizado.equals(nombreActual)) {
                if (correoNormalizado != null && correoNormalizado.equals(correoActual)) {
                    return p.getId();
                }
                if (telefonoNormalizado != null && telefonoNormalizado.equals(telefonoActual)) {
                    return p.getId();
                }
                coincidenciasPorNombre.add(p);
            }

            if (nombreNormalizado == null && correoNormalizado != null && correoNormalizado.equals(correoActual)) {
                coincidenciasPorCorreo.add(p);
            }
            if (nombreNormalizado == null && telefonoNormalizado != null && telefonoNormalizado.equals(telefonoActual)) {
                coincidenciasPorTelefono.add(p);
            }
        }

        if (coincidenciasPorNombre.size() == 1) {
            return coincidenciasPorNombre.get(0).getId();
        }
        if (coincidenciasPorCorreo.size() == 1) {
            return coincidenciasPorCorreo.get(0).getId();
        }
        if (coincidenciasPorTelefono.size() == 1) {
            return coincidenciasPorTelefono.get(0).getId();
        }

        return null;
    }

    private Optional<Paciente> buscarPacientePorDpiEnClinica(String dpi) {
        String dpiNormalizado = trimOrNull(dpi);
        if (dpiNormalizado == null) {
            return Optional.empty();
        }

        Usuario usuarioActual = getUsuarioActual();
        Long clinicaId = (usuarioActual != null && usuarioActual.getClinica() != null)
                ? usuarioActual.getClinica().getId()
                : null;

        if (clinicaId != null) {
            return pacienteRepository.findByDpiAndClinica_Id(dpiNormalizado, clinicaId);
        }
        return pacienteRepository.findByDpi(dpiNormalizado);
    }

    private LocalDateTime parseDateTimeOrNull(String value) {
        String v = trimOrNull(value);
        if (v == null) return null;
        try {
            return LocalDateTime.parse(v);
        } catch (Exception ex) {
            return null;
        }
    }

    private ResumenCuenta buildResumen(CmHabitacion habitacion, HttpSession session) {
        ResumenCuenta resumen = new ResumenCuenta();
        resumen.resumenUuid = null;
        Long hid = (habitacion == null ? null : habitacion.getId());

        resumen.habitacionId = hid;
        resumen.habitacionNombre = (habitacion == null ? null : habitacion.getNombre());
        resumen.estadoAntes = (habitacion == null || habitacion.getEstado() == null)
                ? ""
                : String.valueOf(habitacion.getEstado());

        resumen.pacienteNombre = (habitacion == null ? null : habitacion.getPacienteNombre());
        resumen.pacienteEdad = (habitacion == null ? null : habitacion.getPacienteEdad());
        resumen.pacienteDpi = (habitacion == null ? null : habitacion.getPacienteDpi());
        resumen.pacienteTelefono = (habitacion == null ? null : habitacion.getPacienteTelefono());
        resumen.pacienteCorreo = (habitacion == null ? null : habitacion.getPacienteCorreo());
        resumen.fechaHoraIngreso = (habitacion == null ? null : habitacion.getFechaHoraIngreso());
        resumen.fechaHoraEgreso = (habitacion == null ? null : habitacion.getFechaHoraEgreso());

        resumen.diagnostico = (habitacion == null ? null : safe(habitacion.getDiagnostico()));
        resumen.tituloProcedimiento = resumen.diagnostico;
        resumen.planTratamiento = (habitacion == null ? null : safe(habitacion.getPlanTratamiento()));

        resumen.gastosFarmacia = (habitacion != null && habitacion.getGastosFarmacia() != null)
                ? habitacion.getGastosFarmacia()
                : new ArrayList<>();

        resumen.farmacia = new ArrayList<>();
        BigDecimal totalFarmacia = BigDecimal.ZERO;
        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;

        for (CmGastoFarmaciaItem it : resumen.gastosFarmacia) {
            if (it == null) continue;

            BigDecimal pu = nz(it.getPrecioUnitario());
            int cant = (it.getCantidad() == null || it.getCantidad() <= 0) ? 0 : it.getCantidad();
            if (cant <= 0) continue;

            ResumenFarmaciaItem dto = new ResumenFarmaciaItem();
            dto.medicamentoId = it.getMedicamentoId();
            dto.nombre = it.getNombre();
            dto.presentacion = it.getPresentacion();
            dto.origen = it.getOrigen();
            dto.precioUnitario = pu;
            dto.cantidad = cant;
            dto.subtotal = pu.multiply(BigDecimal.valueOf(cant));

            totalFarmacia = totalFarmacia.add(dto.subtotal);
            if (isFarmaciaPublicoOrigen(dto.origen)) {
                totalFarmaciaPublico = totalFarmaciaPublico.add(dto.subtotal);
            } else {
                totalFarmaciaGlobal = totalFarmaciaGlobal.add(dto.subtotal);
            }
            resumen.farmacia.add(dto);
        }

        resumen.totalFarmacia = totalFarmacia;
        resumen.totalFarmaciaGlobal = totalFarmaciaGlobal;
        resumen.totalFarmaciaPublico = totalFarmaciaPublico;
        resumen.medicamentos = resumen.farmacia;
        resumen.totalMedicamentos = resumen.totalFarmacia;

        resumen.insumosAgregados = new ArrayList<>();
        resumen.insumos = new ArrayList<>();
        resumen.laboratorios = new ArrayList<>();

        BigDecimal totalInsumosCalc = BigDecimal.ZERO;
        BigDecimal totalLaboratoriosCalc = BigDecimal.ZERO;

        for (CmHabitacion.CargoExtra cargo : safeCargoList(habitacion == null ? null : habitacion.getCargosExtras())) {
            resumen.insumosAgregados.add(toInsumoAgregado(cargo));

            ResumenInsumoItem dto = new ResumenInsumoItem();
            dto.nombre = cargoNombre(cargo);
            dto.presentacion = cargoPresentacion(cargo);
            dto.descripcion = cargoPresentacion(cargo);
            dto.precio = cargoPrecio(cargo);
            dto.costoUnitario = cargoPrecio(cargo);
            dto.cantidad = cargoCantidad(cargo);
            dto.subtotal = dto.precio.multiply(BigDecimal.valueOf(dto.cantidad));

            if (cargoTipoEs(cargo, "LABORATORIO")) {
                totalLaboratoriosCalc = totalLaboratoriosCalc.add(dto.subtotal);
                resumen.laboratorios.add(dto);
            } else {
                totalInsumosCalc = totalInsumosCalc.add(dto.subtotal);
                resumen.insumos.add(dto);
            }
        }

        resumen.totalInsumos = totalInsumosCalc;
        resumen.totalLaboratorios = totalLaboratoriosCalc;

        resumen.honorariosMedicos = (habitacion != null && habitacion.getHonorariosMedicos() != null)
                ? habitacion.getHonorariosMedicos()
                : new ArrayList<>();

        resumen.honorarios = new ArrayList<>();
        BigDecimal totalHonorarios = BigDecimal.ZERO;

        for (CmHonorarioMedicoItem h : resumen.honorariosMedicos) {
            if (h == null) continue;

            BigDecimal monto = nz(h.getMonto());

            ResumenHonorarioItem dto = new ResumenHonorarioItem();
            dto.doctorId = h.getDoctorId();
            dto.doctorNombre = h.getDoctorNombre();
            dto.cargo = h.getCargo();
            dto.origen = h.getOrigen();
            dto.monto = monto;

            totalHonorarios = totalHonorarios.add(monto);
            resumen.honorarios.add(dto);
        }

        resumen.totalHonorarios = totalHonorarios;
        resumen.totalHonorariosMedicos = totalHonorarios;

        resumen.totalIntervencion = resumen.totalMedicamentos
                .add(resumen.totalInsumos)
                .add(resumen.totalLaboratorios)
                .add(resumen.totalHonorarios);

        resumen.totalCuenta = resumen.totalIntervencion;

        resumen.totalFarmaciaFmt = fmt(resumen.totalFarmacia);
        resumen.totalFarmaciaGlobalFmt = fmt(resumen.totalFarmaciaGlobal);
        resumen.totalFarmaciaPublicoFmt = fmt(resumen.totalFarmaciaPublico);
        resumen.totalMedicamentosFmt = fmt(resumen.totalMedicamentos);
        resumen.totalInsumosFmt = fmt(resumen.totalInsumos);
        resumen.totalLaboratoriosFmt = fmt(resumen.totalLaboratorios);
        resumen.totalHonorariosFmt = fmt(resumen.totalHonorarios);
        resumen.totalIntervencionFmt = fmt(resumen.totalIntervencion);
        resumen.totalCuentaFmt = fmt(resumen.totalCuenta);

        List<PagoParcial> pagos = (hid == null) ? new ArrayList<>() : getPagosFromSession(session, hid);
        resumen.totalPagado = calcTotalPagado(pagos);
        resumen.saldoPendiente = resumen.totalIntervencion.subtract(resumen.totalPagado);
        if (resumen.saldoPendiente.compareTo(BigDecimal.ZERO) < 0) resumen.saldoPendiente = BigDecimal.ZERO;
        resumen.saldoPendienteFmt = fmt(resumen.saldoPendiente);

        return resumen;
    }

    private List<CmHabitacion.CargoExtra> filtrarCargos(List<CmHabitacion.CargoExtra> cargos, String tipo) {
        List<CmHabitacion.CargoExtra> out = new ArrayList<>();
        for (CmHabitacion.CargoExtra cargo : safeCargoList(cargos)) {
            if (cargoTipoEs(cargo, tipo)) {
                out.add(cargo);
            }
        }
        return out;
    }

    private List<CmHabitacion.CargoExtra> safeCargoList(List<CmHabitacion.CargoExtra> cargos) {
        return cargos == null ? new ArrayList<>() : cargos;
    }

    private boolean cargoTipoEs(CmHabitacion.CargoExtra cargo, String tipo) {
        if (cargo == null || tipo == null) return false;
        String current = readEnumNameField(cargo, "tipo");
        return tipo.equalsIgnoreCase(current);
    }

    private String cargoNombre(CmHabitacion.CargoExtra cargo) {
        return firstNonBlank(
                readStringField(cargo, "nombre"),
                readStringField(cargo, "titulo")
        );
    }

    private String cargoPresentacion(CmHabitacion.CargoExtra cargo) {
        return firstNonBlank(
                readStringField(cargo, "presentacion"),
                readStringField(cargo, "descripcion")
        );
    }

    private BigDecimal cargoPrecio(CmHabitacion.CargoExtra cargo) {
        return firstNonNullBigDecimal(
                readBigDecimalField(cargo, "precio"),
                readBigDecimalField(cargo, "precioUnitario"),
                readBigDecimalField(cargo, "costoUnitario"),
                readBigDecimalField(cargo, "costo")
        );
    }

    private int cargoCantidad(CmHabitacion.CargoExtra cargo) {
        Integer cantidad = firstNonNullInt(
                readIntegerField(cargo, "cantidad")
        );
        return cantidad == null ? 0 : cantidad;
    }

    private String cargoId(CmHabitacion.CargoExtra cargo) {
        return firstNonBlank(readStringField(cargo, "id"));
    }

    private Long cargoInsumoId(CmHabitacion.CargoExtra cargo) {
        return firstNonNull(readLongField(cargo, "insumoId"), readLongField(cargo, "itemId"));
    }

    private Long cargoLaboratorioId(CmHabitacion.CargoExtra cargo) {
        return firstNonNull(readLongField(cargo, "laboratorioId"), readLongField(cargo, "itemId"));
    }

    private InsumoAgregado toInsumoAgregado(CmHabitacion.CargoExtra cargo) {
        InsumoAgregado dto = new InsumoAgregado();
        dto.id = cargoId(cargo);
        dto.insumoId = cargoInsumoId(cargo);
        dto.laboratorioId = cargoLaboratorioId(cargo);
        dto.tipo = readEnumNameField(cargo, "tipo");
        dto.titulo = cargoNombre(cargo);
        dto.descripcion = cargoPresentacion(cargo);
        dto.precio = cargoPrecio(cargo);
        dto.cantidad = cargoCantidad(cargo);
        dto.fechaAgregado = cargo.getFechaAgregado();
        return dto;
    }

    private Usuario getUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return usuarioRepository.findByUsername(auth.getName()).orElse(null);
    }

    private boolean usuarioActualEsAdmin() {
        Usuario usuario = getUsuarioActual();
        return usuario != null && usuario.esAdmin();
    }

    private BigDecimal calcularTotalFarmaciaGlobal(CmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item == null || esOrigenFarmaciaPublico(item.getOrigen())) {
                continue;
            }

            BigDecimal precio = nz(item.getPrecioUnitario());
            int cantidad = item.getCantidad() == null ? 0 : item.getCantidad();
            if (cantidad <= 0 || precio.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            total = total.add(precio.multiply(BigDecimal.valueOf(cantidad)));
        }
        return total;
    }

    private BigDecimal calcularTotalFarmaciaPublico(CmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item == null || !esOrigenFarmaciaPublico(item.getOrigen())) {
                continue;
            }

            BigDecimal precio = nz(item.getPrecioUnitario());
            int cantidad = item.getCantidad() == null ? 0 : item.getCantidad();
            if (cantidad <= 0 || precio.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            total = total.add(precio.multiply(BigDecimal.valueOf(cantidad)));
        }
        return total;
    }

    private boolean esOrigenFarmaciaPublico(String origen) {
        return "EXTERNA".equalsIgnoreCase(trimOrNull(origen));
    }

    private static String redirectDetalle(Long id, String anchor) {
        return "redirect:/cirugia-menor/" + id + (anchor == null ? "" : ("#" + anchor));
    }

    private boolean ensureIngresoCompleto(Long id, RedirectAttributes ra) {
        CmHabitacion habitacion = habitacionService.getOrThrow(id);
        if (habitacion != null && habitacion.getFechaHoraIngreso() != null) {
            return true;
        }
        ra.addFlashAttribute("showIngresoRequeridoModal", true);
        return false;
    }

    private boolean ensureEgresoCompleto(Long id, RedirectAttributes ra) {
        CmHabitacion habitacion = habitacionService.getOrThrow(id);
        if (habitacion != null && habitacion.getFechaHoraEgreso() != null) {
            return true;
        }
        ra.addFlashAttribute("showEgresoRequeridoModal", true);
        return false;
    }

    private static String resumenSessionKey(Long id) {
        return RESUMEN_SESSION_KEY_PREFIX + id;
    }

    private static String pagosSessionKey(Long id) {
        return PAGOS_SESSION_KEY_PREFIX + id;
    }

    private static List<PagoParcial> getPagosFromSession(HttpSession session, Long id) {
        Object obj = session.getAttribute(pagosSessionKey(id));
        if (obj instanceof List<?> list) {
            List<PagoParcial> out = new ArrayList<>();
            for (Object x : list) {
                if (x instanceof PagoParcial pp) {
                    out.add(pp);
                    continue;
                }

                PagoParcial p = new PagoParcial();
                p.id = readStringField(x, "id");
                p.monto = nz(readBigDecimalField(x, "monto"));
                Long epoch = readLongField(x, "fechaEpoch");
                p.fechaEpoch = epoch == null ? 0L : epoch;

                if (p.id != null || p.monto.compareTo(BigDecimal.ZERO) > 0) {
                    out.add(p);
                }
            }
            return out;
        }
        return new ArrayList<>();
    }

    private static BigDecimal calcTotalPagado(List<PagoParcial> pagos) {
        BigDecimal total = BigDecimal.ZERO;
        for (PagoParcial p : safeList(pagos)) {
            if (p == null || p.monto == null) continue;
            if (p.monto.compareTo(BigDecimal.ZERO) <= 0) continue;
            total = total.add(p.monto);
        }
        return total;
    }

    private static <T> List<T> safeList(List<T> list) {
        return (list == null) ? new ArrayList<>() : list;
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private static String safe(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private static Integer parseIntegerOrNull(String s) {
        try {
            if (s == null) return null;
            String t = s.trim();
            if (t.isBlank()) return null;
            return Integer.parseInt(t);
        } catch (Exception e) {
            return null;
        }
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String joinNombre(String nombres, String apellidos) {
        String n = trimOrNull(nombres);
        String a = trimOrNull(apellidos);
        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;
        return (n + " " + a).trim();
    }

    private static class NameParts {
        String nombres;
        String apellidos;

        NameParts(String n, String a) {
            this.nombres = n;
            this.apellidos = a;
        }
    }

    private static NameParts splitNombreApellido(String full) {
        String t = trimOrNull(full);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.trim().split("\\s+");
        if (parts.length <= 1) return new NameParts(t, null);

        String ap = parts[parts.length - 1];
        String nom = String.join(" ", Arrays.copyOf(parts, parts.length - 1)).trim();
        return new NameParts(trimOrNull(nom), trimOrNull(ap));
    }

    private static Long firstNonNull(Long... values) {
        if (values == null) return null;
        for (Long value : values) {
            if (value != null) return value;
        }
        return null;
    }

    private static Integer firstNonNullInt(Integer... values) {
        if (values == null) return null;
        for (Integer value : values) {
            if (value != null) return value;
        }
        return null;
    }

    private static BigDecimal firstNonNullBigDecimal(BigDecimal... values) {
        if (values == null) return BigDecimal.ZERO;
        for (BigDecimal value : values) {
            if (value != null) return value;
        }
        return BigDecimal.ZERO;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String value : values) {
            if (value != null && !value.trim().isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static boolean safeEquals(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static String readStringField(Object obj, String field) {
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        try {
            Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        return null;
    }

    private static String readEnumNameField(Object obj, String field) {
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        try {
            Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            return v == null ? null : String.valueOf(v);
        } catch (Exception ignored) {
        }

        return null;
    }

    private static Long readLongField(Object obj, String field) {
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.longValue();
            return Long.parseLong(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            Field f = obj.getClass().getDeclaredField(field);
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
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return null;
            if (v instanceof Number n) return n.intValue();
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            Field f = obj.getClass().getDeclaredField(field);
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
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            Object v = obj.getClass().getMethod(getter).invoke(obj);
            if (v == null) return null;
            if (v instanceof BigDecimal bd) return bd;
            return new BigDecimal(String.valueOf(v));
        } catch (Exception ignored) {
        }

        try {
            Field f = obj.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return null;
            if (v instanceof BigDecimal bd) return bd;
            return new BigDecimal(String.valueOf(v));
        } catch (Exception ignored) {
        }

        return null;
    }

    private Map<Long, String> buildFarmaciaHorasMap(List<?> items) {
        return buildItemHourMap(items);
    }

    private Map<Long, String> buildItemHourMap(List<?> items) {
        Map<Long, String> out = new LinkedHashMap<>();
        if (items == null) return out;

        for (Object item : items) {
            Long itemId = readLongField(item, "id");
            if (itemId == null) continue;
            out.put(itemId, resolveHoraMedicamento(item));
        }
        return out;
    }

    private Map<Long, String> buildItemDayMap(List<?> items) {
        Map<Long, String> out = new LinkedHashMap<>();
        if (items == null) return out;

        for (Object item : items) {
            Long itemId = readLongField(item, "id");
            if (itemId == null) continue;
            out.put(itemId, resolveDiaMedicamento(item));
        }
        return out;
    }

    private Map<String, String> buildStringIdHourMap(List<?> items) {
        Map<String, String> out = new LinkedHashMap<>();
        if (items == null) return out;

        for (Object item : items) {
            String itemId = readStringField(item, "id");
            if (itemId == null || itemId.isBlank()) continue;
            out.put(itemId, resolveHoraMedicamento(item));
        }
        return out;
    }

    private Map<String, String> buildStringIdDayMap(List<?> items) {
        Map<String, String> out = new LinkedHashMap<>();
        if (items == null) return out;

        for (Object item : items) {
            String itemId = readStringField(item, "id");
            if (itemId == null || itemId.isBlank()) continue;
            out.put(itemId, resolveDiaMedicamento(item));
        }
        return out;
    }

    private String resolveHoraMedicamento(Object item) {
        return defaultIfBlank(formatHourMinute(resolveFechaItem(item)), "--:--");
    }

    private String resolveDiaMedicamento(Object item) {
        return defaultIfBlank(formatDayLabel(resolveFechaItem(item)), "Sin fecha");
    }

    private Object resolveFechaItem(Object item) {
        if (item == null) return null;

        Object raw = readObjectField(item, "fechaHora");
        if (raw == null) raw = readObjectField(item, "fechaAgregado");
        if (raw == null) raw = readObjectField(item, "creadoEn");
        if (raw == null) raw = readObjectField(item, "createdAt");
        if (raw == null) raw = readObjectField(item, "fechaRegistro");
        if (raw == null) raw = readObjectField(item, "horaAgregado");
        if (raw == null) raw = readObjectField(item, "hora");
        return raw;
    }

    private void actualizarMontoHonorarioEm(CmHabitacion habitacion, Long itemId, BigDecimal monto) {
        if (habitacion == null || itemId == null) {
            throw new IllegalArgumentException("No se encontr? el honorario a actualizar.");
        }

        List<CmHonorarioMedicoItem> honorarios = habitacion.getHonorariosMedicos();
        if (honorarios == null || honorarios.isEmpty()) {
            throw new IllegalArgumentException("La habitación no tiene honorarios registrados.");
        }

        CmHonorarioMedicoItem target = null;
        for (CmHonorarioMedicoItem item : honorarios) {
            if (item == null) continue;
            Long currentId = readLongField(item, "id");
            if (itemId.equals(currentId)) {
                target = item;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException("No se encontr? el honorario seleccionado.");
        }

        setBigDecimalField(target, "monto", nz(monto).setScale(2, RoundingMode.HALF_UP));
        invokeNoArgsIfExists(habitacion, "recalcularTotales");
        persistEntityUsingServiceRepository(habitacionService, habitacion);
    }

    private static Object readObjectField(Object obj, String field) {
        if (obj == null || field == null) return null;

        try {
            String getter = "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            return obj.getClass().getMethod(getter).invoke(obj);
        } catch (Exception ignored) {
        }

        try {
            Field f = findField(obj.getClass(), field);
            if (f == null) return null;
            f.setAccessible(true);
            return f.get(obj);
        } catch (Exception ignored) {
        }

        return null;
    }

    private static String formatHourMinute(Object raw) {
        if (raw == null) return null;

        try {
            if (raw instanceof java.time.LocalTime lt) {
                return lt.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            }
            if (raw instanceof java.time.LocalDateTime ldt) {
                return ldt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            }
            if (raw instanceof java.time.OffsetDateTime odt) {
                return odt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            }
            if (raw instanceof java.time.ZonedDateTime zdt) {
                return zdt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            }
            if (raw instanceof java.util.Date date) {
                return new java.text.SimpleDateFormat("HH:mm").format(date);
            }

            String text = String.valueOf(raw).trim();
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d{2}:\\d{2})").matcher(text);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static String formatDayLabel(Object raw) {
        if (raw == null) return null;

        try {
            java.time.LocalDate localDate = null;
            if (raw instanceof java.time.LocalDate ld) {
                localDate = ld;
            } else if (raw instanceof java.time.LocalDateTime ldt) {
                localDate = ldt.toLocalDate();
            } else if (raw instanceof java.time.OffsetDateTime odt) {
                localDate = odt.toLocalDate();
            } else if (raw instanceof java.time.ZonedDateTime zdt) {
                localDate = zdt.toLocalDate();
            } else if (raw instanceof java.util.Date date) {
                localDate = date.toInstant()
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate();
            } else {
                String text = String.valueOf(raw).trim();
                java.util.regex.Matcher matcher = java.util.regex.Pattern
                        .compile("(\\d{4}-\\d{2}-\\d{2})")
                        .matcher(text);
                if (matcher.find()) {
                    localDate = java.time.LocalDate.parse(matcher.group(1));
                }
            }

            if (localDate == null) return null;

            String text = localDate.format(
                    java.time.format.DateTimeFormatter.ofPattern("EEEE dd-MMMM", new Locale("es", "GT"))
            );
            return titleCaseDisplay(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String titleCaseDisplay(String text) {
        if (text == null || text.isBlank()) return text;

        StringBuilder out = new StringBuilder(text.length());
        boolean capitalizeNext = true;
        for (char ch : text.toCharArray()) {
            if (Character.isLetter(ch)) {
                out.append(capitalizeNext ? Character.toUpperCase(ch) : Character.toLowerCase(ch));
                capitalizeNext = false;
            } else {
                out.append(ch);
                capitalizeNext = ch == ' ' || ch == '-';
            }
        }
        return out.toString();
    }

    private static String defaultIfBlank(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static void setBigDecimalField(Object obj, String field, BigDecimal value) {
        if (obj == null || field == null) return;

        String setter = "set" + Character.toUpperCase(field.charAt(0)) + field.substring(1);

        try {
            java.lang.reflect.Method m = obj.getClass().getMethod(setter, BigDecimal.class);
            m.invoke(obj, value);
            return;
        } catch (Exception ignored) {
        }

        try {
            Field f = findField(obj.getClass(), field);
            if (f == null) return;
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Exception ignored) {
        }
    }

    private static void invokeNoArgsIfExists(Object target, String methodName) {
        if (target == null || methodName == null) return;

        try {
            java.lang.reflect.Method m = target.getClass().getMethod(methodName);
            m.invoke(target);
        } catch (Exception ignored) {
        }
    }

    private static void persistEntityUsingServiceRepository(Object service, Object entity) {
        if (service == null || entity == null) {
            throw new IllegalStateException("No se pudo guardar el cambio.");
        }

        if (tryInvokeSave(service, entity)) return;

        Class<?> type = service.getClass();
        while (type != null) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object repo = field.get(service);
                    if (repo != null && tryInvokeSave(repo, entity)) {
                        return;
                    }
                } catch (Exception ignored) {
                }
            }
            type = type.getSuperclass();
        }

        throw new IllegalStateException("No se pudo persistir el honorario actualizado.");
    }

    private static boolean tryInvokeSave(Object target, Object entity) {
        if (target == null || entity == null) return false;

        for (java.lang.reflect.Method method : target.getClass().getMethods()) {
            if (!"save".equals(method.getName())) continue;
            if (method.getParameterCount() != 1) continue;

            Class<?> paramType = method.getParameterTypes()[0];
            if (!paramType.isAssignableFrom(entity.getClass())) continue;

            try {
                method.invoke(target, entity);
                return true;
            } catch (Exception ignored) {
            }
        }

        return false;
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    // =========================
    // DTOs internos
    // =========================
    public static class FarmaciaExternaItem {
        public Long id;
        public String nombre;
        public String presentacion;
        public Integer stockActual;
        public BigDecimal precioVenta;
    }

    public static class PacienteLite {
        public Long id;
        public String nombres;
        public String apellidos;
        public String nombreCompleto;
        public String dpi;
        public String telefono;
        public String email;
        public Integer edad;
    }

    public static class DoctorLite {
        public Long id;
        public String nombre;
        public String rol;
    }

    public static class HonorarioDoctorMatchResponse {
        public String tipo;
        public DoctorLite doctor;
        public List<DoctorLite> coincidencias = new ArrayList<>();
    }

    public static class InsumoAgregado {
        public String id;
        public Long insumoId;
        public Long laboratorioId;
        public String tipo;
        public String titulo;
        public String descripcion;
        public BigDecimal precio;
        public int cantidad;
        public LocalDateTime fechaAgregado;
    }

    public static class PagoParcial {
        public String id;
        public BigDecimal monto;
        public long fechaEpoch;
    }

    public static class ResumenCuenta {
        public String resumenUuid;
        public Long habitacionId;
        public String habitacionNombre;
        public String estadoAntes;

        public List<ResumenInsumoItem> laboratorios = new ArrayList<>();
        public BigDecimal totalLaboratorios = BigDecimal.ZERO;
        public String totalLaboratoriosFmt;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String pacienteDpi;
        public String pacienteTelefono;
        public String pacienteCorreo;

        public String diagnostico;
        public String planTratamiento;
        public String tituloProcedimiento;

        public List<CmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
        public List<CmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();
        public List<InsumoAgregado> insumosAgregados = new ArrayList<>();

        public List<ResumenFarmaciaItem> farmacia = new ArrayList<>();
        public List<ResumenFarmaciaItem> medicamentos = new ArrayList<>();
        public List<ResumenInsumoItem> insumos = new ArrayList<>();
        public List<ResumenHonorarioItem> honorarios = new ArrayList<>();

        public BigDecimal totalFarmacia = BigDecimal.ZERO;
        public BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        public BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        public BigDecimal totalMedicamentos = BigDecimal.ZERO;
        public BigDecimal totalInsumos = BigDecimal.ZERO;
        public BigDecimal totalHonorarios = BigDecimal.ZERO;
        public BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;
        public BigDecimal totalIntervencion = BigDecimal.ZERO;
        public BigDecimal totalCuenta = BigDecimal.ZERO;
        public BigDecimal totalPagado = BigDecimal.ZERO;
        public BigDecimal saldoPendiente = BigDecimal.ZERO;

        public String totalFarmaciaFmt;
        public String totalFarmaciaGlobalFmt;
        public String totalFarmaciaPublicoFmt;
        public String totalMedicamentosFmt;
        public String totalInsumosFmt;
        public String totalHonorariosFmt;
        public String totalIntervencionFmt;
        public String totalCuentaFmt;
        public String saldoPendienteFmt;

        public String tipoCierre;

        public LocalDateTime fechaHoraIngreso;
        public LocalDateTime fechaHoraEgreso;
    }

    public static class ResumenFarmaciaItem {
        public Long medicamentoId;
        public String nombre;
        public String presentacion;
        public String origen;
        public BigDecimal precioUnitario = BigDecimal.ZERO;
        public int cantidad = 0;
        public BigDecimal subtotal = BigDecimal.ZERO;
    }

    public static class ResumenInsumoItem {
        public String nombre;
        public String presentacion;
        public BigDecimal precio = BigDecimal.ZERO;
        public String descripcion;
        public BigDecimal costoUnitario = BigDecimal.ZERO;
        public int cantidad = 0;
        public BigDecimal subtotal = BigDecimal.ZERO;
    }

    public static class ResumenHonorarioItem {
        public Long doctorId;
        public String doctorNombre;
        public String cargo;
        public String origen;
        public BigDecimal monto = BigDecimal.ZERO;
    }

    private void persistResumenHistoricoCirugiaMenor(CmHabitacion h, ResumenCuenta resumen, String resumenUuid) {
        if (h == null || resumen == null) {
            return;
        }

        GmResumenHistorico entity = new GmResumenHistorico();
        entity.setResumenUuid(trimOrNull(resumenUuid));
        entity.setFechaFinalizacion(LocalDateTime.now());

        entity.setHabitacionId(habitacionService.toMovimientoHabitacionId(h.getId()));
        entity.setHabitacionNombre(safe(h.getNombre()));

        Long pacienteId = resolverPacienteIdPorDatosHabitacion(
                h.getPacienteDpi(),
                h.getPacienteNombre(),
                h.getPacienteCorreo(),
                h.getPacienteTelefono()
        );

        entity.setPacienteId(pacienteId);
        entity.setPacienteNombre(safe(h.getPacienteNombre()));
        entity.setPacienteEdad(h.getPacienteEdad());
        entity.setPacienteDpi(safe(h.getPacienteDpi()));
        entity.setPacienteTelefono(safe(h.getPacienteTelefono()));
        entity.setPacienteCorreo(safe(h.getPacienteCorreo()));
        entity.setDiagnostico(safe(h.getDiagnostico()));
        entity.setPlanTratamiento(safe(h.getPlanTratamiento()));

        entity.setTotalFarmacia(nz(resumen.totalFarmacia));
        entity.setTotalInsumos(nz(resumen.totalInsumos));
        entity.setTotalLaboratorios(nz(resumen.totalLaboratorios));
        entity.setTotalHonorarios(nz(resumen.totalHonorarios));
        entity.setTotalGeneral(nz(resumen.totalIntervencion));

        entity.setFarmaciaDetalleJson(writeJsonCirugiaMenor(safeListResumenFarmacia(resumen.farmacia)));
        entity.setInsumosDetalleJson(writeJsonCirugiaMenor(safeListResumenInsumo(resumen.insumos)));
        entity.setLaboratoriosDetalleJson(writeJsonCirugiaMenor(safeListResumenInsumo(resumen.laboratorios)));
        entity.setHonorariosDetalleJson(writeJsonCirugiaMenor(safeListResumenHonorario(resumen.honorarios)));

        resumenHistoricoRepository.save(entity);
    }

    private void guardarCobroCuentaCirugiaMenor(
            CmHabitacion h,
            ResumenCuenta resumen,
            Usuario usuario,
            List<PagoSplitHospitalario> pagosAplicados
    ) throws Exception {
        MetodoPagoHospitalario metodoPrincipal = resolveMetodoPrincipal(pagosAplicados);

        CobroCuentaHospitalaria cobro = new CobroCuentaHospitalaria();
        cobro.setClinica(usuario.getClinica());
        cobro.setModulo(CobroCuentaHospitalaria.ModuloCuentaHospitalaria.CIRUGIA_MENOR);

        if ("CREDITO".equalsIgnoreCase(resumen.tipoCierre)) {
            cobro.setAccion(CobroCuentaHospitalaria.AccionCuentaHospitalaria.CREDITO);
        } else {
            cobro.setAccion(CobroCuentaHospitalaria.AccionCuentaHospitalaria.FINALIZAR);
        }

        cobro.setResumenUuid(resumen.resumenUuid);
        cobro.setFechaHora(LocalDateTime.now());

        cobro.setHabitacionId(habitacionService.toMovimientoHabitacionId(h.getId()));
        cobro.setHabitacionNombre(safe(h.getNombre()));

        Long pacienteId = resolverPacienteIdPorDatosHabitacion(
                h.getPacienteDpi(),
                h.getPacienteNombre(),
                h.getPacienteCorreo(),
                h.getPacienteTelefono()
        );

        cobro.setPacienteId(pacienteId);
        cobro.setPacienteNombre(safe(h.getPacienteNombre()));
        cobro.setPacienteEdad(h.getPacienteEdad());
        cobro.setPacienteDpi(safe(h.getPacienteDpi()));
        cobro.setDiagnostico(safe(h.getDiagnostico()));

        cobro.setMetodoPago(metodoPrincipal);
        cobro.setTotal(nz(resumen.totalIntervencion));
        cobro.setNumeroTransaccion(buildNumeroTransaccionResumen(pagosAplicados));

        PagoSplitHospitalario primeraTransferencia = pagosAplicados.stream()
                .filter(p -> p.metodoPago == MetodoPagoHospitalario.TRANSFERENCIA)
                .findFirst()
                .orElse(null);
        if (primeraTransferencia != null && primeraTransferencia.cuentaBancaria != null) {
            CuentaBancariaFarmacia cuentaBancaria = primeraTransferencia.cuentaBancaria;
            cobro.setCuentaBancaria(cuentaBancaria);
            cobro.setCuentaBanco(cuentaBancaria.getBanco());
            cobro.setCuentaTipo(cuentaBancaria.getTipo());
            cobro.setCuentaNombre(cuentaBancaria.getNombre());
            cobro.setCuentaNumero(cuentaBancaria.getNumeroCuenta());
        }

        if (pagosAplicados.size() == 1) {
            PagoSplitHospitalario split = pagosAplicados.get(0);
            cobro.setVoucherImagen(split.voucherImagen);
            cobro.setVoucherNombreArchivo(split.voucherNombreArchivo);
            cobro.setVoucherTipoContenido(split.voucherTipoContenido);
        }

        if (cobro.getPagosDetalle() == null) {
            cobro.setPagosDetalle(new ArrayList<>());
        }
        for (PagoSplitHospitalario split : pagosAplicados) {
            CobroCuentaHospitalariaPagoDetalle detalle = new CobroCuentaHospitalariaPagoDetalle();
            detalle.setCobro(cobro);
            detalle.setMetodoPago(split.metodoPago);
            detalle.setMonto(split.monto);
            detalle.setNumeroTransaccion(split.numeroTransaccion);
            detalle.setCuentaBancaria(split.cuentaBancaria);
            if (split.cuentaBancaria != null) {
                detalle.setCuentaBanco(split.cuentaBancaria.getBanco());
                detalle.setCuentaTipo(split.cuentaBancaria.getTipo());
                detalle.setCuentaNombre(split.cuentaBancaria.getNombre());
                detalle.setCuentaNumero(split.cuentaBancaria.getNumeroCuenta());
            }
            detalle.setVoucherImagen(split.voucherImagen);
            detalle.setVoucherNombreArchivo(split.voucherNombreArchivo);
            detalle.setVoucherTipoContenido(split.voucherTipoContenido);
            cobro.getPagosDetalle().add(detalle);
        }

        cobroCuentaHospitalariaRepository.save(cobro);
    }

    private List<PagoSplitHospitalario> resolvePagosHospitalarios(
            MetodoPagoHospitalario metodoPago,
            String numeroTransaccion,
            Long cuentaBancariaId,
            String pagosMixtosJson,
            MultipartFile voucher,
            Long clinicaId,
            BigDecimal totalCobro
    ) {
        if (metodoPago == null) {
            throw new IllegalArgumentException("Debes seleccionar un método de pago.");
        }

        BigDecimal total = nz(totalCobro).setScale(2, java.math.RoundingMode.HALF_UP);
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El total de la cuenta debe ser mayor a 0.");
        }

        if (metodoPago != MetodoPagoHospitalario.MIXTO) {
            PagoSplitHospitalario split = new PagoSplitHospitalario();
            split.metodoPago = metodoPago;
            split.monto = total;

            if (metodoPago == MetodoPagoHospitalario.TARJETA || metodoPago == MetodoPagoHospitalario.TRANSFERENCIA) {
                split.numeroTransaccion = trimOrNull(numeroTransaccion);
                if (split.numeroTransaccion == null) {
                    throw new IllegalArgumentException("Debes ingresar el número de transacción.");
                }
                if (voucher != null && !voucher.isEmpty()) {
                    try {
                        split.voucherImagen = voucher.getBytes();
                    } catch (Exception ex) {
                        throw new IllegalArgumentException("No se pudo leer el voucher cargado.");
                    }
                    split.voucherNombreArchivo = trimOrNull(voucher.getOriginalFilename());
                    split.voucherTipoContenido = trimOrNull(voucher.getContentType());
                }
            }

            if (metodoPago == MetodoPagoHospitalario.TRANSFERENCIA) {
                if (cuentaBancariaId == null) {
                    throw new IllegalArgumentException("Debes seleccionar una cuenta bancaria.");
                }
                split.cuentaBancaria = cuentaBancariaFarmaciaRepository
                        .findByIdAndClinica_Id(cuentaBancariaId, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException("La cuenta bancaria seleccionada no es válida."));
            }
            return List.of(split);
        }

        List<Map<String, Object>> raw = readJsonList(pagosMixtosJson);
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("Debes ingresar el desglose del pago mixto.");
        }

        List<PagoSplitHospitalario> out = new ArrayList<>();
        BigDecimal acumulado = BigDecimal.ZERO;

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) continue;

            PagoSplitHospitalario split = new PagoSplitHospitalario();
            String metodoTxt = trimOrNull(firstText(row, "metodoPago", "metodo", "tipo"));
            if (metodoTxt == null) continue;

            try {
                split.metodoPago = MetodoPagoHospitalario.valueOf(metodoTxt.toUpperCase(Locale.ROOT));
            } catch (Exception ex) {
                continue;
            }
            if (split.metodoPago == MetodoPagoHospitalario.MIXTO) continue;

            split.monto = nz(firstBigDecimal(row, "monto", "amount")).setScale(2, java.math.RoundingMode.HALF_UP);
            if (split.monto.compareTo(BigDecimal.ZERO) <= 0) continue;

            split.numeroTransaccion = trimOrNull(firstText(row, "numeroTransaccion", "tx", "referencia"));
            if ((split.metodoPago == MetodoPagoHospitalario.TARJETA || split.metodoPago == MetodoPagoHospitalario.TRANSFERENCIA)
                    && split.numeroTransaccion == null) {
                throw new IllegalArgumentException("Cada pago con tarjeta o transferencia en mixto requiere transacción.");
            }

            if (split.metodoPago == MetodoPagoHospitalario.TRANSFERENCIA) {
                Long cuentaId = firstLong(row, "cuentaBancariaId", "cuentaId", "bankAccountId");
                if (cuentaId == null) {
                    throw new IllegalArgumentException("Cada transferencia en mixto requiere cuenta bancaria.");
                }
                split.cuentaBancaria = cuentaBancariaFarmaciaRepository
                        .findByIdAndClinica_Id(cuentaId, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException("La cuenta bancaria seleccionada no es válida."));
            }

            out.add(split);
            acumulado = acumulado.add(split.monto);
        }

        if (out.size() < 2) {
            throw new IllegalArgumentException("El cobro mixto requiere al menos dos métodos con monto.");
        }
        if (acumulado.compareTo(total) != 0) {
            throw new IllegalArgumentException("La suma del cobro mixto debe coincidir con el total de la cuenta.");
        }

        return out;
    }

    private MetodoPagoHospitalario resolveMetodoPrincipal(List<PagoSplitHospitalario> pagos) {
        if (pagos == null || pagos.isEmpty()) {
            return MetodoPagoHospitalario.EFECTIVO;
        }
        return pagos.size() > 1 ? MetodoPagoHospitalario.MIXTO : pagos.get(0).metodoPago;
    }

    private String buildNumeroTransaccionResumen(List<PagoSplitHospitalario> pagos) {
        if (pagos == null || pagos.isEmpty()) return null;
        List<String> txs = new ArrayList<>();
        for (PagoSplitHospitalario p : pagos) {
            String tx = trimOrNull(p.numeroTransaccion);
            if (tx == null) continue;
            txs.add(p.metodoPago + ":" + tx);
        }
        return txs.isEmpty() ? null : String.join(" | ", txs);
    }

    private static class PagoSplitHospitalario {
        MetodoPagoHospitalario metodoPago;
        BigDecimal monto = BigDecimal.ZERO;
        String numeroTransaccion;
        CuentaBancariaFarmacia cuentaBancaria;
        byte[] voucherImagen;
        String voucherNombreArchivo;
        String voucherTipoContenido;
    }

    private String writeJsonCirugiaMenor(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo guardar el resumen histórico de cirugía menor.", ex);
        }
    }

    private List<Map<String, Object>> readJsonList(String json) {
        try {
            String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
            Object parsed = objectMapper.readValue(source, Object.class);
            return normalizeJsonList(parsed);
        } catch (Exception ex) {
            try {
                String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
                String unwrapped = objectMapper.readValue(source, String.class);
                Object parsed = objectMapper.readValue(unwrapped, Object.class);
                return normalizeJsonList(parsed);
            } catch (Exception innerEx) {
                return new ArrayList<>();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeJsonList(Object parsed) {
        List<Map<String, Object>> out = new ArrayList<>();

        if (parsed == null) {
            return out;
        }

        if (parsed instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    out.add((Map<String, Object>) map);
                } else if (entry instanceof String str) {
                    try {
                        Object nested = objectMapper.readValue(str, Object.class);
                        if (nested instanceof Map<?, ?> nestedMap) {
                            out.add((Map<String, Object>) nestedMap);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            return out;
        }

        if (parsed instanceof Map<?, ?> map) {
            Object possibleList = null;
            for (String key : List.of("items", "detalle", "detalles", "lista", "data")) {
                if (map.containsKey(key)) {
                    possibleList = map.get(key);
                    break;
                }
            }
            if (possibleList != null) {
                return normalizeJsonList(possibleList);
            }
            out.add((Map<String, Object>) map);
            return out;
        }

        if (parsed instanceof String str) {
            try {
                Object nested = objectMapper.readValue(str, Object.class);
                return normalizeJsonList(nested);
            } catch (Exception ignored) {
                return out;
            }
        }

        return out;
    }

    private String firstText(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            String value = asText(row.get(key));
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private Long firstLong(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value != null) {
                return asLong(value);
            }
        }
        return null;
    }

    private BigDecimal firstBigDecimal(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value != null) {
                return asBigDecimal(value);
            }
        }
        return BigDecimal.ZERO;
    }

    private String asText(Object value) {
        if (value == null) return null;
        String out = String.valueOf(value).trim();
        return out.isEmpty() ? null : out;
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            String raw = String.valueOf(value).trim().replace(",", "");
            if (raw.isEmpty()) return null;
            return new BigDecimal(raw).longValue();
        } catch (Exception ex) {
            return null;
        }
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        try {
            String raw = String.valueOf(value).trim()
                    .replace("Q.", "")
                    .replace("Q", "")
                    .replace(",", "");
            if (raw.isEmpty()) return BigDecimal.ZERO;
            return new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private List<ResumenFarmaciaItem> safeListResumenFarmacia(List<ResumenFarmaciaItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    private boolean isFarmaciaPublicoOrigen(String origen) {
        return "EXTERNA".equalsIgnoreCase(trimOrNull(origen));
    }

    private boolean isFarmaciaPublicoMovimiento(GmMovimientoCuenta mov) {
        if (mov == null || mov.getTipo() != TipoMovimientoCuenta.FARMACIA) {
            return false;
        }
        String descripcion = mov.getDescripcion();
        return descripcion != null
                && descripcion.toUpperCase(Locale.ROOT).contains("[ORIGEN=EXTERNA]");
    }

    private List<ResumenInsumoItem> safeListResumenInsumo(List<ResumenInsumoItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    private List<ResumenHonorarioItem> safeListResumenHonorario(List<ResumenHonorarioItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    private void bindResumenGeneralDia(Model model, String fechaStr) {
        LocalDate fecha = parseFechaOrHoy(fechaStr);
        LocalDateTime desde = fecha.atStartOfDay();
        LocalDateTime hasta = fecha.plusDays(1).atStartOfDay().minusNanos(1);

        BigDecimal totalFarmacia = BigDecimal.ZERO;
        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        BigDecimal totalHospInsumos = BigDecimal.ZERO;
        BigDecimal totalLaboratorios = BigDecimal.ZERO;
        BigDecimal totalHonorarios = BigDecimal.ZERO;
        BigDecimal totalGeneral = BigDecimal.ZERO;

        for (GmResumenHistorico resumen : resumenHistoricoRepository
                .findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desde, hasta)) {
            if (resumen == null) {
                continue;
            }

            if (!habitacionService.isMovimientoHabitacionIdDeCirugiaMenor(resumen.getHabitacionId())) {
                continue;
            }

            BigDecimal farmaciaResumen = nz(resumen.getTotalFarmacia());
            BigDecimal[] farmaciaPartes = splitFarmaciaHistorico(resumen, farmaciaResumen);

            totalFarmacia = totalFarmacia.add(farmaciaResumen);
            totalFarmaciaGlobal = totalFarmaciaGlobal.add(farmaciaPartes[0]);
            totalFarmaciaPublico = totalFarmaciaPublico.add(farmaciaPartes[1]);
            totalHospInsumos = totalHospInsumos.add(nz(resumen.getTotalInsumos()));
            totalLaboratorios = totalLaboratorios.add(nz(resumen.getTotalLaboratorios()));
            totalHonorarios = totalHonorarios.add(nz(resumen.getTotalHonorarios()));
            totalGeneral = totalGeneral.add(nz(resumen.getTotalGeneral()));
        }

        model.addAttribute("rfFecha", fecha);
        model.addAttribute("rfFechaAnterior", fecha.minusDays(1));
        model.addAttribute("rfFechaSiguiente", fecha.plusDays(1));

        model.addAttribute("rfTotalFarmacia", totalFarmacia);
        model.addAttribute("rfTotalFarmaciaGlobal", totalFarmaciaGlobal);
        model.addAttribute("rfTotalFarmaciaPublico", totalFarmaciaPublico);
        model.addAttribute("rfTotalHospInsumos", totalHospInsumos);
        model.addAttribute("rfTotalLaboratorios", totalLaboratorios);
        model.addAttribute("rfTotalHonorarios", totalHonorarios);
        model.addAttribute("rfTotalGeneral", totalGeneral);

        model.addAttribute("rfExcelUrl",
                "/gastos-medicos/historial/excel?vista=general&modulo=cirugía menor&periodo=dia&desde=" + fecha + "&hasta=" + fecha);

        model.addAttribute("rfPdfUrl",
                "/gastos-medicos/historial/pdf-todos?modulo=cirugía menor&periodo=dia&desde=" + fecha + "&hasta=" + fecha);
    }

    private BigDecimal[] splitFarmaciaHistorico(GmResumenHistorico resumen, BigDecimal totalFarmacia) {
        BigDecimal global = BigDecimal.ZERO;
        BigDecimal publico = BigDecimal.ZERO;
        try {
            ResumenFarmaciaItem[] items = objectMapper.readValue(
                    resumen.getFarmaciaDetalleJson(),
                    ResumenFarmaciaItem[].class
            );
            for (ResumenFarmaciaItem item : items) {
                if (item == null) continue;
                BigDecimal subtotal = nz(item.subtotal);
                if (isFarmaciaPublicoOrigen(item.origen)) {
                    publico = publico.add(subtotal);
                } else {
                    global = global.add(subtotal);
                }
            }
            if (global.add(publico).compareTo(totalFarmacia) == 0) {
                return new BigDecimal[]{global, publico};
            }
        } catch (Exception ignored) {
            // Resumenes legacy pueden no tener detalle JSON compatible.
        }
        return new BigDecimal[]{totalFarmacia, BigDecimal.ZERO};
    }

    private LocalDate parseFechaOrHoy(String fechaStr) {
        try {
            if (fechaStr == null || fechaStr.trim().isEmpty()) {
                return LocalDate.now();
            }
            return LocalDate.parse(fechaStr.trim());
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }
}
