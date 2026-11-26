package com.medident.medident.repositories;

import com.medident.medident.model.InventarioSalaOperaciones;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioSalaOperacionesRepository extends JpaRepository<InventarioSalaOperaciones, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InventarioSalaOperaciones i where i.id = :id")
    Optional<InventarioSalaOperaciones> findForUpdateById(@Param("id") Long id);

    @Query("""
            select i from InventarioSalaOperaciones i
            where (
                    lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.lote, '')) like lower(concat('%', :q, '%'))
            )
            order by i.nombre asc
            """)
    List<InventarioSalaOperaciones> buscarEnInventario(@Param("q") String q);

    @Query("""
            select i from InventarioSalaOperaciones i
            where lower(i.nombre) = lower(:nombre)
              and lower(coalesce(i.presentacion, '')) = lower(coalesce(:presentacion, ''))
            """)
    Optional<InventarioSalaOperaciones> findForImport(@Param("nombre") String nombre,
                                                      @Param("presentacion") String presentacion);

    @Query("""
            select i from InventarioSalaOperaciones i
            where i.activo = true
              and coalesce(i.stockActual, 0) <= coalesce(i.stockMinimo, 0)
              and coalesce(i.stockMinimo, 0) > 0
            order by
              case when i.stockActual is null then 0 else i.stockActual end asc,
              i.nombre asc
            """)
    List<InventarioSalaOperaciones> findAlertasStockActivas();

    List<InventarioSalaOperaciones> findByActivoTrueOrderByNombreAsc();

    List<InventarioSalaOperaciones> findTop10ByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);

    Optional<InventarioSalaOperaciones> findByParentMedicamentoId(Long parentMedicamentoId);

    @Query("""
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
            order by i.nombre asc
            """)
    List<InventarioSalaOperaciones> findAllByClinicaId(@Param("clinicaId") Long clinicaId);

    @Query(value = """
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
            order by i.nombre asc, i.id asc
            """,
            countQuery = """
            select count(i) from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
            """)
    Page<InventarioSalaOperaciones> findAllByClinicaId(@Param("clinicaId") Long clinicaId,
                                                       Pageable pageable);

    @Query("""
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and (
                    lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.lote, '')) like lower(concat('%', :q, '%'))
              )
            order by i.nombre asc
            """)
    List<InventarioSalaOperaciones> buscarEnInventarioPorClinica(@Param("clinicaId") Long clinicaId, @Param("q") String q);

    @Query(value = """
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and (
                    lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.lote, '')) like lower(concat('%', :q, '%'))
              )
            order by i.nombre asc, i.id asc
            """,
            countQuery = """
            select count(i) from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m where m.eliminado = false and m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and (
                    lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.lote, '')) like lower(concat('%', :q, '%'))
              )
            """)
    Page<InventarioSalaOperaciones> buscarEnInventarioPorClinica(@Param("clinicaId") Long clinicaId,
                                                                 @Param("q") String q,
                                                                 Pageable pageable);

    @Query(value = """
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m
                where m.eliminado = false and m.clinica.id = :clinicaId
                  and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and i.activo = true
              and coalesce(i.stockActual, 0) > 0
              and (
                    :q = ''
                 or lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by i.nombre asc, i.id asc
            """,
            countQuery = """
            select count(i) from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m
                where m.eliminado = false and m.clinica.id = :clinicaId
                  and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and i.activo = true
              and coalesce(i.stockActual, 0) > 0
              and (
                    :q = ''
                 or lower(i.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(i.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    List<InventarioSalaOperaciones> buscarDisponiblesParaCuenta(
            @Param("clinicaId") Long clinicaId,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m
                where m.eliminado = false and m.clinica.id = :clinicaId
                  and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and i.activo = true
              and coalesce(i.stockActual, 0) <= coalesce(i.stockMinimo, 0)
              and coalesce(i.stockMinimo, 0) > 0
            order by coalesce(i.stockActual, 0) asc, i.nombre asc
            """)
    List<InventarioSalaOperaciones> findAlertasStockActivas(@Param("clinicaId") Long clinicaId);
    @Query("""
            select i.id from InventarioSalaOperaciones i
            where i.parentMedicamentoId in (
                select m.id from Medicamento m
                where m.eliminado = false and m.clinica.id = :clinicaId
                  and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
            )
              and i.activo = true
              and coalesce(i.stockActual, 0) <= coalesce(i.stockMinimo, 0)
              and coalesce(i.stockMinimo, 0) > 0
             and not exists (select d.id from AlertaStockDescartada d where d.inventarioOrigen = :origen and d.referenciaId = i.id)
            """)
    List<Long> buscarPrimeraAlertaVisible(@Param("clinicaId") Long clinicaId,
 @Param("origen") com.medident.medident.model.AlertaStockDescartada.InventarioOrigen origen,
 org.springframework.data.domain.Pageable limite);


    @Query("""
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId = :parentMedicamentoId
              and i.parentMedicamentoId in (
                select m.id from Medicamento m where m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
              )
            """)
    Optional<InventarioSalaOperaciones> findByParentMedicamentoIdAndClinicaId(@Param("parentMedicamentoId") Long parentMedicamentoId,
                                                                               @Param("clinicaId") Long clinicaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from InventarioSalaOperaciones i
            where i.parentMedicamentoId = :parentMedicamentoId
              and i.parentMedicamentoId in (
                select m.id from Medicamento m where m.clinica.id = :clinicaId and m.tipoFarmacia = com.medident.medident.model.TipoFarmacia.INTERNA
              )
            """)
    Optional<InventarioSalaOperaciones> findForUpdateByParentMedicamentoIdAndClinicaId(
            @Param("parentMedicamentoId") Long parentMedicamentoId,
            @Param("clinicaId") Long clinicaId);

    @Query("""
            select distinct i.parentMedicamentoId
            from InventarioSalaOperaciones i
            where i.parentMedicamentoId is not null
            """)
    List<Long> findParentMedicamentoIdsVinculados();
}
