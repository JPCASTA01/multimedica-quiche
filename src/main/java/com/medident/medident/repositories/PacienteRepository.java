package com.medident.medident.repositories;

import com.medident.medident.model.Paciente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    List<Paciente> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCaseOrDpiContainingIgnoreCase(
            String nombres,
            String apellidos,
            String dpi
    );

    Optional<Paciente> findByDpi(String dpi);

    Optional<Paciente> findByDpiAndClinica_Id(String dpi, Long clinicaId);

    List<Paciente> findByClinica_IdOrderByNombresAsc(Long clinicaId);

    List<Paciente> findByClinica_IdOrderByIdAsc(Long clinicaId);

    Page<Paciente> findByClinica_Id(Long clinicaId, Pageable pageable);

    Page<Paciente> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCaseOrDpiContainingIgnoreCase(
            String nombres,
            String apellidos,
            String dpi,
            Pageable pageable
    );

    Optional<Paciente> findByIdAndClinica_Id(Long id, Long clinicaId);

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
           """)
    Page<Paciente> searchByClinica(@Param("clinicaId") Long clinicaId,
                                   @Param("q") String q,
                                   Pageable pageable);

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and p.dpi is not null
             and trim(p.dpi) <> ''
             and lower(trim(p.dpi)) = lower(trim(:dpi))
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorDpi(@Param("clinicaId") Long clinicaId, @Param("dpi") String dpi);

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and lower(trim(coalesce(p.nombres, ''))) = lower(trim(:nombres))
             and lower(trim(coalesce(p.apellidos, ''))) = lower(trim(:apellidos))
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorNombreCompleto(
            @Param("clinicaId") Long clinicaId,
            @Param("nombres") String nombres,
            @Param("apellidos") String apellidos
    );

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and lower(trim(coalesce(p.nombres, ''))) = lower(trim(:nombres))
             and lower(trim(coalesce(p.apellidos, ''))) = lower(trim(:apellidos))
             and lower(trim(coalesce(p.telefono, ''))) = lower(trim(:telefono))
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorNombreYTelefono(
            @Param("clinicaId") Long clinicaId,
            @Param("nombres") String nombres,
            @Param("apellidos") String apellidos,
            @Param("telefono") String telefono
    );

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and lower(trim(coalesce(p.nombres, ''))) = lower(trim(:nombres))
             and lower(trim(coalesce(p.apellidos, ''))) = lower(trim(:apellidos))
             and lower(trim(coalesce(p.email, ''))) = lower(trim(:email))
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorNombreYEmail(
            @Param("clinicaId") Long clinicaId,
            @Param("nombres") String nombres,
            @Param("apellidos") String apellidos,
            @Param("email") String email
    );

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and lower(trim(coalesce(p.nombres, ''))) = lower(trim(:nombres))
             and lower(trim(coalesce(p.apellidos, ''))) = lower(trim(:apellidos))
             and p.fechaNacimiento = :fechaNacimiento
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorNombreYFechaNacimiento(
            @Param("clinicaId") Long clinicaId,
            @Param("nombres") String nombres,
            @Param("apellidos") String apellidos,
            @Param("fechaNacimiento") LocalDate fechaNacimiento
    );

    @Query("""
           select p
           from Paciente p
           where p.clinica.id = :clinicaId
             and lower(trim(coalesce(p.nombres, ''))) = lower(trim(:nombres))
             and lower(trim(coalesce(p.apellidos, ''))) = lower(trim(:apellidos))
             and p.edad = :edad
           order by p.id asc
           """)
    List<Paciente> findDuplicadosPorNombreYEdad(
            @Param("clinicaId") Long clinicaId,
            @Param("nombres") String nombres,
            @Param("apellidos") String apellidos,
            @Param("edad") Integer edad
    );
}
