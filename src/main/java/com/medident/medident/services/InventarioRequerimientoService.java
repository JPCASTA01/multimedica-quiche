package com.medident.medident.services;

import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.InventarioRequerimiento;
import com.medident.medident.model.InventarioRequerimientoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InventarioRequerimientoRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class InventarioRequerimientoService {

    private final InventarioRequerimientoRepository requerimientoRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioPadreHijoService inventarioPadreHijoService;

    public InventarioRequerimientoService(InventarioRequerimientoRepository requerimientoRepository,
                                          MedicamentoRepository medicamentoRepository,
                                          InventarioPadreHijoService inventarioPadreHijoService) {
        this.requerimientoRepository = requerimientoRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioPadreHijoService = inventarioPadreHijoService;
    }

    @Transactional
    public InventarioRequerimiento crear(Long clinicaId,
                                         HistorialEnvioInventarioDestino destino,
                                         String personaRecibe,
                                         List<Long> medicamentoIds,
                                         List<Integer> cantidades,
                                         String idempotencyKey,
                                         Usuario usuarioEnvio) {
        validarUsuario(clinicaId, usuarioEnvio);
        if (destino == null) {
            throw new IllegalArgumentException("Debes indicar el inventario destino.");
        }
        String recibeNormalizado = normalizarTexto(personaRecibe);
        if (recibeNormalizado == null) {
            throw new IllegalArgumentException("El campo persona encargada es obligatorio.");
        }
        String keyNormalizada = normalizarIdempotencyKey(idempotencyKey);

        Optional<InventarioRequerimiento> existente = requerimientoRepository.findByIdempotencyKey(keyNormalizada);
        if (existente.isPresent()) {
            InventarioRequerimiento requerimiento = existente.get();
            if (!Objects.equals(requerimiento.getClinica().getId(), clinicaId)) {
                throw new IllegalArgumentException("La llave del requerimiento no pertenece a la clínica seleccionada.");
            }
            return requerimiento;
        }

        Map<Long, Integer> cantidadesPorMedicamento = consolidarLineas(medicamentoIds, cantidades);
        Map<Long, Medicamento> medicamentosBloqueados = new LinkedHashMap<>();
        int total = 0;

        for (Map.Entry<Long, Integer> linea : new TreeMap<>(cantidadesPorMedicamento).entrySet()) {
            Long medicamentoId = linea.getKey();
            int cantidad = linea.getValue();
            Medicamento medicamento = medicamentoRepository
                    .findForUpdateByIdAndClinicaId(medicamentoId, clinicaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No se encontró uno de los medicamentos en Farmacia General."));
            if (medicamento.getTipoFarmacia() != TipoFarmacia.INTERNA) {
                throw new IllegalArgumentException(
                        "El medicamento '" + medicamento.getNombre() + "' no pertenece a Farmacia General.");
            }
            int disponible = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
            if (disponible < cantidad) {
                throw new IllegalArgumentException(
                        "Stock insuficiente para '" + medicamento.getNombre()
                                + "'. Solicitado: " + cantidad + ", disponible: " + disponible + ".");
            }
            total = sumarSeguro(total, cantidad);
            medicamentosBloqueados.put(medicamentoId, medicamento);
        }

        for (Map.Entry<Long, Integer> linea : new TreeMap<>(cantidadesPorMedicamento).entrySet()) {
            inventarioPadreHijoService.moverDesdeInternaSinHistorial(
                    clinicaId, linea.getKey(), linea.getValue(), destino);
        }

        InventarioRequerimiento requerimiento = new InventarioRequerimiento();
        requerimiento.setClinica(usuarioEnvio.getClinica());
        requerimiento.setDestino(destino);
        requerimiento.setPersonaRecibe(recibeNormalizado);
        requerimiento.setUsernameEnvio(normalizarTexto(usuarioEnvio.getUsername()));
        requerimiento.setFechaEnvio(LocalDateTime.now());
        requerimiento.setCantidadTotal(total);
        requerimiento.setIdempotencyKey(keyNormalizada);

        for (Map.Entry<Long, Integer> linea : new TreeMap<>(cantidadesPorMedicamento).entrySet()) {
            Medicamento medicamento = medicamentosBloqueados.get(linea.getKey());
            InventarioRequerimientoItem item = new InventarioRequerimientoItem();
            item.setMedicamentoPadreId(medicamento.getId());
            item.setMedicamentoNombre(medicamento.getNombre());
            item.setMedicamentoPresentacion(medicamento.getPresentacion());
            item.setCantidad(linea.getValue());
            requerimiento.agregarItem(item);
        }

        return requerimientoRepository.save(requerimiento);
    }

    @Transactional(readOnly = true)
    public List<InventarioRequerimiento> listarHistorial(Long clinicaId) {
        return requerimientoRepository.findByClinica_IdOrderByFechaEnvioDescIdDesc(clinicaId);
    }

    @Transactional(readOnly = true)
    public Optional<InventarioRequerimiento> buscarPorIdempotencia(Long clinicaId, String idempotencyKey) {
        String keyNormalizada;
        try {
            keyNormalizada = normalizarIdempotencyKey(idempotencyKey);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        return requerimientoRepository.findByIdempotencyKey(keyNormalizada)
                .filter(r -> r.getClinica() != null && Objects.equals(r.getClinica().getId(), clinicaId));
    }

    @Transactional(readOnly = true)
    public Optional<ResumenRequerimiento> obtenerResumen(Long clinicaId, Long numero) {
        if (numero == null) return Optional.empty();
        return requerimientoRepository.findWithItemsByIdAndClinica_Id(numero, clinicaId)
                .map(this::construirResumen);
    }

    private ResumenRequerimiento construirResumen(InventarioRequerimiento requerimiento) {
        List<ResumenItem> items = requerimiento.getItems().stream()
                .map(item -> new ResumenItem(
                        item.getMedicamentoPadreId(),
                        item.getMedicamentoNombre(),
                        item.getMedicamentoPresentacion(),
                        item.getCantidad()
                ))
                .toList();
        return new ResumenRequerimiento(
                requerimiento.getId(),
                requerimiento.getFechaEnvio(),
                requerimiento.getDestino(),
                requerimiento.getPersonaRecibe(),
                requerimiento.getUsernameEnvio(),
                requerimiento.getCantidadTotal(),
                items
        );
    }

    private Map<Long, Integer> consolidarLineas(List<Long> medicamentoIds, List<Integer> cantidades) {
        if (medicamentoIds == null || cantidades == null
                || medicamentoIds.isEmpty() || cantidades.isEmpty()) {
            throw new IllegalArgumentException("Debes agregar al menos un medicamento al requerimiento.");
        }
        if (medicamentoIds.size() != cantidades.size()) {
            throw new IllegalArgumentException("Las líneas del requerimiento están incompletas.");
        }

        Map<Long, Integer> consolidadas = new LinkedHashMap<>();
        for (int i = 0; i < medicamentoIds.size(); i++) {
            Long medicamentoId = medicamentoIds.get(i);
            Integer cantidad = cantidades.get(i);
            if (medicamentoId == null) {
                throw new IllegalArgumentException("Una línea no tiene medicamento seleccionado.");
            }
            if (cantidad == null || cantidad <= 0) {
                throw new IllegalArgumentException("Todas las cantidades deben ser mayores a 0.");
            }
            try {
                consolidadas.merge(medicamentoId, cantidad, Math::addExact);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("La cantidad solicitada es demasiado grande.");
            }
        }
        return consolidadas;
    }

    private void validarUsuario(Long clinicaId, Usuario usuario) {
        if (clinicaId == null || usuario == null || usuario.getClinica() == null
                || usuario.getClinica().getId() == null) {
            throw new IllegalArgumentException("No se encontró el usuario que envía el requerimiento.");
        }
        if (!Objects.equals(usuario.getClinica().getId(), clinicaId)) {
            throw new IllegalArgumentException("El usuario no pertenece a la clínica seleccionada.");
        }
        if (normalizarTexto(usuario.getUsername()) == null) {
            throw new IllegalArgumentException("No se encontró el usuario que envía el requerimiento.");
        }
    }

    private String normalizarIdempotencyKey(String value) {
        String normalizada = normalizarTexto(value);
        if (normalizada == null) {
            throw new IllegalArgumentException("No se pudo validar el requerimiento. Intenta abrirlo nuevamente.");
        }
        try {
            return UUID.fromString(normalizada).toString();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La llave de seguridad del requerimiento no es válida.");
        }
    }

    private int sumarSeguro(int actual, int valor) {
        try {
            return Math.addExact(actual, valor);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("La cantidad total solicitada es demasiado grande.");
        }
    }

    private String normalizarTexto(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }

    public record ResumenRequerimiento(
            Long numero,
            LocalDateTime fechaEnvio,
            HistorialEnvioInventarioDestino destino,
            String personaRecibe,
            String usernameEnvio,
            Integer cantidadTotal,
            List<ResumenItem> items
    ) {
    }

    public record ResumenItem(
            Long medicamentoId,
            String nombre,
            String presentacion,
            Integer cantidad
    ) {
    }
}
