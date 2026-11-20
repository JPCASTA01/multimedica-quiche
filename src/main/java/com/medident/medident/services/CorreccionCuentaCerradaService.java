package com.medident.medident.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.*;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class CorreccionCuentaCerradaService {
    private static final TypeReference<List<Map<String, Object>>> LIST_MAP = new TypeReference<>() {};
    private static final BigDecimal CENT = new BigDecimal("0.01");

    private final VentaFarmaciaRepository ventaRepo;
    private final GmResumenHistoricoRepository resumenRepo;
    private final CobroCuentaHospitalariaRepository cobroRepo;
    private final MedicamentoRepository medicamentoRepo;
    private final InventarioEnfermeriaItemRepository enfermeriaRepo;
    private final InventarioSalaOperacionesRepository salaRepo;
    private final InventarioFisicoHijoItemRepository hijoRepo;
    private final CajaFarmaciaRepository cajaRepo;
    private final UsuarioRepository usuarioRepo;
    private final CorreccionCuentaCerradaRepository correccionRepo;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public CorreccionCuentaCerradaService(VentaFarmaciaRepository ventaRepo,
                                           GmResumenHistoricoRepository resumenRepo,
                                           CobroCuentaHospitalariaRepository cobroRepo,
                                           MedicamentoRepository medicamentoRepo,
                                           InventarioEnfermeriaItemRepository enfermeriaRepo,
                                           InventarioSalaOperacionesRepository salaRepo,
                                           InventarioFisicoHijoItemRepository hijoRepo,
                                           CajaFarmaciaRepository cajaRepo,
                                           UsuarioRepository usuarioRepo,
                                           CorreccionCuentaCerradaRepository correccionRepo,
                                           PasswordEncoder passwordEncoder,
                                           ObjectMapper objectMapper) {
        this.ventaRepo = ventaRepo;
        this.resumenRepo = resumenRepo;
        this.cobroRepo = cobroRepo;
        this.medicamentoRepo = medicamentoRepo;
        this.enfermeriaRepo = enfermeriaRepo;
        this.salaRepo = salaRepo;
        this.hijoRepo = hijoRepo;
        this.cajaRepo = cajaRepo;
        this.usuarioRepo = usuarioRepo;
        this.correccionRepo = correccionRepo;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Detalle detalleFarmacia(Long ventaId, String operadorUsername) {
        Usuario operador = operador(operadorUsername);
        validarAccesoFarmacia(operador);
        VentaFarmacia venta = ventaRepo.findById(ventaId)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada."));
        validarClinica(operador, venta.getClinica());
        venta.getDetalles().size();
        venta.getPagosDetalle().size();
        List<Linea> lineas = venta.getDetalles().stream().filter(Objects::nonNull)
                .map(d -> new Linea("detalle:" + d.getId(), "MEDICAMENTOS", d.getNombreSnapshot(),
                        d.getPresentacionSnapshot(), "FARMACIA_PUBLICO", money(d.getPrecioUnitario()),
                        positive(d.getCantidad()), false, money(d.getSubtotal())))
                .toList();
        List<Pago> pagos = pagosFarmacia(venta);
        return new Detalle("FARMACIA", String.valueOf(ventaId), venta.getVersion(),
                "Venta de Farmacia #" + ventaId, lineas, pagos, esMixto(venta.getMetodoPago(), pagos.size()),
                money(venta.getTotal()), ultimaEtiqueta(CorreccionCuentaCerrada.TipoCuenta.FARMACIA, String.valueOf(ventaId)));
    }

    @Transactional(readOnly = true)
    public List<MedicamentoDisponible> buscarMedicamentosFarmacia(Long ventaId, String q, String operadorUsername) {
        Usuario operador = operador(operadorUsername);
        validarAccesoFarmacia(operador);
        VentaFarmacia venta = ventaRepo.findById(ventaId)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada."));
        validarClinica(operador, venta.getClinica());

        String texto = safe(q).trim();
        if (texto.length() < 2) return List.of();
        if (texto.length() > 120) throw new IllegalArgumentException("La búsqueda admite hasta 120 caracteres.");
        return medicamentoRepo.buscarDisponiblesEnInventarioPorUso(
                        venta.getClinica().getId(), TipoFarmacia.PUBLICO, texto, PageRequest.of(0, 20)).stream()
                .map(m -> new MedicamentoDisponible(m.getId(), m.getNombre(), m.getPresentacion(),
                        money(m.getPrecioVenta()), m.getStockActual()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Detalle detalleHospitalario(String uuid, String operadorUsername) {
        Usuario operador = operador(operadorUsername);
        GmResumenHistorico r = resumenRepo.findByResumenUuid(uuid)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta cerrada no encontrada."));
        validarAccesoHospitalario(operador, r);
        List<Linea> lineas = lineasHospitalarias(r);
        CobroCuentaHospitalaria cobro = cobroRepo.findTopByResumenUuidOrderByFechaHoraDesc(uuid).orElse(null);
        if (cobro != null) {
            validarClinica(operador, cobro.getClinica());
            cobro.getPagosDetalle().size();
        }
        List<Pago> pagos = pagosHospitalarios(cobro, r.getTotalGeneral());
        String titulo = safe(r.getHabitacionNombre()) + " | " + safe(r.getPacienteNombre());
        return new Detalle("HOSPITALARIA", uuid, r.getVersion(), titulo, lineas, pagos,
                cobro != null && esMixto(cobro.getMetodoPago(), pagos.size()), money(r.getTotalGeneral()),
                ultimaEtiqueta(CorreccionCuentaCerrada.TipoCuenta.HOSPITALARIA, uuid));
    }

    @Transactional
    public Resultado corregirFarmacia(Long ventaId, Solicitud req, String operadorUsername) {
        Usuario operador = operador(operadorUsername);
        validarAccesoFarmacia(operador);
        Usuario admin = validarAdmin(req, operador);
        VentaFarmacia venta = ventaRepo.findForUpdateById(ventaId)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada."));
        validarClinica(operador, venta.getClinica());
        validarVersion(req, venta.getVersion());

        Map<Long, Integer> cantidades = cantidadesFarmacia(req, venta);
        List<MedicamentoAgregado> agregados = validarMedicamentosAgregados(req);
        if (agregados.isEmpty() && cantidades.values().stream().allMatch(v -> v == 0)) {
            throw new IllegalArgumentException("No se pueden eliminar todas las líneas.");
        }
        BigDecimal totalAntes = money(venta.getTotal());
        Map<String, Object> antes = snapshotFarmacia(venta);

        for (VentaFarmaciaDetalle d : new ArrayList<>(venta.getDetalles())) {
            int anterior = positive(d.getCantidad());
            int nueva = cantidades.get(d.getId());
            ajustarMedicamentoVenta(venta, d, anterior, nueva);
            if (nueva == 0) {
                venta.getDetalles().remove(d);
            } else {
                d.setCantidad(nueva);
                d.setSubtotal(money(d.getPrecioUnitario()).multiply(BigDecimal.valueOf(nueva)).setScale(2, RoundingMode.HALF_UP));
            }
        }
        for (MedicamentoAgregado agregado : agregados) {
            agregarMedicamentoFarmacia(venta, agregado);
        }

        BigDecimal totalNuevo = venta.getDetalles().stream().map(VentaFarmaciaDetalle::getSubtotal)
                .map(CorreccionCuentaCerradaService::money).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Pago> pagosAntes = pagosFarmacia(venta);
        List<Pago> pagosNuevos = validarPagosFarmacia(venta, req == null ? null : req.pagos(), totalNuevo);
        aplicarCaja(venta, pagosAntes, pagosNuevos);
        aplicarPagosFarmacia(venta, pagosNuevos);
        venta.setTotal(totalNuevo);
        ventaRepo.saveAndFlush(venta);

        Map<String, Object> despues = snapshotFarmacia(venta);
        guardarAuditoria(CorreccionCuentaCerrada.TipoCuenta.FARMACIA, String.valueOf(ventaId), antes, despues,
                totalAntes, totalNuevo, admin, operador);
        return new Resultado(totalNuevo, etiqueta(admin, operador));
    }

    @Transactional
    public Resultado corregirHospitalaria(String uuid, Solicitud req, String operadorUsername) {
        Usuario operador = operador(operadorUsername);
        Usuario admin = validarAdmin(req, operador);
        GmResumenHistorico r = resumenRepo.findForUpdateByResumenUuid(uuid)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta cerrada no encontrada."));
        validarAccesoHospitalario(operador, r);
        validarVersion(req, r.getVersion());
        CobroCuentaHospitalaria cobro = cobroRepo.findTopByResumenUuidOrderByFechaHoraDesc(uuid).orElse(null);
        if (cobro != null) {
            validarClinica(operador, cobro.getClinica());
            cobro.getPagosDetalle().size();
        }

        List<Linea> originales = lineasHospitalarias(r);
        Map<String, Integer> nuevas = cantidadesHospitalarias(req, originales);
        BigDecimal totalAntes = money(r.getTotalGeneral());
        Map<String, Object> antes = snapshotHospitalario(r, cobro);

        r.setFarmaciaDetalleJson(aplicarSeccion(r.getFarmaciaDetalleJson(), "FARMACIA", nuevas, operador, true));
        r.setInsumosDetalleJson(aplicarSeccion(r.getInsumosDetalleJson(), "INSUMOS", nuevas, operador, false));
        r.setLaboratoriosDetalleJson(aplicarSeccion(r.getLaboratoriosDetalleJson(), "LABORATORIOS", nuevas, operador, false));
        r.setHonorariosDetalleJson(aplicarSeccion(r.getHonorariosDetalleJson(), "HONORARIOS", nuevas, operador, false));
        recalcularResumen(r);
        if (r.getTotalGeneral().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cuenta debe conservar al menos una linea con valor.");
        }

        if (cobro != null) {
            List<Pago> pagosNuevos = validarPagosHospitalarios(cobro, req == null ? null : req.pagos(), r.getTotalGeneral());
            aplicarPagosHospitalarios(cobro, pagosNuevos);
            cobro.setTotal(r.getTotalGeneral());
            cobroRepo.save(cobro);
        }
        resumenRepo.save(r);

        Map<String, Object> despues = snapshotHospitalario(r, cobro);
        guardarAuditoria(CorreccionCuentaCerrada.TipoCuenta.HOSPITALARIA, uuid, antes, despues,
                totalAntes, r.getTotalGeneral(), admin, operador);
        return new Resultado(r.getTotalGeneral(), etiqueta(admin, operador));
    }

    private Map<Long, Integer> cantidadesFarmacia(Solicitud req, VentaFarmacia venta) {
        Map<String, Integer> raw = validarCambios(req);
        Map<Long, Integer> out = new LinkedHashMap<>();
        Set<String> esperadas = new LinkedHashSet<>();
        for (VentaFarmaciaDetalle d : venta.getDetalles()) {
            String key = "detalle:" + d.getId();
            esperadas.add(key);
            out.put(d.getId(), raw.getOrDefault(key, -1));
        }
        if (!raw.keySet().equals(esperadas) || out.containsValue(-1)) {
            throw new IllegalArgumentException("Las lineas enviadas no coinciden con la venta original.");
        }
        return out;
    }

    private List<MedicamentoAgregado> validarMedicamentosAgregados(Solicitud req) {
        if (req.medicamentosAgregados() == null) return List.of();
        Set<Long> ids = new HashSet<>();
        for (MedicamentoAgregado agregado : req.medicamentosAgregados()) {
            if (agregado == null || agregado.medicamentoId() == null || agregado.medicamentoId() <= 0
                    || agregado.cantidad() == null || agregado.cantidad() < 1 || agregado.cantidad() > 9999
                    || agregado.precioUnitario() == null || !ids.add(agregado.medicamentoId())) {
                throw new IllegalArgumentException("Hay un medicamento nuevo duplicado o con datos inválidos.");
            }
        }
        return req.medicamentosAgregados();
    }

    private void agregarMedicamentoFarmacia(VentaFarmacia venta, MedicamentoAgregado agregado) {
        Medicamento medicamento = medicamentoRepo.findForUpdateByIdAndClinicaId(
                        agregado.medicamentoId(), venta.getClinica().getId())
                .filter(m -> m.getTipoFarmacia() == TipoFarmacia.PUBLICO)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado en Farmacia al Público."));
        medicamento.validarDisponible();
        BigDecimal precio = money(medicamento.getPrecioVenta());
        if (precio.compareTo(agregado.precioUnitario()) != 0) {
            throw new IllegalArgumentException("Cambió el precio de " + medicamento.getNombre()
                    + ". Busca y selecciona el medicamento otra vez.");
        }
        ajustarStock(medicamento, -agregado.cantidad(), "Farmacia", medicamento.getNombre());
        medicamentoRepo.save(medicamento);

        VentaFarmaciaDetalle detalle = new VentaFarmaciaDetalle();
        detalle.setVenta(venta);
        detalle.setMedicamento(medicamento);
        detalle.setNombreSnapshot(medicamento.getNombre());
        detalle.setPresentacionSnapshot(medicamento.getPresentacion());
        detalle.setPrecioUnitario(precio);
        detalle.setCantidad(agregado.cantidad());
        detalle.setSubtotal(precio.multiply(BigDecimal.valueOf(agregado.cantidad())));
        venta.getDetalles().add(detalle);
    }

    private Map<String, Integer> cantidadesHospitalarias(Solicitud req, List<Linea> lineas) {
        Map<String, Integer> raw = validarCambios(req);
        Set<String> esperadas = new LinkedHashSet<>();
        for (Linea l : lineas) esperadas.add(l.clave());
        if (!raw.keySet().equals(esperadas)) throw new IllegalArgumentException("Las lineas enviadas no coinciden con la cuenta original.");
        for (Linea l : lineas) {
            int cantidad = raw.get(l.clave());
            if (l.soloEliminar() && cantidad > 1) throw new IllegalArgumentException("Los honorarios solo pueden conservarse o eliminarse.");
        }
        if (raw.values().stream().allMatch(v -> v == 0)) throw new IllegalArgumentException("No se pueden eliminar todas las lineas.");
        return raw;
    }

    private Map<String, Integer> validarCambios(Solicitud req) {
        if (req == null || req.lineas() == null || req.lineas().isEmpty()) throw new IllegalArgumentException("Debes enviar las lineas corregidas.");
        Map<String, Integer> out = new LinkedHashMap<>();
        for (CambioLinea c : req.lineas()) {
            String key = safe(c == null ? null : c.clave()).trim();
            Integer cantidad = c == null ? null : c.cantidad();
            if (key.isEmpty() || cantidad == null || cantidad < 0 || cantidad > 9999 || out.put(key, cantidad) != null) {
                throw new IllegalArgumentException("Existe una cantidad o linea invalida.");
            }
        }
        return out;
    }

    private void ajustarMedicamentoVenta(VentaFarmacia venta, VentaFarmaciaDetalle d, int anterior, int nueva) {
        if (d.getMedicamento() == null || d.getMedicamento().getId() == null || anterior == nueva) return;
        Long clinicaId = venta.getClinica().getId();
        Medicamento m = medicamentoRepo.findForUpdateByIdAndClinicaId(d.getMedicamento().getId(), clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontro el medicamento " + d.getNombreSnapshot() + "."));
        ajustarStock(m, anterior - nueva, "Farmacia", d.getNombreSnapshot());
        medicamentoRepo.save(m);
    }

    private String aplicarSeccion(String json, String seccion, Map<String, Integer> cantidades,
                                  Usuario operador, boolean ajustarInventario) {
        List<Map<String, Object>> rows = readRows(json);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = new LinkedHashMap<>(rows.get(i));
            String key = seccion + ":" + i;
            int anterior = intValue(row.get("cantidad"), 1);
            int nueva = cantidades.getOrDefault(key, -1);
            if (nueva < 0) throw new IllegalArgumentException("Falta la linea " + key + ".");
            if (ajustarInventario) ajustarInventarioHospitalario(row, anterior, nueva, operador);
            if (nueva == 0) continue;
            if ("HONORARIOS".equals(seccion)) {
                out.add(row);
                continue;
            }
            BigDecimal unit = precioFila(row, seccion);
            row.put("cantidad", nueva);
            row.put("subtotal", unit.multiply(BigDecimal.valueOf(nueva)).setScale(2, RoundingMode.HALF_UP));
            out.add(row);
        }
        return write(out);
    }

    private void ajustarInventarioHospitalario(Map<String, Object> row, int anterior, int nueva, Usuario operador) {
        if (anterior == nueva) return;
        Long clinicaId = operador.getClinica() == null ? null : operador.getClinica().getId();
        if (clinicaId == null) throw new IllegalArgumentException("El usuario no tiene clinica asignada.");
        String nombre = safe(row.get("nombre"));
        String presentacion = safe(row.get("presentacion"));
        String origen = normalize(row.get("origen"));
        Long inventarioId = longValue(row.get("medicamentoId"));
        int retorno = anterior - nueva;

        if (origen.contains("SALA_OPERACIONES")) {
            Long salaId = inventarioId;
            if (salaId == null) {
                List<InventarioSalaOperaciones> matches = salaRepo.findAllByClinicaId(clinicaId).stream()
                        .filter(x -> same(x.getNombre(), nombre) && same(x.getPresentacion(), presentacion)).toList();
                if (matches.size() != 1) throw ambiguo(nombre);
                salaId = matches.get(0).getId();
            }
            InventarioSalaOperaciones item = salaRepo.findForUpdateById(salaId).orElseThrow(() -> ambiguo(nombre));
            row.put("medicamentoId", item.getId());
            ajustarStockSala(item, retorno, nombre);
            salaRepo.save(item);
            return;
        }

        TipoInventarioFisicoHijo tipoHijo = origen.contains("USO_PACIENTE") ? TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                : (origen.contains("CARRITO_ROJO") ? TipoInventarioFisicoHijo.CARRITO_ROJO : null);
        TipoFarmacia tipoFarmacia = origen.contains("ENFERMERIA") ? TipoFarmacia.ENFERMERIA
                : (origen.contains("EXTERNA") || origen.contains("PUBLICO") ? TipoFarmacia.PUBLICO : TipoFarmacia.INTERNA);
        Medicamento med = inventarioId != null && tipoHijo == null
                ? medicamentoRepo.findForUpdateByIdAndClinicaId(inventarioId, clinicaId).orElseGet(() -> resolverMedicamento(clinicaId, tipoFarmacia, nombre, presentacion))
                : resolverMedicamento(clinicaId, tipoFarmacia, nombre, presentacion);
        if (med.getTipoFarmacia() != tipoFarmacia) throw ambiguo(nombre);

        if (origen.contains("ENFERMERIA")) {
            InventarioEnfermeriaItem item = enfermeriaRepo.findForUpdateByMedicamentoId(med.getId())
                    .orElseThrow(() -> ambiguo(nombre));
            int stock = item.getStockEnfermeria() == null ? 0 : item.getStockEnfermeria();
            int nuevoStock = stock + retorno;
            if (nuevoStock < 0) throw new IllegalArgumentException("Stock insuficiente de " + nombre + " en Enfermeria. Disponible: " + stock);
            item.setStockEnfermeria(nuevoStock);
            row.put("medicamentoId", med.getId());
            enfermeriaRepo.save(item);
        } else if (tipoHijo != null) {
            InventarioFisicoHijoItem item = inventarioId == null
                    ? hijoRepo.findForUpdateByParent(med.getId(), clinicaId, tipoHijo).orElseThrow(() -> ambiguo(nombre))
                    : hijoRepo.findForUpdate(inventarioId, clinicaId, tipoHijo).orElseThrow(() -> ambiguo(nombre));
            int stock = item.getStockActual() == null ? 0 : item.getStockActual();
            int nuevoStock = stock + retorno;
            if (nuevoStock < 0) throw new IllegalArgumentException("Stock insuficiente de " + nombre + ". Disponible: " + stock);
            item.setStockActual(nuevoStock);
            row.put("medicamentoId", item.getId());
            hijoRepo.save(item);
        } else {
            ajustarStock(med, retorno, tipoFarmacia == TipoFarmacia.PUBLICO ? "Farmacia Externa" : "Farmacia General", nombre);
            row.put("medicamentoId", med.getId());
            medicamentoRepo.save(med);
        }
    }

    private Medicamento resolverMedicamento(Long clinicaId, TipoFarmacia tipo, String nombre, String presentacion) {
        List<Medicamento> matches = medicamentoRepo.findByClinica_IdAndTipoFarmacia(clinicaId, tipo).stream()
                .filter(x -> same(x.getNombre(), nombre) && same(x.getPresentacion(), presentacion)).toList();
        if (matches.size() != 1) throw ambiguo(nombre);
        return medicamentoRepo.findForUpdateByIdAndClinicaId(matches.get(0).getId(), clinicaId)
                .orElseThrow(() -> ambiguo(nombre));
    }

    private void ajustarStock(Medicamento m, int retorno, String inventario, String nombre) {
        int stock = m.getStockActual() == null ? 0 : m.getStockActual();
        int nuevo = stock + retorno;
        if (nuevo < 0) throw new IllegalArgumentException("Stock insuficiente de " + nombre + " en " + inventario + ". Disponible: " + stock);
        m.setStockActual(nuevo);
    }

    private void ajustarStockSala(InventarioSalaOperaciones item, int retorno, String nombre) {
        int stock = item.getStockActual() == null ? 0 : item.getStockActual();
        int nuevo = stock + retorno;
        if (nuevo < 0) throw new IllegalArgumentException("Stock insuficiente de " + nombre + " en Sala de Operaciones. Disponible: " + stock);
        item.setStockActual(nuevo);
    }

    private void recalcularResumen(GmResumenHistorico r) {
        r.setTotalFarmacia(totalSeccion(r.getFarmaciaDetalleJson(), "FARMACIA"));
        r.setTotalInsumos(totalSeccion(r.getInsumosDetalleJson(), "INSUMOS"));
        r.setTotalLaboratorios(totalSeccion(r.getLaboratoriosDetalleJson(), "LABORATORIOS"));
        r.setTotalHonorarios(totalSeccion(r.getHonorariosDetalleJson(), "HONORARIOS"));
        r.setTotalGeneral(r.getTotalFarmacia().add(r.getTotalInsumos()).add(r.getTotalLaboratorios()).add(r.getTotalHonorarios()));
    }

    private BigDecimal totalSeccion(String json, String seccion) {
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> row : readRows(json)) {
            total = total.add("HONORARIOS".equals(seccion) ? decimal(row.get("monto")) : decimal(row.get("subtotal")));
        }
        return money(total);
    }

    private List<Linea> lineasHospitalarias(GmResumenHistorico r) {
        List<Linea> out = new ArrayList<>();
        agregarLineas(out, r.getFarmaciaDetalleJson(), "FARMACIA", false);
        agregarLineas(out, r.getInsumosDetalleJson(), "INSUMOS", false);
        agregarLineas(out, r.getLaboratoriosDetalleJson(), "LABORATORIOS", false);
        agregarLineas(out, r.getHonorariosDetalleJson(), "HONORARIOS", true);
        return out;
    }

    private void agregarLineas(List<Linea> out, String json, String seccion, boolean honorario) {
        List<Map<String, Object>> rows = readRows(json);
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            BigDecimal unit = precioFila(row, seccion);
            int cantidad = honorario ? 1 : intValue(row.get("cantidad"), 1);
            String nombre = honorario ? safe(row.get("doctorNombre")) + " - " + safe(row.get("cargo")) : safe(row.get("nombre"));
            out.add(new Linea(seccion + ":" + i, seccion, nombre, safe(row.get("presentacion")),
                    safe(row.get("origen")), unit, cantidad, honorario,
                    honorario ? decimal(row.get("monto")) : decimal(row.get("subtotal"))));
        }
    }

    private BigDecimal precioFila(Map<String, Object> row, String seccion) {
        if ("HONORARIOS".equals(seccion)) return money(decimal(row.get("monto")));
        BigDecimal v = decimal(row.get("precioUnitario"));
        if (v.signum() == 0) v = decimal(row.get("precio"));
        if (v.signum() == 0) v = decimal(row.get("costoUnitario"));
        return money(v);
    }

    private List<Pago> validarPagosFarmacia(VentaFarmacia venta, List<Pago> enviados, BigDecimal total) {
        List<Pago> actuales = pagosFarmacia(venta);
        if (!esMixto(venta.getMetodoPago(), actuales.size())) return List.of(new Pago(venta.getMetodoPago().name(), total));
        return validarPagoMixto(actuales, enviados, total);
    }

    private List<Pago> validarPagosHospitalarios(CobroCuentaHospitalaria cobro, List<Pago> enviados, BigDecimal total) {
        List<Pago> actuales = pagosHospitalarios(cobro, cobro.getTotal());
        if (!esMixto(cobro.getMetodoPago(), actuales.size())) return List.of(new Pago(cobro.getMetodoPago().name(), total));
        return validarPagoMixto(actuales, enviados, total);
    }

    private List<Pago> validarPagoMixto(List<Pago> actuales, List<Pago> enviados, BigDecimal total) {
        if (enviados == null || enviados.isEmpty()) throw new IllegalArgumentException("Debes indicar el nuevo desglose del pago mixto.");
        Set<String> metodosActuales = new LinkedHashSet<>();
        actuales.forEach(p -> metodosActuales.add(normalize(p.metodo())));
        Set<String> metodosNuevos = new LinkedHashSet<>();
        BigDecimal suma = BigDecimal.ZERO;
        List<Pago> out = new ArrayList<>();
        for (Pago p : enviados) {
            String metodo = normalize(p == null ? null : p.metodo());
            BigDecimal monto = money(p == null ? null : p.monto());
            if (metodo.isEmpty() || monto.signum() < 0 || !metodosNuevos.add(metodo)) throw new IllegalArgumentException("El desglose de pago es invalido.");
            suma = suma.add(monto);
            out.add(new Pago(metodo, monto));
        }
        if (!metodosNuevos.equals(metodosActuales)) throw new IllegalArgumentException("No se pueden cambiar los metodos de pago originales.");
        if (money(suma).compareTo(money(total)) != 0) throw new IllegalArgumentException("El desglose de pago debe sumar Q. " + money(total) + ".");
        return out;
    }

    private void aplicarCaja(VentaFarmacia venta, List<Pago> antes, List<Pago> despues) {
        CajaFarmacia caja = venta.getCaja();
        if (caja == null || caja.getId() == null) return;
        CajaFarmacia fresh = cajaRepo.findById(caja.getId()).orElseThrow(() -> new IllegalArgumentException("No se encontro la caja de la venta."));
        Map<String, BigDecimal> delta = new HashMap<>();
        antes.forEach(p -> delta.merge(normalize(p.metodo()), money(p.monto()).negate(), BigDecimal::add));
        despues.forEach(p -> delta.merge(normalize(p.metodo()), money(p.monto()), BigDecimal::add));
        fresh.setTotalEfectivo(noNegativo(money(fresh.getTotalEfectivo()).add(delta.getOrDefault("EFECTIVO", BigDecimal.ZERO))));
        fresh.setTotalTarjeta(noNegativo(money(fresh.getTotalTarjeta()).add(delta.getOrDefault("TARJETA", BigDecimal.ZERO))));
        fresh.setTotalTransferencia(noNegativo(money(fresh.getTotalTransferencia()).add(delta.getOrDefault("TRANSFERENCIA", BigDecimal.ZERO))));
        cajaRepo.save(fresh);
    }

    private void aplicarPagosFarmacia(VentaFarmacia venta, List<Pago> pagos) {
        if (venta.getMetodoPago() != MetodoPagoFarmacia.MIXTO && venta.getPagosDetalle().isEmpty()) return;
        Map<String, Pago> nuevos = new LinkedHashMap<>(); pagos.forEach(p -> nuevos.put(normalize(p.metodo()), p));
        for (VentaFarmaciaPagoDetalle d : venta.getPagosDetalle()) {
            Pago p = nuevos.remove(d.getMetodoPago().name());
            if (p == null) throw new IllegalArgumentException("El desglose de pago no coincide con la venta.");
            d.setMonto(p.monto());
        }
        if (!nuevos.isEmpty()) throw new IllegalArgumentException("El desglose de pago no coincide con la venta.");
    }

    private void aplicarPagosHospitalarios(CobroCuentaHospitalaria cobro, List<Pago> pagos) {
        if (cobro.getMetodoPago() != MetodoPagoHospitalario.MIXTO && cobro.getPagosDetalle().isEmpty()) return;
        Map<String, Pago> nuevos = new LinkedHashMap<>(); pagos.forEach(p -> nuevos.put(normalize(p.metodo()), p));
        for (CobroCuentaHospitalariaPagoDetalle d : cobro.getPagosDetalle()) {
            Pago p = nuevos.remove(d.getMetodoPago().name());
            if (p == null) throw new IllegalArgumentException("El desglose de pago no coincide con la cuenta.");
            d.setMonto(p.monto());
        }
        if (!nuevos.isEmpty()) throw new IllegalArgumentException("El desglose de pago no coincide con la cuenta.");
    }

    private List<Pago> pagosFarmacia(VentaFarmacia v) {
        if (v.getPagosDetalle() != null && !v.getPagosDetalle().isEmpty()) return v.getPagosDetalle().stream()
                .map(p -> new Pago(p.getMetodoPago().name(), money(p.getMonto()))).toList();
        return List.of(new Pago((v.getMetodoPago() == null ? MetodoPagoFarmacia.EFECTIVO : v.getMetodoPago()).name(), money(v.getTotal())));
    }

    private List<Pago> pagosHospitalarios(CobroCuentaHospitalaria c, BigDecimal fallback) {
        if (c == null) return List.of();
        if (c.getPagosDetalle() != null && !c.getPagosDetalle().isEmpty()) return c.getPagosDetalle().stream()
                .map(p -> new Pago(p.getMetodoPago().name(), money(p.getMonto()))).toList();
        return List.of(new Pago((c.getMetodoPago() == null ? MetodoPagoHospitalario.EFECTIVO : c.getMetodoPago()).name(), money(fallback)));
    }

    private Usuario validarAdmin(Solicitud req, Usuario operador) {
        String username = safe(req == null ? null : req.adminUsername()).trim();
        String password = req == null ? null : req.adminPassword();
        if (username.isEmpty() || password == null || password.isBlank()) throw new IllegalArgumentException("Usuario y contrasena ADMIN son obligatorios.");
        Usuario admin = usuarioRepo.findByUsernameNormalized(username)
                .orElseThrow(() -> new IllegalArgumentException("Credenciales de administrador incorrectas."));
        if (!admin.isActivo() || !admin.esAdmin() || admin.getPassword() == null || !passwordEncoder.matches(password, admin.getPassword())) {
            throw new IllegalArgumentException("Credenciales de administrador incorrectas.");
        }
        validarClinica(operador, admin.getClinica());
        return admin;
    }

    private Usuario operador(String username) {
        Usuario u = usuarioRepo.findByUsernameNormalized(username == null ? "" : username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario operador no encontrado."));
        if (!u.isActivo()) throw new IllegalArgumentException("El usuario operador no esta activo.");
        return u;
    }

    private void validarAccesoFarmacia(Usuario usuario) {
        if (usuario.esAdmin() || usuario.tieneModulo(ModuloSistema.FARMACIA)
                || usuario.tieneModulo(ModuloSistema.HISTORIAL_FINANCIERO)) return;
        throw new IllegalArgumentException("El usuario no tiene acceso al historial de Farmacia.");
    }

    private void validarAccesoHospitalario(Usuario usuario, GmResumenHistorico resumen) {
        if (usuario.esAdmin() || usuario.tieneModulo(ModuloSistema.HISTORIAL_FINANCIERO)) return;
        Long id = resumen == null ? null : resumen.getHabitacionId();
        boolean permitido = id != null && (
                (id >= CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET
                        && usuario.tieneModulo(ModuloSistema.CIRUGIA_MENOR))
                || (id >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET
                        && id < CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET
                        && usuario.tieneModulo(ModuloSistema.EMERGENCIA_247))
                || (id < EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET
                        && usuario.tieneModulo(ModuloSistema.GASTOS_MEDICOS))
        );
        if (!permitido) throw new IllegalArgumentException("El usuario no tiene acceso a esta cuenta hospitalaria.");
    }

    private void validarClinica(Usuario operador, Clinica clinica) {
        Long a = operador.getClinica() == null ? null : operador.getClinica().getId();
        Long b = clinica == null ? null : clinica.getId();
        if (a == null || !a.equals(b)) throw new IllegalArgumentException("La cuenta no pertenece a la clinica del usuario.");
    }

    private void validarVersion(Solicitud req, Long actual) {
        if (req == null || req.version() == null || !Objects.equals(req.version(), actual == null ? 0L : actual)) {
            throw new IllegalStateException("La cuenta fue modificada por otro usuario. Recarga el detalle antes de continuar.");
        }
    }

    private void guardarAuditoria(CorreccionCuentaCerrada.TipoCuenta tipo, String clave,
                                  Object antes, Object despues, BigDecimal totalAntes, BigDecimal totalDespues,
                                  Usuario admin, Usuario operador) {
        CorreccionCuentaCerrada c = new CorreccionCuentaCerrada();
        c.setTipoCuenta(tipo); c.setCuentaClave(clave);
        c.setEstadoAntesJson(write(antes)); c.setEstadoDespuesJson(write(despues));
        Map<String, Object> diferencia = new LinkedHashMap<>();
        diferencia.put("totalAntes", money(totalAntes));
        diferencia.put("totalDespues", money(totalDespues));
        diferencia.put("deltaTotal", money(totalDespues).subtract(money(totalAntes)));
        diferencia.put("lineasAntes", antes);
        diferencia.put("lineasDespues", despues);
        diferencia.put("inventarioAjustadoPorDeltaCantidad", true);
        c.setDiferenciaJson(write(diferencia));
        c.setTotalAntes(money(totalAntes)); c.setTotalDespues(money(totalDespues));
        c.setAdminUsuario(admin); c.setOperadorUsuario(operador);
        c.setAdminNombre(safe(admin.getNombreCompleto())); c.setOperadorNombre(safe(operador.getNombreCompleto()));
        correccionRepo.save(c);
    }

    private Map<String, Object> snapshotFarmacia(VentaFarmacia v) {
        return Map.of("ventaId", v.getId(), "version", v.getVersion(), "total", money(v.getTotal()),
                "lineas", v.getDetalles().stream().map(d -> Map.of("id", d.getId(), "medicamentoId",
                        d.getMedicamento() == null ? 0L : d.getMedicamento().getId(), "nombre", safe(d.getNombreSnapshot()),
                        "cantidad", positive(d.getCantidad()), "precioUnitario", money(d.getPrecioUnitario()),
                        "subtotal", money(d.getSubtotal()))).toList(), "pagos", pagosFarmacia(v));
    }

    private Map<String, Object> snapshotHospitalario(GmResumenHistorico r, CobroCuentaHospitalaria c) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("resumenUuid", r.getResumenUuid()); out.put("version", r.getVersion()); out.put("total", r.getTotalGeneral());
        out.put("farmacia", readRows(r.getFarmaciaDetalleJson())); out.put("insumos", readRows(r.getInsumosDetalleJson()));
        out.put("laboratorios", readRows(r.getLaboratoriosDetalleJson())); out.put("honorarios", readRows(r.getHonorariosDetalleJson()));
        out.put("pagos", pagosHospitalarios(c, r.getTotalGeneral())); return out;
    }

    public String ultimaEtiqueta(CorreccionCuentaCerrada.TipoCuenta tipo, String clave) {
        return correccionRepo.findTopByTipoCuentaAndCuentaClaveOrderByFechaHoraDescIdDesc(tipo, clave)
                .map(c -> "Editado: " + primerNombre(c.getAdminNombre()) + " | " + primerNombre(c.getOperadorNombre())).orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<String, String> ultimasEtiquetas(CorreccionCuentaCerrada.TipoCuenta tipo, Collection<String> claves) {
        if (claves == null || claves.isEmpty()) return Map.of();
        Map<String, String> out = new LinkedHashMap<>();
        for (CorreccionCuentaCerrada c : correccionRepo.findByTipoCuentaAndCuentaClaveInOrderByFechaHoraDescIdDesc(tipo, claves)) {
            out.putIfAbsent(c.getCuentaClave(), "Editado: " + primerNombre(c.getAdminNombre()) + " | " + primerNombre(c.getOperadorNombre()));
        }
        return out;
    }

    private String etiqueta(Usuario admin, Usuario operador) { return "Editado: " + primerNombre(admin.getNombreCompleto()) + " | " + primerNombre(operador.getNombreCompleto()); }
    private static String primerNombre(String s) { String v = safe(s).trim(); return v.isEmpty() ? "-" : v.split("\\s+")[0]; }
    private static boolean esMixto(Enum<?> metodo, int pagos) { return (metodo != null && "MIXTO".equals(metodo.name())) || pagos > 1; }
    private static int positive(Integer v) { return v == null || v < 0 ? 0 : v; }
    private static int intValue(Object v, int fallback) { try { return v == null ? fallback : new BigDecimal(String.valueOf(v)).intValueExact(); } catch (Exception e) { return fallback; } }
    private static Long longValue(Object v) { try { return v == null ? null : new BigDecimal(String.valueOf(v)).longValueExact(); } catch (Exception e) { return null; } }
    private static BigDecimal decimal(Object v) { try { return v == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(v)); } catch (Exception e) { return BigDecimal.ZERO; } }
    private static BigDecimal money(BigDecimal v) { return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP); }
    private static BigDecimal noNegativo(BigDecimal v) { if (v.signum() < 0) throw new IllegalArgumentException("La correccion dejaria un total de caja negativo."); return money(v); }
    private static String safe(Object v) { return v == null ? "" : String.valueOf(v); }
    private static String normalize(Object v) { return safe(v).trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_'); }
    private static boolean same(String a, String b) { return normalize(a).equals(normalize(b)); }
    private static IllegalArgumentException ambiguo(String nombre) { return new IllegalArgumentException("No fue posible identificar de forma unica el inventario de " + nombre + "."); }

    private List<Map<String, Object>> readRows(String json) {
        try { return json == null || json.isBlank() ? new ArrayList<>() : objectMapper.readValue(json, LIST_MAP); }
        catch (Exception e) { throw new IllegalArgumentException("El detalle historico no tiene un formato editable."); }
    }
    private String write(Object value) { try { return objectMapper.writeValueAsString(value); } catch (Exception e) { throw new IllegalStateException("No se pudo registrar la correccion."); } }
}
