package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.*;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class GmHabitacionService {

    private static final Logger log = LoggerFactory.getLogger(GmHabitacionService.class);

    private final GmFarmaciaInternaService farmaciaInternaService;
    private final GmHabitacionStoreRepository storeRepo;
    private final CalProcedimientoRepository calProcedimientoRepository;
    private final ObjectMapper objectMapper;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;

    // ✅ Para registrar en módulo Pacientes
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;

    // Cache en memoria (para velocidad), pero persistimos cada cambio
    private final Map<Long, GmHabitacion> db = new ConcurrentHashMap<>();
    private final Map<Long, GmHabitacion> cache = db;

    // Histórico en memoria (si lo usas en UI después)
    private final List<GmHabitacion> historicoFinalizadas = Collections.synchronizedList(new ArrayList<>());

    private final AtomicLong habitacionSeq = new AtomicLong(100);
    private final AtomicLong farmaciaItemSeq = new AtomicLong(1);
    private final AtomicLong honorarioItemSeq = new AtomicLong(1);

    private static final String ORIGEN_INTERNA = "INTERNA";
    private static final String ORIGEN_ENFERMERIA = "ENFERMERIA";
    private static final String ORIGEN_EXTERNA = "EXTERNA";
    private static final String ORIGEN_SALA_OPERACIONES = "SALA_OPERACIONES";

    public GmHabitacionService(
            GmFarmaciaInternaService farmaciaInternaService,
            GmHabitacionStoreRepository storeRepo,
            CalProcedimientoRepository calProcedimientoRepository,
            ObjectMapper objectMapper,
            MedicamentoRepository medicamentoRepository,
            InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.farmaciaInternaService = farmaciaInternaService;
        this.storeRepo = storeRepo;
        this.calProcedimientoRepository = calProcedimientoRepository;
        this.objectMapper = objectMapper;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PostConstruct
    public void initFromDb() {
        List<GmHabitacionStore> all = storeRepo.findAll();
        long maxId = 100;

        for (GmHabitacionStore row : all) {
            try {
                GmHabitacion h = objectMapper.readValue(row.getPayloadJson(), GmHabitacion.class);
                if (h.getId() == null) h.setId(row.getId());

                ensureCollections(h);
                ensureNumericDefaults(h);
                if (h.getEstado() == null) h.setEstado(GmHabitacion.Estado.DISPONIBLE);

                safeRecalcular(h, "initFromDb");
                db.put(h.getId(), h);

                if (h.getId() != null) maxId = Math.max(maxId, h.getId());
            } catch (Exception ex) {
                log.error("No se pudo cargar gm_habitacion_store id={}: {}", row.getId(), ex.getMessage(), ex);
            }
        }

        habitacionSeq.set(maxId);
        log.info("GmHabitacionService initFromDb: {} habitaciones cargadas. Seq={}", db.size(), habitacionSeq.get());
    }

    // ==========================================================
// Integración Emergencia -> Gastos Médicos (Encamamiento)
// ==========================================================
    public void recibirDesdeEmergencia(
            Long gmHabitacionId,
            EmHabitacion em,
            List<TrasladoInsumoItem> insumosTrasladados
    ) {
        if (gmHabitacionId == null) {
            throw new IllegalArgumentException("Habitación de gastos médicos requerida.");
        }
        if (em == null) {
            throw new IllegalArgumentException("Habitación de emergencia requerida.");
        }

        GmHabitacion gm = getOrThrow(gmHabitacionId);

        ensureCollections(gm);
        ensureNumericDefaults(gm);

        if (gm.getEstado() != null && gm.getEstado() != GmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("La habitación de gastos médicos seleccionada no está disponible.");
        }

        gm.setPacienteNombre(trimOrNull(em.getPacienteNombre()));
        gm.setPacienteEdad(em.getPacienteEdad());
        gm.setPacienteDpi(trimOrNull(em.getPacienteDpi()));
        gm.setPacienteTelefono(trimOrNull(em.getPacienteTelefono()));
        gm.setPacienteCorreo(trimOrNull(em.getPacienteCorreo()));
        gm.setTituloProcedimiento(trimOrNull(em.getDiagnostico()));
        gm.setPlanTratamiento(trimOrNull(em.getPlanTratamiento()));

        if (gm.getGastosFarmacia() == null) {
            gm.setGastosFarmacia(new ArrayList<>());
        }
        if (gm.getHonorariosMedicos() == null) {
            gm.setHonorariosMedicos(new ArrayList<>());
        }

        // =========================
        // FARMACIA
        // =========================
        if (em.getGastosFarmacia() != null) {
            for (EmGastoFarmaciaItem src : em.getGastosFarmacia()) {
                if (src == null) continue;

                GmGastoFarmaciaItem dst = new GmGastoFarmaciaItem();
                dst.setId(farmaciaItemSeq.getAndIncrement());
                dst.setMedicamentoId(src.getMedicamentoId());
                dst.setNombre(src.getNombre());
                dst.setPresentacion(src.getPresentacion());
                dst.setPrecioUnitario(src.getPrecioUnitario() == null ? BigDecimal.ZERO : src.getPrecioUnitario());
                dst.setCantidad(src.getCantidad() == null ? 0 : src.getCantidad());
                dst.setOrigen(normalizarOrigen(src.getOrigen(), ORIGEN_ENFERMERIA));

                gm.getGastosFarmacia().add(dst);
            }
        }

        // =========================
        // HONORARIOS
        // =========================
        if (em.getHonorariosMedicos() != null) {
            for (EmHonorarioMedicoItem src : em.getHonorariosMedicos()) {
                if (src == null) continue;

                GmHonorarioMedicoItem dst = new GmHonorarioMedicoItem();
                dst.setId(honorarioItemSeq.getAndIncrement());
                dst.setDoctorNombre(trimOrNull(src.getDoctorNombre()));
                dst.setCargo(trimOrNull(src.getCargo()));
                dst.setMonto(src.getMonto() == null ? BigDecimal.ZERO : src.getMonto());

                gm.getHonorariosMedicos().add(dst);
            }
        }

        // =========================
        // INSUMOS TRASLADADOS
        // Nota:
        // En GM los insumos viven en sesión, no en GmHabitacion.
        // Por eso aquí no se guardan directamente en la entidad;
        // el controller de Emergencia los debe inyectar a la sesión de GM.
        // Este bloque queda intencionalmente sin persistir en la entidad.
        // =========================

        if (gm.getEstado() == null || gm.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            gm.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(gm, "recibirDesdeEmergencia");
        persist(gm);
    }

    public static class TrasladoInsumoItem {
        private Long insumoId;
        private String nombre;
        private String presentacion;
        private BigDecimal precio;
        private Integer cantidad;

        public Long getInsumoId() {
            return insumoId;
        }

        public void setInsumoId(Long insumoId) {
            this.insumoId = insumoId;
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public void setPresentacion(String presentacion) {
            this.presentacion = presentacion;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public void setPrecio(BigDecimal precio) {
            this.precio = precio;
        }

        public Integer getCantidad() {
            return cantidad;
        }

        public void setCantidad(Integer cantidad) {
            this.cantidad = cantidad;
        }
    }


    // =========================
    // CRUD
    // =========================
    public List<GmHabitacion> listar() {
        List<GmHabitacion> out = new ArrayList<>(db.values());
        out.sort(Comparator.comparing(GmHabitacion::getId));
        return out;
    }

    // ✅ Necesario para CitaController (arregla cannot find symbol listarDisponibles)
    public List<GmHabitacion> listarDisponibles() {
        List<GmHabitacion> out = new ArrayList<>();
        for (GmHabitacion h : db.values()) {
            if (h == null) continue;
            if (h.getEstado() == GmHabitacion.Estado.DISPONIBLE) out.add(h);
        }
        out.sort(Comparator.comparing(GmHabitacion::getId));
        return out;
    }

    public void crear(String nombre) {
        Long id = habitacionSeq.incrementAndGet();
        GmHabitacion h = new GmHabitacion();
        h.setId(id);
        h.setNombre((nombre == null || nombre.isBlank()) ? ("Habitacion " + id) : nombre.trim());
        h.setEstado(GmHabitacion.Estado.DISPONIBLE);

        ensureCollections(h);
        ensureNumericDefaults(h);
        safeRecalcular(h, "crear");

        db.put(id, h);
        persist(h);
    }

    public void actualizar(Long id, String nombre) {
        GmHabitacion h = getOrThrow(id);
        h.setNombre((nombre == null || nombre.isBlank()) ? h.getNombre() : nombre.trim());
        safeRecalcular(h, "actualizar");
        persist(h);
    }

    public void eliminar(Long id) {
        if (id == null) return;
        db.remove(id);
        storeRepo.deleteById(id);
    }

    public GmHabitacion getOrThrow(Long id) {
        if (id == null) throw new IllegalArgumentException("Habitacion invalida.");
        GmHabitacion h = db.get(id);
        if (h == null) throw new NoSuchElementException("Habitacion no encontrada: " + id);

        ensureCollections(h);
        ensureNumericDefaults(h);
        if (h.getEstado() == null) h.setEstado(GmHabitacion.Estado.DISPONIBLE);

        return h;
    }

    // =========================
    // Paciente
    // =========================
    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombre,
            Integer pacienteEdad,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String planTratamiento
    ) {
        GmHabitacion h = getOrThrow(habitacionId);

        ensureCollections(h);
        ensureNumericDefaults(h);

        String prevDpi = trimOrNull(h.getPacienteDpi());
        String prevNombre = trimOrNull(h.getPacienteNombre());

        h.setPacienteNombre(trimOrNull(pacienteNombre));
        h.setPacienteDpi(trimOrNull(pacienteDpi));
        h.setPacienteTelefono(trimOrNull(pacienteTelefono));
        h.setPacienteCorreo(trimOrNull(pacienteCorreo));
        h.setTituloProcedimiento(trimOrNull(tituloProcedimiento));
        h.setPlanTratamiento(trimOrNull(planTratamiento));

        if (pacienteEdad != null && pacienteEdad < 0) {
            h.setPacienteEdad(null);
        } else {
            h.setPacienteEdad(pacienteEdad);
        }

        if (h.getEstado() == null) {
            h.setEstado(GmHabitacion.Estado.DISPONIBLE);
        }

        if (h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            boolean tieneInfo =
                    (h.getPacienteNombre() != null && !h.getPacienteNombre().isBlank()) ||
                            (h.getTituloProcedimiento() != null && !h.getTituloProcedimiento().isBlank());

            if (tieneInfo) {
                h.setEstado(GmHabitacion.Estado.OCUPADA);
            }
        }

        // Primero intentamos registrar en Pacientes si corresponde
        tryRegistrarPacienteNuevoDesdeHabitacion(h, prevDpi, prevNombre);

        safeRecalcular(h, "guardarPaciente");
        persist(h);
    }

    private void tryRegistrarPacienteNuevoDesdeHabitacion(GmHabitacion h, String prevDpi, String prevNombre) {
        if (h == null) return;

        boolean yaTenia = (prevDpi != null && !prevDpi.isBlank()) || (prevNombre != null && !prevNombre.isBlank());
        if (yaTenia) return;

        String fullName = trimOrNull(h.getPacienteNombre());
        String dpi = trimOrNull(h.getPacienteDpi());

        if (fullName == null) return;

        Usuario usuario = getUsuarioActual();
        Clinica clinica = (usuario != null ? usuario.getClinica() : null);
        Long clinicaId = (clinica != null ? clinica.getId() : null);

        if (dpi != null) {
            Optional<Paciente> existente = (clinicaId != null)
                    ? pacienteRepository.findByDpiAndClinica_Id(dpi, clinicaId)
                    : pacienteRepository.findByDpi(dpi);

            if (existente.isPresent()) {
                throw new IllegalArgumentException(
                        "Ya existe un paciente registrado con este DPI. Selecciónalo como “Registrado”."
                );
            }
        }

        Paciente p = new Paciente();
        p.setDpi(dpi);

        NameParts parts = splitNombreApellido(fullName);
        p.setNombres(parts.nombres);
        p.setApellidos(parts.apellidos);

        p.setEdad(h.getPacienteEdad());
        p.setTelefono(trimOrNull(h.getPacienteTelefono()));
        p.setEmail(trimOrNull(h.getPacienteCorreo()));
        p.setClinica(clinica);

        try {
            pacienteRepository.save(p);
        } catch (DataIntegrityViolationException dup) {
            throw new IllegalArgumentException(
                    "No se pudo registrar el paciente nuevo. Verifica si ya existe con el mismo DPI."
            );
        }
    }

    private static class NameParts {
        final String nombres;
        final String apellidos;
        NameParts(String nombres, String apellidos) {
            this.nombres = nombres;
            this.apellidos = apellidos;
        }
    }

    private static NameParts splitNombreApellido(String fullName) {
        String s = (fullName == null) ? "" : fullName.trim().replaceAll("\\s+", " ");
        if (s.isBlank()) return new NameParts(null, null);

        String[] parts = s.split(" ");
        if (parts.length == 1) return new NameParts(s, null);

        String apellido = parts[parts.length - 1];
        String nombres = String.join(" ", Arrays.copyOf(parts, parts.length - 1));
        return new NameParts(nombres.isBlank() ? null : nombres, apellido.isBlank() ? null : apellido);
    }

    private Usuario getUsuarioActual() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) return null;

            String username = auth.getName();
            if (username == null || username.isBlank()) return null;

            return usuarioRepository.findByUsername(username).orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    public void guardarPlanTratamiento(Long id, String planTratamiento) {
        GmHabitacion h = getOrThrow(id);
        h.setPlanTratamiento(trimOrNull(planTratamiento));
        safeRecalcular(h, "guardarPlanTratamiento");
        persist(h);
    }

    // =========================
// Farmacia global
// =========================
    public void agregarGastoFarmacia(Long habitacionId, Long medicamentoId, int cantidad) {
        agregarGastoFarmacia(habitacionId, ORIGEN_INTERNA, medicamentoId, cantidad);
    }

    public void agregarGastoFarmacia(Long habitacionId, String origen, Long itemId, int cantidad) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Selecciona un item antes de agregar.");
        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad invalida.");

        String origenNormalizado = normalizarOrigen(origen, ORIGEN_INTERNA);

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
        item.setId(farmaciaItemSeq.getAndIncrement());
        item.setCantidad(cantidad);
        item.setOrigen(origenNormalizado);

        switch (origenNormalizado) {
            case ORIGEN_ENFERMERIA -> {
                InventarioEnfermeriaItem inv = consumirEnfermeria(itemId, cantidad);
                Medicamento m = inv.getMedicamento();

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(m.getPrecioVenta() == null ? BigDecimal.ZERO : m.getPrecioVenta());
            }
            case ORIGEN_EXTERNA -> {
                Medicamento m = consumirFarmaciaExterna(itemId, cantidad);

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(m.getPrecioVenta() == null ? BigDecimal.ZERO : m.getPrecioVenta());
            }
            case ORIGEN_SALA_OPERACIONES -> {
                InventarioSalaOperaciones inv = consumirSalaOperaciones(itemId, cantidad);

                item.setMedicamentoId(inv.getId());
                item.setNombre(inv.getNombre());
                item.setPresentacion(inv.getPresentacion());
                item.setPrecioUnitario(
                        inv.getPrecioVenta() != null
                                ? inv.getPrecioVenta()
                                : (inv.getCosto() == null ? BigDecimal.ZERO : inv.getCosto())
                );
            }
            case ORIGEN_INTERNA -> {
                Medicamento m = farmaciaInternaService.consumir(itemId, cantidad);

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(m.getPrecioVenta() == null ? BigDecimal.ZERO : m.getPrecioVenta());
            }
            default -> throw new IllegalArgumentException("Inventario origen no valido.");
        }

        h.getGastosFarmacia().add(item);

        if (h.getEstado() == null || h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(h, "agregarGastoFarmacia");
        persist(h);
    }

    public void eliminarGastoFarmacia(Long habitacionId, Long itemId) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Item invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmGastoFarmaciaItem found = null;
        for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
            if (it != null && it.getId() != null && it.getId().equals(itemId)) {
                found = it;
                break;
            }
        }

        if (found == null) throw new NoSuchElementException("No se encontro el item.");

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_INTERNA);
        int cantidad = found.getCantidad() == null ? 0 : found.getCantidad();

        if (found.getMedicamentoId() != null && cantidad > 0) {
            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverEnfermeria(found.getMedicamentoId(), cantidad);
                case ORIGEN_EXTERNA -> devolverFarmaciaExterna(found.getMedicamentoId(), cantidad);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), cantidad);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), cantidad);
            }
        }

        h.getGastosFarmacia().remove(found);

        safeRecalcular(h, "eliminarGastoFarmacia");
        persist(h);
    }

    private String normalizarOrigen(String origen, String valorPorDefecto) {
        String raw = trimOrNull(origen);
        if (raw == null) return valorPorDefecto;

        String v = raw.trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');

        return switch (v) {
            case "INTERNA", "FARMACIA_INTERNA" -> ORIGEN_INTERNA;
            case "ENFERMERIA", "INVENTARIO_ENFERMERIA" -> ORIGEN_ENFERMERIA;
            case "EXTERNA", "FARMACIA_EXTERNA", "PUBLICO" -> ORIGEN_EXTERNA;
            case "SALA_OPERACIONES", "SALA_DE_OPERACIONES", "QUIROFANO" -> ORIGEN_SALA_OPERACIONES;
            default -> valorPorDefecto;
        };
    }

    private InventarioEnfermeriaItem getInventarioEnfermeriaOrThrow(Long medicamentoId) {
        return inventarioEnfermeriaItemRepository.findByMedicamento_Id(medicamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Este item no existe en inventario de Enfermería."));
    }

    private InventarioEnfermeriaItem consumirEnfermeria(Long medicamentoId, int cantidad) {
        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        int stock = item.getStockEnfermeria() == null ? 0 : item.getStockEnfermeria();

        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente en enfermería. Disponible: " + stock);
        }

        item.setStockEnfermeria(stock - cantidad);
        return inventarioEnfermeriaItemRepository.save(item);
    }

    private void devolverEnfermeria(Long medicamentoId, int cantidad) {
        if (medicamentoId == null || cantidad <= 0) return;

        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        int stock = item.getStockEnfermeria() == null ? 0 : item.getStockEnfermeria();

        item.setStockEnfermeria(stock + cantidad);
        inventarioEnfermeriaItemRepository.save(item);
    }

    private Medicamento consumirFarmaciaExterna(Long medicamentoId, int cantidad) {
        Medicamento m = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente en farmacia externa. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    private void devolverFarmaciaExterna(Long medicamentoId, int cantidad) {
        if (medicamentoId == null || cantidad <= 0) return;

        Medicamento m = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        m.setStockActual(stock + cantidad);
        medicamentoRepository.save(m);
    }

    private InventarioSalaOperaciones consumirSalaOperaciones(Long itemId, int cantidad) {
        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Sala de Operaciones."));

        int stock = item.getStockActual() == null ? 0 : item.getStockActual();
        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente en sala de operaciones. Disponible: " + stock);
        }

        item.setStockActual(stock - cantidad);
        return inventarioSalaOperacionesRepository.save(item);
    }

    private void devolverSalaOperaciones(Long itemId, int cantidad) {
        if (itemId == null || cantidad <= 0) return;

        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Sala de Operaciones."));

        int stock = item.getStockActual() == null ? 0 : item.getStockActual();
        item.setStockActual(stock + cantidad);
        inventarioSalaOperacionesRepository.save(item);
    }

    // =========================
    // Honorarios
    // =========================
    public void agregarHonorarioMedico(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (monto == null) monto = BigDecimal.ZERO;

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHonorarioMedicoItem item = new GmHonorarioMedicoItem();
        item.setId(honorarioItemSeq.getAndIncrement());
        item.setDoctorNombre(trimOrNull(doctorNombre));
        item.setCargo(trimOrNull(cargo));
        item.setMonto(monto);

        h.getHonorariosMedicos().add(item);

        if (h.getEstado() == null || h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(h, "agregarHonorarioMedico");
        persist(h);
    }

    public void eliminarHonorarioMedico(Long habitacionId, Long itemId) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Item invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        boolean removed = h.getHonorariosMedicos().removeIf(x -> x != null && Objects.equals(x.getId(), itemId));
        if (!removed) throw new NoSuchElementException("No se encontro el honorario.");

        safeRecalcular(h, "eliminarHonorarioMedico");
        persist(h);
    }

    // =========================
    // Costo/días habitación
    // =========================
    public void guardarCostoHabitacion(Long id, BigDecimal costoPorDia, Integer dias) {
        GmHabitacion h = getOrThrow(id);

        if (costoPorDia == null) costoPorDia = BigDecimal.ZERO;
        if (dias == null || dias < 0) dias = 0;

        h.setCostoHabitacion(costoPorDia);
        h.setDiasHabitacion(dias);

        safeRecalcular(h, "guardarCostoHabitacion");
        persist(h);
    }

    // =========================
    // Finalizar
    // =========================
    public void finalizar(Long id) {
        GmHabitacion h = getOrThrow(id);

        // Guardar histórico (sin fechaFinalizacion para no depender del modelo)
        GmHabitacion snapshot = deepCopy(h);
        historicoFinalizadas.add(snapshot);

        // Limpiar habitación
        h.setEstado(GmHabitacion.Estado.DISPONIBLE);

        h.setPacienteNombre(null);
        h.setPacienteEdad(null);
        h.setPacienteDpi(null);
        h.setPacienteTelefono(null);
        h.setPacienteCorreo(null);
        h.setTituloProcedimiento(null);
        h.setPlanTratamiento(null);

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        ensureCollections(h);
        h.getGastosFarmacia().clear();
        h.getHonorariosMedicos().clear();

        safeRecalcular(h, "finalizar");
        persist(h);
    }

    // =========================
    // Internos
    // =========================
    private void persist(GmHabitacion h) {
        try {
            String json = objectMapper.writeValueAsString(h);

            GmHabitacionStore row = new GmHabitacionStore();
            row.setId(h.getId());
            row.setPayloadJson(json);

            storeRepo.save(row);
        } catch (Exception ex) {
            log.error("No se pudo persistir habitacion {}: {}", (h != null ? h.getId() : null), ex.getMessage(), ex);
            throw new RuntimeException("No se pudo guardar cambios.");
        }
    }

    private void ensureCollections(GmHabitacion h) {
        if (h.getGastosFarmacia() == null) h.setGastosFarmacia(new ArrayList<>());
        if (h.getHonorariosMedicos() == null) h.setHonorariosMedicos(new ArrayList<>());
    }

    private void ensureNumericDefaults(GmHabitacion h) {
        if (h.getTotalCuenta() == null) h.setTotalCuenta(BigDecimal.ZERO);
        if (h.getTotalGastosFarmacia() == null) h.setTotalGastosFarmacia(BigDecimal.ZERO);
        if (h.getTotalHonorariosMedicos() == null) h.setTotalHonorariosMedicos(BigDecimal.ZERO);

        if (h.getCostoHabitacion() == null) h.setCostoHabitacion(BigDecimal.ZERO);
        if (h.getDiasHabitacion() == null) h.setDiasHabitacion(0);
    }

    private void safeRecalcular(GmHabitacion h, String from) {
        try {
            recalcular(h);
        } catch (Exception e) {
            log.warn("No se pudo recalcular ({}) habitacion {}: {}", from, (h != null ? h.getId() : null), e.getMessage());
        }
    }

    private void recalcular(GmHabitacion h) {
        ensureCollections(h);
        ensureNumericDefaults(h);

        BigDecimal totalFarm = BigDecimal.ZERO;
        for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
            if (it == null) continue;
            BigDecimal pu = (it.getPrecioUnitario() == null) ? BigDecimal.ZERO : it.getPrecioUnitario();
            int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
            if (qty < 0) qty = 0;
            totalFarm = totalFarm.add(pu.multiply(BigDecimal.valueOf(qty)));
        }

        BigDecimal totalHon = BigDecimal.ZERO;
        for (GmHonorarioMedicoItem it : h.getHonorariosMedicos()) {
            if (it == null) continue;
            BigDecimal m = (it.getMonto() == null) ? BigDecimal.ZERO : it.getMonto();
            totalHon = totalHon.add(m);
        }

        h.setTotalGastosFarmacia(totalFarm);
        h.setTotalHonorariosMedicos(totalHon);

        BigDecimal total = BigDecimal.ZERO;
        total = total.add(totalFarm).add(totalHon);

        BigDecimal costo = (h.getCostoHabitacion() == null) ? BigDecimal.ZERO : h.getCostoHabitacion();
        int dias = (h.getDiasHabitacion() == null) ? 0 : h.getDiasHabitacion();
        if (dias < 0) dias = 0;

        total = total.add(costo.multiply(BigDecimal.valueOf(dias)));
        h.setTotalCuenta(total);
    }

    private GmHabitacion deepCopy(GmHabitacion h) {
        try {
            String json = objectMapper.writeValueAsString(h);
            return objectMapper.readValue(json, GmHabitacion.class);
        } catch (Exception e) {
            GmHabitacion x = new GmHabitacion();
            x.setId(h.getId());
            x.setNombre(h.getNombre());
            x.setEstado(h.getEstado());
            x.setPacienteNombre(h.getPacienteNombre());
            x.setPacienteEdad(h.getPacienteEdad());
            x.setPacienteDpi(h.getPacienteDpi());
            x.setPacienteTelefono(h.getPacienteTelefono());
            x.setPacienteCorreo(h.getPacienteCorreo());
            x.setTituloProcedimiento(h.getTituloProcedimiento());
            x.setPlanTratamiento(h.getPlanTratamiento());
            x.setCostoHabitacion(h.getCostoHabitacion());
            x.setDiasHabitacion(h.getDiasHabitacion());
            ensureCollections(x);
            if (h.getGastosFarmacia() != null) x.getGastosFarmacia().addAll(h.getGastosFarmacia());
            if (h.getHonorariosMedicos() != null) x.getHonorariosMedicos().addAll(h.getHonorariosMedicos());
            x.setTotalGastosFarmacia(h.getTotalGastosFarmacia());
            x.setTotalHonorariosMedicos(h.getTotalHonorariosMedicos());
            x.setTotalCuenta(h.getTotalCuenta());
            return x;
        }
    }

    private static String trimOrNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }
}