package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.*;
import com.medident.medident.repositories.EmHabitacionStoreRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EmergenciaHabitacionService {

    private static final Logger log = LoggerFactory.getLogger(EmergenciaHabitacionService.class);

    private static final long CREDIT_BASE_ID = 1_000_000L;

    public static final long MOVIMIENTO_ID_OFFSET = 2_000_000_000L;

    private static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

    private final EmHabitacionStoreRepository storeRepo;
    private final ObjectMapper objectMapper;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final GmFarmaciaInternaService farmaciaInternaService;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;

    private static final String ORIGEN_INTERNA = "INTERNA";
    private static final String ORIGEN_ENFERMERIA = "ENFERMERIA";
    private static final String ORIGEN_EXTERNA = "EXTERNA";
    private static final String ORIGEN_SALA_OPERACIONES = "SALA_OPERACIONES";

    private final Map<Long, EmHabitacion> db = new ConcurrentHashMap<>();

    private final AtomicLong habitacionSeq = new AtomicLong(1000);
    private final AtomicLong itemSeq = new AtomicLong(1);
    private final AtomicLong creditoSeq = new AtomicLong(1);

    public EmergenciaHabitacionService(
            EmHabitacionStoreRepository storeRepo,
            ObjectMapper objectMapper,
            MedicamentoRepository medicamentoRepository,
            InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
            GmFarmaciaInternaService farmaciaInternaService,
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository
    ) {
        this.storeRepo = storeRepo;
        this.objectMapper = objectMapper;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.farmaciaInternaService = farmaciaInternaService;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
    }

    private InventarioEnfermeriaItem getInventarioEnfermeriaOrThrow(Long medicamentoId) {
        if (medicamentoId == null) {
            throw new IllegalArgumentException("Medicamento requerido.");
        }

        return inventarioEnfermeriaItemRepository.findByMedicamento_Id(medicamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Este item no existe en inventario de Enfermería."));
    }

    private Medicamento consumirMedicamentoEnfermeria(Long medicamentoId, int cantidad) {
        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        Medicamento m = item.getMedicamento();

        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        if (stockEnfermeria < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en enfermería. Disponible: " + stockEnfermeria);
        }

        item.setStockEnfermeria(stockEnfermeria - cantidad);
        inventarioEnfermeriaItemRepository.save(item);

        return m;
    }

    private void devolverMedicamentoEnfermeria(Long medicamentoId, int cantidad) {
        if (medicamentoId == null || cantidad <= 0) return;

        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        item.setStockEnfermeria(stockEnfermeria + cantidad);
        inventarioEnfermeriaItemRepository.save(item);
    }

    private Medicamento consumirMedicamentoExterna(Long medicamentoId, int cantidad) {
        Medicamento m = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en farmacia externa. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    private void devolverMedicamentoExterna(Long medicamentoId, int cantidad) {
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
            throw new IllegalArgumentException("Stock insuficiente en sala de operaciones. Disponible: " + stock);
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

    private String normalizarOrigen(String origen, String valorPorDefecto) {
        String raw = safe(origen);
        if (raw.isBlank()) return valorPorDefecto;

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

    public void agregarFarmacia(Long habitacionId, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, ORIGEN_ENFERMERIA, medicamentoId, cantidad);
    }

    public void agregarFarmacia(
            Long habitacionId,
            String origen,
            Long itemId,
            Integer cantidad
    ) {
        EmHabitacion h = getOrThrow(habitacionId);

        int qty = (cantidad == null) ? 0 : cantidad;
        if (itemId == null) throw new IllegalArgumentException("Selecciona un item antes de agregar.");
        if (qty <= 0) throw new IllegalArgumentException("Cantidad inválida.");

        String origenNormalizado = normalizarOrigen(origen, ORIGEN_ENFERMERIA);

        EmGastoFarmaciaItem it = new EmGastoFarmaciaItem();
        it.setId(nextItemId());
        it.setCantidad(qty);
        it.setOrigen(origenNormalizado);

        switch (origenNormalizado) {
            case ORIGEN_ENFERMERIA -> {
                Medicamento m = consumirMedicamentoEnfermeria(itemId, qty);
                it.setMedicamentoId(m.getId());
                it.setNombre(safe(m.getNombre()));
                it.setPresentacion(safe(m.getPresentacion()));
                it.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_INTERNA -> {
                Medicamento m = farmaciaInternaService.consumir(itemId, qty);
                it.setMedicamentoId(m.getId());
                it.setNombre(safe(m.getNombre()));
                it.setPresentacion(safe(m.getPresentacion()));
                it.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_EXTERNA -> {
                Medicamento m = consumirMedicamentoExterna(itemId, qty);
                it.setMedicamentoId(m.getId());
                it.setNombre(safe(m.getNombre()));
                it.setPresentacion(safe(m.getPresentacion()));
                it.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_SALA_OPERACIONES -> {
                InventarioSalaOperaciones inv = consumirSalaOperaciones(itemId, qty);
                it.setMedicamentoId(inv.getId());
                it.setNombre(safe(inv.getNombre()));
                it.setPresentacion(safe(inv.getPresentacion()));
                it.setPrecioUnitario(inv.getPrecioVenta() != null ? inv.getPrecioVenta() : nz(inv.getCosto()));
            }
            default -> throw new IllegalArgumentException("Inventario origen no válido.");
        }

        h.getGastosFarmacia().add(it);
        if (h.getEstado() == EmHabitacion.Estado.DISPONIBLE) h.setEstado(EmHabitacion.Estado.OCUPADA);

        safeRecalcular(h, "agregarFarmacia");
        persist(h);
    }

    public void eliminarFarmaciaItem(Long habitacionId, Long itemId) {
        EmHabitacion h = getOrThrow(habitacionId);

        EmGastoFarmaciaItem found = null;
        for (EmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }
        if (found == null) return;

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_ENFERMERIA);
        int cantidad = found.getCantidad() == null ? 0 : found.getCantidad();

        if (found.getMedicamentoId() != null && cantidad > 0) {
            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverMedicamentoEnfermeria(found.getMedicamentoId(), cantidad);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), cantidad);
                case ORIGEN_EXTERNA -> devolverMedicamentoExterna(found.getMedicamentoId(), cantidad);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), cantidad);
            }
        }

        h.getGastosFarmacia().remove(found);
        safeRecalcular(h, "eliminarFarmaciaItem");
        persist(h);
    }

    // =========================
// Aliases
// =========================
    public void agregarGastoFarmacia(Long habitacionId, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, ORIGEN_ENFERMERIA, medicamentoId, cantidad);
    }

    public void agregarGastoFarmacia(Long habitacionId, String origen, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, origen, medicamentoId, cantidad);
    }

    public void eliminarGastoFarmacia(Long habitacionId, Long itemId) {
        eliminarFarmaciaItem(habitacionId, itemId);
    }

    @PostConstruct
    public void initFromDb() {
        List<EmHabitacionStore> all = storeRepo.findAll();

        long maxRealHabitacionId = 1000;
        long maxItemId = 1;
        long maxCreditoSuffix = 1;

        for (EmHabitacionStore row : all) {
            try {
                EmHabitacion h = objectMapper.readValue(row.getPayloadJson(), EmHabitacion.class);
                if (h.getId() == null) h.setId(row.getId());

                ensureCollections(h);
                ensureEstadoDefault(h);
                safeRecalcular(h, "initFromDb");

                db.put(h.getId(), h);

                if (h.getId() < CREDIT_BASE_ID) {
                    maxRealHabitacionId = Math.max(maxRealHabitacionId, h.getId());
                } else {
                    maxCreditoSuffix = Math.max(maxCreditoSuffix, (h.getId() - CREDIT_BASE_ID));
                }

                maxItemId = Math.max(maxItemId, maxItemIdInHabitacion(h));

            } catch (Exception ex) {
                log.error("No se pudo cargar em_habitacion_store id={}: {}", row.getId(), ex.getMessage(), ex);
            }
        }

        habitacionSeq.set(Math.max(1000, maxRealHabitacionId));
        itemSeq.set(Math.max(1, maxItemId + 1));
        creditoSeq.set(Math.max(1, maxCreditoSuffix + 1));

        log.info("EmergenciaHabitacionService init: {} registros cargados. SeqHabitacion={} SeqItem={} SeqCredito={}",
                db.size(), habitacionSeq.get(), itemSeq.get(), creditoSeq.get());
    }

    private long maxItemIdInHabitacion(EmHabitacion h) {
        long m = 1;
        for (EmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) if (it != null && it.getId() != null) m = Math.max(m, it.getId());
        for (EmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) if (it != null && it.getId() != null) m = Math.max(m, it.getId());
        return m;
    }

    // Compatibilidad: algunos módulos llaman listar()
    public List<EmHabitacion> listar() {
        return listarHabitaciones();
    }

    public List<EmHabitacion> listarHabitaciones() {
        List<EmHabitacion> out = new ArrayList<>();
        for (EmHabitacion h : db.values()) {
            if (h == null || h.getId() == null) continue;
            if (h.getId() >= CREDIT_BASE_ID) continue;
            out.add(h);
        }
        out.sort(Comparator.comparing(EmHabitacion::getId));
        return out;
    }

    public List<EmHabitacion> listarCreditosPorCerrar() {
        List<EmHabitacion> out = new ArrayList<>();
        for (EmHabitacion h : db.values()) {
            if (h == null || h.getId() == null) continue;
            if (h.getId() < CREDIT_BASE_ID) continue;
            if (h.getEstado() != EmHabitacion.Estado.CREDITO_POR_CERRAR) continue;
            out.add(h);
        }
        out.sort(Comparator.comparing(EmHabitacion::getId));
        return out;
    }

    public EmHabitacion nuevaHabitacionVacia() {
        EmHabitacion h = new EmHabitacion();
        h.setEstado(EmHabitacion.Estado.DISPONIBLE);
        ensureCollections(h);
        safeRecalcular(h, "nuevaHabitacionVacia");
        return h;
    }

    public void crear(String nombre) {
        long id = habitacionSeq.incrementAndGet();
        EmHabitacion h = new EmHabitacion();
        h.setId(id);
        h.setNombre(defaultNombre(nombre, id));
        h.setEstado(EmHabitacion.Estado.DISPONIBLE);
        ensureCollections(h);
        safeRecalcular(h, "crear");
        db.put(h.getId(), h);
        persist(h);
    }

    public EmHabitacion getOrThrow(Long id) {
        if (id == null) throw new IllegalArgumentException("ID requerido.");
        EmHabitacion h = db.get(id);
        if (h == null) throw new IllegalArgumentException("Habitación no encontrada.");
        ensureCollections(h);
        ensureEstadoDefault(h);
        return h;
    }

    public void actualizarNombre(Long id, String nombre) {
        EmHabitacion h = getOrThrow(id);
        h.setNombre(defaultNombre(nombre, h.getId()));
        persist(h);
    }

    public void eliminarSoloSiDisponible(Long id) {
        EmHabitacion h = getOrThrow(id);
        if (h.getEstado() != EmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("Solo se puede eliminar una habitación DISPONIBLE.");
        }
        db.remove(id);
        storeRepo.deleteById(id);
    }

    public void guardarPaciente(
            Long id,
            String pacienteNombres,
            String pacienteApellidos,
            Integer pacienteEdad,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String diagnostico,
            String planTratamiento
    ) {
        EmHabitacion h = getOrThrow(id);

        h.setPacienteNombres(trimOrNull(pacienteNombres));
        h.setPacienteApellidos(trimOrNull(pacienteApellidos));

        h.setPacienteEdad(pacienteEdad);
        h.setPacienteDpi(trimOrNull(pacienteDpi));
        h.setPacienteTelefono(trimOrNull(pacienteTelefono));
        h.setPacienteCorreo(trimOrNull(pacienteCorreo));
        h.setDiagnostico(trimOrNull(diagnostico));
        h.setPlanTratamiento(trimOrNull(planTratamiento));

        if (h.getEstado() == EmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(EmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(h, "guardarPaciente");
        persist(h);
    }

    // =========================
    // HONORARIOS
    // =========================
    public void agregarHonorario(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        EmHabitacion h = getOrThrow(habitacionId);

        BigDecimal m = nz(monto);
        if (m.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Monto inválido.");

        EmHonorarioMedicoItem it = new EmHonorarioMedicoItem();
        it.setId(nextItemId());
        it.setDoctorNombre(safe(doctorNombre));
        it.setCargo(safe(cargo));
        it.setMonto(m);

        h.getHonorariosMedicos().add(it);
        if (h.getEstado() == EmHabitacion.Estado.DISPONIBLE) h.setEstado(EmHabitacion.Estado.OCUPADA);

        safeRecalcular(h, "agregarHonorario");
        persist(h);
    }

    public void eliminarHonorarioItem(Long habitacionId, Long itemId) {
        EmHabitacion h = getOrThrow(habitacionId);
        h.getHonorariosMedicos().removeIf(x -> x != null && Objects.equals(x.getId(), itemId));
        safeRecalcular(h, "eliminarHonorarioItem");
        persist(h);
    }

    // aliases
    public void agregarHonorarioMedico(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        agregarHonorario(habitacionId, doctorNombre, cargo, monto);
    }

    public void eliminarHonorarioMedico(Long habitacionId, Long itemId) {
        eliminarHonorarioItem(habitacionId, itemId);
    }

    // =========================
    // CIERRES
    // =========================
    public void finalizarCuenta(Long id) {
        EmHabitacion h = getOrThrow(id);
        limpiarHabitacion(h);
        persist(h);
    }

    // alias
    public void finalizar(Long id) {
        finalizarCuenta(id);
    }

    public void enviarACredito(Long id) {
        EmHabitacion origen = getOrThrow(id);

        EmHabitacion credito = clonarParaCredito(origen);
        credito.setId(CREDIT_BASE_ID + creditoSeq.getAndIncrement());

        db.put(credito.getId(), credito);
        persist(credito);

        limpiarHabitacion(origen);
        persist(origen);
    }

    private EmHabitacion clonarParaCredito(EmHabitacion origen) {
        EmHabitacion c = new EmHabitacion();
        c.setNombre(origen.getNombre());
        c.setEstado(EmHabitacion.Estado.CREDITO_POR_CERRAR);

        c.setPacienteNombre(origen.getPacienteNombre());
        c.setPacienteEdad(origen.getPacienteEdad());
        c.setPacienteDpi(origen.getPacienteDpi());
        c.setPacienteTelefono(origen.getPacienteTelefono());
        c.setPacienteCorreo(origen.getPacienteCorreo());
        c.setDiagnostico(origen.getDiagnostico());
        c.setPlanTratamiento(origen.getPlanTratamiento());

        c.setGastosFarmacia(copyFarmacia(origen.getGastosFarmacia()));
        c.setHonorariosMedicos(copyHonorarios(origen.getHonorariosMedicos()));

        ensureCollections(c);
        safeRecalcular(c, "clonarParaCredito");
        return c;
    }

    private List<EmGastoFarmaciaItem> copyFarmacia(List<EmGastoFarmaciaItem> in) {
        List<EmGastoFarmaciaItem> out = new ArrayList<>();
        for (EmGastoFarmaciaItem x : safeList(in)) {
            if (x == null) continue;
            EmGastoFarmaciaItem c = new EmGastoFarmaciaItem();
            c.setId(x.getId());
            c.setMedicamentoId(x.getMedicamentoId());
            c.setNombre(x.getNombre());
            c.setPresentacion(x.getPresentacion());
            c.setPrecioUnitario(x.getPrecioUnitario());
            c.setCantidad(x.getCantidad());
            c.setOrigen(x.getOrigen());
            out.add(c);
        }
        return out;
    }

    private List<EmHonorarioMedicoItem> copyHonorarios(List<EmHonorarioMedicoItem> in) {
        List<EmHonorarioMedicoItem> out = new ArrayList<>();
        for (EmHonorarioMedicoItem x : safeList(in)) {
            if (x == null) continue;
            EmHonorarioMedicoItem c = new EmHonorarioMedicoItem();
            c.setId(x.getId());
            c.setDoctorNombre(x.getDoctorNombre());
            c.setCargo(x.getCargo());
            c.setMonto(x.getMonto());
            out.add(c);
        }
        return out;
    }

    // =========================
    // Movimiento ID helpers (para Historial unificado)
    // =========================
    public Long toMovimientoHabitacionId(Long emHabitacionId) {
        if (emHabitacionId == null) return null;
        return MOVIMIENTO_ID_OFFSET + emHabitacionId;
    }

    public Long fromMovimientoHabitacionId(Long movimientoHabitacionId) {
        if (movimientoHabitacionId == null) return null;
        if (movimientoHabitacionId < MOVIMIENTO_ID_OFFSET) return movimientoHabitacionId;
        return movimientoHabitacionId - MOVIMIENTO_ID_OFFSET;
    }

    public boolean isMovimientoHabitacionIdDeEmergencia(Long movimientoHabitacionId) {
        return movimientoHabitacionId != null && movimientoHabitacionId >= MOVIMIENTO_ID_OFFSET;
    }

    private String buildEmergenciaDisplayName(EmHabitacion h) {
        if (h == null) return "Emergencia";
        String n = safe(h.getNombre());
        Integer num = extractFirstNumber(n);
        if (num == null && h.getId() != null) num = Math.toIntExact(h.getId());
        if (num == null) return "Emergencia";
        return "Emergencia (Habitación " + num + ")";
    }

    private Integer extractFirstNumber(String s) {
        if (s == null) return null;
        Matcher m = FIRST_NUMBER.matcher(s);
        if (!m.find()) return null;
        try {
            return Integer.parseInt(m.group(1));
        } catch (Exception e) {
            return null;
        }
    }

    // =========================
    // Movimientos de cierre (para Historial Financiero)
    // =========================
    public void registrarMovimientosCierre(
            Long habitacionId,
            List<?> insumosAgregados,
            GmMovimientoCuentaService movimientoCuentaService
    ) {
        if (habitacionId == null || movimientoCuentaService == null) return;

        EmHabitacion h = getOrThrow(habitacionId);

        GmHabitacion gm = new GmHabitacion();
        gm.setId(toMovimientoHabitacionId(h.getId()));
        gm.setNombre(buildEmergenciaDisplayName(h));
        gm.setPacienteNombre(h.getPacienteNombre());
        gm.setPacienteEdad(h.getPacienteEdad());
        gm.setTituloProcedimiento(h.getDiagnostico());

        // 1) Farmacia
        for (EmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it == null) continue;
            BigDecimal pu = nz(it.getPrecioUnitario());
            int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
            if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
            String desc = (safe(it.getNombre()) + " " + safe(it.getPresentacion())).trim();
            if (!desc.isBlank()) desc = desc + " x" + qty;

            movimientoCuentaService.registrar(TipoMovimientoCuenta.FARMACIA, sub, desc, gm);
        }

        // 2) Insumos (session DTO variable)
        if (insumosAgregados != null) {
            for (Object obj : insumosAgregados) {
                if (obj == null) continue;
                try {
                    var cls = obj.getClass();

                    String nombre = readStringField(cls, obj, "nombre");
                    String presentacion = readStringField(cls, obj, "presentacion");

                    if (nombre == null || nombre.isBlank()) {
                        nombre = readStringField(cls, obj, "titulo"); // ✅ Emergencia usa titulo
                    }
                    if (presentacion == null || presentacion.isBlank()) {
                        presentacion = "";
                    }

                    BigDecimal precio = readBigDecimalField(cls, obj, "precio");
                    Integer cantidad = readIntegerField(cls, obj, "cantidad");

                    BigDecimal pu = nz(precio);
                    int qty = (cantidad == null) ? 0 : cantidad;
                    if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

                    BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
                    String desc = (safe(nombre) + " " + safe(presentacion)).trim();
                    if (!desc.isBlank()) desc = desc + " x" + qty;

                    movimientoCuentaService.registrar(TipoMovimientoCuenta.INSUMO, sub, desc, gm);

                } catch (Exception ignored) {
                }
            }
        }

        // 3) Honorarios
        for (EmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) {
            if (it == null) continue;
            BigDecimal m = nz(it.getMonto());
            if (m.compareTo(BigDecimal.ZERO) <= 0) continue;

            String desc = (safe(it.getDoctorNombre()) + " - " + safe(it.getCargo())).trim();
            movimientoCuentaService.registrar(TipoMovimientoCuenta.HONORARIO, m, desc, gm);
        }
    }

    // =========================
    // Reflection helpers
    // =========================
    private static String readStringField(Class<?> cls, Object obj, String fieldName) {
        try {
            var f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(obj);
            return (v == null) ? null : String.valueOf(v);
        } catch (Exception e) {
            return null;
        }
    }

    private static BigDecimal readBigDecimalField(Class<?> cls, Object obj, String fieldName) {
        try {
            var f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return null;
            if (v instanceof BigDecimal bd) return bd;
            if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
            return new BigDecimal(String.valueOf(v));
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer readIntegerField(Class<?> cls, Object obj, String fieldName) {
        try {
            var f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(obj);
            if (v == null) return null;
            if (v instanceof Integer i) return i;
            if (v instanceof Number n) return n.intValue();
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return null;
        }
    }

    // =========================
    // Persistencia JSON
    // =========================
    private void persist(EmHabitacion h) {
        if (h == null || h.getId() == null) return;

        try {
            String json = objectMapper.writeValueAsString(h);

            EmHabitacionStore row = storeRepo.findById(h.getId()).orElseGet(() -> {
                EmHabitacionStore r = new EmHabitacionStore();
                r.setId(h.getId());
                return r;
            });

            row.setPayloadJson(json);
            row.setUpdatedAt(LocalDateTime.now());
            storeRepo.save(row);

        } catch (Exception ex) {
            log.error("No se pudo persistir EmHabitacion id={}: {}", h.getId(), ex.getMessage(), ex);
        }
    }

    // =========================
    // Limpieza habitación
    // =========================
    private void limpiarHabitacion(EmHabitacion h) {
        h.setEstado(EmHabitacion.Estado.DISPONIBLE);

        h.setPacienteNombre(null);
        h.setPacienteEdad(null);
        h.setPacienteDpi(null);
        h.setPacienteCorreo(null);
        h.setPacienteTelefono(null);

        h.setDiagnostico(null);
        h.setPlanTratamiento(null);

        ensureCollections(h);
        h.getGastosFarmacia().clear();
        h.getHonorariosMedicos().clear();

        safeRecalcular(h, "limpiarHabitacion");
    }

    // =========================
    // Helpers
    // =========================
    private String trimOrNull(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private long nextItemId() {
        return itemSeq.getAndIncrement();
    }

    private void ensureCollections(EmHabitacion h) {
        if (h.getGastosFarmacia() == null) h.setGastosFarmacia(new ArrayList<>());
        if (h.getHonorariosMedicos() == null) h.setHonorariosMedicos(new ArrayList<>());
    }

    private void ensureEstadoDefault(EmHabitacion h) {
        if (h.getEstado() == null) h.setEstado(EmHabitacion.Estado.DISPONIBLE);
    }

    private void safeRecalcular(EmHabitacion h, String reason) {
        try {
            if (h == null) return;

            ensureCollections(h);
            ensureEstadoDefault(h);

            // -------------------------
            // Totales Farmacia Externa
            // -------------------------
            BigDecimal totalFarmacia = BigDecimal.ZERO;
            for (EmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
                if (it == null) continue;

                BigDecimal pu = nz(it.getPrecioUnitario());
                Integer qtyObj = it.getCantidad();
                int qty = (qtyObj == null ? 0 : qtyObj);

                if (qty > 0) {
                    totalFarmacia = totalFarmacia.add(pu.multiply(BigDecimal.valueOf(qty)));
                }
            }

            // -------------------------
            // Totales Honorarios
            // -------------------------
            BigDecimal totalHonorarios = BigDecimal.ZERO;
            for (EmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) {
                if (it == null) continue;
                totalHonorarios = totalHonorarios.add(nz(it.getMonto()));
            }

            totalFarmacia = money(totalFarmacia);
            totalHonorarios = money(totalHonorarios);

            // En Emergencia, los insumos están en sesión (no en EmHabitacion),
            // así que totalCuenta aquí = farmacia + honorarios.
            BigDecimal totalCuenta = money(totalFarmacia.add(totalHonorarios));

            h.setTotalGastosFarmacia(totalFarmacia);
            h.setTotalHonorariosMedicos(totalHonorarios);
            h.setTotalCuenta(totalCuenta);

        } catch (Exception ex) {
            log.warn("No se pudo recalcular EmHabitacion ({}): {}", reason, ex.getMessage());
        }
    }

    public EmHabitacion prepararEncamamiento(Long emergenciaId) {
        EmHabitacion em = getOrThrow(emergenciaId);

        if (em.getEstado() == null || em.getEstado() == EmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("La habitación de emergencia no tiene una cuenta activa para encamar.");
        }

        return em;
    }


    private static String defaultNombre(String nombre, Long id) {
        String n = safe(nombre);
        if (!n.isBlank()) return n;
        return "Emergencia " + (id == null ? "" : id);
    }

    private static String safe(String s) {
        if (s == null) return "";
        String t = s.trim();
        return t.isBlank() ? "" : t;
    }

    private static BigDecimal nz(BigDecimal x) {
        return (x == null) ? BigDecimal.ZERO : x;
    }

    private static BigDecimal money(BigDecimal x) {
        return nz(x).setScale(2, RoundingMode.HALF_UP);
    }

    private static <T> List<T> safeList(List<T> x) {
        return (x == null) ? Collections.emptyList() : x;
    }
}
