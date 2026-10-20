package com.medident.medident.services;

import com.medident.medident.model.*;
import com.medident.medident.model.InventarioSolicitud.*;
import com.medident.medident.repositories.*;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class InventarioSolicitudService {
    private final InventarioSolicitudRepository solicitudes;
    private final InventarioRequerimientoRepository requerimientos;
    private final MedicamentoRepository medicamentos;
    private final InventarioRequerimientoService envios;
    private final InventarioPadreHijoService movimientos;
    private final InventarioEnfermeriaItemRepository enfermeria;
    private final InventarioSalaOperacionesRepository sala;
    private final InventarioFisicoHijoItemRepository hijos;

    public InventarioSolicitudService(InventarioSolicitudRepository solicitudes,
            InventarioRequerimientoRepository requerimientos, MedicamentoRepository medicamentos,
            InventarioRequerimientoService envios, InventarioPadreHijoService movimientos,
            InventarioEnfermeriaItemRepository enfermeria, InventarioSalaOperacionesRepository sala,
            InventarioFisicoHijoItemRepository hijos) {
        this.solicitudes = solicitudes; this.requerimientos = requerimientos;
        this.medicamentos = medicamentos; this.envios = envios; this.movimientos = movimientos;
        this.enfermeria = enfermeria; this.sala = sala; this.hijos = hijos;
    }

    public record Linea(Long medicamentoId, String nombre, String presentacion, int solicitada, Integer aprobada) {}
    public record Detalle(Long id, Tipo tipo, Estado estado, HistorialEnvioInventarioDestino destino,
            String solicitante, String personaRecibe, String aprobador, String motivo,
            LocalDateTime fecha, LocalDateTime fechaResolucion, Long requerimientoId, List<Linea> items) {}
    public record Articulo(Long medicamentoId, String nombre, String presentacion, int recibida,
            long devuelta, long pendiente, long saldo) {}
    public record Recibido(Long numero, String solicitante, String responsable, String personaRecibe,
            LocalDateTime fecha, HistorialEnvioInventarioDestino destino, boolean puedeRetornar, List<Articulo> items) {}
    public record Opcion(Long id, String nombre, String presentacion, Integer stockActual) {}

    private Detalle dto(InventarioSolicitud s, boolean detalle) {
        return new Detalle(s.getId(), s.getTipo(), s.getEstado(), s.getDestino(), s.getSolicitante(),
                s.getPersonaRecibe(), s.getAprobador(), s.getMotivo(), s.getFecha(), s.getFechaResolucion(),
                s.getRequerimientoId(), detalle ? s.getItems().stream().map(i -> new Linea(i.getMedicamentoId(),
                i.getNombre(), i.getPresentacion(), i.getCantidadSolicitada(), i.getCantidadAprobada())).toList() : List.of());
    }

    public Page<Detalle> listar(Usuario u, String scope, int page) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        var pageable = PageRequest.of(Math.max(0, page - 1), 20);
        return (destino == null ? solicitudes.findByClinicaIdAndEstadoOrderByFechaDescIdDesc(clinica, Estado.PENDIENTE, pageable)
                : solicitudes.findByClinicaIdAndDestinoAndOcultaEnHijoFalseAndEstadoInOrderByFechaDescIdDesc(clinica, destino,
                    List.of(Estado.PENDIENTE, Estado.APROBADA), pageable)).map(s -> dto(s, false));
    }

    private InventarioSolicitud buscar(Usuario u, String scope, Long id) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        var s = solicitudes.findByIdAndClinicaId(id, clinica).orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
        if (destino != null && s.getDestino() != destino) throw new AccessDeniedException("Solicitud de otro inventario.");
        if (destino != null && s.isOcultaEnHijo()) throw new IllegalArgumentException("Solicitud no encontrada.");
        return s;
    }

    public Detalle detalle(Usuario u, String scope, Long id) { return dto(buscar(u, scope, id), true); }

    public List<Opcion> catalogo(Usuario u, String scope, String q) {
        return catalogo(u, scope, q, Tipo.NUEVO_REQUERIMIENTO);
    }

    public List<Opcion> catalogo(Usuario u, String scope, String q, Tipo tipo) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        if (q == null || q.trim().length() < 2) return List.of();
        if (tipo == Tipo.DEVOLUCION) {
            if (destino == null) throw new IllegalArgumentException("Selecciona un inventario solicitante.");
            String texto = q.trim().substring(0, Math.min(q.trim().length(), 100));
            var pagina = PageRequest.of(0, 20);
            return switch (destino) {
                case ENFERMERIA -> enfermeria.buscarDisponiblesParaCuenta(clinica, texto, pagina).stream()
                        .filter(i -> i.getParentMedicamentoId() != null)
                        .map(i -> new Opcion(i.getParentMedicamentoId(), i.getMedicamento().getNombre(),
                                i.getMedicamento().getPresentacion(), i.getStockEnfermeria())).toList();
                case SALA_OPERACIONES -> sala.buscarDisponiblesParaCuenta(clinica, texto, pagina).stream()
                        .map(i -> new Opcion(i.getParentMedicamentoId(), i.getNombre(), i.getPresentacion(), i.getStockActual())).toList();
                case USO_PACIENTE_INTERNO, CARRITO_ROJO -> hijos.buscarDisponiblesParaCuenta(clinica,
                        TipoInventarioFisicoHijo.valueOf(destino.name()), texto, pagina).stream()
                        .map(i -> new Opcion(i.getParentMedicamento().getId(), i.getParentMedicamento().getNombre(),
                                i.getParentMedicamento().getPresentacion(), i.getStockActual())).toList();
            };
        }
        return medicamentos.buscarEnInventario(clinica, TipoFarmacia.INTERNA, q.trim().substring(0, Math.min(q.trim().length(), 100)),
                PageRequest.of(0, 20)).stream().filter(Medicamento::isActivo)
                .map(m -> new Opcion(m.getId(), m.getNombre(), m.getPresentacion(), m.getStockActual())).toList();
    }

    private InventarioRequerimiento recibido(Usuario u, String scope, Long numero, boolean lock) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        var r = (lock ? requerimientos.findForUpdateByIdAndClinicaId(numero, clinica)
                : requerimientos.findWithItemsByIdAndClinica_Id(numero, clinica))
                .orElseThrow(() -> new IllegalArgumentException("Requerimiento no encontrado."));
        if (destino != null && r.getDestino() != destino) throw new AccessDeniedException("Requerimiento de otro inventario.");
        return r;
    }

    public Recibido recibido(Usuario u, String scope, Long numero) {
        var r = recibido(u, scope, numero, false);
        Long clinica = u.getClinica().getId();
        var usado = comprometido(clinica, numero, null);
        Map<Long, Long> devuelto = new HashMap<>();
        for (var s : solicitudes.findByClinicaIdAndRequerimientoIdAndTipoAndEstadoOrderByFechaResolucionDescIdDesc(
                clinica, numero, Tipo.DEVOLUCION, Estado.APROBADA)) {
            for (var i : s.getItems()) devuelto.merge(i.getMedicamentoId(), (long)i.getCantidadAprobada(), Long::sum);
        }
        String solicitante = solicitudes.findFirstByClinicaIdAndRequerimientoIdAndTipo(clinica, numero, Tipo.NUEVO_REQUERIMIENTO)
                .map(InventarioSolicitud::getSolicitante).orElse(r.getUsernameEnvio());
        boolean puedeRetornar = !solicitudes.existsByClinicaIdAndRequerimientoIdAndTipoAndEstadoIn(
                clinica, numero, Tipo.DEVOLUCION, List.of(Estado.PENDIENTE, Estado.APROBADA));
        return new Recibido(numero, solicitante, r.getUsernameEnvio(), r.getPersonaRecibe(), r.getFechaEnvio(), r.getDestino(), puedeRetornar, r.getItems().stream().map(i -> {
            long total = usado.getOrDefault(i.getMedicamentoPadreId(), 0L);
            long dev = devuelto.getOrDefault(i.getMedicamentoPadreId(), 0L);
            return new Articulo(i.getMedicamentoPadreId(), i.getMedicamentoNombre(), i.getMedicamentoPresentacion(),
                    i.getCantidad(), dev, total - dev, Math.max(0, i.getCantidad() - total));
        }).toList());
    }

    public List<Detalle> devoluciones(Usuario u, String scope, Long numero) {
        recibido(u, scope, numero, false);
        return solicitudes.findByClinicaIdAndRequerimientoIdAndTipoAndEstadoOrderByFechaResolucionDescIdDesc(
                u.getClinica().getId(), numero, Tipo.DEVOLUCION, Estado.APROBADA).stream().map(s -> dto(s, true)).toList();
    }

    private Map<Long, Long> comprometido(Long clinica, Long numero, Long excluir) {
        Map<Long, Long> result = new HashMap<>();
        solicitudes.comprometido(clinica, numero, excluir).forEach(s -> result.put(s.getMedicamentoId(), s.getCantidad()));
        return result;
    }

    private void validarSaldo(InventarioRequerimiento r, Map<Long, Integer> lineas, Long excluir) {
        Map<Long, Integer> recibidas = new HashMap<>();
        r.getItems().forEach(i -> recibidas.put(i.getMedicamentoPadreId(), i.getCantidad()));
        var usado = comprometido(r.getClinica().getId(), r.getId(), excluir);
        lineas.forEach((id, cantidad) -> {
            if (!recibidas.containsKey(id) || cantidad > (long)recibidas.get(id) - usado.getOrDefault(id, 0L))
                throw new IllegalArgumentException("La devolución supera el saldo retornable. Actualiza el detalle del requerimiento.");
        });
    }

    @Transactional
    public Long crear(Usuario u, String scope, Long numero, String persona, List<Long> ids, List<Integer> cantidades, String key) {
        return crear(u, scope, numero, persona, ids, cantidades, key, null);
    }

    @Transactional
    public Long crear(Usuario u, String scope, Long numero, String persona, List<Long> ids, List<Integer> cantidades, String key, Tipo tipoSolicitado) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        if (destino == null) throw new IllegalArgumentException("Selecciona un inventario solicitante.");
        var lineas = lineas(ids, cantidades, false);
        String llave;
        try { llave = UUID.fromString(key).toString(); }
        catch (RuntimeException ex) { throw new IllegalArgumentException("Identificador de envío inválido. Abre el formulario nuevamente."); }
        Tipo tipo = tipoSolicitado == null ? (numero == null ? Tipo.NUEVO_REQUERIMIENTO : Tipo.DEVOLUCION) : tipoSolicitado;
        if (numero != null && tipo != Tipo.DEVOLUCION)
            throw new IllegalArgumentException("El requerimiento asociado solo corresponde a una devolución.");
        var previa = solicitudes.findByIdempotencyKey(llave);
        if (previa.isPresent()) {
            var s = previa.get();
            if (!Objects.equals(s.getClinicaId(), clinica) || s.getDestino() != destino || s.getTipo() != tipo
                    || !Objects.equals(s.getSolicitante(), u.getUsername())
                    || (tipo == Tipo.DEVOLUCION && !Objects.equals(s.getRequerimientoId(), numero)))
                throw new AccessDeniedException("Identificador de otro envío.");
            Map<Long, Integer> originales = new TreeMap<>();
            s.getItems().forEach(i -> originales.put(i.getMedicamentoId(), i.getCantidadSolicitada()));
            if (!originales.equals(lineas)) throw new IllegalArgumentException("Este envío ya existe con otras cantidades.");
            return s.getId();
        }
        InventarioRequerimiento r = numero == null ? null : recibido(u, scope, numero, true);
        if (r != null) {
            if (solicitudes.existsByClinicaIdAndRequerimientoIdAndTipoAndEstadoIn(
                    clinica, numero, Tipo.DEVOLUCION, List.of(Estado.PENDIENTE, Estado.APROBADA)))
                throw new IllegalArgumentException("Este requerimiento ya tiene una devolución pendiente o aprobada.");
            validarSaldo(r, lineas, null); persona = r.getPersonaRecibe();
        }
        if (persona == null || persona.isBlank() || persona.trim().length() > 180)
            throw new IllegalArgumentException("Indica la persona encargada (máximo 180 caracteres).");
        if (tipo == Tipo.DEVOLUCION) {
            // Match approval's lock order: all parents sorted by ID, then child stock.
            for (Long id : lineas.keySet()) medicamentos.findForUpdateByIdAndClinicaId(id, clinica)
                    .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
            for (var e : lineas.entrySet())
                movimientos.validarDevolucionDesdeDestino(clinica, e.getKey(), e.getValue(), destino);
        }
        var s = new InventarioSolicitud();
        s.setClinicaId(clinica); s.setDestino(destino); s.setTipo(tipo); s.setEstado(Estado.PENDIENTE);
        s.setSolicitante(u.getUsername()); s.setPersonaRecibe(persona.trim()); s.setFecha(LocalDateTime.now());
        s.setIdempotencyKey(llave); s.setRequerimientoId(numero);
        for (var e : lineas.entrySet()) {
            var m = medicamentos.findByIdAndClinica_Id(e.getKey(), clinica)
                    .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
            if (m.getTipoFarmacia() != TipoFarmacia.INTERNA || (r == null && !m.isActivo()))
                throw new IllegalArgumentException("Medicamento no disponible en Farmacia General.");
            if (tipo == Tipo.NUEVO_REQUERIMIENTO) {
                int disponible = m.getStockActual() == null ? 0 : m.getStockActual();
                if (e.getValue() > disponible)
                    throw new IllegalArgumentException("Stock insuficiente en Farmacia General para '"
                            + m.getNombre() + "'. Solicitado: " + e.getValue()
                            + ", disponible: " + disponible + ".");
            }
            var i = new InventarioSolicitudItem();
            i.setMedicamentoId(m.getId()); i.setNombre(m.getNombre()); i.setPresentacion(m.getPresentacion());
            i.setCantidadSolicitada(e.getValue()); s.agregar(i);
        }
        return solicitudes.saveAndFlush(s).getId();
    }

    // The same order is used by edits, return creation, approval and rejection: requirement -> request -> stock.
    private InventarioSolicitud bloquearResolucion(Usuario u, Long id) {
        Long clinica = InventarioSolicitudAccess.validar(u, null);
        var snapshot = solicitudes.referencia(id, clinica).orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
        if (snapshot.getTipo() == Tipo.DEVOLUCION && snapshot.getRequerimientoId() != null)
            recibido(u, "general", snapshot.getRequerimientoId(), true);
        return solicitudes.bloquear(id, clinica).orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
    }

    @Transactional
    public void aprobar(Usuario u, Long id, List<Long> ids, List<Integer> cantidades) {
        var s = bloquearResolucion(u, id);
        if (s.getEstado() != Estado.PENDIENTE) throw new IllegalArgumentException("La solicitud ya fue respondida.");
        var lineas = lineas(ids, cantidades, true);
        Set<Long> originales = new HashSet<>();
        s.getItems().forEach(i -> originales.add(i.getMedicamentoId()));
        if (!originales.containsAll(lineas.keySet())) throw new IllegalArgumentException("No puedes agregar medicamentos ajenos a la solicitud.");
        if (s.getTipo() == Tipo.NUEVO_REQUERIMIENTO) {
            var r = envios.crear(s.getClinicaId(), s.getDestino(), s.getPersonaRecibe(),
                    new ArrayList<>(lineas.keySet()), new ArrayList<>(lineas.values()),
                    UUID.nameUUIDFromBytes(("solicitud:" + s.getId()).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(), u);
            s.setRequerimientoId(r.getId());
        } else {
            if (s.getRequerimientoId() != null) {
                var r = recibido(u, "general", s.getRequerimientoId(), true);
                if (solicitudes.existsByClinicaIdAndRequerimientoIdAndTipoAndEstadoIn(
                        s.getClinicaId(), r.getId(), Tipo.DEVOLUCION, List.of(Estado.APROBADA)))
                    throw new IllegalArgumentException("Este requerimiento ya tiene una devolución aprobada. Solo puedes rechazar esta solicitud.");
                validarSaldo(r, lineas, s.getId());
            }
            for (var e : lineas.entrySet()) {
                var m = medicamentos.findForUpdateByIdAndClinicaId(e.getKey(), s.getClinicaId())
                        .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
                if (m.getTipoFarmacia() != TipoFarmacia.INTERNA) throw new IllegalArgumentException("Medicamento fuera de Farmacia General.");
                if ((long)(m.getStockActual() == null ? 0 : m.getStockActual()) + e.getValue() > Integer.MAX_VALUE)
                    throw new IllegalArgumentException("Cantidad fuera del límite de inventario.");
            }
            for (var e : lineas.entrySet()) movimientos.validarDevolucionDesdeDestino(s.getClinicaId(), e.getKey(), e.getValue(), s.getDestino());
            for (var e : lineas.entrySet()) movimientos.devolverHaciaInternaSinHistorial(s.getClinicaId(), e.getKey(), e.getValue(), s.getDestino());
        }
        s.getItems().forEach(i -> i.setCantidadAprobada(lineas.getOrDefault(i.getMedicamentoId(), 0)));
        s.setEstado(Estado.APROBADA); s.setAprobador(u.getUsername()); s.setFechaResolucion(LocalDateTime.now());
    }

    @Transactional
    public void rechazar(Usuario u, Long id, String motivo) {
        var s = bloquearResolucion(u, id);
        if (s.getEstado() != Estado.PENDIENTE) throw new IllegalArgumentException("La solicitud ya fue respondida.");
        String motivoOpcional = motivo == null ? "" : motivo.trim();
        if (motivoOpcional.length() > 500)
            throw new IllegalArgumentException("El motivo no puede superar 500 caracteres.");
        s.setEstado(Estado.RECHAZADA); s.setMotivo(motivoOpcional); s.setAprobador(u.getUsername());
        s.setFechaResolucion(LocalDateTime.now());
    }

    @Transactional
    public void ocultar(Usuario u, String scope, Long id) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        if (destino == null) throw new AccessDeniedException("Solo el inventario hijo puede ocultar un rechazo.");
        var s = solicitudes.bloquear(id, clinica)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada."));
        if (s.getDestino() != destino) throw new AccessDeniedException("Solicitud de otro inventario.");
        if (s.getEstado() != Estado.RECHAZADA) throw new IllegalArgumentException("Solo puedes eliminar del historial solicitudes rechazadas.");
        s.setOcultaEnHijo(true);
    }

    private Map<Long, Integer> lineas(List<Long> ids, List<Integer> cantidades, boolean permitirCero) {
        if (ids == null || cantidades == null || ids.size() != cantidades.size() || ids.size() > 200)
            throw new IllegalArgumentException("Las líneas están incompletas o superan el máximo de 200.");
        Map<Long, Integer> result = new TreeMap<>();
        long total = 0;
        for (int i = 0; i < ids.size(); i++) {
            var n = cantidades.get(i);
            if (ids.get(i) == null || n == null || n < 0 || (!permitirCero && n == 0) || result.containsKey(ids.get(i)))
                throw new IllegalArgumentException("Revisa las cantidades y los medicamentos duplicados.");
            result.put(ids.get(i), n); total += n;
        }
        result.values().removeIf(n -> n == 0);
        if (result.isEmpty() || total > Integer.MAX_VALUE) throw new IllegalArgumentException("Indica al menos una cantidad positiva dentro del límite permitido.");
        return result;
    }
}
