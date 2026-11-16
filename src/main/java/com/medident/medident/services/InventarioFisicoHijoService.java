package com.medident.medident.services;

import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.repositories.InventarioFisicoHijoItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class InventarioFisicoHijoService {

    private final InventarioFisicoHijoItemRepository itemRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final UsuarioRepository usuarioRepository;

    public InventarioFisicoHijoService(InventarioFisicoHijoItemRepository itemRepository,
                                       MedicamentoRepository medicamentoRepository,
                                       UsuarioRepository usuarioRepository) {
        this.itemRepository = itemRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<InventarioFisicoHijoItem> listar(Long clinicaId, TipoInventarioFisicoHijo tipo, String buscar) {
        if (buscar == null || buscar.isBlank()) {
            return itemRepository.findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(clinicaId, tipo);
        }
        return itemRepository.buscar(clinicaId, tipo, buscar.trim());
    }

    @Transactional(readOnly = true)
    public Page<InventarioFisicoHijoItem> listar(Long clinicaId,
                                                 TipoInventarioFisicoHijo tipo,
                                                 String buscar,
                                                 Pageable pageable) {
        if (buscar == null || buscar.isBlank()) {
            return itemRepository.findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
                    clinicaId,
                    tipo,
                    pageable
            );
        }
        return itemRepository.buscar(clinicaId, tipo, buscar.trim(), pageable);
    }

    @Transactional(readOnly = true)
    public List<InventarioFisicoHijoItem> listarDisponiblesParaCuenta(
            Long clinicaId,
            TipoInventarioFisicoHijo tipo,
            String buscar,
            Pageable pageable) {
        String query = buscar == null ? "" : buscar.trim();
        return itemRepository.buscarDisponiblesParaCuenta(clinicaId, tipo, query, pageable);
    }

    @Transactional(readOnly = true)
    public InventarioFisicoHijoItem obtener(Long clinicaId, TipoInventarioFisicoHijo tipo, Long itemId) {
        return itemRepository.findByIdAndClinica_IdAndTipo(itemId, clinicaId, tipo)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el item en " + tipo.getLabel() + "."));
    }

    @Transactional(readOnly = true)
    public Set<Long> obtenerParentIdsVinculados(TipoInventarioFisicoHijo tipo) {
        return new HashSet<>(itemRepository.findParentMedicamentoIdsByTipo(tipo));
    }

    @Transactional
    public InventarioFisicoHijoItem asegurarVinculo(Long clinicaId,
                                                     Long parentMedicamentoId,
                                                     TipoInventarioFisicoHijo tipo) {
        Medicamento parent = obtenerPadreParaActualizar(clinicaId, parentMedicamentoId);
        return itemRepository.findForUpdateByParent(parentMedicamentoId, clinicaId, tipo)
                .orElseGet(() -> {
                    InventarioFisicoHijoItem item = new InventarioFisicoHijoItem();
                    item.setClinica(parent.getClinica());
                    item.setParentMedicamento(parent);
                    item.setTipo(tipo);
                    item.setStockActual(0);
                    item.setStockMinimo(parent.getStockMinimo() != null ? parent.getStockMinimo() : 0);
                    item.setAlertasActivas(false);
                    return itemRepository.save(item);
                });
    }

    @Transactional
    public InventarioFisicoHijoItem moverDesdeFarmaciaGeneral(Long clinicaId,
                                                               Long parentMedicamentoId,
                                                               TipoInventarioFisicoHijo tipo,
                                                               int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        }
        Medicamento parent = obtenerPadreParaActualizar(clinicaId, parentMedicamentoId);
        int disponible = parent.getStockActual() != null ? parent.getStockActual() : 0;
        if (disponible < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente en Farmacia General. Disponible: " + disponible);
        }

        InventarioFisicoHijoItem item = asegurarVinculo(clinicaId, parentMedicamentoId, tipo);
        item.setStockActual(stock(item) + cantidad);
        item.setAlertasActivas(true);
        parent.setStockActual(disponible - cantidad);
        medicamentoRepository.save(parent);
        return itemRepository.save(item);
    }

    @Transactional
    public void devolverAFarmaciaGeneral(Long clinicaId,
                                         Long parentMedicamentoId,
                                         TipoInventarioFisicoHijo tipo,
                                         int cantidad) {
        if (cantidad <= 0) return;
        Medicamento parent = obtenerPadreParaActualizar(clinicaId, parentMedicamentoId);
        InventarioFisicoHijoItem item = itemRepository
                .findForUpdateByParent(parentMedicamentoId, clinicaId, tipo)
                .orElseThrow(() -> new IllegalArgumentException("No existe vínculo con " + tipo.getLabel() + "."));
        int actual = stock(item);
        if (actual < cantidad) {
            throw new IllegalArgumentException("No se puede devolver más de lo existente en " + tipo.getLabel() + ".");
        }
        item.setStockActual(actual - cantidad);
        parent.setStockActual((parent.getStockActual() != null ? parent.getStockActual() : 0) + cantidad);
        itemRepository.save(item);
        medicamentoRepository.save(parent);
    }

    @Transactional
    public void validarDevolucionAFarmaciaGeneral(Long clinicaId,
                                                   Long parentMedicamentoId,
                                                   TipoInventarioFisicoHijo tipo,
                                                   int cantidad) {
        if (cantidad <= 0) return;
        obtenerPadreParaActualizar(clinicaId, parentMedicamentoId);
        InventarioFisicoHijoItem item = itemRepository
                .findForUpdateByParent(parentMedicamentoId, clinicaId, tipo)
                .orElseThrow(() -> new IllegalArgumentException("No existe vínculo con " + tipo.getLabel() + "."));
        int actual = stock(item);
        if (actual < cantidad) {
            throw new IllegalArgumentException(
                    "Stock insuficiente en " + tipo.getLabel() + ". Requerido: " + cantidad
                            + ", disponible: " + actual + ".");
        }
    }

    @Transactional
    public void ajustarObjetivo(Long clinicaId,
                                Long parentMedicamentoId,
                                TipoInventarioFisicoHijo tipo,
                                int objetivoFinal) {
        if (objetivoFinal < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        InventarioFisicoHijoItem item = asegurarVinculo(clinicaId, parentMedicamentoId, tipo);
        int delta = objetivoFinal - stock(item);
        if (delta > 0) {
            moverDesdeFarmaciaGeneral(clinicaId, parentMedicamentoId, tipo, delta);
        } else if (delta < 0) {
            devolverAFarmaciaGeneral(clinicaId, parentMedicamentoId, tipo, Math.abs(delta));
        }
    }

    @Transactional
    public InventarioFisicoHijoItem ajustarFisico(Long clinicaId,
                                                   TipoInventarioFisicoHijo tipo,
                                                   Long itemId,
                                                   int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        InventarioFisicoHijoItem item = obtenerParaActualizar(clinicaId, tipo, itemId);
        item.setStockActual(cantidad);
        if (cantidad > 0) item.setAlertasActivas(true);
        return itemRepository.save(item);
    }

    @Transactional
    public InventarioFisicoHijoItem consumirParaCuenta(Long clinicaId,
                                                       TipoInventarioFisicoHijo tipo,
                                                       Long itemId,
                                                       int cantidad) {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
        InventarioFisicoHijoItem item = obtenerParaActualizar(clinicaId, tipo, itemId);
        item.getParentMedicamento().validarDisponible();
        int disponible = stock(item);
        if (disponible < cantidad) {
            throw new IllegalStateException("Stock insuficiente en " + tipo.getLabel() + ". Disponible: " + disponible);
        }
        item.setStockActual(disponible - cantidad);
        return itemRepository.save(item);
    }

    @Transactional
    public InventarioFisicoHijoItem consumirParaCuenta(TipoInventarioFisicoHijo tipo, Long itemId, int cantidad) {
        return consumirParaCuenta(obtenerClinicaAutenticadaId(), tipo, itemId, cantidad);
    }

    @Transactional
    public void devolverDesdeCuenta(Long clinicaId,
                                    TipoInventarioFisicoHijo tipo,
                                    Long itemId,
                                    int cantidad) {
        if (cantidad <= 0) return;
        InventarioFisicoHijoItem item = obtenerParaActualizar(clinicaId, tipo, itemId);
        item.setStockActual(stock(item) + cantidad);
        item.setAlertasActivas(true);
        itemRepository.save(item);
    }

    @Transactional
    public void devolverDesdeCuenta(TipoInventarioFisicoHijo tipo, Long itemId, int cantidad) {
        devolverDesdeCuenta(obtenerClinicaAutenticadaId(), tipo, itemId, cantidad);
    }

    @Transactional
    public void actualizarMinimo(Long clinicaId,
                                 TipoInventarioFisicoHijo tipo,
                                 Long itemId,
                                 int minimo) {
        InventarioFisicoHijoItem item = obtenerParaActualizar(clinicaId, tipo, itemId);
        item.setStockMinimo(Math.max(minimo, 0));
        itemRepository.save(item);
    }

    @Transactional
    public void aplicarImportacion(Long clinicaId,
                                   TipoInventarioFisicoHijo tipo,
                                   Map<Long, Integer> objetivos,
                                   boolean sustituir) {
        Map<Long, Integer> valores = objetivos != null ? objetivos : Map.of();
        if (sustituir) {
            for (InventarioFisicoHijoItem item : listar(clinicaId, tipo, null)) {
                Long parentId = item.getParentMedicamento().getId();
                ajustarObjetivo(clinicaId, parentId, tipo, valores.getOrDefault(parentId, 0));
            }
            return;
        }
        for (Map.Entry<Long, Integer> objetivo : valores.entrySet()) {
            if (objetivo.getValue() != null && objetivo.getValue() > 0) {
                moverDesdeFarmaciaGeneral(clinicaId, objetivo.getKey(), tipo, objetivo.getValue());
            }
        }
    }

    @Transactional
    public void sincronizarPadre(Long clinicaId, Long parentMedicamentoId) {
        for (TipoInventarioFisicoHijo tipo : TipoInventarioFisicoHijo.values()) {
            asegurarVinculo(clinicaId, parentMedicamentoId, tipo);
        }
    }

    @Transactional
    public void eliminarPorPadre(Long clinicaId, Long parentMedicamentoId) {
        itemRepository.deleteByParentMedicamento_IdAndClinica_Id(parentMedicamentoId, clinicaId);
    }

    private Medicamento obtenerPadre(Long clinicaId, Long parentMedicamentoId) {
        Medicamento parent = medicamentoRepository.findByIdAndClinica_Id(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));
        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }
        if (parent.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");
        return parent;
    }

    private Medicamento obtenerPadreParaActualizar(Long clinicaId, Long parentMedicamentoId) {
        Medicamento parent = medicamentoRepository.findForUpdateByIdAndClinicaId(parentMedicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento padre en Farmacia General."));
        if (parent.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El medicamento seleccionado no pertenece a Farmacia General.");
        }
        if (parent.isEliminado()) throw new IllegalArgumentException("El medicamento fue retirado.");
        return parent;
    }

    private InventarioFisicoHijoItem obtenerParaActualizar(Long clinicaId,
                                                            TipoInventarioFisicoHijo tipo,
                                                            Long itemId) {
        return itemRepository.findForUpdate(itemId, clinicaId, tipo)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el item en " + tipo.getLabel() + "."));
    }

    private Long obtenerClinicaAutenticadaId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new IllegalStateException("No se pudo validar la clínica del usuario autenticado.");
        }
        return usuarioRepository.findByUsernameNormalized(auth.getName())
                .filter(usuario -> usuario.getClinica() != null && usuario.getClinica().getId() != null)
                .map(usuario -> usuario.getClinica().getId())
                .orElseThrow(() -> new IllegalStateException("No se pudo validar la clínica del usuario autenticado."));
    }

    private int stock(InventarioFisicoHijoItem item) {
        return item.getStockActual() != null ? item.getStockActual() : 0;
    }
}
