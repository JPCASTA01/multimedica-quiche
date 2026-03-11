package com.medident.medident.repositories;

import com.medident.medident.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    // (Lo que ya tenias)
    List<Paciente> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCaseOrDpiContainingIgnoreCase(
            String nombres,
            String apellidos,
            String dpi
    );

    // ✅ DPI (global)
    Optional<Paciente> findByDpi(String dpi);

    // ✅ DPI por clínica
    Optional<Paciente> findByDpiAndClinica_Id(String dpi, Long clinicaId);

    // ✅ Para Citas (filtrado por clinica)
    List<Paciente> findByClinica_IdOrderByNombresAsc(Long clinicaId);

    // ✅ NUEVO: listado por ID ASC (1,2,3…)
    List<Paciente> findByClinica_IdOrderByIdAsc(Long clinicaId);

    // ✅ Para seguridad / consistencia por clinica
    Optional<Paciente> findByIdAndClinica_Id(Long id, Long clinicaId);

    // ✅ Buscador completo por clínica (orden por ID ASC)
    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and (
                  lower(p.nombres) like lower(concat('%', :q, '%'))
               or lower(p.apellidos) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.dpi, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.telefono, '')) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.email, '')) like lower(concat('%', :q, '%'))
             )
           order by p.id asc
           """)
    List<Paciente> searchByClinica(@Param("clinicaId") Long clinicaId, @Param("q") String q);
}