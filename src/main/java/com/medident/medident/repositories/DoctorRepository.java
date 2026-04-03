package com.medident.medident.repositories;

import com.medident.medident.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findAllByOrderByNombreAsc();

    List<Doctor> findByActivoTrueOrderByNombreAsc();

    List<Doctor> findByNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);

    Optional<Doctor> findFirstByColegiadoIgnoreCase(String colegiado);

    Optional<Doctor> findFirstByCorreoIgnoreCase(String correo);
}