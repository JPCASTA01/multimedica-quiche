package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.InventarioFisicoHijoItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ControllerAdvice
public class GlobalUserModelAdvice {

    private static final String REQ_CURRENT_USER = "__globalAdviceCurrentUser";
    private static final String REQ_CONSULTAS = "__globalAdviceConsultasHoy";
    private static final String REQ_CIRUGIAS = "__globalAdviceCirugiasHoy";
    private static final String REQ_ALERTAS_STOCK = "__globalAdviceAlertasStock";

    private final UsuarioRepository usuarioRepository;
    private final com.medident.medident.repositories.InventarioSolicitudRepository solicitudesRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final InventarioFisicoHijoItemRepository inventarioFisicoHijoItemRepository;
    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository calProcedimientoRepository;
    private final AlertaStockDescartadaRepository alertaStockDescartadaRepository;

    public GlobalUserModelAdvice(UsuarioRepository usuarioRepository,
                                 MedicamentoRepository medicamentoRepository,
                                 InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                 InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
                                 InventarioFisicoHijoItemRepository inventarioFisicoHijoItemRepository,
                                 CitaRepository citaRepository,
                                 CalProcedimientoRepository calProcedimientoRepository,
                                 AlertaStockDescartadaRepository alertaStockDescartadaRepository,
                                 com.medident.medident.repositories.InventarioSolicitudRepository solicitudesRepository) {
        this.usuarioRepository = usuarioRepository;
        this.solicitudesRepository = solicitudesRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.inventarioFisicoHijoItemRepository = inventarioFisicoHijoItemRepository;
        this.citaRepository = citaRepository;
        this.calProcedimientoRepository = calProcedimientoRepository;
        this.alertaStockDescartadaRepository = alertaStockDescartadaRepository;
    }

    @ModelAttribute("currentUser")
    public Usuario currentUser(Authentication authentication, HttpServletRequest request) {
        return resolveCurrentUser(authentication, request);
    }

    @ModelAttribute("solicitudesInventarioCount")
    public long solicitudesInventarioCount(Authentication authentication, HttpServletRequest request) {
        Usuario u = resolveCurrentUser(authentication, request);
        if (u == null || u.getClinica() == null || u.getClinica().getId() == null ||
                (!u.esAdmin() && !u.tieneModulo(ModuloSistema.INV_FARMACIA_INTERNA))) return 0;
        // Existing topbar lifecycle: one scalar query per rendered page, no new polling loop.
        return solicitudesRepository.countByClinicaIdAndEstado(u.getClinica().getId(),
                com.medident.medident.model.InventarioSolicitud.Estado.PENDIENTE);
    }

    @ModelAttribute("usuarioNombreTopbar")
    public String usuarioNombreTopbar(Authentication authentication, HttpServletRequest request) {
        Usuario usuario = resolveCurrentUser(authentication, request);

        if (usuario != null && StringUtils.hasText(usuario.getNombreCompleto())) {
            return usuario.getNombreCompleto().trim();
        }

        if (authentication != null && StringUtils.hasText(authentication.getName())) {
            return authentication.getName().trim();
        }

        return "Usuario";
    }

    @ModelAttribute("consultasHoyCount")
    public int consultasHoyCount(Authentication authentication, HttpServletRequest request) {
        if (request.getAttribute(REQ_CONSULTAS) instanceof Integer cached) {
            return cached;
        }
        Usuario usuario = resolveCurrentUser(authentication, request);
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            return 0;
        }

        Long clinicaId = usuario.getClinica().getId();
        Range rango = dayRange(LocalDate.now());

        long total = citaRepository.countByClinica_IdAndFechaHoraBetween(
                clinicaId,
                rango.start(),
                rango.endInclusive()
        );
        int count = Math.toIntExact(total);
        request.setAttribute(REQ_CONSULTAS, count);
        return count;
    }

    @ModelAttribute("cirugiasHoyCount")
    public int cirugiasHoyCount(Authentication authentication, HttpServletRequest request) {
        if (request.getAttribute(REQ_CIRUGIAS) instanceof Integer cached) {
            return cached;
        }
        Usuario usuario = resolveCurrentUser(authentication, request);
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            return 0;
        }

        Long clinicaId = usuario.getClinica().getId();
        Range rango = dayRange(LocalDate.now());

        long total = calProcedimientoRepository.countByClinica_IdAndFechaHoraBetween(
                        clinicaId,
                        rango.start(),
                        rango.endInclusive()
                );
        int count = Math.toIntExact(total);
        request.setAttribute(REQ_CIRUGIAS, count);
        return count;
    }

    @ModelAttribute("agendaHoyCount")
    public int agendaHoyCount(Authentication authentication, HttpServletRequest request) {
        return consultasHoyCount(authentication, request) + cirugiasHoyCount(authentication, request);
    }

    private Range dayRange(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime endInclusive = date.atTime(LocalTime.MAX);
        return new Range(start, endInclusive);
    }

    private record Range(LocalDateTime start, LocalDateTime endInclusive) {
    }

    @ModelAttribute("alertasStock")
    public List<AlertaStockItemVm> alertasStock(Authentication authentication, HttpServletRequest request) {
        return esPanelAlertas(request) ? resolveAlertasStock(authentication, request) : List.of();
    }

    @ModelAttribute("alertasStockCount")
    public int alertasStockCount(Authentication authentication, HttpServletRequest request) {
        return esPanelAlertas(request) ? resolveAlertasStock(authentication, request).size()
                : (hayAlertas(authentication, request) ? 1 : 0);
    }

    @ModelAttribute("alertasStockAccionesMasivas")
    public List<AlertaStockBulkActionVm> alertasStockAccionesMasivas(Authentication authentication,
                                                                     HttpServletRequest request) {
        if (!esPanelAlertas(request)) return List.of();
        List<AlertaStockItemVm> visibles = resolveAlertasStock(authentication, request);
        if (visibles.isEmpty()) {
            return List.of();
        }

        List<AlertaStockBulkActionVm> acciones = new ArrayList<>();
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA,
                "Farmacia General",
                "/medicamentos/alertas/FARMACIA_INTERNA/descartar-todas"
        );
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO,
                "Farmacia al Público",
                "/medicamentos/alertas/FARMACIA_PUBLICO/descartar-todas"
        );
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.ENFERMERIA,
                "Enfermería",
                "/inventario/enfermeria/alertas/descartar-todas"
        );
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES,
                "Sala de Operaciones",
                "/inventario/sala-operaciones/alertas/descartar-todas"
        );
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.USO_PACIENTE_INTERNO,
                "Uso de Paciente Interno",
                "/inventario/uso-paciente-interno/alertas/descartar-todas"
        );
        agregarAccionMasiva(
                acciones,
                visibles,
                AlertaStockDescartada.InventarioOrigen.CARRITO_ROJO,
                "Carrito Rojo",
                "/inventario/carrito-rojo/alertas/descartar-todas"
        );

        return acciones;
    }

    private boolean esPanelAlertas(HttpServletRequest request) {
        return request.getRequestURI().equals(request.getContextPath() + "/stock-alertas/panel");
    }

    private boolean hayAlertas(Authentication authentication, HttpServletRequest request) {
        Usuario usuario = resolveCurrentUser(authentication, request);
        if (usuario == null || usuario.getClinica() == null) return false;
        Long clinicaId = usuario.getClinica().getId();
        if (clinicaId == null) return false;
        var limite = org.springframework.data.domain.PageRequest.of(0, 1);
        if (!medicamentoRepository.buscarPrimeraAlertaVisible(clinicaId, TipoFarmacia.INTERNA, AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA, limite).isEmpty()) return true;
        if (!medicamentoRepository.buscarPrimeraAlertaVisible(clinicaId, TipoFarmacia.PUBLICO, AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO, limite).isEmpty()) return true;
        for (TipoInventarioFisicoHijo tipo : TipoInventarioFisicoHijo.values()) {
            if (puedeVerInventarioFisicoHijo(usuario, tipo) && !inventarioFisicoHijoItemRepository.buscarPrimeraAlertaVisible(
                    clinicaId, tipo, AlertaStockDescartada.InventarioOrigen.valueOf(tipo.name()), limite).isEmpty()) return true;
        }
        if (!inventarioEnfermeriaItemRepository.buscarPrimeraAlertaVisible(clinicaId, AlertaStockDescartada.InventarioOrigen.ENFERMERIA, limite).isEmpty()) return true;
        return !inventarioSalaOperacionesRepository.buscarPrimeraAlertaVisible(clinicaId, AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES, limite).isEmpty();
    }

    private Usuario resolveCurrentUser(Authentication authentication, HttpServletRequest request) {
        // The request dialogs do not render a topbar: avoid loading its counts/stock alerts for their JSON calls.
        if (request.getRequestURI().startsWith(request.getContextPath() + "/solicitudes-inventario/")
                && request.getHeader("Accept") != null && request.getHeader("Accept").contains("application/json")) {
            return null;
        }
        Object cached = request.getAttribute(REQ_CURRENT_USER);
        if (cached instanceof Usuario usuario) {
            return usuario;
        }

        if (authentication == null || authentication.getName() == null) {
            return null;
        }

        Usuario usuario = usuarioRepository.findByUsername(authentication.getName()).orElse(null);
        if (usuario != null) {
            request.setAttribute(REQ_CURRENT_USER, usuario);
        }
        return usuario;
    }

    @SuppressWarnings("unchecked")
    private List<AlertaStockItemVm> resolveAlertasStock(Authentication authentication, HttpServletRequest request) {
        Object cached = request.getAttribute(REQ_ALERTAS_STOCK);
        if (cached instanceof List<?>) {
            return (List<AlertaStockItemVm>) cached;
        }

        Usuario usuario = resolveCurrentUser(authentication, request);
        if (usuario == null) {
            return List.of();
        }

        List<AlertaStockItemVm> items = construirAlertasBase(usuario);
        if (items.isEmpty()) {
            request.setAttribute(REQ_ALERTAS_STOCK, List.of());
            return List.of();
        }

        Set<String> alertasDescartadas = obtenerAlertasDescartadas(items);

        List<AlertaStockItemVm> visibles = items.stream()
                .filter(item -> item.getAlertaKey() != null)
                .filter(item -> !alertasDescartadas.contains(item.getAlertaKey()))
                .sorted(Comparator
                        .comparingInt(AlertaStockItemVm::getStockActual)
                        .thenComparing(AlertaStockItemVm::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        request.setAttribute(REQ_ALERTAS_STOCK, visibles);
        return visibles;
    }

    private List<AlertaStockItemVm> construirAlertasBase(Usuario usuario) {
        List<AlertaStockItemVm> items = new ArrayList<>();

        if (usuario.getClinica() != null && usuario.getClinica().getId() != null) {
            Long clinicaId = usuario.getClinica().getId();

            for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.INTERNA)) {
                items.add(AlertaStockItemVm.fromMedicamento(
                        m,
                        "Farmacia General",
                        AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
                ));
            }

            for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.PUBLICO)) {
                items.add(AlertaStockItemVm.fromMedicamento(
                        m,
                        "Farmacia al Público",
                        AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO
                ));
            }

            for (TipoInventarioFisicoHijo tipo : TipoInventarioFisicoHijo.values()) {
                if (!puedeVerInventarioFisicoHijo(usuario, tipo)) {
                    continue;
                }
                for (InventarioFisicoHijoItem item : inventarioFisicoHijoItemRepository.findAlertasActivas(clinicaId, tipo)) {
                    items.add(AlertaStockItemVm.fromInventarioFisicoHijo(item));
                }
            }
        }

        if (usuario.getClinica() != null && usuario.getClinica().getId() != null) {
            Long clinicaId = usuario.getClinica().getId();
            for (InventarioEnfermeriaItem ie : inventarioEnfermeriaItemRepository.findAlertasStock(clinicaId)) {
                items.add(AlertaStockItemVm.fromEnfermeria(ie));
            }

            for (InventarioSalaOperaciones so : inventarioSalaOperacionesRepository.findAlertasStockActivas(clinicaId)) {
                items.add(AlertaStockItemVm.fromSalaOperaciones(so));
            }
        }

        return items;
    }

    private boolean puedeVerInventarioFisicoHijo(Usuario usuario, TipoInventarioFisicoHijo tipo) {
        if (usuario == null || tipo == null) return false;
        if (usuario.esAdmin()) return true;
        ModuloSistema modulo = tipo == TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                ? ModuloSistema.INV_USO_PACIENTE_INTERNO
                : ModuloSistema.INV_CARRITO_ROJO;
        return usuario.tieneModulo(modulo);
    }

    private void agregarAccionMasiva(List<AlertaStockBulkActionVm> acciones,
                                     List<AlertaStockItemVm> visibles,
                                     AlertaStockDescartada.InventarioOrigen origen,
                                     String label,
                                     String actionUrl) {

        long total = visibles.stream()
                .filter(item -> item.getInventarioOrigen() == origen)
                .count();

        if (total <= 0) {
            return;
        }

        acciones.add(new AlertaStockBulkActionVm(origen, label, actionUrl, (int) total));
    }

    private Set<String> obtenerAlertasDescartadas(List<AlertaStockItemVm> items) {
        Set<String> keys = new HashSet<>();

        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
        ));
        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO
        ));
        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.ENFERMERIA
        ));
        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES
        ));
        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.USO_PACIENTE_INTERNO
        ));
        keys.addAll(obtenerKeysDescartadasPorOrigen(
                items,
                AlertaStockDescartada.InventarioOrigen.CARRITO_ROJO
        ));

        return keys;
    }

    private List<String> obtenerKeysDescartadasPorOrigen(List<AlertaStockItemVm> items,
                                                        AlertaStockDescartada.InventarioOrigen origen) {
        List<Long> referencias = items.stream()
                .filter(item -> item.getInventarioOrigen() == origen)
                .map(AlertaStockItemVm::getReferenciaId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        if (referencias.isEmpty()) {
            return List.of();
        }

        return alertaStockDescartadaRepository.buscarClavesDescartadas(origen, referencias);
    }

    public static class AlertaStockBulkActionVm {
        private final AlertaStockDescartada.InventarioOrigen inventarioOrigen;
        private final String label;
        private final String actionUrl;
        private final int total;

        public AlertaStockBulkActionVm(AlertaStockDescartada.InventarioOrigen inventarioOrigen,
                                       String label,
                                       String actionUrl,
                                       int total) {
            this.inventarioOrigen = inventarioOrigen;
            this.label = label;
            this.actionUrl = actionUrl;
            this.total = total;
        }

        public AlertaStockDescartada.InventarioOrigen getInventarioOrigen() {
            return inventarioOrigen;
        }

        public String getLabel() {
            return label;
        }

        public String getActionUrl() {
            return actionUrl;
        }

        public int getTotal() {
            return total;
        }
    }

    public static class AlertaStockItemVm {
        private Long itemId;
        private Long referenciaId;
        private String alertaKey;
        private AlertaStockDescartada.InventarioOrigen inventarioOrigen;
        private String nombre;
        private String presentacion;
        private String tipoOrigen;
        private String tipoLabel;
        private Integer stockActual;
        private Integer stockMinimo;
        private String editarUrl;
        private String descartarUrl;

        public static AlertaStockItemVm fromMedicamento(Medicamento m,
                                                        String tipoLabel,
                                                        AlertaStockDescartada.InventarioOrigen inventarioOrigen) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            vm.itemId = m.getId();
            vm.referenciaId = m.getId();
            vm.inventarioOrigen = inventarioOrigen;
            vm.alertaKey = AlertaStockDescartada.buildAlertaKey(inventarioOrigen, m.getId());
            vm.nombre = m.getNombre();
            vm.presentacion = m.getPresentacion();
            vm.tipoOrigen = m.getTipoFarmacia() != null ? m.getTipoFarmacia().name() : "MEDICAMENTO";
            vm.tipoLabel = tipoLabel;
            vm.stockActual = m.getStockActual() != null ? m.getStockActual() : 0;
            vm.stockMinimo = m.getStockMinimo() != null ? m.getStockMinimo() : 0;
            vm.editarUrl = "/medicamentos/" + m.getId() + "/editar?tipoFarmacia=" + m.getTipoFarmacia().name();
            vm.descartarUrl = "/medicamentos/alertas/" + inventarioOrigen.name() + "/" + m.getId() + "/descartar";
            return vm;
        }

        public static AlertaStockItemVm fromEnfermeria(InventarioEnfermeriaItem ie) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            Medicamento m = ie.getMedicamento();

            vm.itemId = ie.getId();
            vm.referenciaId = m != null ? m.getId() : null;
            vm.inventarioOrigen = AlertaStockDescartada.InventarioOrigen.ENFERMERIA;
            vm.alertaKey = (m != null)
                    ? AlertaStockDescartada.buildAlertaKey(AlertaStockDescartada.InventarioOrigen.ENFERMERIA, m.getId())
                    : null;
            vm.nombre = m != null ? m.getNombre() : "Item de enfermería";
            vm.presentacion = m != null ? m.getPresentacion() : null;
            vm.tipoOrigen = "ENFERMERIA";
            vm.tipoLabel = "Enfermería";
            vm.stockActual = ie.getStockEnfermeria() != null ? ie.getStockEnfermeria() : 0;
            vm.stockMinimo = (m != null && m.getStockMinimo() != null) ? m.getStockMinimo() : 0;
            vm.editarUrl = "/medicamentos/enfermeria";
            vm.descartarUrl = (vm.referenciaId != null)
                    ? "/inventario/enfermeria/alertas/" + vm.referenciaId + "/descartar"
                    : null;
            return vm;
        }

        public static AlertaStockItemVm fromSalaOperaciones(InventarioSalaOperaciones so) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            vm.itemId = so.getId();
            vm.referenciaId = so.getId();
            vm.inventarioOrigen = AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES;
            vm.alertaKey = AlertaStockDescartada.buildAlertaKey(AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES, so.getId());
            vm.nombre = so.getNombre();
            vm.presentacion = so.getPresentacion();
            vm.tipoOrigen = "SALA_OPERACIONES";
            vm.tipoLabel = "Sala de Operaciones";
            vm.stockActual = so.getStockActual() != null ? so.getStockActual() : 0;
            vm.stockMinimo = so.getStockMinimo() != null ? so.getStockMinimo() : 0;
            vm.editarUrl = "/inventario/sala-operaciones/editar/" + so.getId();
            vm.descartarUrl = "/inventario/sala-operaciones/alertas/" + so.getId() + "/descartar";
            return vm;
        }

        public static AlertaStockItemVm fromInventarioFisicoHijo(InventarioFisicoHijoItem item) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            TipoInventarioFisicoHijo tipo = item.getTipo();
            AlertaStockDescartada.InventarioOrigen origen = tipo == TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                    ? AlertaStockDescartada.InventarioOrigen.USO_PACIENTE_INTERNO
                    : AlertaStockDescartada.InventarioOrigen.CARRITO_ROJO;
            Medicamento padre = item.getParentMedicamento();
            vm.itemId = item.getId();
            vm.referenciaId = item.getId();
            vm.inventarioOrigen = origen;
            vm.alertaKey = AlertaStockDescartada.buildAlertaKey(origen, item.getId());
            vm.nombre = padre != null ? padre.getNombre() : tipo.getLabel();
            vm.presentacion = padre != null ? padre.getPresentacion() : null;
            vm.tipoOrigen = tipo.name();
            vm.tipoLabel = tipo.getLabel();
            vm.stockActual = item.getStockActual() != null ? item.getStockActual() : 0;
            vm.stockMinimo = item.getStockMinimo() != null ? item.getStockMinimo() : 0;
            vm.editarUrl = "/inventario/" + tipo.getSlug();
            vm.descartarUrl = "/inventario/" + tipo.getSlug() + "/alertas/" + item.getId() + "/descartar";
            return vm;
        }

        public Long getItemId() {
            return itemId;
        }

        public Long getReferenciaId() {
            return referenciaId;
        }

        public String getAlertaKey() {
            return alertaKey;
        }

        public AlertaStockDescartada.InventarioOrigen getInventarioOrigen() {
            return inventarioOrigen;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public String getTipoOrigen() {
            return tipoOrigen;
        }

        public String getTipoLabel() {
            return tipoLabel;
        }

        public Integer getStockActual() {
            return stockActual != null ? stockActual : 0;
        }

        public Integer getStockMinimo() {
            return stockMinimo;
        }

        public String getEditarUrl() {
            return editarUrl;
        }

        public String getDescartarUrl() {
            return descartarUrl;
        }

        public boolean isDescartable() {
            return descartarUrl != null && !descartarUrl.isBlank();
        }
    }
}
