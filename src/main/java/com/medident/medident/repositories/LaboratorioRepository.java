package com.medident.medident.repositories;

import com.medident.medident.model.Laboratorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface LaboratorioRepository extends JpaRepository<Laboratorio, Long> {

    @Query("""
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc
           """)
    List<Laboratorio> findListado(@Param("clinicaId") Long clinicaId);

    @Query(value = """
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc,
                    l.id asc
           """,
           countQuery = "select count(l) from Laboratorio l where l.clinica.id = :clinicaId")
    Page<Laboratorio> findListado(@Param("clinicaId") Long clinicaId, Pageable pageable);

    Optional<Laboratorio> findByIdAndClinica_Id(Long id, Long clinicaId);

    @Query("""
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and l.activo = true
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc
           """)
    List<Laboratorio> findActivosListado(@Param("clinicaId") Long clinicaId);

    List<Laboratorio> findTop5ByClinica_IdAndActivoTrueOrderByNombreAsc(Long clinicaId);

    List<Laboratorio> findTop10ByClinica_IdAndActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(Long clinicaId, String q);

    @Query("""
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and (
                  lower(coalesce(l.nombre, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.descripcion, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.categoria, '')) like lower(concat('%', :q, '%'))
             )
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc
           """)
    List<Laboratorio> buscarEnLaboratorios(@Param("clinicaId") Long clinicaId,
                                           @Param("q") String q);

    @Query(value = """
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and (
                  lower(coalesce(l.nombre, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.descripcion, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.categoria, '')) like lower(concat('%', :q, '%'))
             )
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc,
                    l.id asc
           """,
           countQuery = """
           select count(l)
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and (
                  lower(coalesce(l.nombre, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.descripcion, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.categoria, '')) like lower(concat('%', :q, '%'))
             )
           """)
    Page<Laboratorio> buscarEnLaboratorios(@Param("clinicaId") Long clinicaId,
                                           @Param("q") String q,
                                           Pageable pageable);

    @Query(value = """
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and l.activo = true
             and (
                  lower(coalesce(l.nombre, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.descripcion, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.categoria, '')) like lower(concat('%', :q, '%'))
             )
           order by lower(coalesce(l.categoria, '')) asc,
                    lower(coalesce(l.nombre, '')) asc,
                    l.id asc
           """,
           countQuery = """
           select count(l)
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and l.activo = true
             and (
                  lower(coalesce(l.nombre, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.descripcion, '')) like lower(concat('%', :q, '%'))
                  or lower(coalesce(l.categoria, '')) like lower(concat('%', :q, '%'))
             )
           """)
    List<Laboratorio> buscarActivos(@Param("clinicaId") Long clinicaId,
                                    @Param("q") String q,
                                    Pageable pageable);

    List<Laboratorio> findByClinica_IdAndActivoTrueAndIdIn(Long clinicaId, Collection<Long> ids);

    @Query("""
           select l
           from Laboratorio l
           where l.clinica.id = :clinicaId
             and lower(trim(l.nombre)) = lower(trim(:nombre))
             and lower(trim(coalesce(l.categoria, ''))) = lower(trim(coalesce(:categoria, '')))
           """)
    Optional<Laboratorio> findForImport(@Param("clinicaId") Long clinicaId,
                                        @Param("nombre") String nombre,
                                        @Param("categoria") String categoria);
}
