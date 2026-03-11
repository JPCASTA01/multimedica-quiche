package com.medident.medident.repositories;

import com.medident.medident.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    List<Proveedor> findByClinica_Id(Long clinicaId);
}
