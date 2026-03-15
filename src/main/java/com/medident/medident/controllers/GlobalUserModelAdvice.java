package com.medident.medident.controllers;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@ControllerAdvice
public class GlobalUserModelAdvice {

    private final UsuarioRepository usuarioRepository;
    private final MedicamentoRepository medicamentoRepository;

    public GlobalUserModelAdvice(UsuarioRepository usuarioRepository,
                                 MedicamentoRepository medicamentoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.medicamentoRepository = medicamentoRepository;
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

    @ModelAttribute("alertasStock")
    public List<AlertaStockItemVm> alertasStock(Authentication authentication) {
        Usuario usuario = currentUser(authentication);
        if (usuario == null || usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            return List.of();
        }

        Long clinicaId = usuario.getClinica().getId();

        List<AlertaStockItemVm> items = new ArrayList<>();

        for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.INTERNA)) {
            items.add(AlertaStockItemVm.from(m));
        }

        for (Medicamento m : medicamentoRepository.findAlertasStockActivas(clinicaId, TipoFarmacia.PUBLICO)) {
            items.add(AlertaStockItemVm.from(m));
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
        private Long medicamentoId;
        private String nombre;
        private String presentacion;
        private String tipoFarmacia;
        private String tipoLabel;
        private Integer stockActual;
        private Integer stockMinimo;
        private String editarUrl;
        private String descartarUrl;

        public static AlertaStockItemVm from(Medicamento m) {
            AlertaStockItemVm vm = new AlertaStockItemVm();
            vm.medicamentoId = m.getId();
            vm.nombre = m.getNombre();
            vm.presentacion = m.getPresentacion();
            vm.tipoFarmacia = m.getTipoFarmacia().name();
            vm.tipoLabel = (m.getTipoFarmacia() == TipoFarmacia.INTERNA) ? "Interna" : "Público";
            vm.stockActual = (m.getStockActual() != null) ? m.getStockActual() : 0;
            vm.stockMinimo = (m.getStockMinimo() != null) ? m.getStockMinimo() : 0;
            vm.editarUrl = "/medicamentos/" + m.getId() + "/editar?tipoFarmacia=" + m.getTipoFarmacia().name();
            vm.descartarUrl = "/medicamentos/alertas/" + m.getId() + "/descartar";
            return vm;
        }

        public Long getMedicamentoId() {
            return medicamentoId;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public String getTipoFarmacia() {
            return tipoFarmacia;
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
    }
}