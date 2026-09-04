package com.medident.medident.controllers.api;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/emergencia/farmacia-externa")
public class EmFarmaciaExternaApiController {

    private final MedicamentoRepository medicamentoRepository;
    private final UsuarioRepository usuarioRepository;

    public EmFarmaciaExternaApiController(MedicamentoRepository medicamentoRepository,
                                          UsuarioRepository usuarioRepository) {
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/buscar")
    public List<FarmaciaExternaDto> buscar(
            @RequestParam(required = false, defaultValue = "") String q,
            @RequestParam(required = false, defaultValue = "15") Integer limit,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String query = (q == null) ? "" : q.trim();
        Long clinicaId = obtenerClinicaId(userDetails);
        int limite = limitar(limit, 15);

        return medicamentoRepository.buscarDisponiblesEnInventarioPorUso(
                        clinicaId,
                        TipoFarmacia.PUBLICO,
                        query,
                        PageRequest.of(0, limite))
                .stream()
                .filter(m -> m != null && m.getId() != null)
                .map(FarmaciaExternaDto::from)
                .toList();
    }

    public record FarmaciaExternaDto(
            Long id,
            String nombre,
            String presentacion,
            Integer stockActual,
            BigDecimal precioVenta
    ) {
        public static FarmaciaExternaDto from(Medicamento m) {
            return new FarmaciaExternaDto(
                    m.getId(),
                    m.getNombre(),
                    m.getPresentacion(),
                    m.getStockActual() != null ? m.getStockActual() : 0,
                    m.getPrecioVenta() != null ? m.getPrecioVenta() : BigDecimal.ZERO
            );
        }
    }

    private Long obtenerClinicaId(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            throw new IllegalArgumentException("No hay usuario autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new IllegalArgumentException("El usuario no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
    }

    private int limitar(Integer solicitado, int maximo) {
        if (solicitado == null) return maximo;
        return Math.max(1, Math.min(solicitado, maximo));
    }
}
