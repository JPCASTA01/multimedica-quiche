package com.medident.medident.controllers;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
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
import java.util.List;

@ControllerAdvice
public class GlobalUserModelAdvice {

    private final UsuarioRepository usuarioRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository calProcedimientoRepository;

    public GlobalUserModelAdvice(UsuarioRepository usuarioRepository,
                                 MedicamentoRepository medicamentoRepository,
                                 InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                 InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
                                 CitaRepository citaRepository,
                                 CalProcedimientoRepository calProcedimientoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.citaRepository = citaRepository;
        this.calProcedimientoRepository = calProcedimientoRepository;
    }

    @ModelAttribute("currentUser")
    public Usuario currentUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) return null;
        return usuarioRepository.findByUsername(authentication.getName()).orElse(null);
    }

    @ModelAttribute("usuarioNombreTopbar")
    public String usuarioNombreTopbar(Authentication authentication) {
        Usuario usuario = currentUser(authentication);

        if (usuario != null && StringUtils.hasText(usuario.getNombreCompleto())) {
            return usuario.getNombreCompleto().trim();
        }

        if (authentication != null && StringUtils.hasText(authentication.getName())) {
            return authentication.getName().trim();
        }

        return "Usuario";
    }

    @ModelAttribute("consultasHoyCount")
    public int consultasHoyCount(Authentication authentication) {
        Usuario usuario = currentUser(authentication);
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            return 0;
        }

        Long clinicaId = usuario.getClinica().getId();
        Range rango = dayRange(LocalDate.now());

        List<Cita> citas = citaRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId,
                rango.start(),
                rango.endInclusive()
        );

        return citas != null ? citas.size() : 0;
    }

    @ModelAttribute("cirugiasHoyCount")
    public int cirugiasHoyCount(Authentication authentication) {
        Usuario usuario = currentUser(authentication);
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            return 0;
        }

        Long clinicaId = usuario.getClinica().getId();
        Range rango = dayRange(LocalDate.now());

        List<CalProcedimiento> procedimientos =
                calProcedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                        clinicaId,
                        rango.start(),
                        rango.endInclusive()
                );

        return procedimientos != null ? procedimientos.size() : 0;
    }

    @ModelAttribute("agendaHoyCount")
    public int agendaHoyCount(Authentication authentication) {
        return consultasHoyCount(authentication) + cirugiasHoyCount(authentication);
    }

    private Range dayRange(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime endInclusive = date.atTime(LocalTime.MAX);
        return new Range(start, endInclusive);
    }

    private record Range(LocalDateTime start, LocalDateTime endInclusive) {
    }

    @ModelAttribute("alertasStock")
    public List<AlertaStockItemVm> alertasStock(Authentication authentication) {
        Usuario usuario = currentUser(authentication);
        if (usuario == null) {
            return List.of();
        }

        List<AlertaStockItemVm> items = new ArrayList<>();

        // Farmacia Interna + Público
        if (usuario.getClinica() != null && usuario.getClinica().getId() != null) {
            Long clinicaId = usuario.getClinica().getId();

            for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.INTERNA)) {
                items.add(AlertaStockItemVm.fromMedicamento(m, "Farmacia Interna"));
            }

            for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.PUBLICO)) {
                items.add(AlertaStockItemVm.fromMedicamento(m, "Farmacia al Público"));
            }
        }

        // Enfermería
        for (InventarioEnfermeriaItem ie : inventarioEnfermeriaItemRepository.findAllConMedicamento()) {
            Medicamento m = ie.getMedicamento();
            if (m == null) {
                continue;
            }

            int stockEnfermeria = ie.getStockEnfermeria() != null ? ie.getStockEnfermeria() : 0;
            int stockMinimo = m.getStockMinimo() != null ? m.getStockMinimo() : 0;

            if (stockMinimo > 0 && stockEnfermeria <= stockMinimo) {
                items.add(AlertaStockItemVm.fromEnfermeria(ie));
            }
        }

        // Sala de Operaciones
        for (InventarioSalaOperaciones so : inventarioSalaOperacionesRepository.findAlertasStockActivas()) {
            items.add(AlertaStockItemVm.fromSalaOperaciones(so));
        }

        items.sort(Comparator
                .comparingInt(AlertaStockItemVm::getStockActual)
                .thenComparing(AlertaStockItemVm::getNombre, String.CASE_INSENSITIVE_ORDER));

        return items;
    }

    @ModelAttribute("alertasStockCount")
    public int alertasStockCount(Authentication authentication) {
        return alertasStock(authentication).size();
    }

    public static class AlertaStockItemVm {
        private Long itemId;
        private String nombre;
        private String presentacion;
        private String tipoOrigen;
        private String tipoLabel;
        private Integer stockActual;
        private Integer stockMinimo;
        private String editarUrl;
        private String descartarUrl;

        public static AlertaStockItemVm fromMedicamento(Medicamento m, String tipoLabel) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            vm.itemId = m.getId();
            vm.nombre = m.getNombre();
            vm.presentacion = m.getPresentacion();
            vm.tipoOrigen = m.getTipoFarmacia() != null ? m.getTipoFarmacia().name() : "MEDICAMENTO";
            vm.tipoLabel = tipoLabel;
            vm.stockActual = m.getStockActual() != null ? m.getStockActual() : 0;
            vm.stockMinimo = m.getStockMinimo() != null ? m.getStockMinimo() : 0;
            vm.editarUrl = "/medicamentos/" + m.getId() + "/editar?tipoFarmacia=" + m.getTipoFarmacia().name();
            vm.descartarUrl = "/medicamentos/alertas/" + m.getId() + "/descartar";
            return vm;
        }

        public static AlertaStockItemVm fromEnfermeria(InventarioEnfermeriaItem ie) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            Medicamento m = ie.getMedicamento();

            vm.itemId = ie.getId();
            vm.nombre = m != null ? m.getNombre() : "Item de enfermería";
            vm.presentacion = m != null ? m.getPresentacion() : null;
            vm.tipoOrigen = "ENFERMERIA";
            vm.tipoLabel = "Enfermería";
            vm.stockActual = ie.getStockEnfermeria() != null ? ie.getStockEnfermeria() : 0;
            vm.stockMinimo = (m != null && m.getStockMinimo() != null) ? m.getStockMinimo() : 0;
            vm.editarUrl = "/medicamentos/enfermeria";
            vm.descartarUrl = null;
            return vm;
        }

        public static AlertaStockItemVm fromSalaOperaciones(InventarioSalaOperaciones so) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            vm.itemId = so.getId();
            vm.nombre = so.getNombre();
            vm.presentacion = so.getPresentacion();
            vm.tipoOrigen = "SALA_OPERACIONES";
            vm.tipoLabel = "Sala de Operaciones";
            vm.stockActual = so.getStockActual() != null ? so.getStockActual() : 0;
            vm.stockMinimo = so.getStockMinimo() != null ? so.getStockMinimo() : 0;
            vm.editarUrl = "/inventario/sala-operaciones/editar/" + so.getId();
            vm.descartarUrl = null;
            return vm;
        }

        public Long getItemId() {
            return itemId;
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
            return stockActual;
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