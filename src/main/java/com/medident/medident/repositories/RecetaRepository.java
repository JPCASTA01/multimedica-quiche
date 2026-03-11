package com.medident.medident.repositories;

import com.medident.medident.model.Receta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecetaRepository extends JpaRepository<Receta, Long> {

    List<Receta> findByPacienteId(Long pacienteId);
}
