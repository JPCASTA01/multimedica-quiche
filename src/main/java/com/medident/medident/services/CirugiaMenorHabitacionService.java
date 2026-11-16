package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.medident.medident.model.*;
import com.medident.medident.repositories.CmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CirugiaMenorHabitacionService {

    @org.springframework.beans.factory.annotation.Autowired
    private TrafficMeasurements traffic = TrafficMeasurements.disabled();

    private static final Logger log = LoggerFactory.getLogger(CirugiaMenorHabitacionService.class);

    private static final long CREDIT_BASE_ID = 1_000_000L;
    public static final long MOVIMIENTO_ID_OFFSET = 3_000_000_000L;
    private static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

    private static final String ORIGEN_INTERNA = "INTERNA";
    private static final String ORIGEN_ENFERMERIA = "ENFERMERIA";
    private static final String ORIGEN_EXTERNA = "EXTERNA";
    private static final String ORIGEN_SALA_OPERACIONES = "SALA_OPERACIONES";
    private static final String ORIGEN_USO_PACIENTE_INTERNO = "USO_PACIENTE_INTERNO";
    private static final String ORIGEN_CARRITO_ROJO = "CARRITO_ROJO";

    private final CmHabitacionStoreRepository storeRepo;
    private final ObjectMapper objectMapper;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final GmFarmaciaInternaService farmaciaInternaService;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final InventarioFisicoHijoService inventarioFisicoHijoService;

    private final Map<Long, CmHabitacion> db = new ConcurrentHashMap<>();

    private final AtomicLong habitacionSeq = new AtomicLong(1000);
    private final AtomicLong numeroHabitacionSeq = new AtomicLong(0);
    private final AtomicLong itemSeq = new AtomicLong(1);
    private final AtomicLong creditoSeq = new AtomicLong(1);
    private final AtomicLong cargoExtraSeq = new AtomicLong(1);
    private static final Pattern NOMBRE_CIRUGIA_MENOR_LEGACY = Pattern.compile(
            "^\\s*cirugía menor\\s*(?:no\\.?\\s*)?\\d+\\s*(?:-\\s*(.*))?$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    public CirugiaMenorHabitacionService(
            CmHabitacionStoreRepository storeRepo,
            ObjectMapper objectMapper,
            MedicamentoRepository medicamentoRepository,
            InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
            GmFarmaciaInternaService farmaciaInternaService,
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            InventarioFisicoHijoService inventarioFisicoHijoService
    ) {
        this.storeRepo = storeRepo;
        this.objectMapper = objectMapper;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.farmaciaInternaService = farmaciaInternaService;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.inventarioFisicoHijoService = inventarioFisicoHijoService;
    }

    private InventarioEnfermeriaItem getInventarioEnfermeriaOrThrow(Long medicamentoId) {
        if (medicamentoId == null) {
            throw new IllegalArgumentException("Medicamento requerido.");
        }

        return inventarioEnfermeriaItemRepository.findForUpdateByMedicamentoId(medicamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Este item no existe en inventario de Enfermería."));
    }

    private Medicamento consumirMedicamentoEnfermeria(Long medicamentoId, int cantidad) {
        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        Medicamento m = item.getMedicamento();
        m.validarDisponible();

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
        Medicamento m = medicamentoRepository.findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        m.validarDisponible();
        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en farmacia externa. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    private void devolverMedicamentoExterna(Long medicamentoId, int cantidad) {
        if (medicamentoId == null || cantidad <= 0) return;

        Medicamento m = medicamentoRepository.findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        m.setStockActual(stock + cantidad);
        medicamentoRepository.save(m);
    }

    private InventarioSalaOperaciones consumirSalaOperaciones(Long itemId, int cantidad) {
        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findForUpdateById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Sala de Operaciones."));

        if (!item.isActivo()) throw new IllegalArgumentException("El medicamento fue retirado.");
        if (item.getParentMedicamentoId() != null) {
            medicamentoRepository.findById(item.getParentMedicamentoId())
                    .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado.")).validarDisponible();
        }
        int stock = item.getStockActual() == null ? 0 : item.getStockActual();
        if (stock < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en sala de operaciones. Disponible: " + stock);
        }

        item.setStockActual(stock - cantidad);
        return inventarioSalaOperacionesRepository.save(item);
    }

    private void devolverSalaOperaciones(Long itemId, int cantidad) {
        if (itemId == null || cantidad <= 0) return;

        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findForUpdateById(itemId)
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
            case "USO_PACIENTE_INTERNO" -> ORIGEN_USO_PACIENTE_INTERNO;
            case "CARRITO_ROJO" -> ORIGEN_CARRITO_ROJO;
            default -> valorPorDefecto;
        };
    }

    @Transactional
    public void agregarFarmacia(Long habitacionId, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, ORIGEN_ENFERMERIA, medicamentoId, cantidad);
    }

    @Transactional
    public void agregarFarmacia(
            Long habitacionId,
            String origen,
            Long itemId,
            Integer cantidad
    ) {
        agregarFarmacia(habitacionId, origen, itemId, cantidad, null);
    }

    @Transactional
    public void agregarFarmacia(
            Long habitacionId,
            String origen,
            Long itemId,
            Integer cantidad,
            Long clinicaId
    ) {
        CmHabitacion h = getOrThrow(habitacionId);

        int qty = (cantidad == null) ? 0 : cantidad;
        if (itemId == null) throw new IllegalArgumentException("Selecciona un item antes de agregar.");
        if (qty <= 0) throw new IllegalArgumentException("Cantidad inválida.");

        String origenNormalizado = normalizarOrigen(origen, ORIGEN_ENFERMERIA);

        CmGastoFarmaciaItem it = new CmGastoFarmaciaItem();
        it.setId(nextItemId());
        it.setCantidad(qty);
        it.setOrigen(origenNormalizado);
        it.setFechaAgregado(LocalDateTime.now());
        it.setUsuarioRegistro(UsuarioRegistroActual.nombre());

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
            case ORIGEN_USO_PACIENTE_INTERNO, ORIGEN_CARRITO_ROJO -> {
                if (clinicaId == null) {
                    throw new IllegalArgumentException("No se pudo determinar la clínica para consumir este inventario.");
                }
                InventarioFisicoHijoItem inv = inventarioFisicoHijoService.consumirParaCuenta(
                        clinicaId, tipoInventarioFisicoHijo(origenNormalizado), itemId, qty);
                Medicamento m = inv.getParentMedicamento();
                it.setMedicamentoId(inv.getId());
                it.setNombre(safe(m.getNombre()));
                it.setPresentacion(safe(m.getPresentacion()));
                it.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            default -> throw new IllegalArgumentException("Inventario origen no válido.");
        }

        h.getGastosFarmacia().add(it);
        if (h.getEstado() == CmHabitacion.Estado.DISPONIBLE) h.setEstado(CmHabitacion.Estado.OCUPADA);

        safeRecalcular(h, "agregarFarmacia");
        persist(h);
    }

    @Transactional
    public void eliminarFarmaciaItem(Long habitacionId, Long itemId) {
        CmHabitacion h = getOrThrow(habitacionId);

        CmGastoFarmaciaItem found = null;
        for (CmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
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
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), cantidad);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), cantidad);
            }
        }

        h.getGastosFarmacia().remove(found);
        safeRecalcular(h, "eliminarFarmaciaItem");
        persist(h);
    }

    @Transactional
    public void ajustarCantidadFarmacia(Long habitacionId, Long itemId, int delta) {
        if (delta == 0) return;

        CmHabitacion h = getOrThrow(habitacionId);
        CmGastoFarmaciaItem found = null;
        for (CmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }
        if (found == null) throw new IllegalArgumentException("Item no encontrado.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        int nuevaCantidad = actual + delta;
        if (nuevaCantidad <= 0) {
            throw new IllegalArgumentException("La cantidad no puede quedar menor a 1.");
        }

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_ENFERMERIA);
        if (delta > 0) {
            consumirFarmaciaPorOrigen(origen, found.getMedicamentoId(), delta);
        } else {
            int devolver = Math.abs(delta);
            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverMedicamentoEnfermeria(found.getMedicamentoId(), devolver);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), devolver);
                case ORIGEN_EXTERNA -> devolverMedicamentoExterna(found.getMedicamentoId(), devolver);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), devolver);
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), devolver);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), devolver);
            }
        }

        found.setCantidad(nuevaCantidad);
        safeRecalcular(h, "ajustarCantidadFarmacia");
        persist(h);
    }

    @Transactional
    public void eliminarFarmaciaItem(Long habitacionId, Long itemId, Integer cantidadAEliminar) {
        if (cantidadAEliminar == null || cantidadAEliminar <= 0) {
            throw new IllegalArgumentException("Cantidad invalida.");
        }

        CmHabitacion h = getOrThrow(habitacionId);
        CmGastoFarmaciaItem found = null;
        for (CmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }
        if (found == null) throw new IllegalArgumentException("Item no encontrado.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        if (cantidadAEliminar >= actual) {
            eliminarFarmaciaItem(habitacionId, itemId);
            return;
        }

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_ENFERMERIA);
        switch (origen) {
            case ORIGEN_ENFERMERIA -> devolverMedicamentoEnfermeria(found.getMedicamentoId(), cantidadAEliminar);
            case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), cantidadAEliminar);
            case ORIGEN_EXTERNA -> devolverMedicamentoExterna(found.getMedicamentoId(), cantidadAEliminar);
            case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), cantidadAEliminar);
            case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), cantidadAEliminar);
            case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), cantidadAEliminar);
        }

        found.setCantidad(actual - cantidadAEliminar);
        safeRecalcular(h, "eliminarFarmaciaItemParcial");
        persist(h);
    }

    private CmGastoFarmaciaItem buscarFarmaciaExistente(CmHabitacion h, String origen, Long itemId) {
        if (h == null || h.getGastosFarmacia() == null || itemId == null) {
            return null;
        }
        for (CmGastoFarmaciaItem item : h.getGastosFarmacia()) {
            if (item == null) continue;
            if (!Objects.equals(normalizarOrigen(item.getOrigen(), ORIGEN_ENFERMERIA), origen)) continue;
            if (!Objects.equals(item.getMedicamentoId(), itemId)) continue;
            return item;
        }
        return null;
    }

    private void consumirFarmaciaPorOrigen(String origenNormalizado, Long itemId, int qty) {
        switch (origenNormalizado) {
            case ORIGEN_ENFERMERIA -> consumirMedicamentoEnfermeria(itemId, qty);
            case ORIGEN_INTERNA -> farmaciaInternaService.consumir(itemId, qty);
            case ORIGEN_EXTERNA -> consumirMedicamentoExterna(itemId, qty);
            case ORIGEN_SALA_OPERACIONES -> consumirSalaOperaciones(itemId, qty);
            case ORIGEN_USO_PACIENTE_INTERNO -> inventarioFisicoHijoService.consumirParaCuenta(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, itemId, qty);
            case ORIGEN_CARRITO_ROJO -> inventarioFisicoHijoService.consumirParaCuenta(TipoInventarioFisicoHijo.CARRITO_ROJO, itemId, qty);
            default -> throw new IllegalArgumentException("Inventario origen no válido.");
        }
    }

    @Transactional
    public void agregarGastoFarmacia(Long habitacionId, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, ORIGEN_ENFERMERIA, medicamentoId, cantidad);
    }

    @Transactional
    public void agregarGastoFarmacia(Long habitacionId, String origen, Long medicamentoId, Integer cantidad) {
        agregarFarmacia(habitacionId, origen, medicamentoId, cantidad);
    }

    @Transactional
    public void eliminarGastoFarmacia(Long habitacionId, Long itemId) {
        eliminarFarmaciaItem(habitacionId, itemId);
    }

    @PostConstruct
    public void initFromDb() {
        List<CmHabitacionStore> all = storeRepo.findAll();

        long maxRealHabitacionId = 1000;
        long maxItemId = 1;
        long maxCreditoSuffix = 1;
        long maxCargoExtraId = 1;

        for (CmHabitacionStore row : all) {
            try {
                CmHabitacion h = objectMapper.readValue(row.getPayloadJson(), CmHabitacion.class);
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
                maxCargoExtraId = Math.max(maxCargoExtraId, maxCargoExtraIdInHabitacion(h));

            } catch (Exception ex) {
                log.error("No se pudo cargar cm_habitacion_store id={}: {}", row.getId(), ex.getMessage(), ex);
            }
        }

        habitacionSeq.set(Math.max(1000, maxRealHabitacionId));
        normalizarCorrelativosExistentes();
        itemSeq.set(Math.max(1, maxItemId + 1));
        creditoSeq.set(Math.max(1, maxCreditoSuffix + 1));
        cargoExtraSeq.set(Math.max(1, maxCargoExtraId + 1));

        if (listarHabitaciones().isEmpty()) {
            crear(null, null, false);
        }

        log.info("CirugiaMenorHabitacionService init: {} registros cargados. SeqHabitacion={} SeqItem={} SeqCredito={} SeqCargoExtra={}",
                db.size(), habitacionSeq.get(), itemSeq.get(), creditoSeq.get(), cargoExtraSeq.get());
    }

    private long maxItemIdInHabitacion(CmHabitacion h) {
        long m = 1;
        for (CmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it != null && it.getId() != null) m = Math.max(m, it.getId());
        }
        for (CmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) {
            if (it != null && it.getId() != null) m = Math.max(m, it.getId());
        }
        return m;
    }

    private long maxCargoExtraIdInHabitacion(CmHabitacion h) {
        long m = 1;
        for (CmHabitacion.CargoExtra it : safeList(h.getCargosExtras())) {
            if (it != null && it.getId() != null) m = Math.max(m, it.getId());
        }
        return m;
    }

    private void normalizarCorrelativosExistentes() {
        List<CmHabitacion> ordenadas = new ArrayList<>();
        for (CmHabitacion h : db.values()) {
            if (h != null && h.getId() != null && h.getId() < CREDIT_BASE_ID) {
                ordenadas.add(h);
            }
        }
        ordenadas.sort(
                Comparator.comparingInt(this::ordenVisualHabitacion)
                        .thenComparing(CmHabitacion::getId)
        );

        int maxNumero = ordenadas.stream()
                .map(CmHabitacion::getNumeroHabitacion)
                .filter(Objects::nonNull)
                .filter(numero -> numero > 0)
                .max(Integer::compareTo)
                .orElse(0);
        boolean numeracionPrevia = maxNumero > 0;
        int siguiente = numeracionPrevia ? maxNumero + 1 : 1;

        for (CmHabitacion h : ordenadas) {
            boolean cambio = false;
            if (h.getNumeroHabitacion() == null) {
                h.setNumeroHabitacion(siguiente++);
                cambio = true;
            }
            if (h.getAliasHabitacion() == null) {
                String alias = extraerAliasCirugiaMenorLegacy(h.getNombre());
                h.setAliasHabitacion(alias);
                cambio = alias != null || cambio;
            }
            if (!Objects.equals(h.getOrden(), h.getNumeroHabitacion())) {
                h.setOrden(h.getNumeroHabitacion());
                cambio = true;
            }
            String nombreAnterior = h.getNombre();
            actualizarNombreCanonico(h);
            cambio = !Objects.equals(nombreAnterior, h.getNombre()) || cambio;
            if (cambio) {
                persist(h);
            }
            maxNumero = Math.max(maxNumero, h.getNumeroHabitacion());
        }
        numeroHabitacionSeq.set(maxNumero);
    }

    private String extraerAliasCirugiaMenorLegacy(String nombre) {
        String limpio = trimOrNull(nombre);
        if (limpio == null) return null;
        Matcher matcher = NOMBRE_CIRUGIA_MENOR_LEGACY.matcher(limpio);
        if (matcher.matches()) {
            return trimOrNull(matcher.group(1));
        }
        return limpio;
    }

    private void actualizarNombreCanonico(CmHabitacion h) {
        if (h == null || h.getNumeroHabitacion() == null) return;
        String base = "Cirugía Menor No." + h.getNumeroHabitacion();
        String alias = trimOrNull(h.getAliasHabitacion());
        h.setAliasHabitacion(alias);
        h.setNombre(alias == null ? base : base + " - " + alias);
    }

    public List<CmHabitacion> listar() {
        return listarHabitaciones();
    }

    public List<CmHabitacion> listarHabitaciones() {
        List<CmHabitacion> out = new ArrayList<>();
        for (CmHabitacion h : db.values()) {
            if (h == null || h.getId() == null) continue;
            if (h.getId() >= CREDIT_BASE_ID) continue;
            out.add(h);
        }
        out.sort(
                Comparator.comparingInt(this::ordenVisualHabitacion)
                        .thenComparing(CmHabitacion::getId)
        );
        return out;
    }

    public List<CmHabitacion> listarCreditosPorCerrar() {
        List<CmHabitacion> out = new ArrayList<>();
        for (CmHabitacion h : db.values()) {
            if (h == null || h.getId() == null) continue;
            if (h.getId() < CREDIT_BASE_ID) continue;
            if (h.getEstado() != CmHabitacion.Estado.CREDITO_POR_CERRAR) continue;
            out.add(h);
        }
        out.sort(Comparator.comparing(CmHabitacion::getId));
        return out;
    }

    public CmHabitacion nuevaHabitacionVacia() {
        CmHabitacion h = new CmHabitacion();
        h.setEstado(CmHabitacion.Estado.DISPONIBLE);
        ensureCollections(h);
        safeRecalcular(h, "nuevaHabitacionVacia");
        return h;
    }

    public void crear(String aliasHabitacion) {
        crear(aliasHabitacion, null, false);
    }

    public void crear(String aliasHabitacion, Integer orden) {
        crear(aliasHabitacion, orden, false);
    }

    public synchronized void crear(String aliasHabitacion, Integer orden, boolean mostrarBotonEliminarEnLista) {
        long id = habitacionSeq.incrementAndGet();
        CmHabitacion h = new CmHabitacion();
        h.setId(id);
        h.setNumeroHabitacion(Math.toIntExact(numeroHabitacionSeq.incrementAndGet()));
        h.setAliasHabitacion(aliasHabitacion);
        h.setOrden(h.getNumeroHabitacion());
        actualizarNombreCanonico(h);
        h.setEstado(CmHabitacion.Estado.DISPONIBLE);
        h.setMostrarBotonEliminarEnLista(mostrarBotonEliminarEnLista);
        ensureCollections(h);
        safeRecalcular(h, "crear");
        db.put(h.getId(), h);
        persist(h);
    }

    public CmHabitacion getOrThrow(Long id) {
        if (id == null) throw new IllegalArgumentException("ID requerido.");
        CmHabitacion h = db.get(id);
        if (h == null) throw new IllegalArgumentException("Habitación no encontrada.");
        ensureCollections(h);
        ensureEstadoDefault(h);
        return h;
    }

    public void actualizarNombre(Long id, String aliasHabitacion) {
        CmHabitacion h = getOrThrow(id);
        h.setAliasHabitacion(aliasHabitacion);
        actualizarNombreCanonico(h);
        persist(h);
    }

    public void actualizarBase(Long id, String nombre, Integer orden) {
        actualizarBase(id, nombre, orden, null);
    }

    public void actualizarBase(Long id, String aliasHabitacion, Integer orden, Boolean mostrarBotonEliminarEnLista) {
        CmHabitacion h = getOrThrow(id);
        h.setAliasHabitacion(aliasHabitacion);
        actualizarNombreCanonico(h);
        h.setOrden(h.getNumeroHabitacion());
        if (mostrarBotonEliminarEnLista != null) {
            h.setMostrarBotonEliminarEnLista(mostrarBotonEliminarEnLista);
        }

        persist(h);
    }

    public void eliminarSoloSiDisponible(Long id) {
        CmHabitacion h = getOrThrow(id);
        if (h.getEstado() != CmHabitacion.Estado.DISPONIBLE) {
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
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String diagnostico,
            String planTratamiento
    ) {
        guardarPaciente(
                id,
                pacienteNombres,
                pacienteApellidos,
                pacienteEdad,
                pacienteEdadMeses,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                diagnostico,
                null,
                planTratamiento,
                null,
                null
        );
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
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        guardarPaciente(
                id,
                pacienteNombres,
                pacienteApellidos,
                pacienteEdad,
                null,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                diagnostico,
                null,
                planTratamiento,
                fechaHoraIngreso,
                fechaHoraEgreso
        );
    }

    public void guardarPaciente(
            Long id,
            String pacienteNombres,
            String pacienteApellidos,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String diagnostico,
            String doctorAsignado,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        CmHabitacion h = getOrThrow(id);

        h.setPacienteNombres(trimOrNull(pacienteNombres));
        h.setPacienteApellidos(trimOrNull(pacienteApellidos));
        if (pacienteEdad != null && pacienteEdad < 0) {
            h.setPacienteEdad(null);
        } else {
            h.setPacienteEdad(pacienteEdad);
        }
        if (pacienteEdadMeses != null && pacienteEdadMeses < 0) {
            h.setPacienteEdadMeses(null);
        } else {
            h.setPacienteEdadMeses(pacienteEdadMeses);
        }
        h.setPacienteDpi(trimOrNull(pacienteDpi));
        h.setPacienteTelefono(trimOrNull(pacienteTelefono));
        h.setPacienteCorreo(trimOrNull(pacienteCorreo));
        h.setDiagnostico(trimOrNull(diagnostico));
        h.setDoctorAsignado(trimOrNull(doctorAsignado));
        h.setPlanTratamiento(trimOrNull(planTratamiento));
        h.setFechaHoraIngreso(fechaHoraIngreso);
        h.setFechaHoraEgreso(fechaHoraEgreso);

        if (h.getEstado() == CmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(CmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(h, "guardarPaciente");
        persist(h);
    }

    public void guardarPaciente(
            Long id,
            String pacienteNombres,
            String pacienteApellidos,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String diagnostico,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        guardarPaciente(
                id,
                pacienteNombres,
                pacienteApellidos,
                pacienteEdad,
                pacienteEdadMeses,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                diagnostico,
                null,
                planTratamiento,
                fechaHoraIngreso,
                fechaHoraEgreso
        );
    }

    // =========================
    // HONORARIOS
    // =========================
    public void agregarHonorario(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        agregarHonorario(habitacionId, null, doctorNombre, cargo, CmHonorarioMedicoItem.ORIGEN_MANUAL, monto);
    }

    public void agregarHonorario(Long habitacionId, Long doctorId, String doctorNombre, String cargo, String origen, BigDecimal monto) {
        CmHabitacion h = getOrThrow(habitacionId);

        BigDecimal m = nz(monto);
        if (m.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Monto invalido.");

        CmHonorarioMedicoItem it = new CmHonorarioMedicoItem();
        it.setId(nextItemId());
        it.setDoctorId(doctorId);
        it.setDoctorNombre(safe(doctorNombre));
        it.setCargo(safe(cargo));
        it.setOrigen(safe(origen) == null ? CmHonorarioMedicoItem.ORIGEN_MANUAL : safe(origen));
        it.setMonto(m);
        it.setFechaAgregado(LocalDateTime.now());

        h.getHonorariosMedicos().add(it);
        if (h.getEstado() == CmHabitacion.Estado.DISPONIBLE) h.setEstado(CmHabitacion.Estado.OCUPADA);

        safeRecalcular(h, "agregarHonorario");
        persist(h);
    }

    public void eliminarHonorarioItem(Long habitacionId, Long itemId) {
        CmHabitacion h = getOrThrow(habitacionId);
        h.getHonorariosMedicos().removeIf(x -> x != null && Objects.equals(x.getId(), itemId));
        safeRecalcular(h, "eliminarHonorarioItem");
        persist(h);
    }

    public void agregarHonorarioMedico(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        agregarHonorario(habitacionId, null, doctorNombre, cargo, CmHonorarioMedicoItem.ORIGEN_MANUAL, monto);
    }

    public void agregarHonorarioMedico(Long habitacionId, Long doctorId, String doctorNombre, String cargo, String origen, BigDecimal monto) {
        agregarHonorario(habitacionId, doctorId, doctorNombre, cargo, origen, monto);
    }

    public void eliminarHonorarioMedico(Long habitacionId, Long itemId) {
        eliminarHonorarioItem(habitacionId, itemId);
    }

    public void actualizarMontoHonorario(Long habitacionId, Long itemId, BigDecimal monto) {
        CmHabitacion h = getOrThrow(habitacionId);

        BigDecimal nuevoMonto = nz(monto);
        if (nuevoMonto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Monto inválido.");
        }

        CmHonorarioMedicoItem found = null;
        for (CmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }

        if (found == null) {
            throw new IllegalArgumentException("No se encontró el honorario seleccionado.");
        }

        found.setMonto(nuevoMonto);
        safeRecalcular(h, "actualizarMontoHonorario");
        persist(h);
    }

    // =========================
    // CARGOS EXTRA PERSISTIDOS
    // =========================
    public void agregarCargoExtraInsumo(Long habitacionId, Long insumoId, String nombre, String descripcion,
                                        BigDecimal precioUnitario, Integer cantidad) {
        agregarCargoExtra(habitacionId, CmHabitacion.TipoCargoExtra.INSUMO, insumoId, nombre, descripcion, precioUnitario, cantidad);
    }

    public void agregarCargoExtraLaboratorio(Long habitacionId, Long laboratorioId, String nombre, String descripcion,
                                             BigDecimal precioUnitario, Integer cantidad) {
        agregarCargoExtra(habitacionId, CmHabitacion.TipoCargoExtra.LABORATORIO, laboratorioId, nombre, descripcion, precioUnitario, cantidad);
    }

    public void agregarCargoExtra(Long habitacionId,
                                  CmHabitacion.TipoCargoExtra tipo,
                                  Long referenciaId,
                                  String nombre,
                                  String descripcion,
                                  BigDecimal precioUnitario,
                                  Integer cantidad) {
        CmHabitacion h = getOrThrow(habitacionId);

        int qty = cantidad == null ? 0 : cantidad;
        if (qty <= 0) throw new IllegalArgumentException("Cantidad inválida.");

        CmHabitacion.CargoExtra existente = buscarCargoExtraExistente(h, tipo, referenciaId, nombre, descripcion, precioUnitario);

        if (existente != null) {
            existente.setCantidad((existente.getCantidad() == null ? 0 : existente.getCantidad()) + qty);
        } else {
            CmHabitacion.CargoExtra extra = new CmHabitacion.CargoExtra();
            extra.setUsuarioRegistro(UsuarioRegistroActual.nombre());
            extra.setId(cargoExtraSeq.getAndIncrement());
            extra.setTipo(tipo);
            extra.setNombre(trimOrNull(nombre));
            extra.setDescripcion(trimOrNull(descripcion));
            extra.setCantidad(qty);
            extra.setPrecioUnitario(nz(precioUnitario));
            extra.setFechaAgregado(LocalDateTime.now());
            extra.recalcularSubtotal();

            h.getCargosExtras().add(extra);
        }

        if (h.getEstado() == CmHabitacion.Estado.DISPONIBLE) h.setEstado(CmHabitacion.Estado.OCUPADA);

        safeRecalcular(h, "agregarCargoExtra");
        persist(h);
    }

    public void eliminarCargoExtra(Long habitacionId, Long cargoExtraId) {
        CmHabitacion h = getOrThrow(habitacionId);
        boolean removed = h.getCargosExtras().removeIf(x -> x != null && Objects.equals(x.getId(), cargoExtraId));
        if (!removed) throw new IllegalArgumentException("Cargo extra no encontrado.");
        safeRecalcular(h, "eliminarCargoExtra");
        persist(h);
    }

    public void ajustarCantidadCargoExtra(Long habitacionId, Long cargoExtraId, int delta) {
        if (delta == 0) return;

        CmHabitacion h = getOrThrow(habitacionId);
        CmHabitacion.CargoExtra found = null;
        for (CmHabitacion.CargoExtra item : safeList(h.getCargosExtras())) {
            if (item != null && Objects.equals(item.getId(), cargoExtraId)) {
                found = item;
                break;
            }
        }
        if (found == null) throw new IllegalArgumentException("Cargo extra no encontrado.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        int nuevaCantidad = actual + delta;
        if (nuevaCantidad <= 0) {
            throw new IllegalArgumentException("La cantidad no puede quedar menor a 1.");
        }

        found.setCantidad(nuevaCantidad);
        safeRecalcular(h, "ajustarCantidadCargoExtra");
        persist(h);
    }

    public void eliminarCargoExtra(Long habitacionId, Long cargoExtraId, Integer cantidadAEliminar) {
        if (cantidadAEliminar == null || cantidadAEliminar <= 0) {
            throw new IllegalArgumentException("Cantidad invalida.");
        }

        CmHabitacion h = getOrThrow(habitacionId);
        CmHabitacion.CargoExtra found = null;
        for (CmHabitacion.CargoExtra item : safeList(h.getCargosExtras())) {
            if (item != null && Objects.equals(item.getId(), cargoExtraId)) {
                found = item;
                break;
            }
        }
        if (found == null) throw new IllegalArgumentException("Cargo extra no encontrado.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        if (cantidadAEliminar >= actual) {
            eliminarCargoExtra(habitacionId, cargoExtraId);
            return;
        }

        found.setCantidad(actual - cantidadAEliminar);
        safeRecalcular(h, "eliminarCargoExtraParcial");
        persist(h);
    }

    public void guardarNotaImportante(Long id, String notaImportante) {
        CmHabitacion h = getOrThrow(id);
        String nota = trimOrNull(notaImportante);
        h.setNotaImportante(nota);
        h.setNotaImportanteFecha(nota == null ? null : LocalDateTime.now());
        persist(h);
    }

    public void eliminarNotaImportante(Long id) {
        CmHabitacion h = getOrThrow(id);
        h.setNotaImportante(null);
        h.setNotaImportanteFecha(null);
        persist(h);
    }

    private CmHabitacion.CargoExtra buscarCargoExtraExistente(CmHabitacion h,
                                                              CmHabitacion.TipoCargoExtra tipo,
                                                              Long referenciaId,
                                                              String nombre,
                                                              String descripcion,
                                                              BigDecimal precioUnitario) {
        for (CmHabitacion.CargoExtra x : safeList(h.getCargosExtras())) {
            if (x == null) continue;
            if (x.getTipo() != tipo) continue;
            if (!Objects.equals(trimOrNull(x.getNombre()), trimOrNull(nombre))) continue;
            if (!Objects.equals(trimOrNull(x.getDescripcion()), trimOrNull(descripcion))) continue;
            if (nz(x.getPrecioUnitario()).compareTo(nz(precioUnitario)) != 0) continue;
            return x;
        }
        return null;
    }

    // =========================
    // CIERRES
    // =========================
    public void finalizarCuenta(Long id) {
        CmHabitacion h = getOrThrow(id);
        // El stock ya se descuenta al agregar cada item a la cuenta. Al cobrar,
        // solo se limpia la habitacion; devolverlo aqui anulaba el consumo real.
        limpiarHabitacion(h, false);
        persist(h);
    }

    public void finalizar(Long id) {
        finalizarCuenta(id);
    }

    @Transactional
    public void restaurarCuentaFinalizada(GmResumenHistorico historico) {
        if (historico == null || historico.getHabitacionId() == null) {
            throw new IllegalArgumentException("No se encontro la cuenta historica de Cirugia Menor.");
        }
        Long id = fromMovimientoHabitacionId(historico.getHabitacionId());
        CmHabitacion h = getOrThrow(id);
        if (h.getEstado() != null && h.getEstado() != CmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("No se puede retornar la cuenta porque " + safe(h.getNombre()) + " no esta disponible.");
        }
        limpiarHabitacion(h, false);
        h.setEstado(CmHabitacion.Estado.OCUPADA);
        h.setPacienteNombre(historico.getPacienteNombre());
        h.setPacienteEdad(historico.getPacienteEdad());
        h.setPacienteDpi(historico.getPacienteDpi());
        h.setPacienteTelefono(historico.getPacienteTelefono());
        h.setPacienteCorreo(historico.getPacienteCorreo());
        h.setDiagnostico(historico.getDiagnostico());
        h.setPlanTratamiento(historico.getPlanTratamiento());
        h.setGastosFarmacia(restaurarFarmaciaCirugia(historico.getFarmaciaDetalleJson()));
        h.setHonorariosMedicos(restaurarHonorariosCirugia(historico.getHonorariosDetalleJson()));
        h.setCargosExtras(restaurarCargosCirugia(historico.getInsumosDetalleJson(), historico.getLaboratoriosDetalleJson()));
        safeRecalcular(h, "restaurarCuentaFinalizada");
        persist(h);
    }

    private List<CmGastoFarmaciaItem> restaurarFarmaciaCirugia(String json) {
        List<CmGastoFarmaciaItem> out = new ArrayList<>();
        for (Map<String, Object> row : filasHistoricas(json)) {
            CmGastoFarmaciaItem i = new CmGastoFarmaciaItem();
            i.setUsuarioRegistro(textoHistorico(row, "usuarioRegistro"));
            i.setId(itemSeq.getAndIncrement()); i.setMedicamentoId(longHistorico(row, "medicamentoId"));
            i.setNombre(textoHistorico(row, "nombre")); i.setPresentacion(textoHistorico(row, "presentacion"));
            i.setOrigen(textoHistorico(row, "origen")); i.setPrecioUnitario(decimalHistorico(row, "precioUnitario", "precio", "costoUnitario"));
            i.setCantidad(enteroHistorico(row, "cantidad")); out.add(i);
        }
        return out;
    }

    private List<CmHonorarioMedicoItem> restaurarHonorariosCirugia(String json) {
        List<CmHonorarioMedicoItem> out = new ArrayList<>();
        for (Map<String, Object> row : filasHistoricas(json)) {
            CmHonorarioMedicoItem i = new CmHonorarioMedicoItem();
            i.setId(itemSeq.getAndIncrement()); i.setDoctorId(longHistorico(row, "doctorId"));
            i.setDoctorNombre(textoHistorico(row, "doctorNombre")); i.setCargo(textoHistorico(row, "cargo"));
            i.setOrigen(textoHistorico(row, "origen")); i.setMonto(decimalHistorico(row, "monto")); out.add(i);
        }
        return out;
    }

    private List<CmHabitacion.CargoExtra> restaurarCargosCirugia(String insumos, String laboratorios) {
        List<CmHabitacion.CargoExtra> out = new ArrayList<>();
        agregarCargosCirugia(out, insumos, CmHabitacion.TipoCargoExtra.INSUMO);
        agregarCargosCirugia(out, laboratorios, CmHabitacion.TipoCargoExtra.LABORATORIO);
        return out;
    }

    private void agregarCargosCirugia(List<CmHabitacion.CargoExtra> out, String json, CmHabitacion.TipoCargoExtra tipo) {
        for (Map<String, Object> row : filasHistoricas(json)) {
            CmHabitacion.CargoExtra i = new CmHabitacion.CargoExtra();
            i.setUsuarioRegistro(textoHistorico(row, "usuarioRegistro")); i.setId(cargoExtraSeq.getAndIncrement()); i.setTipo(tipo);
            i.setNombre(textoHistorico(row, "nombre")); i.setDescripcion(textoHistorico(row, "presentacion", "descripcion"));
            i.setPrecioUnitario(decimalHistorico(row, "precioUnitario", "precio", "costoUnitario")); i.setCantidad(enteroHistorico(row, "cantidad")); out.add(i);
        }
    }

    private List<Map<String, Object>> filasHistoricas(String json) {
        try { return objectMapper.readValue(json == null || json.isBlank() ? "[]" : json, new TypeReference<>() {}); }
        catch (Exception ex) { throw new IllegalArgumentException("El detalle historico de Cirugia Menor no se puede restaurar."); }
    }
    private String textoHistorico(Map<String,Object> row, String... keys) { for(String k:keys){Object v=row.get(k);if(v!=null&&!String.valueOf(v).isBlank())return String.valueOf(v);}return null; }
    private Long longHistorico(Map<String,Object> row, String key) { try{return row.get(key)==null?null:new BigDecimal(String.valueOf(row.get(key))).longValue();}catch(Exception e){return null;} }
    private int enteroHistorico(Map<String,Object> row, String key) { try{return Math.max(1,new BigDecimal(String.valueOf(row.get(key))).intValue());}catch(Exception e){return 1;} }
    private BigDecimal decimalHistorico(Map<String,Object> row, String... keys) { for(String k:keys){try{if(row.get(k)!=null)return new BigDecimal(String.valueOf(row.get(k)));}catch(Exception ignored){}}return BigDecimal.ZERO; }

    public void limpiarDespuesDeEncamamiento(Long id) {
        CmHabitacion h = getOrThrow(id);
        limpiarHabitacion(h);
        persist(h);
    }

    public void limpiarSinDevolverStock(Long id) {
        CmHabitacion h = getOrThrow(id);
        limpiarHabitacion(h, false);
        persist(h);
    }

    public void enviarACredito(Long id) {
        CmHabitacion origen = getOrThrow(id);

        CmHabitacion credito = clonarParaCredito(origen);
        credito.setId(CREDIT_BASE_ID + creditoSeq.getAndIncrement());

        db.put(credito.getId(), credito);
        persist(credito);

        // La cuenta a credito conserva los cargos ya consumidos. Limpiar el
        // origen no debe reingresar el stock, porque produciria existencias ficticias.
        limpiarHabitacion(origen, false);
        persist(origen);
    }

    public void restaurarEnMemoriaTrasRollback(CmHabitacion snapshot) {
        if (snapshot == null || snapshot.getId() == null) return;
        ensureCollections(snapshot);
        safeRecalcular(snapshot, "restaurarEnMemoriaTrasRollback");
        db.put(snapshot.getId(), snapshot);
    }

    private CmHabitacion clonarParaCredito(CmHabitacion origen) {
        CmHabitacion c = new CmHabitacion();
        c.setNombre(origen.getNombre());
        c.setEstado(CmHabitacion.Estado.CREDITO_POR_CERRAR);

        c.setPacienteNombre(origen.getPacienteNombre());
        c.setPacienteEdad(origen.getPacienteEdad());
        c.setPacienteEdadMeses(origen.getPacienteEdadMeses());
        c.setPacienteDpi(origen.getPacienteDpi());
        c.setPacienteTelefono(origen.getPacienteTelefono());
        c.setPacienteCorreo(origen.getPacienteCorreo());
        c.setDiagnostico(origen.getDiagnostico());
        c.setPlanTratamiento(origen.getPlanTratamiento());
        c.setFechaHoraIngreso(origen.getFechaHoraIngreso());
        c.setFechaHoraEgreso(origen.getFechaHoraEgreso());

        c.setGastosFarmacia(copyFarmacia(origen.getGastosFarmacia()));
        c.setHonorariosMedicos(copyHonorarios(origen.getHonorariosMedicos()));
        c.setCargosExtras(copyCargosExtras(origen.getCargosExtras()));

        ensureCollections(c);
        safeRecalcular(c, "clonarParaCredito");
        return c;
    }

    private List<CmGastoFarmaciaItem> copyFarmacia(List<CmGastoFarmaciaItem> in) {
        List<CmGastoFarmaciaItem> out = new ArrayList<>();
        for (CmGastoFarmaciaItem x : safeList(in)) {
            if (x == null) continue;
            CmGastoFarmaciaItem c = new CmGastoFarmaciaItem();
            c.setUsuarioRegistro(x.getUsuarioRegistro());
            c.setId(x.getId());
            c.setMedicamentoId(x.getMedicamentoId());
            c.setNombre(x.getNombre());
            c.setPresentacion(x.getPresentacion());
            c.setPrecioUnitario(x.getPrecioUnitario());
            c.setCantidad(x.getCantidad());
            c.setOrigen(x.getOrigen());
            c.setFechaAgregado(x.getFechaAgregado());
            out.add(c);
        }
        return out;
    }

    private List<CmHonorarioMedicoItem> copyHonorarios(List<CmHonorarioMedicoItem> in) {
        List<CmHonorarioMedicoItem> out = new ArrayList<>();
        for (CmHonorarioMedicoItem x : safeList(in)) {
            if (x == null) continue;
            CmHonorarioMedicoItem c = new CmHonorarioMedicoItem();
            c.setId(x.getId());
            c.setDoctorId(x.getDoctorId());
            c.setDoctorNombre(x.getDoctorNombre());
            c.setCargo(x.getCargo());
            c.setOrigen(x.getOrigen());
            c.setMonto(x.getMonto());
            c.setFechaAgregado(x.getFechaAgregado());
            out.add(c);
        }
        return out;
    }

    private List<CmHabitacion.CargoExtra> copyCargosExtras(List<CmHabitacion.CargoExtra> in) {
        List<CmHabitacion.CargoExtra> out = new ArrayList<>();
        for (CmHabitacion.CargoExtra x : safeList(in)) {
            if (x == null) continue;
            CmHabitacion.CargoExtra c = new CmHabitacion.CargoExtra();
            c.setUsuarioRegistro(x.getUsuarioRegistro());
            c.setId(x.getId());
            c.setTipo(x.getTipo());
            c.setNombre(x.getNombre());
            c.setDescripcion(x.getDescripcion());
            c.setCantidad(x.getCantidad());
            c.setPrecioUnitario(x.getPrecioUnitario());
            c.setFechaAgregado(x.getFechaAgregado());
            c.recalcularSubtotal();
            out.add(c);
        }
        return out;
    }

    // =========================
    // Movimiento ID helpers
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

    public boolean isMovimientoHabitacionIdDeCirugiaMenor(Long movimientoHabitacionId) {
        return movimientoHabitacionId != null && movimientoHabitacionId >= MOVIMIENTO_ID_OFFSET;
    }

    private String buildCirugiaMenorDisplayName(CmHabitacion h) {
        if (h == null) return "Cirugía Menor";
        String n = safe(h.getNombre());
        Integer num = extractFirstNumber(n);
        if (num == null && h.getId() != null) num = Math.toIntExact(h.getId());
        if (num == null) return "Cirugía Menor";
        return "Cirugía Menor (Habitación " + num + ")";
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
    // Movimientos de cierre
    // =========================
    public void registrarMovimientosCierre(Long habitacionId, GmMovimientoCuentaService movimientoCuentaService) {
        if (habitacionId == null || movimientoCuentaService == null) return;

        CmHabitacion h = getOrThrow(habitacionId);

        GmHabitacion gm = new GmHabitacion();
        gm.setId(toMovimientoHabitacionId(h.getId()));
        gm.setNombre(buildCirugiaMenorDisplayName(h));
        gm.setPacienteNombre(h.getPacienteNombre());
        gm.setPacienteEdad(h.getPacienteEdad());
        gm.setPacienteEdadMeses(h.getPacienteEdadMeses());
        gm.setTituloProcedimiento(h.getDiagnostico());

        for (CmGastoFarmaciaItem it : safeList(h.getGastosFarmacia())) {
            if (it == null) continue;
            BigDecimal pu = nz(it.getPrecioUnitario());
            int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
            if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
            String desc = joinFarmaciaDesc(it.getNombre(), it.getPresentacion(), qty, it.getOrigen());

            movimientoCuentaService.registrar(TipoMovimientoCuenta.FARMACIA, sub, desc, gm);
        }

        for (CmHabitacion.CargoExtra it : safeList(h.getCargosExtras())) {
            if (it == null) continue;
            BigDecimal pu = nz(it.getPrecioUnitario());
            int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
            if (qty <= 0 || pu.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal sub = pu.multiply(BigDecimal.valueOf(qty));
            String desc = joinDesc(it.getNombre(), it.getDescripcion(), qty);

            TipoMovimientoCuenta tipo = it.getTipo() == CmHabitacion.TipoCargoExtra.LABORATORIO
                    ? TipoMovimientoCuenta.LABORATORIO
                    : TipoMovimientoCuenta.INSUMO;

            movimientoCuentaService.registrar(tipo, sub, desc, gm);
        }

        for (CmHonorarioMedicoItem it : safeList(h.getHonorariosMedicos())) {
            if (it == null) continue;
            BigDecimal m = nz(it.getMonto());
            if (m.compareTo(BigDecimal.ZERO) <= 0) continue;

            String desc = joinHonorarioDesc(it.getDoctorNombre(), it.getCargo());
            movimientoCuentaService.registrar(TipoMovimientoCuenta.HONORARIO, m, desc, gm);
        }
    }

    // =========================
    // Persistencia JSON
    // =========================
    private void persist(CmHabitacion h) {
        if (h == null || h.getId() == null) return;

        long metricStart = traffic.start();
        String measuredPayload = null;
        Boolean unchangedPayload = null;
        boolean repositoryAccepted = false;
        String payloadAnterior = null;
        boolean existiaAntes = false;
        try {
            String json = objectMapper.writeValueAsString(h);
            measuredPayload = json;

            Optional<CmHabitacionStore> existente = storeRepo.findById(h.getId());
            existiaAntes = existente.isPresent();
            payloadAnterior = existente.map(CmHabitacionStore::getPayloadJson).orElse(null);
            if (metricStart != 0 && payloadAnterior != null) unchangedPayload = json.equals(payloadAnterior);

            CmHabitacionStore row = existente.orElseGet(() -> {
                CmHabitacionStore r = new CmHabitacionStore();
                r.setId(h.getId());
                return r;
            });

            row.setPayloadJson(json);
            row.setUpdatedAt(LocalDateTime.now());
            storeRepo.saveAndFlush(row);
            repositoryAccepted = true;

        } catch (Exception ex) {
            log.error("No se pudo persistir CmHabitacion id={}: {}", h.getId(), ex.getMessage(), ex);
            restaurarPayloadAnteriorEnMemoria(h.getId(), existiaAntes, payloadAnterior);
            throw new IllegalStateException("No se pudo guardar el cambio de Cirugía Menor.", ex);
        } finally {
            traffic.write(TrafficMeasurements.Source.CM, metricStart, measuredPayload, unchangedPayload, repositoryAccepted);
        }
    }

    private void restaurarPayloadAnteriorEnMemoria(Long id, boolean existiaAntes, String payloadAnterior) {
        if (id == null) return;
        if (!existiaAntes || payloadAnterior == null || payloadAnterior.isBlank()) {
            db.remove(id);
            return;
        }
        try {
            CmHabitacion anterior = objectMapper.readValue(payloadAnterior, CmHabitacion.class);
            if (anterior.getId() == null) anterior.setId(id);
            ensureCollections(anterior);
            safeRecalcular(anterior, "restaurarPayloadAnteriorEnMemoria");
            db.put(id, anterior);
        } catch (Exception restoreEx) {
            log.error("No se pudo restaurar CmHabitacion id={} tras fallo de persistencia: {}",
                    id, restoreEx.getMessage(), restoreEx);
        }
    }

    // =========================
    // Limpieza habitación
    // =========================
    private void limpiarHabitacion(CmHabitacion h) {
        limpiarHabitacion(h, true);
    }

    private void limpiarHabitacion(CmHabitacion h, boolean devolverStock) {
        if (h == null) return;

        if (devolverStock) {
            devolverStockFarmaciaHabitacion(h);
        }
        h.limpiarCuentaCompleta();
        ensureCollections(h);
        safeRecalcular(h, "limpiarHabitacion");
    }

    private void devolverStockFarmaciaHabitacion(CmHabitacion h) {
        if (h == null || h.getGastosFarmacia() == null) return;

        for (CmGastoFarmaciaItem it : new ArrayList<>(h.getGastosFarmacia())) {
            if (it == null) continue;

            String origen = normalizarOrigen(it.getOrigen(), ORIGEN_ENFERMERIA);
            int cantidad = (it.getCantidad() == null) ? 0 : it.getCantidad();

            if (it.getMedicamentoId() == null || cantidad <= 0) {
                continue;
            }

            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverMedicamentoEnfermeria(it.getMedicamentoId(), cantidad);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(it.getMedicamentoId(), cantidad);
                case ORIGEN_EXTERNA -> devolverMedicamentoExterna(it.getMedicamentoId(), cantidad);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(it.getMedicamentoId(), cantidad);
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, it.getMedicamentoId(), cantidad);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, it.getMedicamentoId(), cantidad);
            }
        }
    }

    private TipoInventarioFisicoHijo tipoInventarioFisicoHijo(String origen) {
        return ORIGEN_USO_PACIENTE_INTERNO.equals(origen)
                ? TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                : TipoInventarioFisicoHijo.CARRITO_ROJO;
    }

    private void devolverInventarioFisicoHijo(TipoInventarioFisicoHijo tipo, Long itemId, int cantidad) {
        inventarioFisicoHijoService.devolverDesdeCuenta(tipo, itemId, cantidad);
    }

    // =========================
    // Helpers
    // =========================
    private int ordenVisualHabitacion(CmHabitacion h) {
        if (h == null) return Integer.MAX_VALUE;

        Integer orden = h.getOrden();
        if (orden != null && orden >= 0) {
            return orden;
        }

        Long id = h.getId();
        if (id == null) return Integer.MAX_VALUE;

        if (id > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return id.intValue();
    }

    private Integer normalizarOrden(Integer orden) {
        if (orden == null) return null;
        return orden < 0 ? 0 : orden;
    }

    private int siguienteOrdenHabitacion() {
        int max = 0;

        for (CmHabitacion h : db.values()) {
            if (h == null || h.getId() == null) continue;
            if (h.getId() >= CREDIT_BASE_ID) continue;
            max = Math.max(max, ordenVisualHabitacion(h));
        }

        return max + 1;
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private long nextItemId() {
        return itemSeq.getAndIncrement();
    }

    private void ensureCollections(CmHabitacion h) {
        if (h.getGastosFarmacia() == null) h.setGastosFarmacia(new ArrayList<>());
        if (h.getHonorariosMedicos() == null) h.setHonorariosMedicos(new ArrayList<>());
        if (h.getCargosExtras() == null) h.setCargosExtras(new ArrayList<>());
    }

    private void ensureEstadoDefault(CmHabitacion h) {
        if (h.getEstado() == null) h.setEstado(CmHabitacion.Estado.DISPONIBLE);
    }

    private void safeRecalcular(CmHabitacion h, String reason) {
        try {
            if (h == null) return;

            ensureCollections(h);
            ensureEstadoDefault(h);
            h.recalcularTotales();

        } catch (Exception ex) {
            log.warn("No se pudo recalcular CmHabitacion ({}): {}", reason, ex.getMessage());
        }
    }

    public CmHabitacion prepararEncamamiento(Long cirugiaMenorId) {
        CmHabitacion em = getOrThrow(cirugiaMenorId);

        if (em.getEstado() == null || em.getEstado() == CmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("La habitación de cirugía menor no tiene una cuenta activa para encamar.");
        }

        return em;
    }

    private static String defaultNombre(String nombre, Long id) {
        String n = safe(nombre);
        if (!n.isBlank()) return n;
        return "Cirugía Menor " + (id == null ? "" : id);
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

    private static String joinDesc(String nombre, String presentacion, int qty) {
        String base = (safe(nombre) + " " + safe(presentacion)).trim();
        if (base.isBlank()) return "x" + qty;
        return base + " x" + qty;
    }

    private static String joinFarmaciaDesc(String nombre, String presentacion, int qty, String origen) {
        String base = joinDesc(nombre, presentacion, qty);
        String origenNorm = safe(origen).trim().toUpperCase(Locale.ROOT);
        if (origenNorm.isBlank()) {
            return base;
        }
        return base + " [ORIGEN=" + origenNorm + "]";
    }

    private static String joinHonorarioDesc(String doctor, String cargo) {
        String d = safe(doctor);
        String c = safe(cargo);

        if (!d.isBlank() && !c.isBlank()) return d + " - " + c;
        if (!d.isBlank()) return d;
        if (!c.isBlank()) return c;
        return null;
    }
}

