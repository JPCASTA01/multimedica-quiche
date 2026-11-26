package com.medident.medident.repositories;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {

    Optional<Medicamento> findByIdAndClinica_Id(Long id, Long clinicaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medicamento m where m.id = :id and m.clinica.id = :clinicaId")
    Optional<Medicamento> findForUpdateByIdAndClinicaId(@Param("id") Long id,
                                                        @Param("clinicaId") Long clinicaId);

    Optional<Medicamento> findByIdAndTipoFarmacia(Long id, TipoFarmacia tipoFarmacia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medicamento m where m.id = :id and m.tipoFarmacia = :tipoFarmacia")
    Optional<Medicamento> findForUpdateByIdAndTipoFarmacia(@Param("id") Long id,
                                                            @Param("tipoFarmacia") TipoFarmacia tipoFarmacia);

    @Query("select m from Medicamento m where m.clinica.id = :clinicaId and m.tipoFarmacia = :tipoFarmacia and m.eliminado = false")
    List<Medicamento> findByClinica_IdAndTipoFarmacia(Long clinicaId, TipoFarmacia tipoFarmacia);

    @Query("select m from Medicamento m where m.clinica.id = :clinicaId and m.tipoFarmacia = :tipoFarmacia and m.eliminado = false")
    Page<Medicamento> findByClinica_IdAndTipoFarmacia(Long clinicaId,
                                                      TipoFarmacia tipoFarmacia,
                                                      Pageable pageable);

    @Query("select m from Medicamento m where m.tipoFarmacia = :tipoFarmacia and m.eliminado = false order by m.id asc")
    List<Medicamento> findByTipoFarmaciaOrderByIdAsc(TipoFarmacia tipoFarmacia);

    @Query("""
            select m from Medicamento m
            where (:clinicaId is null or m.clinica.id = :clinicaId)
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and (
                    lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by m.nombre asc
            """)
    List<Medicamento> buscarEnInventario(@Param("clinicaId") Long clinicaId,
                                         @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                         @Param("q") String q);

    @Query("""
            select m from Medicamento m
            where (:clinicaId is null or m.clinica.id = :clinicaId)
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and (
                    lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by m.nombre asc
            """)
    Page<Medicamento> buscarEnInventario(@Param("clinicaId") Long clinicaId,
                                         @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                         @Param("q") String q,
                                         Pageable pageable);

    @Query("""
            select m from Medicamento m
            where (:clinicaId is null or m.clinica.id = :clinicaId)
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and (
                    lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by
              (
                select coalesce(sum(d.cantidad), 0)
                from VentaFarmaciaDetalle d
                join d.venta v
                where d.medicamento.id = m.id
                  and (:clinicaId is null or v.clinica.id = :clinicaId)
              ) desc,
              m.nombre asc
            """)
    List<Medicamento> buscarEnInventarioPorUso(@Param("clinicaId") Long clinicaId,
                                               @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                               @Param("q") String q);

    @Query("""
            select m from Medicamento m
            where (:clinicaId is null or m.clinica.id = :clinicaId)
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and m.activo = true
              and coalesce(m.stockActual, 0) > 0
              and (
                    lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by
              (
                select coalesce(sum(d.cantidad), 0)
                from VentaFarmaciaDetalle d
                join d.venta v
                where d.medicamento.id = m.id
                  and (:clinicaId is null or v.clinica.id = :clinicaId)
              ) desc,
              m.nombre asc,
              m.id asc
            """)
    List<Medicamento> buscarDisponiblesEnInventarioPorUso(
            @Param("clinicaId") Long clinicaId,
            @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
            select m from Medicamento m
            where m.clinica.id = :clinicaId
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and lower(m.nombre) = lower(:nombre)
              and lower(coalesce(m.presentacion, '')) = lower(coalesce(:presentacion, ''))
            """)
    Optional<Medicamento> findForImport(@Param("clinicaId") Long clinicaId,
                                        @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                        @Param("nombre") String nombre,
                                        @Param("presentacion") String presentacion);

    @Query("""
            select m.id from Medicamento m
            where m.clinica.id = :clinicaId
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and m.activo = true
              and coalesce(m.stockActual, 0) <= coalesce(m.stockMinimo, 0)
              and coalesce(m.stockMinimo, 0) > 0
             and not exists (select d.id from AlertaStockDescartada d where d.inventarioOrigen = :origen and d.referenciaId = m.id)
            """)
    List<Long> buscarPrimeraAlertaVisible(@Param("clinicaId") Long clinicaId,
            @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
            @Param("origen") com.medident.medident.model.AlertaStockDescartada.InventarioOrigen origen,
            org.springframework.data.domain.Pageable limite);

    @Query("""
            select m from Medicamento m
            where m.clinica.id = :clinicaId
              and m.tipoFarmacia = :tipoFarmacia
              and m.eliminado = false
              and m.activo = true
              and coalesce(m.stockActual, 0) <= coalesce(m.stockMinimo, 0)
              and coalesce(m.stockMinimo, 0) > 0
            order by
              case when m.stockActual is null then 0 else m.stockActual end asc,
              m.nombre asc
            """)
    List<Medicamento> findAlertasStockActivas(@Param("clinicaId") Long clinicaId,
                                              @Param("tipoFarmacia") TipoFarmacia tipoFarmacia);

    default List<Medicamento> buscarEnInventario(Long clinicaId, String q) {
        return buscarEnInventario(clinicaId, TipoFarmacia.INTERNA, q);
    }

    default List<Medicamento> buscarPorTipoFarmacia(Long clinicaId, TipoFarmacia tipoFarmacia, String q) {
        return buscarEnInventario(clinicaId, tipoFarmacia, q);
    }

    default List<Medicamento> buscarPorTipoFarmacia(TipoFarmacia tipoFarmacia, String q) {
        return buscarEnInventario(null, tipoFarmacia, q);
    }
}
