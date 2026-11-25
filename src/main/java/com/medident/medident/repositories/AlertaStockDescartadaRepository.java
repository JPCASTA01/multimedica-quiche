package com.medident.medident.repositories;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.AlertaStockDescartada.InventarioOrigen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlertaStockDescartadaRepository extends JpaRepository<AlertaStockDescartada, Long> {

    Optional<AlertaStockDescartada> findByAlertaKey(String alertaKey);

    boolean existsByAlertaKey(String alertaKey);

    @Query("select a.alertaKey from AlertaStockDescartada a where a.inventarioOrigen = ?1 and a.referenciaId in ?2")
    List<String> buscarClavesDescartadas(InventarioOrigen origen, Collection<Long> referencias);

    List<AlertaStockDescartada> findAllByInventarioOrigen(InventarioOrigen inventarioOrigen);

    List<AlertaStockDescartada> findAllByInventarioOrigenAndReferenciaIdIn(
            InventarioOrigen inventarioOrigen,
            Collection<Long> referenciaIds
    );

    void deleteByAlertaKey(String alertaKey);

    void deleteAllByInventarioOrigen(InventarioOrigen inventarioOrigen);

    void deleteAllByInventarioOrigenAndReferenciaIdIn(
            InventarioOrigen inventarioOrigen,
            Collection<Long> referenciaIds
    );
}
