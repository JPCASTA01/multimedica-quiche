package com.medident.medident.repositories;

import com.medident.medident.model.AlertaStockDescartada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AlertaStockDescartadaRepository extends JpaRepository<AlertaStockDescartada, Long> {

    Optional<AlertaStockDescartada> findByMedicamento_Id(Long medicamentoId);

    void deleteByMedicamento_Id(Long medicamentoId);
}