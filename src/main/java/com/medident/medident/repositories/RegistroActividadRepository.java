package com.medident.medident.repositories;

import com.medident.medident.model.RegistroActividad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RegistroActividadRepository extends JpaRepository<RegistroActividad, Long>, JpaSpecificationExecutor<RegistroActividad> {

    interface GrupoAcceso {
        String getAccion();
        String getDescripcion();
    }

    interface Frecuencia {
        String getValor();
        long getTotal();
    }

    @Query("""
            select r.accion as accion, r.descripcion as descripcion from RegistroActividad r
            where r.fechaHora >= :inicio and r.fechaHora < :fin and r.accion in :acciones
            group by r.accion, r.descripcion order by max(r.fechaHora) desc
            """)
    List<GrupoAcceso> gruposAcceso(LocalDateTime inicio, LocalDateTime fin, Collection<String> acciones);

    @Query("""
            select r.descripcion as valor, count(r) as total from RegistroActividad r
            where r.fechaHora >= :inicio and r.fechaHora < :fin and r.accion = :accion
            group by r.descripcion
            """)
    List<Frecuencia> frecuenciaDetalle(LocalDateTime inicio, LocalDateTime fin, String accion);

    @Query("""
            select r.ip as valor, count(r) as total from RegistroActividad r
            where r.fechaHora >= :inicio and r.fechaHora < :fin and r.accion = :accion
            group by r.ip
            """)
    List<Frecuencia> frecuenciaIp(LocalDateTime inicio, LocalDateTime fin, String accion);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from RegistroActividad r where r.fechaHora < :fechaHora")
    long deleteByFechaHoraBefore(@Param("fechaHora") LocalDateTime fechaHora);

    long countByAccionAndFechaHoraGreaterThanEqualAndUsuarioNombreIgnoreCase(
            String accion,
            LocalDateTime fechaHora,
            String usuarioNombre
    );

    long countByAccionAndFechaHoraGreaterThanEqualAndIp(
            String accion,
            LocalDateTime fechaHora,
            String ip
    );

    long countByAccionAndFechaHoraGreaterThanEqual(String accion, LocalDateTime fechaHora);
}
