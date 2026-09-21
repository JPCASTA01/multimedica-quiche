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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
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

    @Transactional
    public ResultadoActualizacion editar(Long clinicaId,
                                          Long numero,
                                          List<Long> medicamentoIds,
                                          List<Integer> cantidades,
                                          Usuario usuario) {
        validarAdmin(clinicaId, usuario);
        InventarioRequerimiento requerimiento = obtenerBloqueado(clinicaId, numero);
        Map<Long, Integer> estadoFinal = consolidarLineasEdicion(medicamentoIds, cantidades);
        return aplicarEstadoFinal(clinicaId, requerimiento, estadoFinal);
    }

    @Transactional
    public void eliminar(Long clinicaId, Long numero, Usuario usuario) {
        validarAdmin(clinicaId, usuario);
        InventarioRequerimiento requerimiento = obtenerBloqueado(clinicaId, numero);
        aplicarEstadoFinal(clinicaId, requerimiento, Map.of());
    }

    private InventarioRequerimiento obtenerBloqueado(Long clinicaId, Long numero) {
        if (numero == null) {
            throw new IllegalArgumentException("No se encontró el requerimiento solicitado.");
        }
        InventarioRequerimiento requerimiento = requerimientoRepository
                .findForUpdateByIdAndClinicaId(numero, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el requerimiento solicitado."));
        requerimiento.getItems().size();
        if (requerimientoRepository.tieneDevolucionesProtegidas(clinicaId, numero)) {
            throw new IllegalArgumentException("No se puede editar ni eliminar un requerimiento con devoluciones pendientes o aprobadas.");
        }
        return requerimiento;
    }

    private ResultadoActualizacion aplicarEstadoFinal(Long clinicaId,
                                                       InventarioRequerimiento requerimiento,
                                                       Map<Long, Integer> estadoFinal) {
        Map<Long, InventarioRequerimientoItem> itemsActuales = new HashMap<>();
        Map<Long, Integer> cantidadesActuales = new HashMap<>();
        for (InventarioRequerimientoItem item : requerimiento.getItems()) {
            itemsActuales.put(item.getMedicamentoPadreId(), item);
            cantidadesActuales.put(item.getMedicamentoPadreId(), item.getCantidad());
        }

        Set<Long> medicamentosAfectados = new TreeSet<>();
        medicamentosAfectados.addAll(cantidadesActuales.keySet());
        medicamentosAfectados.addAll(estadoFinal.keySet());

        Map<Long, Medicamento> medicamentosBloqueados = new HashMap<>();
        for (Long medicamentoId : medicamentosAfectados) {
            Medicamento medicamento = medicamentoRepository
                    .findForUpdateByIdAndClinicaId(medicamentoId, clinicaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No se encontró uno de los medicamentos en Farmacia General."));
            if (medicamento.getTipoFarmacia() != TipoFarmacia.INTERNA) {
                throw new IllegalArgumentException(
                        "El medicamento '" + medicamento.getNombre() + "' no pertenece a Farmacia General.");
            }
            int cantidadActual = cantidadesActuales.getOrDefault(medicamentoId, 0);
            int cantidadFinal = estadoFinal.getOrDefault(medicamentoId, 0);
            int delta = cantidadFinal - cantidadActual;
            if (delta > 0) {
                int disponible = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
                if (disponible < delta) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente en Farmacia General para '" + medicamento.getNombre()
                                    + "'. Adicional requerido: " + delta + ", disponible: " + disponible + ".");
                }
            } else if (delta < 0) {
                try {
                    inventarioPadreHijoService.validarDevolucionDesdeDestino(
                            clinicaId, medicamentoId, Math.abs(delta), requerimiento.getDestino());
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(
                            "No se puede devolver '" + medicamento.getNombre() + "': " + e.getMessage());
                }
            }
            medicamentosBloqueados.put(medicamentoId, medicamento);
        }

        for (Long medicamentoId : medicamentosAfectados) {
            int cantidadActual = cantidadesActuales.getOrDefault(medicamentoId, 0);
            int cantidadFinal = estadoFinal.getOrDefault(medicamentoId, 0);
            int delta = cantidadFinal - cantidadActual;
            if (delta > 0) {
                inventarioPadreHijoService.moverDesdeInternaSinHistorial(
                        clinicaId, medicamentoId, delta, requerimiento.getDestino());
            } else if (delta < 0) {
                inventarioPadreHijoService.devolverHaciaInternaSinHistorial(
                        clinicaId, medicamentoId, Math.abs(delta), requerimiento.getDestino());
            }
        }

        if (estadoFinal.isEmpty()) {
            Long numero = requerimiento.getId();
            requerimientoRepository.delete(requerimiento);
            return new ResultadoActualizacion(numero, true, 0);
        }

        Iterator<InventarioRequerimientoItem> iterator = requerimiento.getItems().iterator();
        while (iterator.hasNext()) {
            InventarioRequerimientoItem item = iterator.next();
            if (!estadoFinal.containsKey(item.getMedicamentoPadreId())) {
                iterator.remove();
            }
        }

        int total = 0;
        for (Map.Entry<Long, Integer> linea : new TreeMap<>(estadoFinal).entrySet()) {
            Long medicamentoId = linea.getKey();
            Integer cantidad = linea.getValue();
            Medicamento medicamento = medicamentosBloqueados.get(medicamentoId);
            InventarioRequerimientoItem item = itemsActuales.get(medicamentoId);
            if (item == null) {
                item = new InventarioRequerimientoItem();
                item.setMedicamentoPadreId(medicamentoId);
                requerimiento.agregarItem(item);
            }
            item.setMedicamentoNombre(medicamento.getNombre());
            item.setMedicamentoPresentacion(medicamento.getPresentacion());
            item.setCantidad(cantidad);
            total = sumarSeguro(total, cantidad);
        }
        requerimiento.setCantidadTotal(total);
        requerimientoRepository.save(requerimiento);
        return new ResultadoActualizacion(requerimiento.getId(), false, total);
    }

    private ResumenRequerimiento construirResumen(InventarioRequerimiento requerimiento) {
        List<ResumenItem> items = requerimiento.getItems().stream()
                .map(item -> {
                    int stockGeneral = medicamentoRepository
                            .findByIdAndClinica_Id(item.getMedicamentoPadreId(), requerimiento.getClinica().getId())
                            .map(m -> m.getStockActual() != null ? m.getStockActual() : 0)
                            .orElse(0);
                    long maximo = (long) stockGeneral + item.getCantidad();
                    return new ResumenItem(
                            item.getMedicamentoPadreId(),
                            item.getMedicamentoNombre(),
                            item.getMedicamentoPresentacion(),
                            item.getCantidad(),
                            stockGeneral,
                            (int) Math.min(maximo, Integer.MAX_VALUE)
                    );
                })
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

    private Map<Long, Integer> consolidarLineasEdicion(List<Long> medicamentoIds, List<Integer> cantidades) {
        boolean idsVacios = medicamentoIds == null || medicamentoIds.isEmpty();
        boolean cantidadesVacias = cantidades == null || cantidades.isEmpty();
        if (idsVacios && cantidadesVacias) {
            return Map.of();
        }
        return consolidarLineas(medicamentoIds, cantidades);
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

    private void validarAdmin(Long clinicaId, Usuario usuario) {
        validarUsuario(clinicaId, usuario);
        if (!usuario.esAdmin()) {
            throw new IllegalArgumentException("Solo un usuario ADMIN puede editar o eliminar requerimientos.");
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
            Integer cantidad,
            Integer stockFarmaciaGeneral,
            Integer cantidadMaximaEditable
    ) {
    }

    public record ResultadoActualizacion(
            Long numero,
            boolean eliminado,
            Integer cantidadTotal
    ) {
    }
}
