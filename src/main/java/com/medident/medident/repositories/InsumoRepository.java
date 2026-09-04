package com.medident.medident.repositories;

import com.medident.medident.model.Insumo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    List<Insumo> findByClinica_IdOrderByTituloAsc(Long clinicaId);
    Page<Insumo> findByClinica_IdOrderByTituloAsc(Long clinicaId, Pageable pageable);

    @Query(value = """
            select i from Insumo i
            where i.clinica.id = :clinicaId
              and (
                    lower(coalesce(i.titulo, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.descripcion, '')) like lower(concat('%', :q, '%'))
              )
            order by lower(coalesce(i.titulo, '')) asc, i.id asc
            """,
            countQuery = """
            select count(i) from Insumo i
            where i.clinica.id = :clinicaId
              and (
                    lower(coalesce(i.titulo, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.descripcion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    Page<Insumo> buscar(@Param("clinicaId") Long clinicaId,
                        @Param("q") String q,
                        Pageable pageable);

    @Query(value = """
            select i from Insumo i
            where i.clinica.id = :clinicaId
              and i.activo = true
              and (
                    lower(coalesce(i.titulo, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.descripcion, '')) like lower(concat('%', :q, '%'))
              )
            order by lower(coalesce(i.titulo, '')) asc, i.id asc
            """,
            countQuery = """
            select count(i) from Insumo i
            where i.clinica.id = :clinicaId
              and i.activo = true
              and (
                    lower(coalesce(i.titulo, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.descripcion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    List<Insumo> buscarActivos(@Param("clinicaId") Long clinicaId,
                               @Param("q") String q,
                               Pageable pageable);

    List<Insumo> findByClinica_IdAndActivoTrueAndIdIn(Long clinicaId, Collection<Long> ids);
    List<Insumo> findByClinica_IdAndActivoTrueOrderByTituloAsc(Long clinicaId);
    List<Insumo> findByActivoTrueOrderByTituloAsc();

    Optional<Insumo> findByIdAndClinica_Id(Long id, Long clinicaId);

    List<Insumo> findTop10ByClinica_IdAndActivoTrueOrderByTituloAsc(Long clinicaId);

    List<Insumo> findTop10ByActivoTrueOrderByTituloAsc();

    List<Insumo> findTop10ByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(Long clinicaId, String q);

    List<Insumo> findTop10ByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(String q);

    List<Insumo> findByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(Long clinicaId, String q);

    List<Insumo> findByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(String q);
}
