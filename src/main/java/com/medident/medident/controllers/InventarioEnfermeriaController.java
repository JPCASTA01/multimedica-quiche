package com.medident.medident.controllers;

import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/medicamentos/enfermeria")
public class InventarioEnfermeriaController {

    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final MedicamentoRepository medicamentoRepository;

    public InventarioEnfermeriaController(InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                          MedicamentoRepository medicamentoRepository) {
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.medicamentoRepository = medicamentoRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String buscar, Model model) {
        List<InventarioEnfermeriaItem> items;

        if (buscar != null && !buscar.isBlank()) {
            items = inventarioEnfermeriaItemRepository.buscar(buscar.trim());
        } else {
            items = inventarioEnfermeriaItemRepository.findAllConMedicamento();
        }

        model.addAttribute("items", items);
        model.addAttribute("buscar", buscar != null ? buscar : "");
        model.addAttribute("tituloFarmacia", "Inventario de Enfermería");
        return "medicamentos/enfermeria";
    }

    @PostMapping("/agregar")
    public String agregar(@RequestParam Long medicamentoId,
                          @RequestParam Integer cantidadMover,
                          RedirectAttributes ra) {

        Medicamento medicamento = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.INTERNA)
                .orElse(null);

        if (medicamento == null) {
            ra.addFlashAttribute("msgError", "El medicamento seleccionado no pertenece a farmacia interna.");
            return "redirect:/medicamentos/enfermeria";
        }

        if (inventarioEnfermeriaItemRepository.existsByMedicamento_Id(medicamentoId)) {
            ra.addFlashAttribute("msgError", "Ese item ya existe en inventario de enfermería.");
            return "redirect:/medicamentos/enfermeria";
        }

        int cantidad = cantidadMover != null ? cantidadMover : 0;
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;

        if (cantidad <= 0) {
            ra.addFlashAttribute("msgError", "La cantidad a mover debe ser mayor a 0.");
            return "redirect:/medicamentos/enfermeria";
        }

        if (cantidad > stockInterna) {
            ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para realizar el traslado.");
            return "redirect:/medicamentos/enfermeria";
        }

        medicamento.setStockActual(stockInterna - cantidad);
        medicamentoRepository.save(medicamento);

        InventarioEnfermeriaItem item = new InventarioEnfermeriaItem(medicamento, cantidad);
        inventarioEnfermeriaItemRepository.save(item);

        ra.addFlashAttribute("msgOk", "Item agregado a enfermería y stock trasladado correctamente.");
        return "redirect:/medicamentos/enfermeria";
    }

    @PostMapping("/{id}/sumar")
    public String sumarStock(@PathVariable Long id,
                             @RequestParam Integer cantidadAgregar,
                             RedirectAttributes ra) {

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id)
                .orElse(null);

        if (item == null) {
            ra.addFlashAttribute("msgError", "No se encontró el item de enfermería.");
            return "redirect:/medicamentos/enfermeria";
        }

        int cantidad = cantidadAgregar != null ? cantidadAgregar : 0;
        if (cantidad <= 0) {
            ra.addFlashAttribute("msgError", "La cantidad a agregar debe ser mayor a 0.");
            return "redirect:/medicamentos/enfermeria";
        }

        Medicamento medicamento = item.getMedicamento();
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        if (cantidad > stockInterna) {
            ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para trasladar esa cantidad.");
            return "redirect:/medicamentos/enfermeria";
        }

        medicamento.setStockActual(stockInterna - cantidad);
        item.setStockEnfermeria(stockEnfermeria + cantidad);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.save(item);

        ra.addFlashAttribute("msgOk", "Se agregaron unidades al inventario de enfermería.");
        return "redirect:/medicamentos/enfermeria";
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id,
                             @RequestParam Integer stockEnfermeria,
                             RedirectAttributes ra) {

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id)
                .orElse(null);

        if (item == null) {
            ra.addFlashAttribute("msgError", "No se encontró el item de enfermería.");
            return "redirect:/medicamentos/enfermeria";
        }

        int nuevoStockEnfermeria = stockEnfermeria != null ? stockEnfermeria : 0;

        if (nuevoStockEnfermeria < 0) {
            ra.addFlashAttribute("msgError", "La cantidad de enfermería no puede ser negativa.");
            return "redirect:/medicamentos/enfermeria";
        }

        Medicamento medicamento = item.getMedicamento();

        int stockActualEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;

        int diferencia = nuevoStockEnfermeria - stockActualEnfermeria;

        if (diferencia > 0) {
            if (diferencia > stockInterna) {
                ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para aumentar esa cantidad en enfermería.");
                return "redirect:/medicamentos/enfermeria";
            }
            medicamento.setStockActual(stockInterna - diferencia);
        } else if (diferencia < 0) {
            medicamento.setStockActual(stockInterna + Math.abs(diferencia));
        }

        item.setStockEnfermeria(nuevoStockEnfermeria);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.save(item);

        ra.addFlashAttribute("msgOk", "Inventario de enfermería actualizado correctamente.");
        return "redirect:/medicamentos/enfermeria";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id).orElse(null);

        if (item == null) {
            ra.addFlashAttribute("msgError", "No se encontró el item para eliminar.");
            return "redirect:/medicamentos/enfermeria";
        }

        Medicamento medicamento = item.getMedicamento();
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        medicamento.setStockActual(stockInterna + stockEnfermeria);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.delete(item);

        ra.addFlashAttribute("msgOk", "Item eliminado de enfermería y stock devuelto a farmacia interna.");
        return "redirect:/medicamentos/enfermeria";
    }
}