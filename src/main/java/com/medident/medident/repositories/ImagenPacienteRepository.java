package com.medident.medident.repositories;

import com.medident.medident.model.ImagenPaciente;
import com.medident.medident.model.TipoImagen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImagenPacienteRepository extends JpaRepository<ImagenPaciente, Long> {

    // Buscar todas las imágenes de un paciente por tipo (LABORATORIO o VARIA)
    List<ImagenPaciente> findByPacienteIdAndTipo(Long pacienteId, TipoImagen tipo);
}
