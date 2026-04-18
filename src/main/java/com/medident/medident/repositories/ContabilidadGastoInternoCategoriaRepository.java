package com.medident.medident.repositories;

import com.medident.medident.model.ContabilidadGastoInternoCategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContabilidadGastoInternoCategoriaRepository extends JpaRepository<ContabilidadGastoInternoCategoria, Long> {

    List<ContabilidadGastoInternoCategoria> findAllByOrderByNombreAsc();

    Optional<ContabilidadGastoInternoCategoria> findByNombreIgnoreCase(String nombre);
}
