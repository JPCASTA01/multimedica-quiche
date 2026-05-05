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

    String NORMALIZE_FROM = "\u00e1\u00e9\u00ed\u00f3\u00fa\u00e4\u00eb\u00ef\u00f6\u00fc\u00e0\u00e8\u00ec\u00f2\u00f9\u00e2\u00ea\u00ee\u00f4\u00fb\u00e3\u00f5\u00f1";
    String NORMALIZE_TO = "aeiouaeiouaeiouaeiouaon";

    String QN_NOMBRES = "replace(translate(lower(coalesce(p.nombres, '')), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";
    String QN_APELLIDOS = "replace(translate(lower(coalesce(p.apellidos, '')), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";
    String QN_NOMBRE_COMPLETO = "replace(translate(lower(concat(coalesce(p.nombres, ''), coalesce(p.apellidos, ''))), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";
    String QN_DPI = "replace(translate(lower(coalesce(p.dpi, '')), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";
    String QN_TELEFONO = "replace(translate(lower(coalesce(p.telefono, '')), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";
    String QN_EMAIL = "replace(translate(lower(coalesce(p.email, '')), '" + NORMALIZE_FROM + "', '" + NORMALIZE_TO + "'), ' ', '')";

    String SEARCH_MATCH = "("
            + QN_NOMBRES + " like concat('%', :qNormalizada, '%')"
            + " or " + QN_APELLIDOS + " like concat('%', :qNormalizada, '%')"
            + " or " + QN_NOMBRE_COMPLETO + " like concat('%', :qNormalizada, '%')"
            + " or " + QN_DPI + " like concat('%', :qNormalizada, '%')"
            + " or " + QN_TELEFONO + " like concat('%', :qNormalizada, '%')"
            + " or " + QN_EMAIL + " like concat('%', :qNormalizada, '%')"
            + ")";

    String SEARCH_NORMALIZED_SQL = "select p.* from pacientes p where " + SEARCH_MATCH + " order by p.id asc";
    String SEARCH_NORMALIZED_PAGE_SQL = "select p.* from pacientes p where " + SEARCH_MATCH;
    String SEARCH_NORMALIZED_COUNT_SQL = "select count(*) from pacientes p where " + SEARCH_MATCH;

    String SEARCH_BY_CLINICA_SQL = "select p.* from pacientes p where p.clinica_id = :clinicaId and " + SEARCH_MATCH + " order by p.id asc";
    String SEARCH_BY_CLINICA_PAGE_SQL = "select p.* from pacientes p where p.clinica_id = :clinicaId and " + SEARCH_MATCH;
    String SEARCH_BY_CLINICA_COUNT_SQL = "select count(*) from pacientes p where p.clinica_id = :clinicaId and " + SEARCH_MATCH;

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

    @Query(value = SEARCH_NORMALIZED_SQL, nativeQuery = true)
    List<Paciente> searchNormalized(@Param("qNormalizada") String qNormalizada);

    @Query(value = SEARCH_NORMALIZED_PAGE_SQL, countQuery = SEARCH_NORMALIZED_COUNT_SQL, nativeQuery = true)
    Page<Paciente> searchNormalized(@Param("qNormalizada") String qNormalizada, Pageable pageable);

    Optional<Paciente> findByIdAndClinica_Id(Long id, Long clinicaId);

    @Query(value = SEARCH_BY_CLINICA_SQL, nativeQuery = true)
    List<Paciente> searchByClinica(@Param("clinicaId") Long clinicaId, @Param("qNormalizada") String qNormalizada);

    @Query(value = SEARCH_BY_CLINICA_PAGE_SQL, countQuery = SEARCH_BY_CLINICA_COUNT_SQL, nativeQuery = true)
    Page<Paciente> searchByClinica(@Param("clinicaId") Long clinicaId,
                                   @Param("qNormalizada") String qNormalizada,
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
