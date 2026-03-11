package com.medident.medident.repositories;

import com.medident.medident.model.ConsentimientoInformado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConsentimientoInformadoRepository extends JpaRepository<ConsentimientoInformado, Long> {

}