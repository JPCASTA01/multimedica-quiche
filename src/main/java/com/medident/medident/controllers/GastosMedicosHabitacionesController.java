package com.medident.medident.controllers;

import com.medident.medident.model.CobroCuentaHospitalaria;
import com.medident.medident.model.CobroCuentaHospitalariaPagoDetalle;
import com.medident.medident.model.CuentaBancariaFarmacia;
import com.medident.medident.model.Doctor;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmHonorarioMedicoItem;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.model.Insumo;
import com.medident.medident.model.Laboratorio;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.MetodoPagoHospitalario;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.CuentaBancariaFarmaciaRepository;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.LaboratorioRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.AuditTrailService;
import com.medident.medident.services.AuditoriaHelper;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.FarmaciaCuentaAccessPolicy;
import com.medident.medident.services.GmFarmaciaInternaService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.GmMovimientoCuentaService;
import com.medident.medident.services.HonorarioDoctorMatcherService;
import com.medident.medident.services.NotaOperatoriaCuentaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Comparator;
import java.util.Collections;
import java.util.Optional;

@Controller
@RequestMapping("/gastos-medicos/habitaciones")
public class GastosMedicosHabitacionesController {

    private final GmHabitacionService habitacionService;
    private final GmFarmaciaInternaService farmaciaInternaService;
    private final InsumoRepository insumoRepository;
    private final LaboratorioRepository laboratorioRepository;
    private final GmMovimientoCuentaService movimientoCuentaService;
    private final GmMovimientoCuentaRepository movimientoRepo;
    private final PacienteRepository pacienteRepository;
    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository;
    private final CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository;
    private final DoctorRepository doctorRepository;
    private final UsuarioRepository usuarioRepository;
    private final HonorarioDoctorMatcherService honorarioDoctorMatcherService;
    private final AuditTrailService auditTrailService;
    private final NotaOperatoriaCuentaService notaOperatoriaCuentaService;
    private final ObjectMapper objectMapper;

    private static final String VIEWS_BASE = "gastos-medicos/habitaciones";
    private static final String PAGOS_SESSION_KEY_PREFIX = "gm_pagos_";
    private static final String RESUMEN_SESSION_KEY_PREFIX = "gm_resumen_";
    private static final String IDEMPOTENCY_SESSION_KEY_PREFIX = "gm_idem_";

    public GastosMedicosHabitacionesController(
            GmHabitacionService habitacionService,
            GmFarmaciaInternaService farmaciaInternaService,
            InsumoRepository insumoRepository,
            LaboratorioRepository laboratorioRepository,
            GmMovimientoCuentaService movimientoCuentaService,
            GmMovimientoCuentaRepository movimientoRepo,
            PacienteRepository pacienteRepository,
            GmResumenHistoricoRepository resumenHistoricoRepository,
            CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository,
            CuentaBancariaFarmaciaRepository cuentaBancariaFarmaciaRepository,
            DoctorRepository doctorRepository,
            UsuarioRepository usuarioRepository,
            HonorarioDoctorMatcherService honorarioDoctorMatcherService,
            AuditTrailService auditTrailService,
            NotaOperatoriaCuentaService notaOperatoriaCuentaService
    ) {
        this.habitacionService = habitacionService;
        this.farmaciaInternaService = farmaciaInternaService;
        this.insumoRepository = insumoRepository;
        this.laboratorioRepository = laboratorioRepository;
        this.movimientoCuentaService = movimientoCuentaService;
        this.movimientoRepo = movimientoRepo;
        this.pacienteRepository = pacienteRepository;
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.cobroCuentaHospitalariaRepository = cobroCuentaHospitalariaRepository;
        this.cuentaBancariaFarmaciaRepository = cuentaBancariaFarmaciaRepository;
        this.doctorRepository = doctorRepository;
        this.usuarioRepository = usuarioRepository;
        this.honorarioDoctorMatcherService = honorarioDoctorMatcherService;
        this.auditTrailService = auditTrailService;
        this.notaOperatoriaCuentaService = notaOperatoriaCuentaService;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    // =========================
    // LISTA
    // =========================
    @GetMapping
    public String lista(@RequestParam(value = "fecha", required = false) String fechaStr, Model model) {
        List<GmHabitacion> habitaciones = new ArrayList<>(habitacionService.listar());
        habitaciones.sort(compararHabitacionesPorNombre());
        List<GmHabitacion> habitacionesDisponibles = new ArrayList<>(habitacionService.listarDisponibles());
        habitacionesDisponibles.sort(compararHabitacionesPorNombre());

        model.addAttribute("habitaciones", habitaciones);
        model.addAttribute("habitacionesDisponibles", habitacionesDisponibles);
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
        bindResumenGeneralDia(model, fechaStr);
        return VIEWS_BASE + "/lista";
    }

    private Comparator<GmHabitacion> compararHabitacionesPorNombre() {
        return (a, b) -> {
            Integer numeroA = extraerNumeroHabitacion(a != null ? a.getNombre() : null);
            Integer numeroB = extraerNumeroHabitacion(b != null ? b.getNombre() : null);

            if (numeroA != null && numeroB != null) {
                int cmp = Integer.compare(numeroA, numeroB);
                if (cmp != 0) {
                    return cmp;
                }
            } else if (numeroA != null) {
                return -1;
            } else if (numeroB != null) {
                return 1;
            }

            String nombreA = normalizarNombreHabitacion(a != null ? a.getNombre() : null);
            String nombreB = normalizarNombreHabitacion(b != null ? b.getNombre() : null);
            return nombreA.compareToIgnoreCase(nombreB);
        };
    }

    private Integer extraerNumeroHabitacion(String nombre) {
        String limpio = trimOrNull(nombre);
        if (limpio == null) {
            return null;
        }

        String soloDigitos = limpio.replaceAll("[^0-9]", "");
        if (soloDigitos.isEmpty()) {
            return null;
        }

        try {
            return Integer.parseInt(soloDigitos);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String normalizarNombreHabitacion(String nombre) {
        String limpio = trimOrNull(nombre);
        return limpio == null ? "" : limpio;
    }

    // =========================
    // NUEVA HABITACION
    // =========================
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("modo", "nuevo");
        model.addAttribute("habitacion", new GmHabitacion());
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
        return VIEWS_BASE + "/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("modo", "editar");
        model.addAttribute("habitacion", habitacionService.getOrThrow(id));
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
        return VIEWS_BASE + "/form";
    }

    // =========================
    // GUARDAR (POST BASE)
    // =========================
    @PostMapping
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
                GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
                habitacionService.actualizar(id, alias, permitirEliminar);
                GmHabitacion actualizada = copyHabitacionGm(habitacionService.getOrThrow(id));
                auditTrailService.registrarCambio(
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "EDITAR_HABITACION",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(actualizada),
                        "Se actualizo la configuracion base de la habitacion.",
                        auditTrailService.diffCampos(
                                AuditoriaHelper.gmBaseLabels(),
                                AuditoriaHelper.snapshotGmBase(anterior),
                                AuditoriaHelper.snapshotGmBase(actualizada)
                        )
                );
                ra.addFlashAttribute("success", "Habitaci\u00f3n actualizada.");
                return "redirect:/gastos-medicos/habitaciones";
            }

            habitacionService.crear(alias, Boolean.TRUE.equals(permitirEliminar));
            GmHabitacion creada = habitacionService.listar().stream()
                    .max(Comparator.comparing(GmHabitacion::getId))
                    .orElse(null);
            auditTrailService.registrarCreacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "CREAR_HABITACION",
                    "GM_HABITACION",
                    creada != null ? creada.getId() : null,
                    AuditoriaHelper.labelGmHabitacion(creada),
                    "Se creo una nueva habitacion en Gastos Medicos.",
                    auditTrailService.cambiosDeCreacion(
                            AuditoriaHelper.gmBaseLabels(),
                            AuditoriaHelper.snapshotGmBase(creada)
                    )
            );
            ra.addFlashAttribute("success", "Habitaci\u00f3n creada.");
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

        List<GmHabitacion.CargoExtra> cargos = safeCargoList(habitacion.getCargosExtras());
        List<GmHabitacion.CargoExtra> insumos = filtrarCargos(cargos, "INSUMO");
        List<GmHabitacion.CargoExtra> laboratorios = filtrarCargos(cargos, "LABORATORIO");

        List<PagoParcial> pagos = getPagosFromSession(session, id);
        BigDecimal totalPagado = calcTotalPagado(pagos);

        model.addAttribute("habitacion", habitacion);
        model.addAttribute("farmaciaHoras", buildFarmaciaHorasMap(habitacion.getGastosFarmacia()));
        model.addAttribute("farmaciaDias", buildItemDayMap(habitacion.getGastosFarmacia()));
        model.addAttribute("insumosAgregados", insumos);
        model.addAttribute("insumosHoras", buildItemHourMap(insumos));
        model.addAttribute("insumosDias", buildItemDayMap(insumos));
        model.addAttribute("laboratoriosAgregados", laboratorios);
        model.addAttribute("laboratoriosHoras", buildItemHourMap(laboratorios));
        model.addAttribute("laboratoriosDias", buildItemDayMap(laboratorios));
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
        boolean tienePacienteCuenta = trimOrNull(habitacion.getPacienteNombre()) != null || trimOrNull(habitacion.getPacienteDpi()) != null;
        model.addAttribute("gmMostrarNotasOperatorias", tienePacienteCuenta);

        return VIEWS_BASE + "/detalle";
    }

    // =========================
    // PACIENTE
    // =========================
    @PostMapping("/{id}/paciente")
    public String guardarPaciente(
            @PathVariable Long id,
            @RequestParam(required = false, name = "gmTipoPaciente") String gmTipoPaciente,
            @RequestParam(required = false) String accionPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombres,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteEdadUnidad,
            @RequestParam(required = false) String pacienteEdadMeses,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String doctorAsignado,
            @RequestParam(required = false) String planTratamiento,
            @RequestParam(required = false) String fechaHoraIngreso,
            @RequestParam(required = false) String fechaHoraEgreso,
            RedirectAttributes ra
    ) {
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

        try {
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));

            String dpiActual = trimOrNull(actual.getPacienteDpi());
            String nombreActual = trimOrNull(actual.getPacienteNombre());
            boolean yaTienePaciente = (dpiActual != null) || (nombreActual != null);

            String modo = trimOrNull(gmTipoPaciente);
            if (modo != null) modo = modo.toUpperCase(Locale.ROOT);

            String accion = trimOrNull(accionPaciente);
            if (accion != null) accion = accion.toUpperCase(Locale.ROOT);

            Long pacienteIdFinal = pacienteId;

            String nombresFinal = trimOrNull(pacienteNombres);
            String apellidosFinal = trimOrNull(pacienteApellidos);
            if (nombresFinal == null && apellidosFinal == null) {
                NameParts legacy = splitNombreCompletoGm(pacienteNombre);
                nombresFinal = legacy.nombres;
                apellidosFinal = legacy.apellidos;
            }
            String nombreFinal = joinNombre(nombresFinal, apellidosFinal);
            Integer edadFinal = edadParsed;
            Integer edadMesesFinal = edadMesesParsed;
            String dpiFinal = trimOrNull(pacienteDpi);
            String telefonoFinal = trimOrNull(pacienteTelefono);
            String correoFinal = trimOrNull(pacienteCorreo);

            // Hardening: si viene DPI de un paciente existente, tratarlo como REGISTRADO
            // para no disparar validacion/creacion de "Paciente nuevo" por desalineacion de UI.
            if (!yaTienePaciente && pacienteIdFinal == null && dpiFinal != null) {
                Optional<Paciente> existentePorDpi = buscarPacientePorDpiEnClinica(dpiFinal);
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

            if ("CONFIRMAR_REGISTRADO".equals(accion)) {
                if (pacienteIdFinal == null) {
                    pacienteIdFinal = resolverPacienteIdPorDatosHabitacion(
                            dpiFinal,
                            joinNombre(nombresFinal, apellidosFinal),
                            correoFinal,
                            telefonoFinal
                    );
                }
                if (pacienteIdFinal == null) {
                    ra.addFlashAttribute("error", "Selecciona un paciente registrado.");
                    return redirectDetalle(id, "paciente");
                }

                Usuario usuarioActual = getUsuarioActual();
                Long clinicaId = usuarioActual != null && usuarioActual.getClinica() != null
                        ? usuarioActual.getClinica().getId()
                        : null;
                if (clinicaId == null) {
                    throw new IllegalStateException("El usuario no tiene clínica asignada.");
                }
                Paciente p = pacienteRepository.findByIdAndClinica_Id(pacienteIdFinal, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado."));

                String nombres = trimOrNull(p.getNombres());
                String apellidos = trimOrNull(p.getApellidos());

                nombresFinal = nombres;
                apellidosFinal = apellidos;
                nombreFinal = joinNombre(nombres, apellidos);
                edadFinal = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
                edadMesesFinal = null;
                dpiFinal = trimOrNull(p.getDpi());
                telefonoFinal = trimOrNull(p.getTelefono());
                correoFinal = trimOrNull(p.getEmail());

                if (yaTienePaciente) {
                    ra.addFlashAttribute("error",
                            "Esta habitacion ya tiene un paciente guardado. Para cambiarlo, primero finaliza/limpia la habitacion.");
                    return redirectDetalle(id, "paciente");
                }
            }

            if ("ACTUALIZAR_CUENTA".equals(accion)) {
                if (!yaTienePaciente) {
                    ra.addFlashAttribute("error", "Primero debes guardar o confirmar un paciente para la cuenta.");
                    return redirectDetalle(id, "paciente");
                }

                habitacionService.guardarPaciente(
                        id,
                        nombresFinal != null ? nombresFinal : actual.getPacienteNombres(),
                        apellidosFinal != null ? apellidosFinal : actual.getPacienteApellidos(),
                        edadFinal,
                        edadMesesFinal,
                        dpiFinal != null ? dpiFinal : actual.getPacienteDpi(),
                        telefonoFinal != null ? telefonoFinal : actual.getPacienteTelefono(),
                        correoFinal != null ? correoFinal : actual.getPacienteCorreo(),
                        trimOrNull(tituloProcedimiento),
                        trimOrNull(doctorAsignado),
                        trimOrNull(planTratamiento),
                        ingreso,
                        egreso
                );

                GmHabitacion actualizado = copyHabitacionGm(habitacionService.getOrThrow(id));
                auditTrailService.registrarCambio(
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "ACTUALIZAR_PACIENTE",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(actualizado),
                        "Se actualizaron datos clave del paciente en la cuenta.",
                        auditTrailService.diffCampos(
                                AuditoriaHelper.gmPacienteLabels(),
                                AuditoriaHelper.snapshotGmPaciente(actual),
                                AuditoriaHelper.snapshotGmPaciente(actualizado)
                        )
                );

                ra.addFlashAttribute("success", "Informacion del paciente actualizada en esta cuenta.");
                return redirectDetalle(id, "paciente");
            }

            if ("GUARDAR_NUEVO".equals(accion)) {
                if (nombresFinal == null) {
                    ra.addFlashAttribute("error", "Ingresa los nombres del paciente.");
                    return redirectDetalle(id, "paciente");
                }
                if (apellidosFinal == null) {
                    ra.addFlashAttribute("error", "Ingresa los apellidos del paciente.");
                    return redirectDetalle(id, "paciente");
                }
                if (edadFinal == null && edadMesesFinal == null) {
                    ra.addFlashAttribute("error", "Debes ingresar edad en a\u00f1os o meses para el paciente.");
                    return redirectDetalle(id, "paciente");
                }

                Paciente duplicado = buscarPacienteDuplicadoGm(
                        nombresFinal,
                        apellidosFinal,
                        edadComparableParaDuplicado(edadFinal, edadMesesFinal),
                        dpiFinal,
                        telefonoFinal,
                        correoFinal
                );

                if (duplicado != null) {
                    ra.addFlashAttribute("error", buildMensajeDuplicadoGm(duplicado));
                    return redirectDetalle(id, "paciente");
                }
            }

            habitacionService.guardarPaciente(
                    id,
                    nombresFinal,
                    apellidosFinal,
                    edadFinal,
                    edadMesesFinal,
                    dpiFinal,
                    telefonoFinal,
                    correoFinal,
                    trimOrNull(tituloProcedimiento),
                    trimOrNull(doctorAsignado),
                    trimOrNull(planTratamiento),
                    ingreso,
                    egreso
            );

            GmHabitacion actualizado = copyHabitacionGm(habitacionService.getOrThrow(id));
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    yaTienePaciente ? "ACTUALIZAR_PACIENTE" : "ASIGNAR_PACIENTE",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actualizado),
                    yaTienePaciente
                            ? "Se actualizaron datos del paciente en la cuenta."
                            : "Se asigno un paciente a la habitaci\u00f3n.",
                    auditTrailService.diffCampos(
                            AuditoriaHelper.gmPacienteLabels(),
                            AuditoriaHelper.snapshotGmPaciente(actual),
                            AuditoriaHelper.snapshotGmPaciente(actualizado)
                    )
            );

            if ("GUARDAR_NUEVO".equals(accion)) {
                crearPacienteDesdeGm(
                        nombresFinal,
                        apellidosFinal,
                        edadFinal,
                        dpiFinal,
                        telefonoFinal,
                        correoFinal
                );
                ra.addFlashAttribute("success", "Paciente guardado y creado en modulo Pacientes.");
            } else {
                ra.addFlashAttribute("success", "Paciente registrado asignado a la habitacion.");
            }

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
            @RequestParam(required = false) String doctorAsignado,
            @RequestParam(required = false) String planTratamiento,
            @RequestParam(required = false) String fechaHoraIngreso,
            @RequestParam(required = false) String fechaHoraEgreso
    ) {
        Map<String, Object> out = new LinkedHashMap<>();

        try {
            GmHabitacion actual = habitacionService.getOrThrow(id);

            String diag = trimOrNull(tituloProcedimiento);
            if (diag == null) diag = trimOrNull(diagnostico);
            if (diag == null) diag = trimOrNull(actual.getTituloProcedimiento());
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
                    diag,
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
    // AGENDAR PROCEDIMIENTO
    // =========================
    @GetMapping("/{id}/agendar-procedimiento")
    public String agendarProcedimiento(@PathVariable Long id) {
        String returnTo = "/gastos-medicos/habitaciones/" + id + "#paciente";
        return "redirect:/citas/nuevo-procedimiento?habitacionId=" + id + "&returnTo=" + urlEncode(returnTo);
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
    // INSUMOS
    // =========================
    @PostMapping("/{id}/hospitalizacion-insumos/agregar")
    public String agregarInsumos(
            @PathVariable Long id,
            @RequestParam(value = "insumoIds", required = false) List<Long> insumoIds,
            @RequestParam(value = "medicamentoIds", required = false) List<Long> medicamentoIds,
            @RequestParam(value = "idempotencyKey", required = false) String idempotencyKey,
            @RequestParam(value = "confirmarDuplicado", defaultValue = "false") boolean confirmarDuplicado,
            HttpSession session,
            RedirectAttributes ra
    ) {
        if (!ensureIngresoCompleto(id, ra)) {
            return redirectDetalle(id, "insumos");
        }

        List<Long> ids = (insumoIds != null && !insumoIds.isEmpty()) ? insumoIds : medicamentoIds;

        if (ids == null || ids.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona uno o m\u00e1s insumos antes de agregar.");
            return redirectDetalle(id, "insumos");
        }

        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        if (isDuplicateSubmission(session, id, "insumos", normalizedKey)) {
            return redirectDetalle(id, "insumos");
        }

        try {
            GmHabitacion actual = habitacionService.getOrThrow(id);
            List<String> duplicados = findExistingInsumoNames(actual, insumoIds, medicamentoIds);
            if (!confirmarDuplicado && !duplicados.isEmpty()) {
                ra.addFlashAttribute("showDuplicateItemModal", true);
                ra.addFlashAttribute("duplicateItemTitle", "Este insumo ya est\u00e1 en la cuenta");
                ra.addFlashAttribute("duplicateItemMessage", "Si contin\u00faas, se sumar\u00e1 cantidad sobre el item existente: " + String.join(" | ", duplicados));
                ra.addFlashAttribute("duplicateItemAction", "/gastos-medicos/habitaciones/" + id + "/hospitalizacion-insumos/agregar");
                ra.addFlashAttribute("duplicateItemSection", "#insumos");
                ra.addFlashAttribute("duplicateItemIdempotencyKey", normalizedKey);
                ra.addFlashAttribute("duplicateItemInsumoIds", insumoIds);
                ra.addFlashAttribute("duplicateItemMedicamentoIds", medicamentoIds);
                return redirectDetalle(id, "insumos");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "insumos");
        }

        try {
            List<String> agregados = new ArrayList<>();
            List<String> incrementados = new ArrayList<>();
            for (Long anyId : ids) {
                if (anyId == null) continue;

                if (insumoIds != null && !insumoIds.isEmpty()) {
                    Insumo insumo = insumoRepository.findById(anyId)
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
                } else {
                    Medicamento m = farmaciaInternaService.obtener(anyId);
                    agregados.add(safe(m.getNombre()));
                    if (findExistingInsumoCargo(habitacionService.getOrThrow(id), safe(m.getNombre()), safe(m.getPresentacion()), nz(m.getPrecioVenta())) != null) {
                        incrementados.add(safe(m.getNombre()));
                    }

                    habitacionService.agregarCargoExtraInsumo(
                            id,
                            m.getId(),
                            safe(m.getNombre()),
                            safe(m.getPresentacion()),
                            nz(m.getPrecioVenta()),
                            1
                    );
                }
            }

            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AGREGAR_INSUMO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(habitacionService.getOrThrow(id)),
                    "Se agregaron insumos a la cuenta.",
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra item = findGmCargoExtra(anterior, itemId);
            int actual = item != null && item.getCantidad() != null ? item.getCantidad() : 0;
            boolean eliminacionParcial = !eliminarTodo && cantidadAEliminar != null && cantidadAEliminar > 0 && cantidadAEliminar < actual;
            if (eliminacionParcial) {
                habitacionService.eliminarCargoExtra(id, itemId, cantidadAEliminar);
                GmHabitacion actualHabitacion = copyHabitacionGm(habitacionService.getOrThrow(id));
                GmHabitacion.CargoExtra itemActual = findGmCargoExtra(actualHabitacion, itemId);
                auditTrailService.registrarCambio(
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "REDUCIR_CANTIDAD_INSUMO",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(actualHabitacion),
                        "Se redujo la cantidad de un insumo de la cuenta.",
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
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "ELIMINAR_INSUMO",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(anterior),
                        "Se elimin\u00f3 un insumo de la cuenta.",
                        List.of(auditTrailService.cambioSimple(
                                "insumoEliminado",
                                "Insumo eliminado",
                                AuditoriaHelper.describeGmCargo(item),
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra itemAnterior = findGmCargoExtra(anterior, itemId);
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
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra itemActual = findGmCargoExtra(actual, itemId);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_INSUMO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se ajusto la cantidad de un insumo de la cuenta.",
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

        if (laboratorioIds == null || laboratorioIds.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona uno o m\u00e1s laboratorios antes de agregar.");
            return redirectDetalle(id, "laboratorios");
        }

        try {
            List<String> agregados = new ArrayList<>();
            for (Long labId : laboratorioIds) {
                if (labId == null) continue;

                Laboratorio lab = laboratorioRepository.findById(labId)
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
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AGREGAR_LABORATORIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(habitacionService.getOrThrow(id)),
                    "Se agregaron laboratorios a la cuenta.",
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra item = findGmCargoExtra(anterior, itemId);
            habitacionService.eliminarCargoExtra(id, itemId);
            auditTrailService.registrarEliminacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "ELIMINAR_LABORATORIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(anterior),
                    "Se elimin\u00f3 un laboratorio de la cuenta.",
                    List.of(auditTrailService.cambioSimple(
                            "laboratorioEliminado",
                            "Laboratorio eliminado",
                            AuditoriaHelper.describeGmCargo(item),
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra itemAnterior = findGmCargoExtra(anterior, itemId);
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
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion.CargoExtra itemActual = findGmCargoExtra(actual, itemId);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_LABORATORIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se ajusto la cantidad de un laboratorio de la cuenta.",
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
    // FARMACIA GLOBAL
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
            GmGastoFarmaciaItem existente = findExistingFarmaciaItem(
                    habitacionService.getOrThrow(id), origenNormalizado, medId);
            if (!confirmarDuplicado && existente != null) {
                ra.addFlashAttribute("showDuplicateItemModal", true);
                ra.addFlashAttribute("duplicateItemTitle", "Medicamento ya registrado");
                ra.addFlashAttribute("duplicateItemMessage", "Ya existe un registro de " + safe(existente.getNombre())
                        + " en la cuenta. Si continúas, se agregará una nueva línea con la cantidad indicada y la fecha y hora actuales.");
                ra.addFlashAttribute("duplicateItemConfirmLabel", "Sí, agregar otra dosis");
                ra.addFlashAttribute("duplicateItemAction", "/gastos-medicos/habitaciones/" + id + "/gastos-farmacia/agregar");
                ra.addFlashAttribute("duplicateItemSection", "#farmacia");
                ra.addFlashAttribute("duplicateItemIdempotencyKey", normalizedKey);
                ra.addFlashAttribute("duplicateItemInventarioOrigen", origenNormalizado);
                ra.addFlashAttribute("duplicateItemMedicamentoId", medId);
                ra.addFlashAttribute("duplicateItemCantidad", realQty);
                return redirectDetalle(id, "farmacia");
            }
            habitacionService.agregarGastoFarmacia(id, origenNormalizado, medId, realQty, clinicaId);
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmGastoFarmaciaItem agregado = findLastGmFarmaciaItem(actual);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AGREGAR_FARMACIA",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se agrego un cargo de farmacia a la cuenta.",
                    List.of(auditTrailService.cambioSimple(
                            "farmaciaAgregada",
                            "Cargo farmacia agregado",
                            null,
                            AuditoriaHelper.describeGmFarmacia(agregado),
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmGastoFarmaciaItem itemAnterior = findGmFarmaciaItem(anterior, itemId);
            habitacionService.ajustarCantidadGastoFarmacia(id, itemId, cambio);
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmGastoFarmaciaItem itemActual = findGmFarmaciaItem(actual, itemId);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AJUSTAR_CANTIDAD_FARMACIA",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se ajusto la cantidad de un cargo de farmacia.",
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmGastoFarmaciaItem item = findGmFarmaciaItem(anterior, itemId);
            int actual = item != null && item.getCantidad() != null ? item.getCantidad() : 0;
            boolean eliminacionParcial = !eliminarTodo && cantidadAEliminar != null && cantidadAEliminar > 0 && cantidadAEliminar < actual;
            if (eliminacionParcial) {
                habitacionService.eliminarGastoFarmacia(id, itemId, cantidadAEliminar);
                GmHabitacion actualHabitacion = copyHabitacionGm(habitacionService.getOrThrow(id));
                GmGastoFarmaciaItem itemActual = findGmFarmaciaItem(actualHabitacion, itemId);
                auditTrailService.registrarCambio(
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "REDUCIR_CANTIDAD_FARMACIA",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(actualHabitacion),
                        "Se redujo la cantidad de un cargo de farmacia.",
                        List.of(auditTrailService.cambioSimple(
                                "cantidadFarmacia",
                                "Cantidad farmacia",
                                item != null ? item.getCantidad() : null,
                                itemActual != null ? itemActual.getCantidad() : null,
                                "DISMINUCION"
                        ))
                );
            } else {
                habitacionService.eliminarGastoFarmacia(id, itemId);
                auditTrailService.registrarEliminacion(
                        "GASTOS MEDICOS",
                        "HABITACIONES",
                        "ELIMINAR_FARMACIA",
                        "GM_HABITACION",
                        id,
                        AuditoriaHelper.labelGmHabitacion(anterior),
                        "Se elimin\u00f3 un cargo de farmacia de la cuenta.",
                        List.of(auditTrailService.cambioSimple(
                                "farmaciaEliminada",
                                "Cargo farmacia eliminado",
                                AuditoriaHelper.describeGmFarmacia(item),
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
                        GmHonorarioMedicoItem.ORIGEN_BASE_DOCTORES,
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
                                    + "Confirma si deseas guardarlo como externo o agr\u00e9galo desde Doctores."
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
                        GmHonorarioMedicoItem.ORIGEN_MANUAL,
                        nz(monto)
                );
            }
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHonorarioMedicoItem agregado = findLastGmHonorario(actual);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "AGREGAR_HONORARIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se agreg\u00f3 un honorario m\u00e9dico a la cuenta.",
                    List.of(auditTrailService.cambioSimple(
                            "honorarioAgregado",
                            "Honorario agregado",
                            null,
                            AuditoriaHelper.describeGmHonorario(agregado),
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHonorarioMedicoItem itemAnterior = findGmHonorario(anterior, itemId);
            habitacionService.actualizarMontoHonorario(id, itemId, nz(monto));
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHonorarioMedicoItem itemActual = findGmHonorario(actual, itemId);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "ACTUALIZAR_HONORARIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se actualiz\u00f3 el monto de un honorario m\u00e9dico.",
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
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHonorarioMedicoItem item = findGmHonorario(anterior, itemId);
            habitacionService.eliminarHonorarioMedico(id, itemId);
            auditTrailService.registrarEliminacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "ELIMINAR_HONORARIO",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(anterior),
                    "Se elimin\u00f3 un honorario m\u00e9dico de la cuenta.",
                    List.of(auditTrailService.cambioSimple(
                            "honorarioEliminado",
                            "Honorario eliminado",
                            AuditoriaHelper.describeGmHonorario(item),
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
    // GUARDAR COSTO/DIAS
    // Ya no se cobra por d\u00eda. Se deja la ruta por compatibilidad.
    // =========================
    @PostMapping("/{id}/totales/habitacion")
    public String guardarHabitacion(
            @PathVariable Long id,
            @RequestParam(value = "costoHabitacion", required = false) BigDecimal costoHabitacion,
            @RequestParam(value = "diasHabitacion", required = false) Integer diasHabitacion,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.guardarCostoHabitacion(id, BigDecimal.ZERO, 0);
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "EDITAR_HABITACION",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(habitacionService.getOrThrow(id)),
                    "Se confirm\u00f3 la configuraci\u00f3n operativa de totales de la habitaci\u00f3n.",
                    List.of(auditTrailService.cambioSimple(
                            "totalesHabitacion",
                            "Configuraci\u00f3n de totales",
                            null,
                            "Sin cobro por d\u00eda activo en esta versi\u00f3n",
                            "CONFIGURACION"
                    ))
            );
            ra.addFlashAttribute("success", "Configuraci\u00f3n actualizada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "totales");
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
                "GASTOS MEDICOS",
                "HABITACIONES",
                "REGISTRAR_PAGO_PARCIAL",
                "GM_HABITACION",
                id,
                AuditoriaHelper.labelGmHabitacion(habitacionService.getOrThrow(id)),
                "Se registr\u00f3 un pago parcial en la cuenta.",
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

    // =========================
    // FINALIZAR
    // =========================
    @PostMapping("/{id}/finalizar")
    public String finalizar(
            @PathVariable Long id,
            @RequestParam(value = "costoHabitacion", required = false) BigDecimal costoHabitacion,
            @RequestParam(value = "diasHabitacion", required = false) Integer diasHabitacion,
            HttpSession session,
            RedirectAttributes ra
    ) {
        if (!ensureEgresoCompleto(id, ra)) {
            return redirectDetalle(id, "finalizar");
        }

        try {
            habitacionService.guardarCostoHabitacion(id, BigDecimal.ZERO, 0);

            GmHabitacion h = habitacionService.getOrThrow(id);

            ResumenCuenta resumen = buildResumen(h);
            resumen.resumenUuid = UUID.randomUUID().toString();
            resumen.tipoCierre = "FINALIZAR";

            session.setAttribute(resumenSessionKey(id), resumen);

            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "GENERAR_CIERRE",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(h),
                    "Se gener\u00f3 el resumen previo al cierre de la cuenta.",
                    List.of(auditTrailService.cambioSimple(
                            "totalCierre",
                            "Total de cierre",
                            null,
                            "Q. " + AuditoriaHelper.money(resumen.getTotalIntervencion()),
                            "RESUMEN"
                    ))
            );

            ra.addFlashAttribute("success", "Resumen generado. Falta realizar el cobro para finalizar la cuenta.");
            return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

        @PostMapping("/{id}/cobrar")
    public String cobrarYFinalizar(
            @PathVariable Long id,
            @RequestParam("metodoPago") MetodoPagoHospitalario metodoPago,
            @RequestParam(value = "numeroTransaccion", required = false) String numeroTransaccion,
            @RequestParam(value = "cuentaBancariaId", required = false) Long cuentaBancariaId,
            @RequestParam(value = "pagosMixtosJson", required = false) String pagosMixtosJson,
            @RequestParam(value = "voucher", required = false) MultipartFile voucher,
            HttpSession session,
            RedirectAttributes ra
    ) {
        try {
            GmHabitacion h = habitacionService.getOrThrow(id);

            Object obj = session.getAttribute(resumenSessionKey(id));
            if (!(obj instanceof ResumenCuenta resumen)) {
                ra.addFlashAttribute("error", "No se encontro un resumen pendiente de cobro.");
                return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";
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
                    nz(resumen.getTotalIntervencion())
            );

            persistResumenHistorico(h, resumen, resumen.resumenUuid);
            guardarCobroCuentaHospitalaria(
                    h,
                    resumen,
                    usuario,
                    pagosAplicados
            );

            registrarMovimientosCierre(h);
            notaOperatoriaCuentaService.finalizarCuenta(usuario.getClinica().getId(), h);
            habitacionService.finalizar(id);

            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "COBRAR_CUENTA",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(h),
                    "Se registr\u00f3 el cobro y cierre definitivo de la cuenta.",
                    construirCambiosCobroHospitalario(resumen, metodoPago, numeroTransaccion, pagosAplicados)
            );

            session.removeAttribute(resumenSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));

            ra.addFlashAttribute("success", "Cobro registrado y cuenta finalizada correctamente.");
            return "redirect:/gastos-medicos/habitaciones";

        } catch (Exception ex) {
            auditTrailService.registrarError(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "COBRAR_CUENTA",
                    "GM_HABITACION",
                    id,
                    "Habitaci\u00f3n #" + id,
                    "Fall? el cobro o cierre de la cuenta: " + safe(ex.getMessage()),
                    null
            );
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";
        }
    }

    private void registrarMovimientosCierre(GmHabitacion h) {
        if (h == null) return;

        int registrados = 0;

        for (GmHabitacion.CargoExtra cargo : safeCargoList(h.getCargosExtras())) {
            BigDecimal pu = cargoPrecio(cargo);
            int qty = cargoCantidad(cargo);
            if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal subtotal = pu.multiply(BigDecimal.valueOf(qty));
            String desc = joinDesc(cargoNombre(cargo), cargoPresentacion(cargo), qty);

            TipoMovimientoCuenta tipo = cargoTipoEs(cargo, "LABORATORIO")
                    ? TipoMovimientoCuenta.LABORATORIO
                    : TipoMovimientoCuenta.INSUMO;

            movimientoCuentaService.registrar(tipo, subtotal, desc, h);
            if (subtotal.compareTo(BigDecimal.ZERO) > 0) registrados++;
        }

        if (h.getGastosFarmacia() != null) {
            for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
                if (it == null) continue;

                BigDecimal pu = nz(it.getPrecioUnitario());
                int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
                if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

                BigDecimal subtotal = pu.multiply(BigDecimal.valueOf(qty));
                String desc = joinFarmaciaDesc(it.getNombre(), it.getPresentacion(), qty, it.getOrigen());

                movimientoCuentaService.registrar(TipoMovimientoCuenta.FARMACIA, subtotal, desc, h);
                if (subtotal.compareTo(BigDecimal.ZERO) > 0) registrados++;
            }
        }

        if (h.getHonorariosMedicos() != null) {
            for (GmHonorarioMedicoItem it : h.getHonorariosMedicos()) {
                if (it == null) continue;

                BigDecimal monto = nz(it.getMonto());
                if (monto.compareTo(BigDecimal.ZERO) <= 0) continue;

                String desc = joinHonorarioDesc(it.getDoctorNombre(), it.getCargo());
                movimientoCuentaService.registrar(TipoMovimientoCuenta.HONORARIO, monto, desc, h);
                if (monto.compareTo(BigDecimal.ZERO) > 0) registrados++;
            }
        }

        if (registrados == 0) {
            BigDecimal totalFarmacia = nz(h.getTotalGastosFarmacia());
            BigDecimal totalHonorarios = nz(h.getTotalHonorariosMedicos());

            movimientoCuentaService.registrar(
                    TipoMovimientoCuenta.FARMACIA,
                    totalFarmacia,
                    "Resumen Farmacia (cierre)",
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
        ResumenCuenta resumen = getResumenDesdeSessionOHistorico(session, id);
        if (resumen != null) {
            model.addAttribute("resumen", resumen);
            model.addAttribute("id", id);
            return VIEWS_BASE + "/resumen";
        }
        return redirectDetalle(id, "finalizar");
    }

    @GetMapping("/{id}/resumen/parcial/pdf")
    public String resumenParcialPdf(@PathVariable Long id, Model model) {
        GmHabitacion h = habitacionService.getOrThrow(id);
        ResumenCuenta resumen = buildResumen(h);
        model.addAttribute("resumen", resumen);
        return VIEWS_BASE + "/resumen-pdf";
    }

    @GetMapping("/{id}/resumen/pdf")
    public String resumenPdf(@PathVariable Long id, HttpSession session, Model model) {
        ResumenCuenta resumen = getResumenDesdeSessionOHistorico(session, id);
        if (resumen != null) {
            model.addAttribute("resumen", resumen);
            return VIEWS_BASE + "/resumen-pdf";
        }
        return "redirect:/gastos-medicos/habitaciones/" + id + "/resumen";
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
            ra.addFlashAttribute("error", "No es posible realizar esta acci\u00f3n sin Administrador.");
            return "redirect:/gastos-medicos/habitaciones/" + id;
        }

        try {
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            if (forzar) {
                habitacionService.limpiarHabitacionSinDevolverStock(id);
            } else {
                habitacionService.limpiarHabitacion(id);
            }
            session.removeAttribute(resumenSessionKey(id));
            auditTrailService.registrarEliminacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    forzar ? "LIMPIAR_CUENTA_FORZADO" : "LIMPIAR_CUENTA",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(anterior),
                    forzar
                            ? "Se limpi\u00f3 la cuenta completa de la habitaci\u00f3n sin devolver stock al inventario (modo forzado)."
                            : "Se limpi\u00f3 la cuenta completa de la habitaci\u00f3n y se devolvi\u00f3 stock al inventario.",
                    List.of(
                            auditTrailService.cambioSimple("pacienteNombre", "Paciente", anterior.getPacienteNombre(), null, "LIMPIEZA"),
                            auditTrailService.cambioSimple("totalIntervencion", "Total cuenta", anterior.getTotalIntervencion(), null, "LIMPIEZA")
                    )
            );
            if (forzar) {
                ra.addFlashAttribute("success", "Habitaci\u00f3n limpiada en modo forzado. No se devolvi\u00f3 stock al inventario.");
            } else {
                ra.addFlashAttribute("success", "Habitaci\u00f3n limpiada. La cuenta se descart\u00f3 y el stock regres\u00f3 al inventario.");
            }
        } catch (Exception ex) {
            if (!forzar) {
                ra.addFlashAttribute("error", ex.getMessage());
                ra.addFlashAttribute("forceCleanupDisponible", true);
                ra.addFlashAttribute("forceCleanupHabitacionId", id);
                ra.addFlashAttribute("forceCleanupMensaje", "No fue posible devolver uno o m\u00e1s items al inventario. Puedes forzar la limpieza sin devolver stock.");
            } else {
                ra.addFlashAttribute("error", ex.getMessage());
            }
        }
        return "redirect:/gastos-medicos/habitaciones/" + id;
    }

    @PostMapping("/{id}/eliminar-base")
    public String eliminarHabitacionBase(@PathVariable Long id, RedirectAttributes ra, HttpSession session) {
        if (!usuarioActualEsAdmin()) {
            ra.addFlashAttribute("error", "No es posible realizar esta acción sin Administrador.");
            return "redirect:/gastos-medicos/habitaciones";
        }

        try {
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            if (trimOrNull(anterior.getCuentaActivaUuid()) != null) {
                ra.addFlashAttribute("error", "No se puede eliminar la habitación porque tiene una cuenta activa.");
                return "redirect:/gastos-medicos/habitaciones";
            }

            habitacionService.eliminar(id);
            session.removeAttribute(resumenSessionKey(id));
            auditTrailService.registrarEliminacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "ELIMINAR_HABITACION_BASE",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(anterior),
                    "Se eliminó la habitación del catálogo base de Gastos Médicos.",
                    List.of(auditTrailService.cambioSimple("nombre", "Habitación", anterior.getNombre(), null, "ELIMINACION"))
            );
            ra.addFlashAttribute("success", "Habitación eliminada de la lista.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gastos-medicos/habitaciones";
    }

    @PostMapping("/{id}/trasladar")
    public String trasladarCuenta(@PathVariable Long id,
                                  @RequestParam("destinoId") Long destinoId,
                                  RedirectAttributes ra,
                                  HttpSession session) {
        try {
            GmHabitacion origen = copyHabitacionGm(habitacionService.getOrThrow(id));
            GmHabitacion destino = copyHabitacionGm(habitacionService.getOrThrow(destinoId));

            habitacionService.trasladarCuenta(id, destinoId);
            trasladarDatosTemporalesSesion(session, id, destinoId);

            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "TRASLADAR_CUENTA",
                    "GM_HABITACION",
                    destinoId,
                    AuditoriaHelper.labelGmHabitacion(habitacionService.getOrThrow(destinoId)),
                    "Se traslad\u00f3 la cuenta activa entre habitaciones de Gastos M\u00e9dicos.",
                    List.of(
                            auditTrailService.cambioSimple(
                                    "habitacionOrigen",
                                    "Habitaci\u00f3n origen",
                                    origen.getNombre(),
                                    null,
                                    "TRASLADO"
                            ),
                            auditTrailService.cambioSimple(
                                    "habitacionDestino",
                                    "Habitaci\u00f3n destino",
                                    null,
                                    destino.getNombre(),
                                    "TRASLADO"
                            )
                    )
            );

            ra.addFlashAttribute(
                    "success",
                    "Cuenta trasladada de " + safe(origen.getNombre()) + " a " + safe(destino.getNombre()) + "."
            );
        } catch (Exception ex) {
            auditTrailService.registrarError(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "TRASLADAR_CUENTA",
                    "GM_HABITACION",
                    id,
                    "Habitaci\u00f3n #" + id,
                    "Fall\u00f3 el traslado de cuenta: " + safe(ex.getMessage()),
                    null
            );
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gastos-medicos/habitaciones";
    }

    @PostMapping("/{id}/nota-importante")
    public String guardarNotaImportante(@PathVariable Long id,
                                        @RequestParam(value = "notaImportante", required = false) String notaImportante,
                                        RedirectAttributes ra) {
        try {
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            habitacionService.guardarNotaImportante(id, notaImportante);
            GmHabitacion actual = copyHabitacionGm(habitacionService.getOrThrow(id));
            auditTrailService.registrarCambio(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "GUARDAR_NOTA_IMPORTANTE",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(actual),
                    "Se actualiz\u00f3 la nota importante de la habitaci\u00f3n.",
                    List.of(auditTrailService.cambioSimple("notaImportante", "Nota importante", anterior.getNotaImportante(), actual.getNotaImportante(), "EDICION"))
            );
            ra.addFlashAttribute("success", "Nota importante actualizada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gastos-medicos/habitaciones";
    }

    @PostMapping("/{id}/nota-importante/eliminar")
    public String eliminarNotaImportante(@PathVariable Long id, RedirectAttributes ra) {
        try {
            GmHabitacion anterior = copyHabitacionGm(habitacionService.getOrThrow(id));
            habitacionService.eliminarNotaImportante(id);
            auditTrailService.registrarEliminacion(
                    "GASTOS MEDICOS",
                    "HABITACIONES",
                    "ELIMINAR_NOTA_IMPORTANTE",
                    "GM_HABITACION",
                    id,
                    AuditoriaHelper.labelGmHabitacion(anterior),
                    "Se elimin\u00f3 la nota importante de la habitaci\u00f3n.",
                    List.of(auditTrailService.cambioSimple("notaImportante", "Nota importante", anterior.getNotaImportante(), null, "ELIMINACION"))
            );
            ra.addFlashAttribute("success", "Nota importante eliminada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gastos-medicos/habitaciones";
    }

    // =========================
    // HELPERS
    // =========================
    private void trasladarDatosTemporalesSesion(HttpSession session, Long origenId, Long destinoId) {
        trasladarAtributoSesion(session, pagosSessionKey(origenId), pagosSessionKey(destinoId));
        trasladarAtributoSesion(session, resumenSessionKey(origenId), resumenSessionKey(destinoId));

        String prefijoOrigen = IDEMPOTENCY_SESSION_KEY_PREFIX + origenId + "_";
        String prefijoDestino = IDEMPOTENCY_SESSION_KEY_PREFIX + destinoId + "_";
        List<String> nombres = Collections.list(session.getAttributeNames());

        for (String nombre : nombres) {
            if (nombre.startsWith(prefijoDestino)) {
                session.removeAttribute(nombre);
            }
        }
        for (String nombre : nombres) {
            if (!nombre.startsWith(prefijoOrigen)) {
                continue;
            }
            Object valor = session.getAttribute(nombre);
            String sufijo = nombre.substring(prefijoOrigen.length());
            session.setAttribute(prefijoDestino + sufijo, valor);
            session.removeAttribute(nombre);
        }
    }

    private void trasladarAtributoSesion(HttpSession session, String origenKey, String destinoKey) {
        Object valor = session.getAttribute(origenKey);
        session.removeAttribute(destinoKey);
        if (valor != null) {
            session.setAttribute(destinoKey, valor);
        }
        session.removeAttribute(origenKey);
    }

    private GmHabitacion copyHabitacionGm(GmHabitacion source) {
        try {
            return objectMapper.readValue(objectMapper.writeValueAsString(source), GmHabitacion.class);
        } catch (Exception ex) {
            return source;
        }
    }

    private GmHabitacion.CargoExtra findGmCargoExtra(GmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getCargosExtras() == null) {
            return null;
        }
        for (GmHabitacion.CargoExtra item : habitacion.getCargosExtras()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private GmGastoFarmaciaItem findGmFarmaciaItem(GmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return null;
        }
        for (GmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private GmGastoFarmaciaItem findExistingFarmaciaItem(GmHabitacion habitacion, String origen, Long medicamentoId) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null || medicamentoId == null) {
            return null;
        }
        String normalizedOrigen = normalizeFarmaciaOrigen(origen, "INTERNA");
        for (GmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
            if (item == null) continue;
            if (!Objects.equals(item.getMedicamentoId(), medicamentoId)) continue;
            if (!Objects.equals(normalizeFarmaciaOrigen(item.getOrigen(), "INTERNA"), normalizedOrigen)) continue;
            return item;
        }
        return null;
    }

    private List<String> findExistingInsumoNames(GmHabitacion habitacion, List<Long> insumoIds, List<Long> medicamentoIds) {
        List<String> duplicados = new ArrayList<>();
        if (habitacion == null) {
            return duplicados;
        }
        if (insumoIds != null && !insumoIds.isEmpty()) {
            for (Long insumoId : insumoIds) {
                if (insumoId == null) continue;
                Insumo insumo = insumoRepository.findById(insumoId).orElse(null);
                if (insumo == null) continue;
                if (findExistingInsumoCargo(habitacion, safe(insumo.getTitulo()), safe(insumo.getDescripcion()), nz(insumo.getCosto())) != null) {
                    duplicados.add(safe(insumo.getTitulo()));
                }
            }
        } else if (medicamentoIds != null && !medicamentoIds.isEmpty()) {
            for (Long medicamentoId : medicamentoIds) {
                if (medicamentoId == null) continue;
                Medicamento m = farmaciaInternaService.obtener(medicamentoId);
                if (findExistingInsumoCargo(habitacion, safe(m.getNombre()), safe(m.getPresentacion()), nz(m.getPrecioVenta())) != null) {
                    duplicados.add(safe(m.getNombre()));
                }
            }
        }
        return duplicados;
    }

    private GmHabitacion.CargoExtra findExistingInsumoCargo(GmHabitacion habitacion, String nombre, String descripcion, BigDecimal precioUnitario) {
        if (habitacion == null || habitacion.getCargosExtras() == null) {
            return null;
        }
        for (GmHabitacion.CargoExtra cargo : habitacion.getCargosExtras()) {
            if (cargo == null || cargo.getTipo() != GmHabitacion.TipoCargoExtra.INSUMO) continue;
            if (!Objects.equals(trimOrNull(cargo.getNombre()), trimOrNull(nombre))) continue;
            if (!Objects.equals(trimOrNull(cargo.getDescripcion()), trimOrNull(descripcion))) continue;
            if (nz(cargo.getPrecioUnitario()).compareTo(nz(precioUnitario)) != 0) continue;
            return cargo;
        }
        return null;
    }

    private List<com.medident.medident.dto.AuditoriaCambioItem> buildInsumoAuditCambios(List<String> agregados, List<String> incrementados) {
        List<com.medident.medident.dto.AuditoriaCambioItem> cambios = new ArrayList<>();
        if (!agregados.isEmpty()) {
            cambios.add(auditTrailService.cambioSimple("insumosAgregados", "Insumos agregados", null, String.join(" | ", agregados), "ADICION"));
        }
        if (!incrementados.isEmpty()) {
            cambios.add(auditTrailService.cambioSimple("insumosIncrementados", "Insumos incrementados", null, String.join(" | ", incrementados), "INCREMENTO"));
        }
        return cambios;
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

    private GmGastoFarmaciaItem findLastGmFarmaciaItem(GmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null || habitacion.getGastosFarmacia().isEmpty()) {
            return null;
        }
        return habitacion.getGastosFarmacia().stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparing(GmGastoFarmaciaItem::getId))
                .orElse(null);
    }

    private GmHonorarioMedicoItem findGmHonorario(GmHabitacion habitacion, Long itemId) {
        if (habitacion == null || habitacion.getHonorariosMedicos() == null) {
            return null;
        }
        for (GmHonorarioMedicoItem item : habitacion.getHonorariosMedicos()) {
            if (item != null && Objects.equals(item.getId(), itemId)) {
                return item;
            }
        }
        return null;
    }

    private GmHonorarioMedicoItem findLastGmHonorario(GmHabitacion habitacion) {
        if (habitacion == null || habitacion.getHonorariosMedicos() == null || habitacion.getHonorariosMedicos().isEmpty()) {
            return null;
        }
        return habitacion.getHonorariosMedicos().stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparing(GmHonorarioMedicoItem::getId))
                .orElse(null);
    }

    private List<com.medident.medident.dto.AuditoriaCambioItem> construirCambiosCobroHospitalario(ResumenCuenta resumen,
                                                                                                   MetodoPagoHospitalario metodoPago,
                                                                                                   String numeroTransaccion,
                                                                                                   List<PagoSplitHospitalario> pagosAplicados) {
        List<com.medident.medident.dto.AuditoriaCambioItem> cambios = new ArrayList<>();
        cambios.add(auditTrailService.cambioSimple("tipoCierre", "Tipo de cierre", null, resumen != null ? resumen.getTipoCierre() : null, "CIERRE"));
        cambios.add(auditTrailService.cambioSimple("metodoPago", "M\u00e9todo de pago", null, metodoPago, "COBRO"));
        cambios.add(auditTrailService.cambioSimple("numeroTransaccion", "N\u00famero de transacci\u00f3n", null, numeroTransaccion, "COBRO"));
        cambios.add(auditTrailService.cambioSimple("totalIntervencion", "Total cobrado", null, resumen != null ? resumen.getTotalIntervencion() : null, "COBRO"));
        if (pagosAplicados != null && !pagosAplicados.isEmpty()) {
            List<String> pagos = new ArrayList<>();
            for (PagoSplitHospitalario pago : pagosAplicados) {
                if (pago == null) {
                    continue;
                }
                pagos.add(pago.metodoPago + " Q. " + AuditoriaHelper.money(pago.monto) + " TX: " + auditTrailService.enmascararNumeroTransaccion(pago.numeroTransaccion));
            }
            cambios.add(auditTrailService.cambioSimple("pagosAplicados", "Pagos aplicados", null, String.join(" | ", pagos), "COBRO"));
        }
        return cambios;
    }

    private Paciente buscarPacienteDuplicadoGm(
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

    private String buildMensajeDuplicadoGm(Paciente paciente) {
        String nombre = joinNombre(
                trimOrNull(paciente.getNombres()),
                trimOrNull(paciente.getApellidos())
        );

        String dpi = trimOrNull(paciente.getDpi());

        if (dpi != null) {
            return "Ya existe un paciente registrado con este DPI (" + dpi + "). Cambia a \"Paciente registrado\" y selecci\u00f3nalo.";
        }

        return "Ya existe un paciente muy similar en m\u00f3dulo Pacientes"
                + (nombre != null ? ": " + nombre : "")
                + ". Cambia a \"Paciente registrado\" y selecci\u00f3nalo para evitar duplicados.";
    }

    private Paciente crearPacienteDesdeGm(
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
            Paciente existente = buscarPacienteDuplicadoGm(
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

    private NameParts splitNombreCompletoGm(String nombreCompleto) {
        String limpio = trimOrNull(nombreCompleto);
        if (limpio == null) {
            return new NameParts(null, null);
        }

        String[] partes = limpio.split("\\s+");
        if (partes.length <= 1) {
            return new NameParts(limpio, null);
        }

        String apellidos = partes[partes.length - 1];
        String nombres = String.join(" ", java.util.Arrays.copyOf(partes, partes.length - 1)).trim();

        return new NameParts(trimOrNull(nombres), trimOrNull(apellidos));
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

    private static class NameParts {
        private final String nombres;
        private final String apellidos;

        private NameParts(String nombres, String apellidos) {
            this.nombres = nombres;
            this.apellidos = apellidos;
        }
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

    private ResumenCuenta buildResumen(GmHabitacion h) {
        ResumenCuenta r = new ResumenCuenta();

        r.resumenUuid = null;
        r.tipoCierre = "FINALIZAR";

        r.habitacionNombre = safe(h.getNombre());
        r.estadoAntes = (h.getEstado() == null ? "" : h.getEstado().name());

        r.pacienteNombre = safe(h.getPacienteNombre());
        r.pacienteEdad = (h.getPacienteEdad() == null ? 0 : h.getPacienteEdad());
        r.pacienteDpi = safe(h.getPacienteDpi());
        r.pacienteCorreo = safe(h.getPacienteCorreo());
        r.pacienteTelefono = safe(h.getPacienteTelefono());
        r.tituloProcedimiento = safe(h.getTituloProcedimiento());
        r.fechaHoraIngreso = h.getFechaHoraIngreso();
        r.fechaHoraEgreso = h.getFechaHoraEgreso();

        r.costoPorDia = BigDecimal.ZERO;
        r.diasHabitacion = 0;
        r.totalHabitacion = BigDecimal.ZERO;

        r.farmacia = new ArrayList<>();
        BigDecimal totalFarm = BigDecimal.ZERO;
        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        List<GmGastoFarmaciaItem> gf = (h.getGastosFarmacia() == null) ? List.of() : h.getGastosFarmacia();

        for (GmGastoFarmaciaItem it : gf) {
            if (it == null) continue;

            ResumenFarmaciaItem x = new ResumenFarmaciaItem();
            x.medicamentoId = it.getMedicamentoId();
            x.nombre = it.getNombre();
            x.presentacion = it.getPresentacion();
            x.origen = it.getOrigen();
            x.precioUnitario = nz(it.getPrecioUnitario());
            x.cantidad = (it.getCantidad() == null ? 0 : it.getCantidad());
            x.subtotal = x.precioUnitario.multiply(BigDecimal.valueOf(x.cantidad));

            totalFarm = totalFarm.add(x.subtotal);
            if (isFarmaciaPublicoOrigen(x.origen)) {
                totalFarmaciaPublico = totalFarmaciaPublico.add(x.subtotal);
            } else {
                totalFarmaciaGlobal = totalFarmaciaGlobal.add(x.subtotal);
            }
            r.farmacia.add(x);
        }
        r.totalFarmacia = totalFarm;
        r.totalFarmaciaGlobal = totalFarmaciaGlobal;
        r.totalFarmaciaPublico = totalFarmaciaPublico;

        r.honorarios = new ArrayList<>();
        BigDecimal totalHon = BigDecimal.ZERO;
        List<GmHonorarioMedicoItem> hm = (h.getHonorariosMedicos() == null) ? List.of() : h.getHonorariosMedicos();

        for (GmHonorarioMedicoItem it : hm) {
            if (it == null) continue;

            ResumenHonorarioItem x = new ResumenHonorarioItem();
            x.doctorId = it.getDoctorId();
            x.doctorNombre = it.getDoctorNombre();
            x.cargo = it.getCargo();
            x.origen = it.getOrigen();
            x.monto = nz(it.getMonto());

            totalHon = totalHon.add(x.monto);
            r.honorarios.add(x);
        }
        r.totalHonorarios = totalHon;

        r.insumos = new ArrayList<>();
        r.laboratorios = new ArrayList<>();

        BigDecimal totalInsumosCalc = BigDecimal.ZERO;
        BigDecimal totalLaboratoriosCalc = BigDecimal.ZERO;

        for (GmHabitacion.CargoExtra cargo : safeCargoList(h.getCargosExtras())) {
            ResumenInsumoItem x = new ResumenInsumoItem();
            x.nombre = cargoNombre(cargo);
            x.presentacion = cargoPresentacion(cargo);
            x.precioUnitario = cargoPrecio(cargo);
            x.cantidad = cargoCantidad(cargo);
            x.subtotal = x.precioUnitario.multiply(BigDecimal.valueOf(x.cantidad));

            if (cargoTipoEs(cargo, "LABORATORIO")) {
                r.laboratorios.add(x);
                totalLaboratoriosCalc = totalLaboratoriosCalc.add(x.subtotal);
            } else {
                r.insumos.add(x);
                totalInsumosCalc = totalInsumosCalc.add(x.subtotal);
            }
        }

        r.totalInsumos = totalInsumosCalc;
        r.totalLaboratorios = totalLaboratoriosCalc;

        r.totalIntervencion = r.totalFarmacia
                .add(r.totalHonorarios)
                .add(r.totalInsumos)
                .add(r.totalLaboratorios);

        return r;
    }

    private List<GmHabitacion.CargoExtra> filtrarCargos(List<GmHabitacion.CargoExtra> cargos, String tipo) {
        List<GmHabitacion.CargoExtra> out = new ArrayList<>();
        for (GmHabitacion.CargoExtra cargo : safeCargoList(cargos)) {
            if (cargoTipoEs(cargo, tipo)) {
                out.add(cargo);
            }
        }
        return out;
    }

    private List<GmHabitacion.CargoExtra> safeCargoList(List<GmHabitacion.CargoExtra> cargos) {
        return cargos == null ? new ArrayList<>() : cargos;
    }

    private boolean cargoTipoEs(GmHabitacion.CargoExtra cargo, String tipo) {
        if (cargo == null || tipo == null) return false;
        String current = readEnumNameField(cargo, "tipo");
        return tipo.equalsIgnoreCase(current);
    }

    private String cargoNombre(GmHabitacion.CargoExtra cargo) {
        return firstNonBlank(
                readStringField(cargo, "nombre"),
                readStringField(cargo, "titulo")
        );
    }

    private String cargoPresentacion(GmHabitacion.CargoExtra cargo) {
        return firstNonBlank(
                readStringField(cargo, "presentacion"),
                readStringField(cargo, "descripcion")
        );
    }

    private BigDecimal cargoPrecio(GmHabitacion.CargoExtra cargo) {
        return firstNonNullBigDecimal(
                readBigDecimalField(cargo, "precio"),
                readBigDecimalField(cargo, "precioUnitario"),
                readBigDecimalField(cargo, "costoUnitario"),
                readBigDecimalField(cargo, "costo")
        );
    }

    private int cargoCantidad(GmHabitacion.CargoExtra cargo) {
        Integer cantidad = firstNonNullInt(readIntegerField(cargo, "cantidad"));
        return cantidad == null ? 0 : cantidad;
    }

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

    private boolean ensureIngresoCompleto(Long id, RedirectAttributes ra) {
        GmHabitacion habitacion = habitacionService.getOrThrow(id);
        if (habitacion != null && habitacion.getFechaHoraIngreso() != null) {
            return true;
        }
        ra.addFlashAttribute("showIngresoRequeridoModal", true);
        return false;
    }

    private boolean ensureEgresoCompleto(Long id, RedirectAttributes ra) {
        GmHabitacion habitacion = habitacionService.getOrThrow(id);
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
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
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

    private static BigDecimal nz(BigDecimal v) {
        return (v == null) ? BigDecimal.ZERO : v;
    }

    private static String joinDesc(String nombre, String presentacion, int qty) {
        String base = ((nombre == null ? "" : nombre.trim()) + " " + (presentacion == null ? "" : presentacion.trim())).trim();
        if (base.isBlank()) return "x" + qty;
        return base + " x" + qty;
    }

    private static String joinFarmaciaDesc(String nombre, String presentacion, int qty, String origen) {
        String base = joinDesc(nombre, presentacion, qty);
        String origenNorm = origen == null ? "" : origen.trim().toUpperCase(Locale.ROOT);
        if (origenNorm.isBlank()) {
            return base;
        }
        return base + " [ORIGEN=" + origenNorm + "]";
    }

    private static String joinHonorarioDesc(String doctor, String cargo) {
        String d = doctor == null ? "" : doctor.trim();
        String c = cargo == null ? "" : cargo.trim();

        if (!d.isBlank() && !c.isBlank()) return d + " - " + c;
        if (!d.isBlank()) return d;
        if (!c.isBlank()) return c;
        return null;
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

    private static String firstNonBlank(String... vals) {
        if (vals == null) return null;
        for (String v : vals) {
            if (v != null && !v.trim().isBlank()) return v.trim();
        }
        return null;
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

    private void actualizarMontoHonorarioGm(GmHabitacion habitacion, Long itemId, BigDecimal monto) {
        if (habitacion == null || itemId == null) {
            throw new IllegalArgumentException("No se encontr? el honorario a actualizar.");
        }

        List<GmHonorarioMedicoItem> honorarios = habitacion.getHonorariosMedicos();
        if (honorarios == null || honorarios.isEmpty()) {
            throw new IllegalArgumentException("La habitaci\u00f3n no tiene honorarios registrados.");
        }

        GmHonorarioMedicoItem target = null;
        for (GmHonorarioMedicoItem item : honorarios) {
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

    private ResumenCuenta getResumenDesdeSessionOHistorico(HttpSession session, Long habitacionId) {
        Object obj = session.getAttribute(resumenSessionKey(habitacionId));
        if (obj instanceof ResumenCuenta resumen) {
            return resumen;
        }

        return resumenHistoricoRepository.findTopByHabitacionIdOrderByFechaFinalizacionDesc(habitacionId)
                .map(this::buildResumenDesdeHistorico)
                .orElse(null);
    }

    private void persistResumenHistorico(GmHabitacion h, ResumenCuenta resumen, String resumenUuid) {
        if (h == null || resumen == null) {
            return;
        }

        GmResumenHistorico entity = new GmResumenHistorico();
        entity.setResumenUuid(trimOrNull(resumenUuid));
        entity.setFechaFinalizacion(LocalDateTime.now());

        entity.setHabitacionId(h.getId());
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
        entity.setDiagnostico(safe(h.getTituloProcedimiento()));
        entity.setPlanTratamiento(safe(h.getPlanTratamiento()));

        entity.setTotalFarmacia(nz(resumen.getTotalFarmacia()));
        entity.setTotalInsumos(nz(resumen.getTotalInsumos()));
        entity.setTotalLaboratorios(nz(resumen.getTotalLaboratorios()));
        entity.setTotalHonorarios(nz(resumen.getTotalHonorarios()));
        entity.setTotalGeneral(nz(resumen.getTotalIntervencion()));

        entity.setFarmaciaDetalleJson(writeJson(safeListFarmacia(resumen.getFarmacia())));
        entity.setInsumosDetalleJson(writeJson(safeListInsumos(resumen.getInsumos())));
        entity.setLaboratoriosDetalleJson(writeJson(safeListInsumos(resumen.getLaboratorios())));
        entity.setHonorariosDetalleJson(writeJson(safeListHonorarios(resumen.getHonorarios())));

        resumenHistoricoRepository.save(entity);
    }

    private void guardarCobroCuentaHospitalaria(
            GmHabitacion h,
            ResumenCuenta resumen,
            Usuario usuario,
            List<PagoSplitHospitalario> pagosAplicados
    ) throws Exception {
        MetodoPagoHospitalario metodoPrincipal = resolveMetodoPrincipal(pagosAplicados);

        CobroCuentaHospitalaria cobro = new CobroCuentaHospitalaria();
        cobro.setClinica(usuario.getClinica());
        cobro.setModulo(CobroCuentaHospitalaria.ModuloCuentaHospitalaria.GASTOS_MEDICOS);
        cobro.setAccion(CobroCuentaHospitalaria.AccionCuentaHospitalaria.FINALIZAR);

        cobro.setResumenUuid(resumen.resumenUuid);
        cobro.setFechaHora(LocalDateTime.now());

        cobro.setHabitacionId(h.getId());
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
        cobro.setDiagnostico(safe(h.getTituloProcedimiento()));

        cobro.setMetodoPago(metodoPrincipal);
        cobro.setTotal(nz(resumen.getTotalIntervencion()));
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
            throw new IllegalArgumentException("Debes seleccionar un m\u00e9todo de pago.");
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
                    throw new IllegalArgumentException("Debes ingresar el n\u00famero de transacci\u00f3n.");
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
                        .orElseThrow(() -> new IllegalArgumentException("La cuenta bancaria seleccionada no es v\u00e1lida."));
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
                throw new IllegalArgumentException("Cada pago con tarjeta o transferencia en mixto requiere transacci\u00f3n.");
            }

            if (split.metodoPago == MetodoPagoHospitalario.TRANSFERENCIA) {
                Long cuentaId = firstLong(row, "cuentaBancariaId", "cuentaId", "bankAccountId");
                if (cuentaId == null) {
                    throw new IllegalArgumentException("Cada transferencia en mixto requiere cuenta bancaria.");
                }
                split.cuentaBancaria = cuentaBancariaFarmaciaRepository
                        .findByIdAndClinica_Id(cuentaId, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException("La cuenta bancaria seleccionada no es v\u00e1lida."));
            }

            out.add(split);
            acumulado = acumulado.add(split.monto);
        }

        if (out.size() < 2) {
            throw new IllegalArgumentException("El cobro mixto requiere al menos dos m\u00e9todos con monto.");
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

    private Usuario getUsuarioActual() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return null;
            }

            String username = auth.getName();
            if (username == null || username.isBlank()) {
                return null;
            }

            return usuarioRepository.findByUsername(username).orElse(null);
        } catch (Exception ex) {
            return null;
        }
    }

    private ResumenCuenta buildResumenDesdeHistorico(GmResumenHistorico historico) {
        if (historico == null) {
            return null;
        }

        ResumenCuenta r = new ResumenCuenta();
        r.resumenUuid = safe(historico.getResumenUuid());
        r.tipoCierre = "FINALIZAR";
        r.habitacionNombre = safe(historico.getHabitacionNombre());
        r.estadoAntes = "FINALIZADA";

        r.pacienteNombre = safe(historico.getPacienteNombre());
        r.pacienteEdad = historico.getPacienteEdad();
        r.pacienteDpi = safe(historico.getPacienteDpi());
        r.pacienteCorreo = safe(historico.getPacienteCorreo());
        r.pacienteTelefono = safe(historico.getPacienteTelefono());
        r.tituloProcedimiento = safe(historico.getDiagnostico());

        r.costoPorDia = BigDecimal.ZERO;
        r.diasHabitacion = 0;
        r.totalHabitacion = BigDecimal.ZERO;

        r.totalFarmacia = nz(historico.getTotalFarmacia());
        r.totalInsumos = nz(historico.getTotalInsumos());
        r.totalLaboratorios = nz(historico.getTotalLaboratorios());
        r.totalHonorarios = nz(historico.getTotalHonorarios());
        r.totalIntervencion = nz(historico.getTotalGeneral());

        r.farmacia = readFarmaciaItems(historico.getFarmaciaDetalleJson());
        r.totalFarmaciaGlobal = calcularTotalFarmaciaGlobalDesdeResumen(r.farmacia);
        r.totalFarmaciaPublico = calcularTotalFarmaciaPublicoDesdeResumen(r.farmacia);
        r.insumos = readInsumoItems(historico.getInsumosDetalleJson());
        r.laboratorios = readInsumoItems(historico.getLaboratoriosDetalleJson());
        r.honorarios = readHonorarioItems(historico.getHonorariosDetalleJson());

        return r;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo guardar el resumen hist\u00f3rico.", ex);
        }
    }

    private List<ResumenFarmaciaItem> readFarmaciaItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<ResumenFarmaciaItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            ResumenFarmaciaItem item = new ResumenFarmaciaItem();
            item.medicamentoId = firstLong(row, "medicamentoId", "itemId", "productoId");
            item.nombre = firstText(row, "nombre", "item", "medicamento", "producto", "descripcion");
            item.presentacion = firstText(row, "presentacion", "detalle", "descripcion", "tipo");
            item.origen = firstText(row, "origen", "source", "tipoOrigen");
            item.precioUnitario = firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario");
            item.cantidad = firstInteger(row, "cantidad", "cant", "unidades");
            item.subtotal = firstBigDecimal(row, "subtotal", "total", "importe", "monto");
            out.add(item);
        }

        return out;
    }

    private List<ResumenHonorarioItem> readHonorarioItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<ResumenHonorarioItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            ResumenHonorarioItem item = new ResumenHonorarioItem();
            item.doctorId = asLong(row.get("doctorId"));
            item.doctorNombre = firstText(row, "doctorNombre", "nombreDoctor", "doctor", "nombre", "medico");
            item.cargo = firstText(row, "cargo", "rol", "especialidad", "puesto");
            item.origen = firstText(row, "origen", "source", "tipoOrigen");
            item.monto = firstBigDecimal(row, "monto", "subtotal", "total", "importe", "valor");
            out.add(item);
        }

        return out;
    }

    private List<ResumenInsumoItem> readInsumoItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<ResumenInsumoItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            ResumenInsumoItem item = new ResumenInsumoItem();
            item.nombre = firstText(row, "nombre", "item", "insumo", "laboratorio", "descripcion");
            item.presentacion = firstText(row, "presentacion", "detalle", "descripcion", "tipo");
            item.precioUnitario = firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario");
            item.cantidad = firstInteger(row, "cantidad", "cant", "unidades");
            item.subtotal = firstBigDecimal(row, "subtotal", "total", "importe", "monto");
            out.add(item);
        }

        return out;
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

    private Integer firstInteger(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value != null) {
                return asInteger(value);
            }
        }
        return 0;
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
        if (value == null) {
            return null;
        }
        String out = String.valueOf(value).trim();
        return out.isEmpty() ? null : out;
    }

    private Integer asInteger(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            String raw = String.valueOf(value).trim().replace(",", "");
            if (raw.isEmpty()) {
                return 0;
            }
            return new BigDecimal(raw).intValue();
        } catch (Exception ex) {
            return 0;
        }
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
            if (raw.isEmpty()) {
                return null;
            }
            return new BigDecimal(raw).longValue();
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean usuarioActualEsAdmin() {
        Usuario usuario = getUsuarioActual();
        return usuario != null && usuario.esAdmin();
    }

    private BigDecimal calcularTotalFarmaciaGlobal(GmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;
        for (GmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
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

    private BigDecimal calcularTotalFarmaciaPublico(GmHabitacion habitacion) {
        if (habitacion == null || habitacion.getGastosFarmacia() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;
        for (GmGastoFarmaciaItem item : habitacion.getGastosFarmacia()) {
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

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            String raw = String.valueOf(value).trim()
                    .replace("Q.", "")
                    .replace("Q", "")
                    .replace(",", "");
            if (raw.isEmpty()) {
                return BigDecimal.ZERO;
            }
            return new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private List<ResumenFarmaciaItem> safeListFarmacia(List<ResumenFarmaciaItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    private BigDecimal calcularTotalFarmaciaGlobalDesdeResumen(List<ResumenFarmaciaItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (ResumenFarmaciaItem it : safeListFarmacia(items)) {
            if (it == null || isFarmaciaPublicoOrigen(it.origen)) {
                continue;
            }
            total = total.add(nz(it.subtotal));
        }
        return total;
    }

    private BigDecimal calcularTotalFarmaciaPublicoDesdeResumen(List<ResumenFarmaciaItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (ResumenFarmaciaItem it : safeListFarmacia(items)) {
            if (it == null || !isFarmaciaPublicoOrigen(it.origen)) {
                continue;
            }
            total = total.add(nz(it.subtotal));
        }
        return total;
    }

    private boolean isFarmaciaPublicoOrigen(String origen) {
        return "EXTERNA".equalsIgnoreCase(trimOrNull(origen));
    }

    private List<ResumenHonorarioItem> safeListHonorarios(List<ResumenHonorarioItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    private List<ResumenInsumoItem> safeListInsumos(List<ResumenInsumoItem> items) {
        return items == null ? new ArrayList<>() : items;
    }

    // =========================
    // DTO RESUMEN
    // =========================
    public static class ResumenCuenta {
        private String resumenUuid;
        private String tipoCierre;

        private String habitacionNombre;
        private String estadoAntes;

        private BigDecimal totalLaboratorios;
        private List<ResumenInsumoItem> laboratorios;

        private String pacienteNombre;
        private Integer pacienteEdad;
        private String pacienteDpi;
        private String pacienteCorreo;
        private String pacienteTelefono;
        private String tituloProcedimiento;

        private BigDecimal totalFarmacia;
        private BigDecimal totalFarmaciaGlobal;
        private BigDecimal totalFarmaciaPublico;
        private BigDecimal totalHonorarios;
        private BigDecimal totalInsumos;
        private BigDecimal costoPorDia;
        private Integer diasHabitacion;
        private BigDecimal totalHabitacion;
        private BigDecimal totalIntervencion;

        private List<ResumenFarmaciaItem> farmacia;
        private List<ResumenHonorarioItem> honorarios;
        private List<ResumenInsumoItem> insumos;

        private LocalDateTime fechaHoraIngreso;
        private LocalDateTime fechaHoraEgreso;

        public String getResumenUuid() {
            return resumenUuid;
        }

        public String getTipoCierre() {
            return tipoCierre;
        }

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

        public BigDecimal getTotalFarmaciaGlobal() {
            return totalFarmaciaGlobal;
        }

        public BigDecimal getTotalFarmaciaPublico() {
            return totalFarmaciaPublico;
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

        public BigDecimal getTotalLaboratorios() {
            return totalLaboratorios;
        }

        public List<ResumenInsumoItem> getLaboratorios() {
            return laboratorios;
        }

        public LocalDateTime getFechaHoraIngreso() {
            return fechaHoraIngreso;
        }

        public LocalDateTime getFechaHoraEgreso() {
            return fechaHoraEgreso;
        }
    }

    public static class ResumenFarmaciaItem {
        private Long medicamentoId;
        private String nombre;
        private String presentacion;
        private String origen;
        private BigDecimal precioUnitario;
        private Integer cantidad;
        private BigDecimal subtotal;

        public Long getMedicamentoId() { return medicamentoId; }

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public BigDecimal getPrecioUnitario() {
            return precioUnitario;
        }

        public String getOrigen() {
            return origen;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }
    }

    public static class ResumenHonorarioItem {
        private Long doctorId;
        private String doctorNombre;
        private String cargo;
        private String origen;
        private BigDecimal monto;

        public Long getDoctorId() {
            return doctorId;
        }

        public String getDoctorNombre() {
            return doctorNombre;
        }

        public String getCargo() {
            return cargo;
        }

        public String getOrigen() {
            return origen;
        }

        public BigDecimal getMonto() {
            return monto;
        }
    }

    public static class ResumenInsumoItem {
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

    // =========================
    // PAGO PARCIAL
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

    private boolean isFarmaciaPublicoMovimiento(GmMovimientoCuenta mov) {
        if (mov == null || mov.getTipo() != TipoMovimientoCuenta.FARMACIA) {
            return false;
        }
        String descripcion = mov.getDescripcion();
        return descripcion != null
                && descripcion.toUpperCase(Locale.ROOT).contains("[ORIGEN=EXTERNA]");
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

        for (GmMovimientoCuenta mov : movimientoRepo.listarPorRango(desde, hasta, null)) {
            if (mov == null || mov.getMonto() == null || mov.getTipo() == null) {
                continue;
            }

            Long habitacionId = mov.getHabitacionId();
            String nombre = mov.getHabitacionNombre() == null ? "" : mov.getHabitacionNombre().trim().toLowerCase(Locale.ROOT);

            boolean esEmergencia = habitacionId != null
                    && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET;

            if (esEmergencia || nombre.startsWith("emergencia")) {
                continue;
            }

            BigDecimal monto = mov.getMonto();
            totalGeneral = totalGeneral.add(monto);

            if (mov.getTipo() == TipoMovimientoCuenta.FARMACIA) {
                totalFarmacia = totalFarmacia.add(monto);
                if (isFarmaciaPublicoMovimiento(mov)) {
                    totalFarmaciaPublico = totalFarmaciaPublico.add(monto);
                } else {
                    totalFarmaciaGlobal = totalFarmaciaGlobal.add(monto);
                }
            }
            if (mov.getTipo() == TipoMovimientoCuenta.HOSPITALIZACION || mov.getTipo() == TipoMovimientoCuenta.INSUMO) {
                totalHospInsumos = totalHospInsumos.add(monto);
            }
            if (mov.getTipo() == TipoMovimientoCuenta.LABORATORIO) {
                totalLaboratorios = totalLaboratorios.add(monto);
            }
            if (mov.getTipo() == TipoMovimientoCuenta.HONORARIO) {
                totalHonorarios = totalHonorarios.add(monto);
            }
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
                "/gastos-medicos/historial/excel?vista=general&modulo=gastos-medicos&periodo=dia&desde=" + fecha + "&hasta=" + fecha);

        model.addAttribute("rfPdfUrl",
                "/gastos-medicos/historial/pdf-todos?modulo=gastos-medicos&periodo=dia&desde=" + fecha + "&hasta=" + fecha);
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



