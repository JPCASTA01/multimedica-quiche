package com.medident.medident.controllers;

import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/enfermeria")
public class InventarioEnfermeriaApiController {

    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final MedicamentoRepository medicamentoRepository;

    public InventarioEnfermeriaApiController(InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                             MedicamentoRepository medicamentoRepository) {
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.medicamentoRepository = medicamentoRepository;
    }

    @GetMapping("/inventario")
    public List<InventarioEnfermeriaDto> inventario() {
        return inventarioEnfermeriaItemRepository.findAllConMedicamento()
                .stream()
                .map(InventarioEnfermeriaDto::from)
                .toList();
    }

    @GetMapping("/buscar-interna")
    public List<MedicamentoInternoDto> buscarInterna(@RequestParam("q") String q) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }

        return medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.INTERNA, q.trim())
                .stream()
                .filter(m -> !inventarioEnfermeriaItemRepository.existsByMedicamento_Id(m.getId()))
                .limit(10)
                .map(MedicamentoInternoDto::from)
                .toList();
    }

    public static class InventarioEnfermeriaDto {
        public Long idItem;
        public Long medicamentoId;
        public String nombre;
        public String presentacion;

        // stock disponible real en enfermería
        public Integer stockActual;

        // opcional: stock restante en farmacia interna
        public Integer stockInterna;

        public Integer stockMinimo;
        public boolean activo;
        public String proveedor;
        public BigDecimal precioVenta;

        public static InventarioEnfermeriaDto from(InventarioEnfermeriaItem item) {
            Medicamento m = item.getMedicamento();

            InventarioEnfermeriaDto dto = new InventarioEnfermeriaDto();
            dto.idItem = item.getId();
            dto.medicamentoId = m.getId();
            dto.nombre = m.getNombre();
            dto.presentacion = m.getPresentacion();
            dto.stockActual = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
            dto.stockMinimo = m.getStockMinimo();
            dto.activo = m.isActivo();
            dto.proveedor = m.getProveedor() != null ? m.getProveedor().getNombre() : null;
            dto.precioVenta = m.getPrecioVenta();
            return dto;
        }
    }

    public static class MedicamentoInternoDto {
        public Long id;
        public String nombre;
        public String presentacion;
        public Integer stockActual;

        public static MedicamentoInternoDto from(Medicamento m) {
            MedicamentoInternoDto dto = new MedicamentoInternoDto();
            dto.id = m.getId();
            dto.nombre = m.getNombre();
            dto.presentacion = m.getPresentacion();
            dto.stockActual = m.getStockActual();
            return dto;
        }
    }
}