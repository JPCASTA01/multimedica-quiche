package com.medident.medident.repositories;

import com.medident.medident.model.InventarioEnfermeriaItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioEnfermeriaItemRepository extends JpaRepository<InventarioEnfermeriaItem, Long> {

    @Query("""
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false
            order by m.nombre asc
            """)
    List<InventarioEnfermeriaItem> findAllConMedicamento();

    @Query("""
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false and m.clinica.id = :clinicaId
            order by m.nombre asc
            """)
    List<InventarioEnfermeriaItem> findAllConMedicamento(@Param("clinicaId") Long clinicaId);

    @Query("""
            select ie from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            where m.clinica.id = :clinicaId and m.eliminado = false
              and m.stockMinimo > 0 and coalesce(ie.stockEnfermeria, 0) <= m.stockMinimo
            order by m.nombre asc
            """)
    List<InventarioEnfermeriaItem> findAlertasStock(@Param("clinicaId") Long clinicaId);
    @Query("""
            select m.id from InventarioEnfermeriaItem ie
            join ie.medicamento m
            where m.clinica.id = :clinicaId and m.eliminado = false
              and m.stockMinimo > 0 and coalesce(ie.stockEnfermeria, 0) <= m.stockMinimo
             and not exists (select d.id from AlertaStockDescartada d where d.inventarioOrigen = :origen and d.referenciaId = m.id)
            """)
    List<Long> buscarPrimeraAlertaVisible(@Param("clinicaId") Long clinicaId,
 @Param("origen") com.medident.medident.model.AlertaStockDescartada.InventarioOrigen origen,
 org.springframework.data.domain.Pageable limite);


    @Query(value = """
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false and m.clinica.id = :clinicaId
            order by m.nombre asc, ie.id asc
            """,
            countQuery = """
            select count(ie)
            from InventarioEnfermeriaItem ie
            join ie.medicamento m
            where m.eliminado = false and m.clinica.id = :clinicaId
            """)
    Page<InventarioEnfermeriaItem> findAllConMedicamento(@Param("clinicaId") Long clinicaId,
                                                         Pageable pageable);

    @Query("""
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where ie.id = :id
            """)
    Optional<InventarioEnfermeriaItem> findByIdConMedicamento(@Param("id") Long id);

    @Query("""
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false and (lower(m.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%')))
            order by m.nombre asc
            """)
    List<InventarioEnfermeriaItem> buscar(@Param("q") String q);

    @Query("""
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false and m.clinica.id = :clinicaId
              and (lower(m.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%')))
            order by m.nombre asc
            """)
    List<InventarioEnfermeriaItem> buscar(@Param("clinicaId") Long clinicaId, @Param("q") String q);

    @Query(value = """
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            left join fetch m.proveedor p
            where m.eliminado = false and m.clinica.id = :clinicaId
              and (lower(m.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%')))
            order by m.nombre asc, ie.id asc
            """,
            countQuery = """
            select count(ie)
            from InventarioEnfermeriaItem ie
            join ie.medicamento m
            where m.eliminado = false and m.clinica.id = :clinicaId
              and (lower(m.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%')))
            """)
    Page<InventarioEnfermeriaItem> buscar(@Param("clinicaId") Long clinicaId,
                                          @Param("q") String q,
                                          Pageable pageable);

    @Query(value = """
            select ie
            from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            where m.eliminado = false and m.clinica.id = :clinicaId
              and m.activo = true
              and coalesce(ie.stockEnfermeria, 0) > 0
              and (
                    :q = ''
                 or lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by m.nombre asc, ie.id asc
            """,
            countQuery = """
            select count(ie)
            from InventarioEnfermeriaItem ie
            join ie.medicamento m
            where m.eliminado = false and m.clinica.id = :clinicaId
              and m.activo = true
              and coalesce(ie.stockEnfermeria, 0) > 0
              and (
                    :q = ''
                 or lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            """)
    List<InventarioEnfermeriaItem> buscarDisponiblesParaCuenta(
            @Param("clinicaId") Long clinicaId,
            @Param("q") String q,
            Pageable pageable);

    boolean existsByMedicamento_IdAndMedicamento_Clinica_Id(Long medicamentoId, Long clinicaId);

    Optional<InventarioEnfermeriaItem> findByMedicamento_Id(Long medicamentoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ie from InventarioEnfermeriaItem ie join fetch ie.medicamento where ie.medicamento.id = :medicamentoId")
    Optional<InventarioEnfermeriaItem> findForUpdateByMedicamentoId(@Param("medicamentoId") Long medicamentoId);

    Optional<InventarioEnfermeriaItem> findByParentMedicamentoIdAndMedicamento_Clinica_Id(Long parentMedicamentoId, Long clinicaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select ie from InventarioEnfermeriaItem ie
            join fetch ie.medicamento m
            where ie.parentMedicamentoId = :parentMedicamentoId
              and m.clinica.id = :clinicaId
            """)
    Optional<InventarioEnfermeriaItem> findForUpdateByParentMedicamentoIdAndClinicaId(
            @Param("parentMedicamentoId") Long parentMedicamentoId,
            @Param("clinicaId") Long clinicaId);

    @Query("""
            select distinct ie.parentMedicamentoId
            from InventarioEnfermeriaItem ie
            where ie.parentMedicamentoId is not null
            """)
    List<Long> findParentMedicamentoIdsVinculados();
}
