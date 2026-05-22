package com.medident.medident.controllers;

import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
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
    private final UsuarioRepository usuarioRepository;

    public InventarioEnfermeriaApiController(InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                             MedicamentoRepository medicamentoRepository,
                                             UsuarioRepository usuarioRepository) {
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/inventario")
    public List<InventarioEnfermeriaDto> inventario(@AuthenticationPrincipal UserDetails userDetails) {
        Long clinicaId = obtenerClinicaId(userDetails);
        return inventarioEnfermeriaItemRepository.findAllConMedicamento(clinicaId)
                .stream()
                .map(InventarioEnfermeriaDto::from)
                .toList();
    }

    @GetMapping("/buscar-interna")
    public List<MedicamentoInternoDto> buscarInterna(@RequestParam("q") String q,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }
        Long clinicaId = obtenerClinicaId(userDetails);

        return medicamentoRepository.buscarPorTipoFarmacia(clinicaId, TipoFarmacia.INTERNA, q.trim())
                .stream()
                .filter(m -> !inventarioEnfermeriaItemRepository.existsByMedicamento_IdAndMedicamento_Clinica_Id(m.getId(), clinicaId))
                .limit(10)
                .map(MedicamentoInternoDto::from)
                .toList();
    }

    private Long obtenerClinicaId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new RuntimeException("No hay usuario autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new RuntimeException("El usuario autenticado no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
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
