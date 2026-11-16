package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.medident.medident.model.*;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GmHabitacionService {

    @org.springframework.beans.factory.annotation.Autowired
    private TrafficMeasurements traffic = TrafficMeasurements.disabled();

    private static final Logger log = LoggerFactory.getLogger(GmHabitacionService.class);

    private final GmFarmaciaInternaService farmaciaInternaService;
    private final GmHabitacionStoreRepository storeRepo;
    private final CalProcedimientoRepository calProcedimientoRepository;
    private final ObjectMapper objectMapper;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final InventarioFisicoHijoService inventarioFisicoHijoService;

    private final Map<Long, GmHabitacion> db = new ConcurrentHashMap<>();
    private final Map<Long, GmHabitacion> cache = db;
    private final List<GmHabitacion> historicoFinalizadas = Collections.synchronizedList(new ArrayList<>());

    private final AtomicLong habitacionSeq = new AtomicLong(100);
    private final AtomicLong numeroHabitacionSeq = new AtomicLong(0);
    private final AtomicLong farmaciaItemSeq = new AtomicLong(1);
    private final AtomicLong honorarioItemSeq = new AtomicLong(1);
    private final AtomicLong cargoExtraSeq = new AtomicLong(1);

    private static final String ORIGEN_INTERNA = "INTERNA";
    private static final String ORIGEN_ENFERMERIA = "ENFERMERIA";
    private static final String ORIGEN_EXTERNA = "EXTERNA";
    private static final String ORIGEN_SALA_OPERACIONES = "SALA_OPERACIONES";
    private static final String ORIGEN_USO_PACIENTE_INTERNO = "USO_PACIENTE_INTERNO";
    private static final String ORIGEN_CARRITO_ROJO = "CARRITO_ROJO";
    private static final Pattern NOMBRE_HABITACION_LEGACY = Pattern.compile(
            "^\\s*habitaci[oó]n\\s*(?:no\\.?\\s*)?\\d+\\s*(?:-\\s*(.*))?$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    public GmHabitacionService(
            GmFarmaciaInternaService farmaciaInternaService,
            GmHabitacionStoreRepository storeRepo,
            CalProcedimientoRepository calProcedimientoRepository,
            ObjectMapper objectMapper,
            MedicamentoRepository medicamentoRepository,
            InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            InventarioFisicoHijoService inventarioFisicoHijoService
    ) {
        this.farmaciaInternaService = farmaciaInternaService;
        this.storeRepo = storeRepo;
        this.calProcedimientoRepository = calProcedimientoRepository;
        this.objectMapper = objectMapper;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.inventarioFisicoHijoService = inventarioFisicoHijoService;
    }

    @PostConstruct
    public void initFromDb() {
        List<GmHabitacionStore> all = storeRepo.findAll();
        long maxId = 100;
        long maxFarmId = 1;
        long maxHonId = 1;
        long maxExtraId = 1;

        for (GmHabitacionStore row : all) {
            try {
                GmHabitacion h = objectMapper.readValue(row.getPayloadJson(), GmHabitacion.class);
                if (h.getId() == null) h.setId(row.getId());

                ensureCollections(h);
                ensureNumericDefaults(h);
                if (h.getEstado() == null) h.setEstado(GmHabitacion.Estado.DISPONIBLE);

                h.setCostoHabitacion(BigDecimal.ZERO);
                h.setDiasHabitacion(0);

                safeRecalcular(h, "initFromDb");
                db.put(h.getId(), h);

                if (h.getId() != null) maxId = Math.max(maxId, h.getId());
                maxFarmId = Math.max(maxFarmId, maxFarmaciaId(h));
                maxHonId = Math.max(maxHonId, maxHonorarioId(h));
                maxExtraId = Math.max(maxExtraId, maxCargoExtraId(h));

            } catch (Exception ex) {
                log.error("No se pudo cargar gm_habitacion_store id={}: {}", row.getId(), ex.getMessage(), ex);
            }
        }

        habitacionSeq.set(maxId);
        normalizarCorrelativosExistentes();
        farmaciaItemSeq.set(Math.max(1, maxFarmId + 1));
        honorarioItemSeq.set(Math.max(1, maxHonId + 1));
        cargoExtraSeq.set(Math.max(1, maxExtraId + 1));

        log.info("GmHabitacionService initFromDb: {} habitaciones cargadas. Seq={}", db.size(), habitacionSeq.get());
    }

    // ==========================================================
    // Integración Emergencia -> Gastos Médicos (Encamamiento)
    // ==========================================================
    public void recibirDesdeEmergencia(Long gmHabitacionId, EmHabitacion em) {
        recibirDesdeEmergencia(gmHabitacionId, em, null);
    }

    public void recibirDesdeCirugiaMenor(Long gmHabitacionId, CmHabitacion cm) {
        if (cm == null) {
            throw new IllegalArgumentException("Espacio de Cirugía Menor requerido.");
        }
        EmHabitacion adapter = new EmHabitacion();
        adapter.setPacienteNombre(cm.getPacienteNombre());
        adapter.setPacienteEdad(cm.getPacienteEdad());
        adapter.setPacienteEdadMeses(cm.getPacienteEdadMeses());
        adapter.setPacienteDpi(cm.getPacienteDpi());
        adapter.setPacienteTelefono(cm.getPacienteTelefono());
        adapter.setPacienteCorreo(cm.getPacienteCorreo());
        adapter.setDiagnostico(cm.getDiagnostico());
        adapter.setPlanTratamiento(cm.getPlanTratamiento());
        adapter.setFechaHoraIngreso(cm.getFechaHoraIngreso());
        adapter.setFechaHoraEgreso(cm.getFechaHoraEgreso());

        List<EmGastoFarmaciaItem> farmacia = new ArrayList<>();
        for (CmGastoFarmaciaItem src : cm.getGastosFarmacia()) {
            if (src == null) continue;
            EmGastoFarmaciaItem dst = new EmGastoFarmaciaItem();
            dst.setUsuarioRegistro(src.getUsuarioRegistro());
            dst.setMedicamentoId(src.getMedicamentoId());
            dst.setNombre(src.getNombre());
            dst.setPresentacion(src.getPresentacion());
            dst.setPrecioUnitario(src.getPrecioUnitario());
            dst.setCantidad(src.getCantidad());
            dst.setOrigen(src.getOrigen());
            dst.setFechaAgregado(src.getFechaAgregado());
            farmacia.add(dst);
        }
        adapter.setGastosFarmacia(farmacia);

        List<EmHonorarioMedicoItem> honorarios = new ArrayList<>();
        for (CmHonorarioMedicoItem src : cm.getHonorariosMedicos()) {
            if (src == null) continue;
            EmHonorarioMedicoItem dst = new EmHonorarioMedicoItem();
            dst.setDoctorId(src.getDoctorId());
            dst.setDoctorNombre(src.getDoctorNombre());
            dst.setCargo(src.getCargo());
            dst.setOrigen(src.getOrigen());
            dst.setMonto(src.getMonto());
            dst.setFechaAgregado(src.getFechaAgregado());
            honorarios.add(dst);
        }
        adapter.setHonorariosMedicos(honorarios);

        List<EmHabitacion.CargoExtra> extras = new ArrayList<>();
        for (CmHabitacion.CargoExtra src : cm.getCargosExtras()) {
            if (src == null) continue;
            EmHabitacion.CargoExtra dst = new EmHabitacion.CargoExtra();
            dst.setUsuarioRegistro(src.getUsuarioRegistro());
            dst.setTipo(src.getTipo() == CmHabitacion.TipoCargoExtra.LABORATORIO
                    ? EmHabitacion.TipoCargoExtra.LABORATORIO
                    : EmHabitacion.TipoCargoExtra.INSUMO);
            dst.setNombre(src.getNombre());
            dst.setDescripcion(src.getDescripcion());
            dst.setCantidad(src.getCantidad());
            dst.setPrecioUnitario(src.getPrecioUnitario());
            dst.setFechaAgregado(src.getFechaAgregado());
            extras.add(dst);
        }
        adapter.setCargosExtras(extras);
        recibirDesdeEmergencia(gmHabitacionId, adapter, null);
    }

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
        gm.setPacienteNombres(em.getPacienteNombres());
        gm.setPacienteApellidos(em.getPacienteApellidos());
        gm.setPacienteEdad(em.getPacienteEdad());
        gm.setPacienteEdadMeses(em.getPacienteEdadMeses());
        gm.setPacienteDpi(trimOrNull(em.getPacienteDpi()));
        gm.setPacienteTelefono(trimOrNull(em.getPacienteTelefono()));
        gm.setPacienteCorreo(trimOrNull(em.getPacienteCorreo()));
        gm.setTituloProcedimiento(trimOrNull(em.getDiagnostico()));
        gm.setPlanTratamiento(trimOrNull(em.getPlanTratamiento()));
        gm.setDoctorAsignado(em.getDoctorAsignado());
        gm.setNotaImportante(em.getNotaImportante());
        gm.setNotaImportanteFecha(em.getNotaImportanteFecha());
        gm.setFechaHoraIngreso(em.getFechaHoraIngreso());
        gm.setFechaHoraEgreso(em.getFechaHoraEgreso());

        if (em.getGastosFarmacia() != null) {
            for (EmGastoFarmaciaItem src : em.getGastosFarmacia()) {
                if (src == null) continue;

                GmGastoFarmaciaItem dst = new GmGastoFarmaciaItem();
                dst.setUsuarioRegistro(src.getUsuarioRegistro());
                dst.setId(farmaciaItemSeq.getAndIncrement());
                dst.setMedicamentoId(src.getMedicamentoId());
                dst.setNombre(src.getNombre());
                dst.setPresentacion(src.getPresentacion());
                dst.setPrecioUnitario(nz(src.getPrecioUnitario()));
                dst.setCantidad(src.getCantidad() == null ? 0 : src.getCantidad());
                dst.setOrigen(normalizarOrigen(src.getOrigen(), ORIGEN_ENFERMERIA));
                dst.setFechaAgregado(src.getFechaAgregado());

                gm.getGastosFarmacia().add(dst);
            }
        }

        if (em.getHonorariosMedicos() != null) {
            for (EmHonorarioMedicoItem src : em.getHonorariosMedicos()) {
                if (src == null) continue;

                GmHonorarioMedicoItem dst = new GmHonorarioMedicoItem();
                dst.setId(honorarioItemSeq.getAndIncrement());
                dst.setDoctorId(src.getDoctorId());
                dst.setDoctorNombre(trimOrNull(src.getDoctorNombre()));
                dst.setCargo(trimOrNull(src.getCargo()));
                dst.setOrigen(trimOrNull(src.getOrigen()));
                dst.setMonto(nz(src.getMonto()));
                dst.setFechaAgregado(src.getFechaAgregado());

                gm.getHonorariosMedicos().add(dst);
            }
        }

        if (em.getCargosExtras() != null && !em.getCargosExtras().isEmpty()) {
            for (EmHabitacion.CargoExtra src : em.getCargosExtras()) {
                if (src == null) continue;

                GmHabitacion.CargoExtra extra = new GmHabitacion.CargoExtra();
                extra.setUsuarioRegistro(src.getUsuarioRegistro());
                extra.setId(cargoExtraSeq.getAndIncrement());
                extra.setTipo(src.getTipo() == EmHabitacion.TipoCargoExtra.LABORATORIO
                        ? GmHabitacion.TipoCargoExtra.LABORATORIO
                        : GmHabitacion.TipoCargoExtra.INSUMO);
                extra.setNombre(trimOrNull(src.getNombre()));
                extra.setDescripcion(trimOrNull(src.getDescripcion()));
                extra.setCantidad(src.getCantidad() == null ? 0 : src.getCantidad());
                extra.setPrecioUnitario(nz(src.getPrecioUnitario()));
                extra.setFechaAgregado(src.getFechaAgregado());
                extra.recalcularSubtotal();

                gm.getCargosExtras().add(extra);
            }
        } else if (insumosTrasladados != null) {
            for (TrasladoInsumoItem src : insumosTrasladados) {
                if (src == null) continue;
                if (src.getCantidad() == null || src.getCantidad() <= 0) continue;

                GmHabitacion.CargoExtra extra = new GmHabitacion.CargoExtra();
                    extra.setId(cargoExtraSeq.getAndIncrement());
                extra.setTipo(src.isLaboratorio()
                        ? GmHabitacion.TipoCargoExtra.LABORATORIO
                        : GmHabitacion.TipoCargoExtra.INSUMO);
                extra.setNombre(trimOrNull(src.getNombre()));
                extra.setDescripcion(trimOrNull(src.getPresentacion()));
                extra.setCantidad(src.getCantidad());
                extra.setPrecioUnitario(nz(src.getPrecio()));
                extra.recalcularSubtotal();

                gm.getCargosExtras().add(extra);
            }
        }

        if (gm.getEstado() == null || gm.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            gm.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        gm.setCostoHabitacion(BigDecimal.ZERO);
        gm.setDiasHabitacion(0);

        safeRecalcular(gm, "recibirDesdeEmergencia");
        persist(gm);
    }

    public static class TrasladoInsumoItem {
        private Long insumoId;
        private Long laboratorioId;
        private String nombre;
        private String presentacion;
        private BigDecimal precio;
        private Integer cantidad;
        private String tipo;

        public Long getInsumoId() { return insumoId; }
        public void setInsumoId(Long insumoId) { this.insumoId = insumoId; }

        public Long getLaboratorioId() { return laboratorioId; }
        public void setLaboratorioId(Long laboratorioId) { this.laboratorioId = laboratorioId; }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }

        public String getPresentacion() { return presentacion; }
        public void setPresentacion(String presentacion) { this.presentacion = presentacion; }

        public BigDecimal getPrecio() { return precio; }
        public void setPrecio(BigDecimal precio) { this.precio = precio; }

        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }

        public boolean isLaboratorio() {
            return "LABORATORIO".equalsIgnoreCase(tipo) || laboratorioId != null;
        }
    }

    private void normalizarCorrelativosExistentes() {
        List<GmHabitacion> ordenadas = new ArrayList<>(db.values());
        ordenadas.removeIf(Objects::isNull);
        ordenadas.sort((a, b) -> {
            Integer numeroA = extraerPrimerNumero(a.getNombre());
            Integer numeroB = extraerPrimerNumero(b.getNombre());
            if (numeroA != null && numeroB != null) {
                int cmp = Integer.compare(numeroA, numeroB);
                if (cmp != 0) return cmp;
            } else if (numeroA != null) {
                return -1;
            } else if (numeroB != null) {
                return 1;
            }
            int cmpNombre = Objects.toString(a.getNombre(), "")
                    .compareToIgnoreCase(Objects.toString(b.getNombre(), ""));
            if (cmpNombre != 0) return cmpNombre;
            return Comparator.nullsLast(Long::compareTo).compare(a.getId(), b.getId());
        });

        int maxNumero = ordenadas.stream()
                .map(GmHabitacion::getNumeroHabitacion)
                .filter(Objects::nonNull)
                .filter(numero -> numero > 0)
                .max(Integer::compareTo)
                .orElse(0);
        boolean numeracionPrevia = maxNumero > 0;
        int siguiente = numeracionPrevia ? maxNumero + 1 : 1;

        for (GmHabitacion h : ordenadas) {
            boolean cambio = false;
            if (h.getNumeroHabitacion() == null) {
                h.setNumeroHabitacion(siguiente++);
                cambio = true;
            }
            if (h.getAliasHabitacion() == null) {
                String alias = extraerAliasHabitacionLegacy(h.getNombre());
                h.setAliasHabitacion(alias);
                cambio = alias != null || cambio;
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

    private static Integer extraerPrimerNumero(String valor) {
        String limpio = Objects.toString(valor, "").trim();
        String digitos = limpio.replaceAll("[^0-9]", "");
        if (digitos.isBlank()) return null;
        try {
            return Integer.valueOf(digitos);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String extraerAliasHabitacionLegacy(String nombre) {
        String limpio = trimOrNull(nombre);
        if (limpio == null) return null;
        Matcher matcher = NOMBRE_HABITACION_LEGACY.matcher(limpio);
        if (matcher.matches()) {
            return trimOrNull(matcher.group(1));
        }
        return limpio;
    }

    private static void actualizarNombreCanonico(GmHabitacion h) {
        if (h == null || h.getNumeroHabitacion() == null) return;
        String base = "Habitación No." + h.getNumeroHabitacion();
        String alias = trimOrNull(h.getAliasHabitacion());
        h.setAliasHabitacion(alias);
        h.setNombre(alias == null ? base : base + " - " + alias);
    }

    // =========================
    // CRUD
    // =========================
    public List<GmHabitacion> listar() {
        List<GmHabitacion> out = new ArrayList<>(db.values());
        out.sort(Comparator.comparing(GmHabitacion::getId));
        return out;
    }

    public List<GmHabitacion> listarDisponibles() {
        List<GmHabitacion> out = new ArrayList<>();
        for (GmHabitacion h : db.values()) {
            if (h == null) continue;
            if (h.getEstado() == GmHabitacion.Estado.DISPONIBLE) out.add(h);
        }
        out.sort(Comparator.comparing(GmHabitacion::getNumeroHabitacion,
                        Comparator.nullsLast(Integer::compareTo))
                .thenComparing(GmHabitacion::getId));
        return out;
    }

    void restaurarEnMemoriaTrasEncamamiento(GmHabitacion snapshot) {
        db.put(snapshot.getId(), snapshot);
    }

    public void crear(String aliasHabitacion) {
        crear(aliasHabitacion, false);
    }

    public synchronized void crear(String aliasHabitacion, boolean mostrarBotonEliminarEnLista) {
        Long id = habitacionSeq.incrementAndGet();
        GmHabitacion h = new GmHabitacion();
        h.setId(id);
        h.setNumeroHabitacion(Math.toIntExact(numeroHabitacionSeq.incrementAndGet()));
        h.setAliasHabitacion(aliasHabitacion);
        actualizarNombreCanonico(h);
        h.setEstado(GmHabitacion.Estado.DISPONIBLE);
        h.setMostrarBotonEliminarEnLista(mostrarBotonEliminarEnLista);

        ensureCollections(h);
        ensureNumericDefaults(h);

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "crear");

        db.put(id, h);
        persist(h);
    }

    public void actualizar(Long id, String aliasHabitacion) {
        actualizar(id, aliasHabitacion, null);
    }

    public void actualizar(Long id, String aliasHabitacion, Boolean mostrarBotonEliminarEnLista) {
        GmHabitacion h = getOrThrow(id);
        h.setAliasHabitacion(aliasHabitacion);
        actualizarNombreCanonico(h);
        if (mostrarBotonEliminarEnLista != null) {
            h.setMostrarBotonEliminarEnLista(mostrarBotonEliminarEnLista);
        }

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "actualizar");
        persist(h);
    }

    public void eliminar(Long id) {
        if (id == null) return;
        db.remove(id);
        storeRepo.deleteById(id);
    }

    public void limpiarHabitacion(Long id) {
        if (id == null) throw new IllegalArgumentException("Habitación inválida.");

        GmHabitacion h = getOrThrow(id);
        ensureCollections(h);

        devolverStockFarmaciaHabitacion(h);
        h.limpiarCuentaCompleta();

        safeRecalcular(h, "limpiarHabitacion");
        persist(h);
    }

    public void limpiarHabitacionSinDevolverStock(Long id) {
        if (id == null) throw new IllegalArgumentException("Habitación inválida.");
        GmHabitacion h = getOrThrow(id);
        ensureCollections(h);
        h.limpiarCuentaCompleta();
        safeRecalcular(h, "limpiarHabitacionSinDevolverStock");
        persist(h);
    }

    @Transactional
    public synchronized void trasladarCuenta(Long origenId, Long destinoId) {
        if (origenId == null || destinoId == null) {
            throw new IllegalArgumentException("Debes seleccionar una habitaci\u00f3n de origen y una de destino.");
        }
        if (Objects.equals(origenId, destinoId)) {
            throw new IllegalArgumentException("La habitaci\u00f3n de destino debe ser diferente a la habitaci\u00f3n actual.");
        }

        GmHabitacion origen = getOrThrow(origenId);
        GmHabitacion destino = getOrThrow(destinoId);

        if (origen.getEstado() != GmHabitacion.Estado.OCUPADA) {
            throw new IllegalStateException("La habitaci\u00f3n de origen ya no tiene una cuenta ocupada para trasladar.");
        }
        if (destino.getEstado() != GmHabitacion.Estado.DISPONIBLE) {
            throw new IllegalStateException("La habitaci\u00f3n seleccionada ya no est\u00e1 disponible.");
        }

        GmHabitacion origenAntes = deepCopyStrict(origen);
        GmHabitacion destinoAntes = deepCopyStrict(destino);

        try {
            GmHabitacion cuentaTrasladada = deepCopyStrict(origen);
            cuentaTrasladada.setId(destino.getId());
            cuentaTrasladada.setNombre(destino.getNombre());
            cuentaTrasladada.setNumeroHabitacion(destino.getNumeroHabitacion());
            cuentaTrasladada.setAliasHabitacion(destino.getAliasHabitacion());
            cuentaTrasladada.setMostrarBotonEliminarEnLista(destino.isMostrarBotonEliminarEnLista());

            origen.limpiarCuentaCompleta();
            safeRecalcular(origen, "trasladarCuentaOrigen");
            safeRecalcular(cuentaTrasladada, "trasladarCuentaDestino");

            db.put(origenId, origen);
            db.put(destinoId, cuentaTrasladada);

            persist(origen);
            persist(cuentaTrasladada);

            List<CalProcedimiento> procedimientosFuturos =
                    calProcedimientoRepository.findByHabitacionIdAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(
                            origenId,
                            LocalDateTime.now()
                    );
            for (CalProcedimiento procedimiento : procedimientosFuturos) {
                procedimiento.setHabitacionId(destinoId);
            }
            if (!procedimientosFuturos.isEmpty()) {
                calProcedimientoRepository.saveAll(procedimientosFuturos);
            }
        } catch (RuntimeException ex) {
            db.put(origenId, origenAntes);
            db.put(destinoId, destinoAntes);
            throw ex;
        }
    }

    private void devolverStockFarmaciaHabitacion(GmHabitacion h) {
        if (h == null || h.getGastosFarmacia() == null) return;

        for (GmGastoFarmaciaItem it : new ArrayList<>(h.getGastosFarmacia())) {
            if (it == null) continue;

            String origen = normalizarOrigen(it.getOrigen(), ORIGEN_INTERNA);
            int cantidad = (it.getCantidad() == null) ? 0 : it.getCantidad();

            if (it.getMedicamentoId() == null || cantidad <= 0) {
                continue;
            }

            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverEnfermeria(it.getMedicamentoId(), cantidad);
                case ORIGEN_EXTERNA -> devolverFarmaciaExterna(it.getMedicamentoId(), cantidad);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(it.getMedicamentoId(), cantidad);
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, it.getMedicamentoId(), cantidad);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, it.getMedicamentoId(), cantidad);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(it.getMedicamentoId(), cantidad);
                default -> farmaciaInternaService.devolver(it.getMedicamentoId(), cantidad);
            }
        }
    }

    public GmHabitacion getOrThrow(Long id) {
        if (id == null) throw new IllegalArgumentException("Habitacion invalida.");
        GmHabitacion h = db.get(id);
        if (h == null) throw new NoSuchElementException("Habitacion no encontrada: " + id);

        ensureCollections(h);
        ensureNumericDefaults(h);
        if (h.getEstado() == null) h.setEstado(GmHabitacion.Estado.DISPONIBLE);

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        return h;
    }

    // =========================
    // Paciente
    // =========================
    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombre,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String planTratamiento
    ) {
        guardarPaciente(
                habitacionId,
                pacienteNombre,
                pacienteEdad,
                pacienteEdadMeses,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                tituloProcedimiento,
                planTratamiento,
                null,
                null
        );
    }

    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombre,
            Integer pacienteEdad,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        guardarPaciente(
                habitacionId,
                pacienteNombre,
                pacienteEdad,
                null,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                tituloProcedimiento,
                planTratamiento,
                fechaHoraIngreso,
                fechaHoraEgreso
        );
    }

    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombre,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        NameParts nombres = splitNombreCompleto(pacienteNombre);
        guardarPaciente(
                habitacionId,
                nombres.nombres,
                nombres.apellidos,
                pacienteEdad,
                pacienteEdadMeses,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                tituloProcedimiento,
                null,
                planTratamiento,
                fechaHoraIngreso,
                fechaHoraEgreso
        );
    }

    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombres,
            String pacienteApellidos,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String doctorAsignado,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        GmHabitacion h = getOrThrow(habitacionId);

        ensureCollections(h);
        ensureNumericDefaults(h);

        h.setPacienteNombres(trimOrNull(pacienteNombres));
        h.setPacienteApellidos(trimOrNull(pacienteApellidos));
        h.setPacienteDpi(trimOrNull(pacienteDpi));
        h.setPacienteTelefono(trimOrNull(pacienteTelefono));
        h.setPacienteCorreo(trimOrNull(pacienteCorreo));
        h.setTituloProcedimiento(trimOrNull(tituloProcedimiento));
        h.setDoctorAsignado(trimOrNull(doctorAsignado));
        h.setPlanTratamiento(trimOrNull(planTratamiento));
        h.setFechaHoraIngreso(fechaHoraIngreso);
        h.setFechaHoraEgreso(fechaHoraEgreso);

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

        if ((h.getPacienteNombre() != null && !h.getPacienteNombre().isBlank())
                && trimOrNull(h.getCuentaActivaUuid()) == null) {
            h.setCuentaActivaUuid(UUID.randomUUID().toString());
        }

        // El alta de pacientes en el modulo Pacientes se hace desde el controlador.
        // Aqui solo guardamos el snapshot del paciente en la cuenta/habitacion.

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "guardarPaciente");
        persist(h);
    }

    public void guardarPaciente(
            Long habitacionId,
            String pacienteNombres,
            String pacienteApellidos,
            Integer pacienteEdad,
            Integer pacienteEdadMeses,
            String pacienteDpi,
            String pacienteTelefono,
            String pacienteCorreo,
            String tituloProcedimiento,
            String planTratamiento,
            java.time.LocalDateTime fechaHoraIngreso,
            java.time.LocalDateTime fechaHoraEgreso
    ) {
        guardarPaciente(
                habitacionId,
                pacienteNombres,
                pacienteApellidos,
                pacienteEdad,
                pacienteEdadMeses,
                pacienteDpi,
                pacienteTelefono,
                pacienteCorreo,
                tituloProcedimiento,
                null,
                planTratamiento,
                fechaHoraIngreso,
                fechaHoraEgreso
        );
    }

    public GmHabitacion asegurarCuentaActivaUuid(Long habitacionId) {
        GmHabitacion h = getOrThrow(habitacionId);
        if (trimOrNull(h.getCuentaActivaUuid()) != null) {
            return h;
        }
        h.setCuentaActivaUuid(UUID.randomUUID().toString());
        persist(h);
        return h;
    }

    public void guardarPlanTratamiento(Long id, String planTratamiento) {
        GmHabitacion h = getOrThrow(id);
        h.setPlanTratamiento(trimOrNull(planTratamiento));

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "guardarPlanTratamiento");
        persist(h);
    }

    public void guardarNotaImportante(Long id, String notaImportante) {
        GmHabitacion h = getOrThrow(id);
        String nota = trimOrNull(notaImportante);
        h.setNotaImportante(nota);
        h.setNotaImportanteFecha(nota == null ? null : java.time.LocalDateTime.now());
        persist(h);
    }

    public void eliminarNotaImportante(Long id) {
        GmHabitacion h = getOrThrow(id);
        h.setNotaImportante(null);
        h.setNotaImportanteFecha(null);
        persist(h);
    }

    // =========================
    // CARGOS EXTRA PERSISTIDOS
    // =========================
    public void agregarCargoExtraInsumo(Long habitacionId, Long insumoId, String nombre, String descripcion,
                                        BigDecimal precioUnitario, Integer cantidad) {
        agregarCargoExtra(habitacionId, GmHabitacion.TipoCargoExtra.INSUMO, insumoId, nombre, descripcion, precioUnitario, cantidad);
    }

    public void agregarCargoExtraLaboratorio(Long habitacionId, Long laboratorioId, String nombre, String descripcion,
                                             BigDecimal precioUnitario, Integer cantidad) {
        agregarCargoExtra(habitacionId, GmHabitacion.TipoCargoExtra.LABORATORIO, laboratorioId, nombre, descripcion, precioUnitario, cantidad);
    }

    public void agregarCargoExtra(Long habitacionId,
                                  GmHabitacion.TipoCargoExtra tipo,
                                  Long referenciaId,
                                  String nombre,
                                  String descripcion,
                                  BigDecimal precioUnitario,
                                  Integer cantidad) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (cantidad == null || cantidad <= 0) throw new IllegalArgumentException("Cantidad invalida.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHabitacion.CargoExtra existente = buscarCargoExtraExistente(h, tipo, referenciaId, nombre, descripcion, precioUnitario);

        if (existente != null) {
            existente.setCantidad((existente.getCantidad() == null ? 0 : existente.getCantidad()) + cantidad);
        } else {
            GmHabitacion.CargoExtra extra = new GmHabitacion.CargoExtra();
            extra.setUsuarioRegistro(UsuarioRegistroActual.nombre());
            extra.setId(cargoExtraSeq.getAndIncrement());
            extra.setTipo(tipo);
            extra.setNombre(trimOrNull(nombre));
            extra.setDescripcion(trimOrNull(descripcion));
            extra.setCantidad(cantidad);
            extra.setPrecioUnitario(nz(precioUnitario));
            extra.setFechaAgregado(java.time.LocalDateTime.now());
            extra.recalcularSubtotal();
            h.getCargosExtras().add(extra);
        }

        if (h.getEstado() == null || h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        safeRecalcular(h, "agregarCargoExtra");
        persist(h);
    }

    public void eliminarCargoExtra(Long habitacionId, Long cargoExtraId) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (cargoExtraId == null) throw new IllegalArgumentException("Cargo invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        boolean removed = h.getCargosExtras().removeIf(x -> x != null && Objects.equals(x.getId(), cargoExtraId));
        if (!removed) throw new NoSuchElementException("No se encontro el cargo extra.");

        safeRecalcular(h, "eliminarCargoExtra");
        persist(h);
    }

    public void ajustarCantidadCargoExtra(Long habitacionId, Long cargoExtraId, int delta) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (cargoExtraId == null) throw new IllegalArgumentException("Cargo invalido.");
        if (delta == 0) return;

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHabitacion.CargoExtra found = null;
        for (GmHabitacion.CargoExtra item : h.getCargosExtras()) {
            if (item != null && Objects.equals(item.getId(), cargoExtraId)) {
                found = item;
                break;
            }
        }
        if (found == null) throw new NoSuchElementException("No se encontro el cargo extra.");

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
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (cargoExtraId == null) throw new IllegalArgumentException("Cargo invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHabitacion.CargoExtra found = null;
        for (GmHabitacion.CargoExtra item : h.getCargosExtras()) {
            if (item != null && Objects.equals(item.getId(), cargoExtraId)) {
                found = item;
                break;
            }
        }
        if (found == null) throw new NoSuchElementException("No se encontro el cargo extra.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        if (cantidadAEliminar >= actual) {
            eliminarCargoExtra(habitacionId, cargoExtraId);
            return;
        }

        found.setCantidad(actual - cantidadAEliminar);
        safeRecalcular(h, "eliminarCargoExtraParcial");
        persist(h);
    }

    private GmHabitacion.CargoExtra buscarCargoExtraExistente(GmHabitacion h,
                                                              GmHabitacion.TipoCargoExtra tipo,
                                                              Long referenciaId,
                                                              String nombre,
                                                              String descripcion,
                                                              BigDecimal precioUnitario) {
        if (h.getCargosExtras() == null) return null;

        for (GmHabitacion.CargoExtra x : h.getCargosExtras()) {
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
    // Farmacia global
    // =========================
    @Transactional
    public void agregarGastoFarmacia(Long habitacionId, Long medicamentoId, int cantidad) {
        agregarGastoFarmacia(habitacionId, ORIGEN_INTERNA, medicamentoId, cantidad);
    }

    @Transactional
    public void agregarGastoFarmacia(Long habitacionId, String origen, Long itemId, int cantidad) {
        agregarGastoFarmacia(habitacionId, origen, itemId, cantidad, null);
    }

    @Transactional
    public void agregarGastoFarmacia(Long habitacionId, String origen, Long itemId, int cantidad, Long clinicaId) {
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
        item.setFechaAgregado(java.time.LocalDateTime.now());
        item.setUsuarioRegistro(UsuarioRegistroActual.nombre());

        switch (origenNormalizado) {
            case ORIGEN_ENFERMERIA -> {
                InventarioEnfermeriaItem inv = consumirEnfermeria(itemId, cantidad);
                Medicamento m = inv.getMedicamento();

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_EXTERNA -> {
                Medicamento m = consumirFarmaciaExterna(itemId, cantidad);

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_SALA_OPERACIONES -> {
                InventarioSalaOperaciones inv = consumirSalaOperaciones(itemId, cantidad);

                item.setMedicamentoId(inv.getId());
                item.setNombre(inv.getNombre());
                item.setPresentacion(inv.getPresentacion());
                item.setPrecioUnitario(inv.getPrecioVenta() != null ? inv.getPrecioVenta() : nz(inv.getCosto()));
            }
            case ORIGEN_USO_PACIENTE_INTERNO, ORIGEN_CARRITO_ROJO -> {
                if (clinicaId == null) {
                    throw new IllegalArgumentException("No se pudo determinar la clínica para consumir este inventario.");
                }
                InventarioFisicoHijoItem inv = inventarioFisicoHijoService.consumirParaCuenta(
                        clinicaId, tipoInventarioFisicoHijo(origenNormalizado), itemId, cantidad);
                Medicamento m = inv.getParentMedicamento();
                item.setMedicamentoId(inv.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            case ORIGEN_INTERNA -> {
                Medicamento m = farmaciaInternaService.consumir(itemId, cantidad);

                item.setMedicamentoId(m.getId());
                item.setNombre(m.getNombre());
                item.setPresentacion(m.getPresentacion());
                item.setPrecioUnitario(nz(m.getPrecioVenta()));
            }
            default -> throw new IllegalArgumentException("Inventario origen no valido.");
        }

        h.getGastosFarmacia().add(item);

        if (h.getEstado() == null || h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "agregarGastoFarmacia");
        persist(h);
    }

    private GmGastoFarmaciaItem buscarFarmaciaExistente(GmHabitacion h, String origen, Long itemId) {
        if (h == null || h.getGastosFarmacia() == null || itemId == null) {
            return null;
        }
        for (GmGastoFarmaciaItem item : h.getGastosFarmacia()) {
            if (item == null) continue;
            if (!Objects.equals(normalizarOrigen(item.getOrigen(), ORIGEN_INTERNA), origen)) continue;
            if (!Objects.equals(item.getMedicamentoId(), itemId)) continue;
            return item;
        }
        return null;
    }

    private void consumirFarmaciaPorOrigen(String origenNormalizado, Long itemId, int cantidad) {
        switch (origenNormalizado) {
            case ORIGEN_ENFERMERIA -> consumirEnfermeria(itemId, cantidad);
            case ORIGEN_EXTERNA -> consumirFarmaciaExterna(itemId, cantidad);
            case ORIGEN_SALA_OPERACIONES -> consumirSalaOperaciones(itemId, cantidad);
            case ORIGEN_USO_PACIENTE_INTERNO -> inventarioFisicoHijoService.consumirParaCuenta(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, itemId, cantidad);
            case ORIGEN_CARRITO_ROJO -> inventarioFisicoHijoService.consumirParaCuenta(TipoInventarioFisicoHijo.CARRITO_ROJO, itemId, cantidad);
            case ORIGEN_INTERNA -> farmaciaInternaService.consumir(itemId, cantidad);
            default -> throw new IllegalArgumentException("Inventario origen no valido.");
        }
    }

    @Transactional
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
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), cantidad);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), cantidad);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), cantidad);
            }
        }

        h.getGastosFarmacia().remove(found);

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "eliminarGastoFarmacia");
        persist(h);
    }

    @Transactional
    public void ajustarCantidadGastoFarmacia(Long habitacionId, Long itemId, int delta) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Item invalido.");
        if (delta == 0) return;

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmGastoFarmaciaItem found = null;
        for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }
        if (found == null) throw new NoSuchElementException("No se encontro el item.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        int nuevaCantidad = actual + delta;
        if (nuevaCantidad <= 0) {
            throw new IllegalArgumentException("La cantidad no puede quedar menor a 1.");
        }

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_INTERNA);
        if (delta > 0) {
            consumirFarmaciaPorOrigen(origen, found.getMedicamentoId(), delta);
        } else {
            int devolver = Math.abs(delta);
            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverEnfermeria(found.getMedicamentoId(), devolver);
                case ORIGEN_EXTERNA -> devolverFarmaciaExterna(found.getMedicamentoId(), devolver);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), devolver);
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), devolver);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), devolver);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), devolver);
            }
        }

        found.setCantidad(nuevaCantidad);
        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);
        safeRecalcular(h, "ajustarCantidadGastoFarmacia");
        persist(h);
    }

    @Transactional
    public void eliminarGastoFarmacia(Long habitacionId, Long itemId, Integer cantidadAEliminar) {
        if (cantidadAEliminar == null || cantidadAEliminar <= 0) {
            throw new IllegalArgumentException("Cantidad invalida.");
        }
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Item invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmGastoFarmaciaItem found = null;
        for (GmGastoFarmaciaItem it : h.getGastosFarmacia()) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }
        if (found == null) throw new NoSuchElementException("No se encontro el item.");

        int actual = found.getCantidad() == null ? 0 : found.getCantidad();
        if (cantidadAEliminar >= actual) {
            eliminarGastoFarmacia(habitacionId, itemId);
            return;
        }

        String origen = normalizarOrigen(found.getOrigen(), ORIGEN_INTERNA);
        if (found.getMedicamentoId() != null) {
            switch (origen) {
                case ORIGEN_ENFERMERIA -> devolverEnfermeria(found.getMedicamentoId(), cantidadAEliminar);
                case ORIGEN_EXTERNA -> devolverFarmaciaExterna(found.getMedicamentoId(), cantidadAEliminar);
                case ORIGEN_SALA_OPERACIONES -> devolverSalaOperaciones(found.getMedicamentoId(), cantidadAEliminar);
                case ORIGEN_USO_PACIENTE_INTERNO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, found.getMedicamentoId(), cantidadAEliminar);
                case ORIGEN_CARRITO_ROJO -> devolverInventarioFisicoHijo(TipoInventarioFisicoHijo.CARRITO_ROJO, found.getMedicamentoId(), cantidadAEliminar);
                case ORIGEN_INTERNA -> farmaciaInternaService.devolver(found.getMedicamentoId(), cantidadAEliminar);
            }
        }

        found.setCantidad(actual - cantidadAEliminar);
        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);
        safeRecalcular(h, "eliminarGastoFarmaciaParcial");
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
            case "USO_PACIENTE_INTERNO" -> ORIGEN_USO_PACIENTE_INTERNO;
            case "CARRITO_ROJO" -> ORIGEN_CARRITO_ROJO;
            default -> valorPorDefecto;
        };
    }

    private InventarioEnfermeriaItem getInventarioEnfermeriaOrThrow(Long medicamentoId) {
        return inventarioEnfermeriaItemRepository.findForUpdateByMedicamentoId(medicamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Este item no existe en inventario de Enfermería."));
    }

    private InventarioEnfermeriaItem consumirEnfermeria(Long medicamentoId, int cantidad) {
        InventarioEnfermeriaItem item = getInventarioEnfermeriaOrThrow(medicamentoId);
        item.getMedicamento().validarDisponible();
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
        Medicamento m = medicamentoRepository.findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Item no encontrado en Farmacia Externa."));

        m.validarDisponible();
        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente en farmacia externa. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    private void devolverFarmaciaExterna(Long medicamentoId, int cantidad) {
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
            throw new IllegalStateException("Stock insuficiente en sala de operaciones. Disponible: " + stock);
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

    private TipoInventarioFisicoHijo tipoInventarioFisicoHijo(String origen) {
        return ORIGEN_USO_PACIENTE_INTERNO.equals(origen)
                ? TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                : TipoInventarioFisicoHijo.CARRITO_ROJO;
    }

    private void devolverInventarioFisicoHijo(TipoInventarioFisicoHijo tipo, Long itemId, int cantidad) {
        inventarioFisicoHijoService.devolverDesdeCuenta(tipo, itemId, cantidad);
    }

    // =========================
    // Honorarios
    // =========================
    public void agregarHonorarioMedico(Long habitacionId, String doctorNombre, String cargo, BigDecimal monto) {
        agregarHonorarioMedico(habitacionId, null, doctorNombre, cargo, GmHonorarioMedicoItem.ORIGEN_MANUAL, monto);
    }

    public void agregarHonorarioMedico(Long habitacionId, Long doctorId, String doctorNombre, String cargo, String origen, BigDecimal monto) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (monto == null) monto = BigDecimal.ZERO;

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHonorarioMedicoItem item = new GmHonorarioMedicoItem();
        item.setId(honorarioItemSeq.getAndIncrement());
        item.setDoctorId(doctorId);
        item.setDoctorNombre(trimOrNull(doctorNombre));
        item.setCargo(trimOrNull(cargo));
        String origenFinal = trimOrNull(origen);
        item.setOrigen(origenFinal == null ? GmHonorarioMedicoItem.ORIGEN_MANUAL : origenFinal);
        item.setMonto(monto);
        item.setFechaAgregado(java.time.LocalDateTime.now());

        h.getHonorariosMedicos().add(item);

        if (h.getEstado() == null || h.getEstado() == GmHabitacion.Estado.DISPONIBLE) {
            h.setEstado(GmHabitacion.Estado.OCUPADA);
        }

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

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

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "eliminarHonorarioMedico");
        persist(h);
    }

    public void actualizarMontoHonorario(Long habitacionId, Long itemId, BigDecimal monto) {
        if (habitacionId == null) throw new IllegalArgumentException("Habitacion invalida.");
        if (itemId == null) throw new IllegalArgumentException("Item invalido.");

        GmHabitacion h = getOrThrow(habitacionId);
        ensureCollections(h);

        GmHonorarioMedicoItem found = null;
        for (GmHonorarioMedicoItem it : h.getHonorariosMedicos()) {
            if (it != null && Objects.equals(it.getId(), itemId)) {
                found = it;
                break;
            }
        }

        if (found == null) {
            throw new NoSuchElementException("No se encontro el honorario.");
        }

        found.setMonto(nz(monto));

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "actualizarMontoHonorario");
        persist(h);
    }

    // =========================
    // Costo/días habitación
    // =========================
    public void guardarCostoHabitacion(Long id, BigDecimal costoPorDia, Integer dias) {
        GmHabitacion h = getOrThrow(id);
        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);

        safeRecalcular(h, "guardarCostoHabitacion");
        persist(h);
    }

    // =========================
    // Finalizar
    // =========================
    public void finalizar(Long id) {
        GmHabitacion h = getOrThrow(id);

        GmHabitacion snapshot = deepCopy(h);
        historicoFinalizadas.add(snapshot);

        h.limpiarCuentaCompleta();
        h.setEstado(GmHabitacion.Estado.DISPONIBLE);

        safeRecalcular(h, "finalizar");
        persist(h);
    }

    public void restaurarCuentaFinalizada(GmResumenHistorico historico) {
        if (historico == null || historico.getHabitacionId() == null) {
            throw new IllegalArgumentException("No se encontro la cuenta historica a restaurar.");
        }

        GmHabitacion actual = getOrThrow(historico.getHabitacionId());
        ensureCollections(actual);
        ensureNumericDefaults(actual);

        if (actual.getEstado() != null && actual.getEstado() != GmHabitacion.Estado.DISPONIBLE) {
            String nombre = trimOrNull(actual.getNombre());
            throw new IllegalStateException("No se puede restaurar la cuenta porque la habitacion "
                    + (nombre == null ? "seleccionada" : nombre)
                    + " no esta disponible.");
        }

        GmHabitacion snapshot = findSnapshotForRestore(historico);
        if (snapshot != null) {
            applySnapshot(actual, snapshot);
        } else {
            rebuildFromHistorico(actual, historico);
        }

        safeRecalcular(actual, "restaurarCuentaFinalizada");
        persist(actual);
    }

    // =========================
    // Internos
    // =========================
    private void persist(GmHabitacion h) {
        long metricStart = traffic.start();
        String measuredPayload = null;
        boolean repositoryAccepted = false;
        try {
            String json = objectMapper.writeValueAsString(h);
            measuredPayload = json;

            GmHabitacionStore row = new GmHabitacionStore();
            row.setId(h.getId());
            row.setPayloadJson(json);

            storeRepo.save(row);
            repositoryAccepted = true;
        } catch (Exception ex) {
            log.error("No se pudo persistir habitacion {}: {}", (h != null ? h.getId() : null), ex.getMessage(), ex);
            throw new RuntimeException("No se pudo guardar cambios.");
        } finally {
            traffic.write(TrafficMeasurements.Source.GM, metricStart, measuredPayload, null, repositoryAccepted);
        }
    }

    private void ensureCollections(GmHabitacion h) {
        if (h.getGastosFarmacia() == null) h.setGastosFarmacia(new ArrayList<>());
        if (h.getHonorariosMedicos() == null) h.setHonorariosMedicos(new ArrayList<>());
        if (h.getCargosExtras() == null) h.setCargosExtras(new ArrayList<>());
    }

    private GmHabitacion findSnapshotForRestore(GmResumenHistorico historico) {
        synchronized (historicoFinalizadas) {
            for (int i = historicoFinalizadas.size() - 1; i >= 0; i--) {
                GmHabitacion candidate = historicoFinalizadas.get(i);
                if (!matchesSnapshotForRestore(candidate, historico)) {
                    continue;
                }
                historicoFinalizadas.remove(i);
                return deepCopy(candidate);
            }
        }
        return null;
    }

    private boolean matchesSnapshotForRestore(GmHabitacion snapshot, GmResumenHistorico historico) {
        if (snapshot == null || historico == null) {
            return false;
        }
        if (!Objects.equals(snapshot.getId(), historico.getHabitacionId())) {
            return false;
        }
        if (!equalsNormalized(snapshot.getPacienteNombre(), historico.getPacienteNombre())) {
            return false;
        }
        if (!Objects.equals(snapshot.getPacienteEdad(), historico.getPacienteEdad())) {
            return false;
        }
        if (!equalsNormalized(snapshot.getPacienteDpi(), historico.getPacienteDpi())) {
            return false;
        }
        if (!equalsNormalized(snapshot.getTituloProcedimiento(), historico.getDiagnostico())) {
            return false;
        }
        return nz(snapshot.getTotalIntervencion()).compareTo(nz(historico.getTotalGeneral())) == 0;
    }

    private void applySnapshot(GmHabitacion target, GmHabitacion snapshot) {
        Long roomId = target.getId();
        String roomName = target.getNombre();
        Boolean mostrarEliminar = target.isMostrarBotonEliminarEnLista();

        target.setEstado(GmHabitacion.Estado.OCUPADA);
        target.setPacienteNombre(snapshot.getPacienteNombre());
        target.setPacienteNombres(snapshot.getPacienteNombres());
        target.setPacienteApellidos(snapshot.getPacienteApellidos());
        target.setPacienteEdad(snapshot.getPacienteEdad());
        target.setPacienteEdadMeses(snapshot.getPacienteEdadMeses());
        target.setPacienteDpi(snapshot.getPacienteDpi());
        target.setPacienteCorreo(snapshot.getPacienteCorreo());
        target.setPacienteTelefono(snapshot.getPacienteTelefono());
        target.setTituloProcedimiento(snapshot.getTituloProcedimiento());
        target.setDoctorAsignado(snapshot.getDoctorAsignado());
        target.setPlanTratamiento(snapshot.getPlanTratamiento());
        target.setFechaHoraProcedimiento(snapshot.getFechaHoraProcedimiento());
        target.setFechaHoraIngreso(snapshot.getFechaHoraIngreso());
        target.setFechaHoraEgreso(snapshot.getFechaHoraEgreso());
        target.setCuentaActivaUuid(trimOrNull(snapshot.getCuentaActivaUuid()));
        target.setGastosFarmacia(copyFarmacia(snapshot.getGastosFarmacia()));
        target.setHonorariosMedicos(copyHonorarios(snapshot.getHonorariosMedicos()));
        target.setCargosExtras(copyCargos(snapshot.getCargosExtras()));
        target.setCostoHabitacion(nz(snapshot.getCostoHabitacion()));
        target.setDiasHabitacion(snapshot.getDiasHabitacion() == null ? 0 : snapshot.getDiasHabitacion());
        target.setTotalGastosFarmacia(nz(snapshot.getTotalGastosFarmacia()));
        target.setTotalHonorariosMedicos(nz(snapshot.getTotalHonorariosMedicos()));
        target.setTotalInsumos(nz(snapshot.getTotalInsumos()));
        target.setTotalLaboratorios(nz(snapshot.getTotalLaboratorios()));
        target.setTotalExtras(nz(snapshot.getTotalExtras()));
        target.setTotalHabitacion(nz(snapshot.getTotalHabitacion()));
        target.setTotalIntervencion(nz(snapshot.getTotalIntervencion()));

        target.setId(roomId);
        target.setNombre(roomName);
        target.setMostrarBotonEliminarEnLista(mostrarEliminar);
    }

    private void rebuildFromHistorico(GmHabitacion target, GmResumenHistorico historico) {
        target.limpiarCuentaCompleta();
        target.setEstado(GmHabitacion.Estado.OCUPADA);
        target.setPacienteNombre(trimOrNull(historico.getPacienteNombre()));
        target.setPacienteEdad(historico.getPacienteEdad());
        target.setPacienteDpi(trimOrNull(historico.getPacienteDpi()));
        target.setPacienteCorreo(trimOrNull(historico.getPacienteCorreo()));
        target.setPacienteTelefono(trimOrNull(historico.getPacienteTelefono()));
        target.setTituloProcedimiento(trimOrNull(historico.getDiagnostico()));
        target.setPlanTratamiento(trimOrNull(historico.getPlanTratamiento()));
        target.setFechaHoraIngreso(null);
        target.setFechaHoraEgreso(null);
        target.setCuentaActivaUuid(UUID.randomUUID().toString());
        target.setGastosFarmacia(rebuildFarmacia(historico.getFarmaciaDetalleJson()));
        target.setHonorariosMedicos(rebuildHonorarios(historico.getHonorariosDetalleJson()));
        target.setCargosExtras(rebuildCargos(historico.getInsumosDetalleJson(), historico.getLaboratoriosDetalleJson()));
        target.setCostoHabitacion(BigDecimal.ZERO);
        target.setDiasHabitacion(0);
    }

    private List<GmGastoFarmaciaItem> rebuildFarmacia(String json) {
        List<GmGastoFarmaciaItem> out = new ArrayList<>();
        for (Map<String, Object> row : readJsonList(json)) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
            item.setId(farmaciaItemSeq.getAndIncrement());
            item.setMedicamentoId(firstLong(row, "medicamentoId", "itemId", "productoId"));
            item.setUsuarioRegistro(firstText(row, "usuarioRegistro"));
            item.setNombre(firstText(row, "nombre", "item", "medicamento", "producto", "descripcion"));
            item.setPresentacion(firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            item.setOrigen(normalizarOrigen(firstText(row, "origen", "source", "tipoOrigen"), ORIGEN_INTERNA));
            item.setPrecioUnitario(firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario"));
            item.setCantidad(firstInteger(row, "cantidad", "cant", "unidades"));
            out.add(item);
        }
        return out;
    }

    private List<GmHonorarioMedicoItem> rebuildHonorarios(String json) {
        List<GmHonorarioMedicoItem> out = new ArrayList<>();
        for (Map<String, Object> row : readJsonList(json)) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            GmHonorarioMedicoItem item = new GmHonorarioMedicoItem();
            item.setId(honorarioItemSeq.getAndIncrement());
            item.setDoctorId(firstLong(row, "doctorId"));
            item.setDoctorNombre(firstText(row, "doctorNombre", "nombreDoctor", "doctor", "nombre", "medico"));
            item.setCargo(firstText(row, "cargo", "rol", "especialidad", "puesto"));
            item.setOrigen(trimOrNull(firstText(row, "origen", "source", "tipoOrigen")));
            item.setMonto(firstBigDecimal(row, "monto", "subtotal", "total", "importe", "valor"));
            out.add(item);
        }
        return out;
    }

    private List<GmHabitacion.CargoExtra> rebuildCargos(String insumosJson, String laboratoriosJson) {
        List<GmHabitacion.CargoExtra> out = new ArrayList<>();
        rebuildCargoPorTipo(out, insumosJson, GmHabitacion.TipoCargoExtra.INSUMO);
        rebuildCargoPorTipo(out, laboratoriosJson, GmHabitacion.TipoCargoExtra.LABORATORIO);
        return out;
    }

    private void rebuildCargoPorTipo(List<GmHabitacion.CargoExtra> out, String json, GmHabitacion.TipoCargoExtra tipo) {
        for (Map<String, Object> row : readJsonList(json)) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            GmHabitacion.CargoExtra cargo = new GmHabitacion.CargoExtra();
            cargo.setId(cargoExtraSeq.getAndIncrement());
            cargo.setTipo(tipo);
            cargo.setUsuarioRegistro(firstText(row, "usuarioRegistro"));
            cargo.setNombre(firstText(row, "nombre", "item", "insumo", "laboratorio", "descripcion"));
            cargo.setDescripcion(firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            cargo.setPrecioUnitario(firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario"));
            cargo.setCantidad(firstInteger(row, "cantidad", "cant", "unidades"));
            cargo.recalcularSubtotal();
            out.add(cargo);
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
                }
            }
            return out;
        }
        if (parsed instanceof Map<?, ?> map) {
            out.add((Map<String, Object>) map);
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
            return raw.isEmpty() ? 0 : new BigDecimal(raw).intValue();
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
            return raw.isEmpty() ? null : new BigDecimal(raw).longValue();
        } catch (Exception ex) {
            return null;
        }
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
            String raw = String.valueOf(value).trim().replace("Q.", "").replace("Q", "").replace(",", "");
            return raw.isEmpty() ? BigDecimal.ZERO : new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private boolean equalsNormalized(String left, String right) {
        return Objects.equals(trimOrNull(left), trimOrNull(right));
    }

    private List<GmGastoFarmaciaItem> copyFarmacia(List<GmGastoFarmaciaItem> items) {
        List<GmGastoFarmaciaItem> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (GmGastoFarmaciaItem item : items) {
            if (item == null) continue;
            GmGastoFarmaciaItem copy = new GmGastoFarmaciaItem();
            copy.setUsuarioRegistro(item.getUsuarioRegistro());
            copy.setId(item.getId());
            copy.setMedicamentoId(item.getMedicamentoId());
            copy.setNombre(item.getNombre());
            copy.setPresentacion(item.getPresentacion());
            copy.setPrecioUnitario(item.getPrecioUnitario());
            copy.setCantidad(item.getCantidad());
            copy.setOrigen(item.getOrigen());
            out.add(copy);
        }
        return out;
    }

    private List<GmHonorarioMedicoItem> copyHonorarios(List<GmHonorarioMedicoItem> items) {
        List<GmHonorarioMedicoItem> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (GmHonorarioMedicoItem item : items) {
            if (item == null) continue;
            GmHonorarioMedicoItem copy = new GmHonorarioMedicoItem();
            copy.setId(item.getId());
            copy.setDoctorId(item.getDoctorId());
            copy.setDoctorNombre(item.getDoctorNombre());
            copy.setCargo(item.getCargo());
            copy.setOrigen(item.getOrigen());
            copy.setMonto(item.getMonto());
            out.add(copy);
        }
        return out;
    }

    private List<GmHabitacion.CargoExtra> copyCargos(List<GmHabitacion.CargoExtra> cargos) {
        List<GmHabitacion.CargoExtra> out = new ArrayList<>();
        if (cargos == null) {
            return out;
        }
        for (GmHabitacion.CargoExtra cargo : cargos) {
            if (cargo == null) continue;
            GmHabitacion.CargoExtra copy = new GmHabitacion.CargoExtra();
            copy.setUsuarioRegistro(cargo.getUsuarioRegistro());
            copy.setId(cargo.getId());
            copy.setTipo(cargo.getTipo());
            copy.setNombre(cargo.getNombre());
            copy.setDescripcion(cargo.getDescripcion());
            copy.setCantidad(cargo.getCantidad());
            copy.setPrecioUnitario(cargo.getPrecioUnitario());
            copy.setSubtotal(cargo.getSubtotal());
            copy.setFechaAgregado(cargo.getFechaAgregado());
            out.add(copy);
        }
        return out;
    }

    private void ensureNumericDefaults(GmHabitacion h) {
        if (h.getTotalCuenta() == null) h.setTotalCuenta(BigDecimal.ZERO);
        if (h.getTotalGastosFarmacia() == null) h.setTotalGastosFarmacia(BigDecimal.ZERO);
        if (h.getTotalHonorariosMedicos() == null) h.setTotalHonorariosMedicos(BigDecimal.ZERO);
        if (h.getTotalInsumos() == null) h.setTotalInsumos(BigDecimal.ZERO);
        if (h.getTotalLaboratorios() == null) h.setTotalLaboratorios(BigDecimal.ZERO);
        if (h.getTotalExtras() == null) h.setTotalExtras(BigDecimal.ZERO);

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

        h.setCostoHabitacion(BigDecimal.ZERO);
        h.setDiasHabitacion(0);
        h.recalcularTotales();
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
            x.setPacienteEdadMeses(h.getPacienteEdadMeses());
            x.setPacienteDpi(h.getPacienteDpi());
            x.setPacienteTelefono(h.getPacienteTelefono());
            x.setPacienteCorreo(h.getPacienteCorreo());
            x.setTituloProcedimiento(h.getTituloProcedimiento());
            x.setPlanTratamiento(h.getPlanTratamiento());
            x.setCostoHabitacion(BigDecimal.ZERO);
            x.setDiasHabitacion(0);
            ensureCollections(x);
            if (h.getGastosFarmacia() != null) x.getGastosFarmacia().addAll(h.getGastosFarmacia());
            if (h.getHonorariosMedicos() != null) x.getHonorariosMedicos().addAll(h.getHonorariosMedicos());
            if (h.getCargosExtras() != null) x.getCargosExtras().addAll(h.getCargosExtras());
            safeRecalcular(x, "deepCopy");
            return x;
        }
    }

    private GmHabitacion deepCopyStrict(GmHabitacion h) {
        try {
            String json = objectMapper.writeValueAsString(h);
            return objectMapper.copy()
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                    .readValue(json, GmHabitacion.class);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo preparar la cuenta completa para el traslado.", ex);
        }
    }

    private long maxFarmaciaId(GmHabitacion h) {
        long max = 1;
        for (GmGastoFarmaciaItem x : h.getGastosFarmacia()) {
            if (x != null && x.getId() != null) max = Math.max(max, x.getId());
        }
        return max;
    }

    private long maxHonorarioId(GmHabitacion h) {
        long max = 1;
        for (GmHonorarioMedicoItem x : h.getHonorariosMedicos()) {
            if (x != null && x.getId() != null) max = Math.max(max, x.getId());
        }
        return max;
    }

    private long maxCargoExtraId(GmHabitacion h) {
        long max = 1;
        for (GmHabitacion.CargoExtra x : h.getCargosExtras()) {
            if (x != null && x.getId() != null) max = Math.max(max, x.getId());
        }
        return max;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static NameParts splitNombreCompleto(String nombreCompleto) {
        String t = trimOrNull(nombreCompleto);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.split("\\s+");
        if (parts.length <= 1) return new NameParts(t, null);

        String apellido = parts[parts.length - 1];
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            if (i > 0) nombres.append(" ");
            nombres.append(parts[i]);
        }

        return new NameParts(trimOrNull(nombres.toString()), trimOrNull(apellido));
    }

    private static class NameParts {
        final String nombres;
        final String apellidos;

        NameParts(String nombres, String apellidos) {
            this.nombres = nombres;
            this.apellidos = apellidos;
        }
    }

    private static String trimOrNull(String v) {
        if (v == null) return null;
        String t = v.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }
}
