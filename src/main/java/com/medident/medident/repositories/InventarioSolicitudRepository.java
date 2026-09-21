package com.medident.medident.repositories;

import com.medident.medident.model.*;
import com.medident.medident.model.InventarioSolicitud.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import java.util.*;

public interface InventarioSolicitudRepository extends JpaRepository<InventarioSolicitud, Long> {
    Optional<InventarioSolicitud> findByIdempotencyKey(String key);
    Optional<InventarioSolicitud> findByIdAndClinicaId(Long id, Long clinica);
    @Query("select s.tipo as tipo, s.requerimientoId as requerimientoId from InventarioSolicitud s where s.id=:id and s.clinicaId=:clinica")
    Optional<Referencia> referencia(@Param("id") Long id, @Param("clinica") Long clinica);
    interface Referencia { Tipo getTipo(); Long getRequerimientoId(); }
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from InventarioSolicitud s where s.id=:id and s.clinicaId=:clinica")
    Optional<InventarioSolicitud> bloquear(@Param("id") Long id, @Param("clinica") Long clinica);
    Page<InventarioSolicitud> findByClinicaIdAndEstadoOrderByFechaDescIdDesc(Long clinica, Estado estado, Pageable page);
    Page<InventarioSolicitud> findByClinicaIdAndDestinoAndOcultaEnHijoFalseAndEstadoInOrderByFechaDescIdDesc(
        Long clinica, HistorialEnvioInventarioDestino destino, Collection<Estado> estados, Pageable page);
    long countByClinicaIdAndEstado(Long clinica, Estado estado);
    boolean existsByClinicaIdAndRequerimientoIdAndTipoAndEstadoIn(
        Long clinica, Long requerimiento, Tipo tipo, Collection<Estado> estados);
    @Query("""
        select i.medicamentoId as medicamentoId,
          sum(case when s.estado = 'APROBADA' then i.cantidadAprobada else i.cantidadSolicitada end) as cantidad
        from InventarioSolicitudItem i join i.solicitud s
        where s.clinicaId=:clinica and s.requerimientoId=:requerimiento and s.tipo='DEVOLUCION'
          and s.estado in ('PENDIENTE', 'APROBADA') and (:excluir is null or s.id<>:excluir)
        group by i.medicamentoId
        """)
    List<Saldo> comprometido(@Param("clinica") Long clinica, @Param("requerimiento") Long requerimiento,
                            @Param("excluir") Long excluir);
    interface Saldo { Long getMedicamentoId(); Long getCantidad(); }
    @EntityGraph(attributePaths = "items")
    List<InventarioSolicitud> findByClinicaIdAndRequerimientoIdAndTipoAndEstadoOrderByFechaResolucionDescIdDesc(
        Long clinica, Long requerimiento, Tipo tipo, Estado estado);
    Optional<InventarioSolicitud> findFirstByClinicaIdAndRequerimientoIdAndTipo(Long clinica, Long requerimiento, Tipo tipo);
}
