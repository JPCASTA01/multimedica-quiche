package com.medident.medident.repositories;

import com.medident.medident.model.HistorialMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialMedicoRepository extends JpaRepository<HistorialMedico, Long> {

    List<HistorialMedico> findByPacienteId(Long pacienteId);
}
