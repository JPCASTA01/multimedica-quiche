package com.medident.medident.services;

import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.HistorialEnvioInventario;
import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.HistorialEnvioInventarioRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class InventarioPadreHijoService {

    private final MedicamentoRepository medicamentoRepository;
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final HistorialEnvioInventarioRepository historialEnvioInventarioRepository;
    private final InventarioFisicoHijoService inventarioFisicoHijoService;

    public InventarioPadreHijoService(MedicamentoRepository medicamentoRepository,
                                      InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                      InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
                                      HistorialEnvioInventarioRepository historialEnvioInventarioRepository,
                                      InventarioFisicoHijoService inventarioFisicoHijoService) {
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.historialEnvioInventarioRepository = historialEnvioInventarioRepository;
        this.inventarioFisicoHijoService = inventarioFisicoHijoService;
    }

    @Transactional
    public HistorialEnvioInventario enviarDesdeInterna(Long clinicaId,
                                                       Long parentMedicamentoId,
                                                       int cantidad,
                                                       HistorialEnvioInventarioDestino destino,
                                                       String personaRecibe,
                                                       Usuario usuarioEnvio) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }
        if (destino == null) {
            throw new IllegalArgumentException("Debes indicar el inventario destino.");
        }
        String recibeNormalizado = normalizarTexto(personaRecibe);
        if (recibeNormalizado == null) {
            throw new IllegalArgumentException("El campo recibe es obligatorio.");
        }
        if (usuarioEnvio == null || usuarioEnvio.getClinica() == null || usuarioEnvio.getClinica().getId() == null) {
            throw new IllegalArgumentException("No se encontró el usuario que envía el medicamento.");
        }
        if (!Objects.equals(usuarioEnvio.getClinica().getId(), clinicaId)) {
            throw new IllegalArgumentException("El usuario no pertenece a la clínica seleccionada.");
        }

        moverDesdeInternaSinHistorial(clinicaId, parentMedicamentoId, cantidad, destino);
        HistorialEnvioInventario historial = construirHistorial(
                clinicaId, parentMedicamentoId, cantidad, destino, recibeNormalizado, usuarioEnvio);

        return historialEnvioInventarioRepository.save(historial);
    }

    @Transactional
    public void moverDesdeInternaSinHistorial(Long clinicaId,
                                              Long parentMedicamentoId,
                                              int cantidad,
                                              HistorialEnvioInventarioDestino destino) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }
        if (destino == null) {
            throw new IllegalArgumentException("Debes indicar el inventario destino.");
        }
        switch (destino) {
            case ENFERMERIA -> moverHaciaEnfermeria(clinicaId, parentMedicamentoId, cantidad);
            case SALA_OPERACIONES -> moverHaciaSala(clinicaId, parentMedicamentoId, cantidad);
            case USO_PACIENTE_INTERNO -> inventarioFisicoHijoService.moverDesdeFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, cantidad);
            case CARRITO_ROJO -> inventarioFisicoHijoService.moverDesdeFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.CARRITO_ROJO, cantidad);
        }
    }

    @Transactional
    public void validarDevolucionDesdeDestino(Long clinicaId,
                                               Long parentMedicamentoId,
                                               int cantidad,
                                               HistorialEnvioInventarioDestino destino) {
        if (cantidad <= 0) return;
        if (destino == null) {
            throw new IllegalArgumentException("El requerimiento no tiene inventario destino.");
        }
        switch (destino) {
            case ENFERMERIA -> {
                InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository
                        .findForUpdateByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No existe vínculo de Enfermería con ese medicamento."));
                int actual = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
                if (actual < cantidad) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente en Enfermería. Requerido: " + cantidad
                                    + ", disponible: " + actual + ".");
                }
            }
            case SALA_OPERACIONES -> {
                InventarioSalaOperaciones item = inventarioSalaOperacionesRepository
                        .findForUpdateByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No existe vínculo de Sala de Operaciones con ese medicamento."));
                int actual = item.getStockActual() != null ? item.getStockActual() : 0;
                if (actual < cantidad) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente en Sala de Operaciones. Requerido: " + cantidad
                                    + ", disponible: " + actual + ".");
                }
            }
            case USO_PACIENTE_INTERNO -> inventarioFisicoHijoService.validarDevolucionAFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, cantidad);
            case CARRITO_ROJO -> inventarioFisicoHijoService.validarDevolucionAFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.CARRITO_ROJO, cantidad);
        }
    }

    @Transactional
    public void devolverHaciaInternaSinHistorial(Long clinicaId,
                                                  Long parentMedicamentoId,
                                                  int cantidad,
                                                  HistorialEnvioInventarioDestino destino) {
        if (cantidad <= 0) return;
        if (destino == null) {
            throw new IllegalArgumentException("El requerimiento no tiene inventario destino.");
        }
        switch (destino) {
            case ENFERMERIA -> devolverDesdeEnfermeria(clinicaId, parentMedicamentoId, cantidad);
            case SALA_OPERACIONES -> devolverDesdeSala(clinicaId, parentMedicamentoId, cantidad);
            case USO_PACIENTE_INTERNO -> inventarioFisicoHijoService.devolverAFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, cantidad);
            case CARRITO_ROJO -> inventarioFisicoHijoService.devolverAFarmaciaGeneral(
                    clinicaId, parentMedicamentoId, TipoInventarioFisicoHijo.CARRITO_ROJO, cantidad);
        }
    }

    @Transactional
    public InventarioEnfermeriaItem moverHaciaEnfermeria(Long clinicaId, Long parentMedicamentoId, int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }

        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));

        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }

        parent.validarDisponible();
        int disponible = parent.getStockActual() != null ? parent.getStockActual() : 0;
        if (disponible < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en Farmacia General. Disponible: " + disponible);
        }

        InventarioEnfermeriaItem item = asegurarVinculoEnfermeria(clinicaId, parentMedicamentoId);

        int stockChild = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        item.setStockEnfermeria(stockChild + cantidad);
        item.setParentMedicamentoId(parentMedicamentoId);

        Medicamento child = item.getMedicamento();
        if (child != null) {
            child.setStockActual(item.getStockEnfermeria());
            child.setNombre(parent.getNombre());
            child.setPresentacion(parent.getPresentacion());
            child.setCosto(parent.getCosto());
            child.setPrecioVenta(parent.getPrecioVenta());
            child.setPorcentajeGanancia(parent.getPorcentajeGanancia());
            child.setLote(parent.getLote());
            child.setFechaVencimiento(parent.getFechaVencimiento());
            child.setActivo(parent.isActivo());
            child.setProveedor(parent.getProveedor());
            medicamentoRepository.save(child);
        }

        parent.setStockActual(disponible - cantidad);
        medicamentoRepository.save(parent);
        return inventarioEnfermeriaItemRepository.save(item);
    }

    @Transactional
    public InventarioSalaOperaciones moverHaciaSala(Long clinicaId, Long parentMedicamentoId, int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }

        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));

        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }

        parent.validarDisponible();
        int disponible = parent.getStockActual() != null ? parent.getStockActual() : 0;
        if (disponible < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en Farmacia General. Disponible: " + disponible);
        }

        if (parent.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");
        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseGet(() -> {
                    InventarioSalaOperaciones created = new InventarioSalaOperaciones();
                    created.setNombre(parent.getNombre());
                    created.setPresentacion(parent.getPresentacion());
                    created.setStockActual(0);
                    created.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
                    created.setCosto(parent.getCosto());
                    created.setPrecioVenta(parent.getPrecioVenta());
                    created.setPorcentajeGanancia(parent.getPorcentajeGanancia());
                    created.setLote(parent.getLote());
                    created.setFechaVencimiento(parent.getFechaVencimiento());
                    created.setActivo(parent.isActivo());
                    created.setProveedor(parent.getProveedor());
                    created.setParentMedicamentoId(parentMedicamentoId);
                    return created;
                });

        int stockChild = item.getStockActual() != null ? item.getStockActual() : 0;
        item.setStockActual(stockChild + cantidad);
        item.setParentMedicamentoId(parentMedicamentoId);
        item.setNombre(parent.getNombre());
        item.setPresentacion(parent.getPresentacion());
        item.setCosto(parent.getCosto());
        item.setPrecioVenta(parent.getPrecioVenta());
        item.setPorcentajeGanancia(parent.getPorcentajeGanancia());
        item.setLote(parent.getLote());
        item.setFechaVencimiento(parent.getFechaVencimiento());
        item.setActivo(parent.isActivo());
        item.setProveedor(parent.getProveedor());

        parent.setStockActual(disponible - cantidad);
        medicamentoRepository.save(parent);
        return inventarioSalaOperacionesRepository.save(item);
    }

    @Transactional
    public void ajustarObjetivoEnfermeria(Long clinicaId, Long parentMedicamentoId, int objetivoFinal) {
        if (objetivoFinal < 0) {
            throw new IllegalArgumentException("El objetivo final no puede ser negativo.");
        }
        InventarioEnfermeriaItem item = asegurarVinculoEnfermeria(clinicaId, parentMedicamentoId);
        int actual = item != null && item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        int delta = objetivoFinal - actual;
        if (delta > 0) {
            moverHaciaEnfermeria(clinicaId, parentMedicamentoId, delta);
            return;
        }
        if (delta < 0) {
            devolverDesdeEnfermeria(clinicaId, parentMedicamentoId, Math.abs(delta));
        }
    }

    @Transactional
    public void ajustarObjetivoSala(Long clinicaId, Long parentMedicamentoId, int objetivoFinal) {
        if (objetivoFinal < 0) {
            throw new IllegalArgumentException("El objetivo final no puede ser negativo.");
        }
        InventarioSalaOperaciones item = asegurarVinculoSala(clinicaId, parentMedicamentoId);
        int actual = item != null && item.getStockActual() != null ? item.getStockActual() : 0;
        int delta = objetivoFinal - actual;
        if (delta > 0) {
            moverHaciaSala(clinicaId, parentMedicamentoId, delta);
            return;
        }
        if (delta < 0) {
            devolverDesdeSala(clinicaId, parentMedicamentoId, Math.abs(delta));
        }
    }

    @Transactional
    public void devolverDesdeEnfermeria(Long clinicaId, Long parentMedicamentoId, int cantidad) {
        if (cantidad <= 0) return;
        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(parentMedicamentoId, clinicaId)
                .filter(m -> Objects.equals(m.getTipoFarmacia(), TipoFarmacia.INTERNA))
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre."));
        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository
                .findForUpdateByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe vínculo de enfermería con ese padre."));
        int actual = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        if (actual < cantidad) {
            throw new IllegalArgumentException("No se puede devolver más de lo existente en enfermería.");
        }
        item.setStockEnfermeria(actual - cantidad);
        if (item.getMedicamento() != null) {
            item.getMedicamento().setStockActual(item.getStockEnfermeria());
            medicamentoRepository.save(item.getMedicamento());
        }
        inventarioEnfermeriaItemRepository.save(item);

        int parentStock = parent.getStockActual() != null ? parent.getStockActual() : 0;
        parent.setStockActual(parentStock + cantidad);
        medicamentoRepository.save(parent);
    }

    @Transactional
    public void devolverDesdeSala(Long clinicaId, Long parentMedicamentoId, int cantidad) {
        if (cantidad <= 0) return;
        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(parentMedicamentoId, clinicaId)
                .filter(m -> Objects.equals(m.getTipoFarmacia(), TipoFarmacia.INTERNA))
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre."));
        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository
                .findForUpdateByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe vínculo de sala con ese padre."));
        int actual = item.getStockActual() != null ? item.getStockActual() : 0;
        if (actual < cantidad) {
            throw new IllegalArgumentException("No se puede devolver más de lo existente en sala.");
        }
        item.setStockActual(actual - cantidad);
        inventarioSalaOperacionesRepository.save(item);

        int parentStock = parent.getStockActual() != null ? parent.getStockActual() : 0;
        parent.setStockActual(parentStock + cantidad);
        medicamentoRepository.save(parent);
    }

    public boolean perteneceAClinica(Long clinicaId, Long parentMedicamentoId) {
        return medicamentoRepository.findByIdAndClinica_Id(parentMedicamentoId, clinicaId)
                .filter(m -> Objects.equals(m.getTipoFarmacia(), TipoFarmacia.INTERNA))
                .isPresent();
    }

    public List<HistorialEnvioInventario> listarHistorialEnvios(Long clinicaId) {
        return historialEnvioInventarioRepository.findByClinica_IdOrderByFechaEnvioDescIdDesc(clinicaId);
    }

    @Transactional
    public InventarioEnfermeriaItem asegurarVinculoEnfermeria(Long clinicaId, Long parentMedicamentoId) {
        Medicamento parent = medicamentoRepository.findByIdAndClinica_Id(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));
        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }

        if (parent.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");
        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository
                .findByParentMedicamentoIdAndMedicamento_Clinica_Id(parentMedicamentoId, clinicaId)
                .orElseGet(() -> {
                    Medicamento child = new Medicamento();
                    child.setClinica(parent.getClinica());
                    child.setTipoFarmacia(TipoFarmacia.ENFERMERIA);
                    child.setNombre(parent.getNombre());
                    child.setPresentacion(parent.getPresentacion());
                    child.setStockActual(0);
                    child.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
                    child.setCosto(parent.getCosto());
                    child.setPrecioVenta(parent.getPrecioVenta());
                    child.setPorcentajeGanancia(parent.getPorcentajeGanancia());
                    child.setLote(parent.getLote());
                    child.setFechaVencimiento(parent.getFechaVencimiento());
                    child.setActivo(parent.isActivo());
                    child.setProveedor(parent.getProveedor());
                    Medicamento persistedChild = medicamentoRepository.save(child);

                    InventarioEnfermeriaItem created = new InventarioEnfermeriaItem(persistedChild, 0);
                    created.setParentMedicamentoId(parentMedicamentoId);
                    return created;
                });

        item.setParentMedicamentoId(parentMedicamentoId);
        if (item.getMedicamento() != null) {
            Medicamento child = item.getMedicamento();
            child.setNombre(parent.getNombre());
            child.setPresentacion(parent.getPresentacion());
            child.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
            child.setCosto(parent.getCosto());
            child.setPrecioVenta(parent.getPrecioVenta());
            child.setPorcentajeGanancia(parent.getPorcentajeGanancia());
            child.setLote(parent.getLote());
            child.setFechaVencimiento(parent.getFechaVencimiento());
            child.setActivo(parent.isActivo());
            child.setProveedor(parent.getProveedor());
            child.setStockActual(item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0);
            medicamentoRepository.save(child);
        }
        return inventarioEnfermeriaItemRepository.save(item);
    }

    @Transactional
    public InventarioSalaOperaciones asegurarVinculoSala(Long clinicaId, Long parentMedicamentoId) {
        Medicamento parent = medicamentoRepository.findByIdAndClinica_Id(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));
        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }

        if (parent.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");
        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseGet(() -> {
                    InventarioSalaOperaciones created = new InventarioSalaOperaciones();
                    created.setNombre(parent.getNombre());
                    created.setPresentacion(parent.getPresentacion());
                    created.setStockActual(0);
                    created.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
                    created.setCosto(parent.getCosto());
                    created.setPrecioVenta(parent.getPrecioVenta());
                    created.setPorcentajeGanancia(parent.getPorcentajeGanancia());
                    created.setLote(parent.getLote());
                    created.setFechaVencimiento(parent.getFechaVencimiento());
                    created.setActivo(parent.isActivo());
                    created.setProveedor(parent.getProveedor());
                    created.setParentMedicamentoId(parentMedicamentoId);
                    return created;
                });

        item.setParentMedicamentoId(parentMedicamentoId);
        item.setNombre(parent.getNombre());
        item.setPresentacion(parent.getPresentacion());
        item.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
        item.setCosto(parent.getCosto());
        item.setPrecioVenta(parent.getPrecioVenta());
        item.setPorcentajeGanancia(parent.getPorcentajeGanancia());
        item.setLote(parent.getLote());
        item.setFechaVencimiento(parent.getFechaVencimiento());
        item.setActivo(parent.isActivo());
        item.setProveedor(parent.getProveedor());
        if (item.getStockActual() == null) {
            item.setStockActual(0);
        }
        return inventarioSalaOperacionesRepository.save(item);
    }

    @Transactional
    public int sincronizarFaltantesPadreHijos() {
        List<Medicamento> padres = medicamentoRepository
                .findByTipoFarmaciaOrderByIdAsc(TipoFarmacia.INTERNA)
                .stream()
                .filter(Objects::nonNull)
                .filter(m -> m.getId() != null)
                .filter(m -> m.getClinica() != null && m.getClinica().getId() != null)
                .toList();

        Set<Long> vinculadosEnfermeria = new HashSet<>(
                inventarioEnfermeriaItemRepository.findParentMedicamentoIdsVinculados());
        Set<Long> vinculadosSala = new HashSet<>(
                inventarioSalaOperacionesRepository.findParentMedicamentoIdsVinculados());
        Map<TipoInventarioFisicoHijo, Set<Long>> vinculadosFisicos =
                new EnumMap<>(TipoInventarioFisicoHijo.class);
        for (TipoInventarioFisicoHijo tipo : TipoInventarioFisicoHijo.values()) {
            vinculadosFisicos.put(
                    tipo,
                    new HashSet<>(inventarioFisicoHijoService.obtenerParentIdsVinculados(tipo))
            );
        }

        int padresReparados = 0;
        for (Medicamento parent : padres) {
            Long clinicaId = parent.getClinica().getId();
            Long parentId = parent.getId();
            boolean reparado = false;

            if (!vinculadosEnfermeria.contains(parentId)) {
                asegurarVinculoEnfermeria(clinicaId, parentId);
                vinculadosEnfermeria.add(parentId);
                reparado = true;
            }
            if (!vinculadosSala.contains(parentId)) {
                asegurarVinculoSala(clinicaId, parentId);
                vinculadosSala.add(parentId);
                reparado = true;
            }
            for (TipoInventarioFisicoHijo tipo : TipoInventarioFisicoHijo.values()) {
                Set<Long> vinculados = vinculadosFisicos.get(tipo);
                if (!vinculados.contains(parentId)) {
                    inventarioFisicoHijoService.asegurarVinculo(clinicaId, parentId, tipo);
                    vinculados.add(parentId);
                    reparado = true;
                }
            }
            if (reparado) {
                padresReparados++;
            }
        }
        return padresReparados;
    }

    @Transactional
    public void sincronizarDesdeMaestroInterno(Long clinicaId, Long parentMedicamentoId) {
        if (clinicaId == null || parentMedicamentoId == null) {
            return;
        }
        asegurarVinculoEnfermeria(clinicaId, parentMedicamentoId);
        asegurarVinculoSala(clinicaId, parentMedicamentoId);
        inventarioFisicoHijoService.sincronizarPadre(clinicaId, parentMedicamentoId);
    }

    /** Retira el catálogo completo sin borrar las referencias de las cuentas. */
    @Transactional
    public void retirarMedicamento(Long clinicaId, Long medicamentoId) {
        if (clinicaId == null) throw new IllegalArgumentException("Clínica requerida.");
        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(medicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado en tu clínica."));
        if (parent.getTipoFarmacia() == TipoFarmacia.INTERNA) {
            inventarioEnfermeriaItemRepository
                    .findForUpdateByParentMedicamentoIdAndClinicaId(medicamentoId, clinicaId)
                    .ifPresent(item -> {
                        Medicamento child = item.getMedicamento();
                        child.setActivo(false);
                        child.setEliminado(true);
                        medicamentoRepository.save(child);
                    });
            inventarioSalaOperacionesRepository
                    .findForUpdateByParentMedicamentoIdAndClinicaId(medicamentoId, clinicaId)
                    .ifPresent(item -> {
                        item.setActivo(false);
                        inventarioSalaOperacionesRepository.save(item);
                    });
        }
        parent.setActivo(false);
        parent.setEliminado(true);
        medicamentoRepository.save(parent);
    }

    @Transactional
    public void eliminarEspejosDeMaestroInterno(Long clinicaId, Long parentMedicamentoId) {
        if (clinicaId == null || parentMedicamentoId == null) {
            return;
        }

        inventarioEnfermeriaItemRepository
                .findByParentMedicamentoIdAndMedicamento_Clinica_Id(parentMedicamentoId, clinicaId)
                .ifPresent(item -> {
                    inventarioEnfermeriaItemRepository.delete(item);
                    if (item.getMedicamento() != null && item.getMedicamento().getId() != null) {
                        medicamentoRepository.deleteById(item.getMedicamento().getId());
                    }
                });

        inventarioSalaOperacionesRepository
                .findByParentMedicamentoIdAndClinicaId(parentMedicamentoId, clinicaId)
                .ifPresent(inventarioSalaOperacionesRepository::delete);
        inventarioFisicoHijoService.eliminarPorPadre(clinicaId, parentMedicamentoId);
    }

    private HistorialEnvioInventario construirHistorial(Long clinicaId,
                                                        Long parentMedicamentoId,
                                                        int cantidad,
                                                        HistorialEnvioInventarioDestino destino,
                                                        String personaRecibe,
                                                        Usuario usuarioEnvio) {
        Medicamento parent = medicamentoRepository.findByIdAndClinica_Id(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));
        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }

        HistorialEnvioInventario historial = new HistorialEnvioInventario();
        historial.setClinica(parent.getClinica());
        historial.setMedicamentoPadreId(parent.getId());
        historial.setMedicamentoNombre(parent.getNombre());
        historial.setMedicamentoPresentacion(parent.getPresentacion());
        historial.setCantidad(cantidad);
        historial.setDestino(destino);
        historial.setPersonaRecibe(personaRecibe);
        historial.setUsernameEnvio(normalizarTexto(usuarioEnvio.getUsername()));
        historial.setFechaEnvio(LocalDateTime.now());
        return historial;
    }

    private String normalizarTexto(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
