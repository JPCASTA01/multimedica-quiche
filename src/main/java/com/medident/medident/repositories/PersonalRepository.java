package com.medident.medident.repositories;

import com.medident.medident.model.Personal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalRepository extends JpaRepository<Personal, Long> {

    List<Personal> findAllByOrderByNombreAsc();

    List<Personal> findByActivoTrueOrderByNombreAsc();

    List<Personal> findByNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);

    Optional<Personal> findFirstByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);
}
