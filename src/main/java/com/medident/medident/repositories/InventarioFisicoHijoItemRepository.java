package com.medident.medident.repositories;

import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioFisicoHijoItemRepository extends JpaRepository<InventarioFisicoHijoItem, Long> {

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    @Query("select i from InventarioFisicoHijoItem i where i.clinica.id = :clinicaId and i.tipo = :tipo and i.parentMedicamento.eliminado = false order by i.parentMedicamento.nombre asc")
    List<InventarioFisicoHijoItem> findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
            Long clinicaId,
            TipoInventarioFisicoHijo tipo
    );

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    @Query("select i from InventarioFisicoHijoItem i where i.clinica.id = :clinicaId and i.tipo = :tipo and i.parentMedicamento.eliminado = false order by i.parentMedicamento.nombre asc")
    Page<InventarioFisicoHijoItem> findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
            Long clinicaId,
            TipoInventarioFisicoHijo tipo,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    @Query("""
            select i from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.parentMedicamento.eliminado = false
              and (
                    lower(i.parentMedicamento.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.parentMedicamento.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by i.parentMedicamento.nombre asc
            """)
    List<InventarioFisicoHijoItem> buscar(
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo,
            @Param("q") String q
    );

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    @Query(value = """
            select i from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.parentMedicamento.eliminado = false
              and (
                    lower(i.parentMedicamento.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.parentMedicamento.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by i.parentMedicamento.nombre asc, i.id asc
            """,
            countQuery = """
            select count(i) from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.parentMedicamento.eliminado = false
              and (
                    lower(i.parentMedicamento.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.parentMedicamento.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    Page<InventarioFisicoHijoItem> buscar(
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo,
            @Param("q") String q,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"parentMedicamento"})
    @Query(value = """
            select i from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.parentMedicamento.activo = true
              and coalesce(i.stockActual, 0) > 0
              and (
                    :q = ''
                 or lower(i.parentMedicamento.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.parentMedicamento.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by i.parentMedicamento.nombre asc, i.id asc
            """,
            countQuery = """
            select count(i) from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.parentMedicamento.activo = true
              and coalesce(i.stockActual, 0) > 0
              and (
                    :q = ''
                 or lower(i.parentMedicamento.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.parentMedicamento.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    List<InventarioFisicoHijoItem> buscarDisponiblesParaCuenta(
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo,
            @Param("q") String q,
            Pageable pageable);

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    Optional<InventarioFisicoHijoItem> findByIdAndClinica_IdAndTipo(
            Long id,
            Long clinicaId,
            TipoInventarioFisicoHijo tipo
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InventarioFisicoHijoItem i
            where i.id = :id
              and i.clinica.id = :clinicaId
              and i.tipo = :tipo
            """)
    Optional<InventarioFisicoHijoItem> findForUpdate(
            @Param("id") Long id,
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo
    );

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    Optional<InventarioFisicoHijoItem> findByIdAndTipo(Long id, TipoInventarioFisicoHijo tipo);

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    Optional<InventarioFisicoHijoItem> findByParentMedicamento_IdAndClinica_IdAndTipo(
            Long parentMedicamentoId,
            Long clinicaId,
            TipoInventarioFisicoHijo tipo
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InventarioFisicoHijoItem i
            where i.parentMedicamento.id = :parentMedicamentoId
              and i.clinica.id = :clinicaId
              and i.tipo = :tipo
            """)
    Optional<InventarioFisicoHijoItem> findForUpdateByParent(
            @Param("parentMedicamentoId") Long parentMedicamentoId,
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo
    );

    @Query("""
            select i.parentMedicamento.id
            from InventarioFisicoHijoItem i
            where i.tipo = :tipo
            """)
    List<Long> findParentMedicamentoIdsByTipo(@Param("tipo") TipoInventarioFisicoHijo tipo);

    @EntityGraph(attributePaths = {"parentMedicamento", "parentMedicamento.proveedor", "clinica"})
    @Query("""
            select i from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.alertasActivas = true
              and i.parentMedicamento.activo = true
              and i.stockActual <= i.stockMinimo
            order by i.stockActual asc, i.parentMedicamento.nombre asc
            """)
    List<InventarioFisicoHijoItem> findAlertasActivas(
            @Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo
    );
    @Query("""
            select i.id from InventarioFisicoHijoItem i
            where i.clinica.id = :clinicaId
              and i.tipo = :tipo
              and i.alertasActivas = true
              and i.parentMedicamento.activo = true
              and i.stockActual <= i.stockMinimo
             and not exists (select d.id from AlertaStockDescartada d where d.inventarioOrigen = :origen and d.referenciaId = i.id)
            """)
    List<Long> buscarPrimeraAlertaVisible(@Param("clinicaId") Long clinicaId,
            @Param("tipo") TipoInventarioFisicoHijo tipo,
 @Param("origen") com.medident.medident.model.AlertaStockDescartada.InventarioOrigen origen,
 org.springframework.data.domain.Pageable limite);


    void deleteByParentMedicamento_IdAndClinica_Id(Long parentMedicamentoId, Long clinicaId);
}
