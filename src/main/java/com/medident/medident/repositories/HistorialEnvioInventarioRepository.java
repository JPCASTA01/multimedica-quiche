package com.medident.medident.repositories;

import com.medident.medident.model.HistorialEnvioInventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEnvioInventarioRepository extends JpaRepository<HistorialEnvioInventario, Long> {

    List<HistorialEnvioInventario> findByClinica_IdOrderByFechaEnvioDescIdDesc(Long clinicaId);
}
