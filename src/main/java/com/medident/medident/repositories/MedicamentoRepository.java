package com.medident.medident.repositories;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {

    Optional<Medicamento> findByIdAndClinica_Id(Long id, Long clinicaId);

    List<Medicamento> findByClinica_IdAndTipoFarmacia(Long clinicaId, TipoFarmacia tipoFarmacia);

    @Query("""
            select m from Medicamento m
            where (:clinicaId is null or m.clinica.id = :clinicaId)
              and m.tipoFarmacia = :tipoFarmacia
              and (
                    lower(m.nombre) like lower(concat('%', :q, '%'))
                 or lower(coalesce(m.presentacion, '')) like lower(concat('%', :q, '%'))
              )
            order by m.nombre asc
            """)
    List<Medicamento> buscarEnInventario(@Param("clinicaId") Long clinicaId,
                                         @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                         @Param("q") String q);

    // ✅ NUEVO: upsert para importación (evita duplicados por clínica + tipo + nombre + presentación)
    @Query("""
            select m from Medicamento m
            where m.clinica.id = :clinicaId
              and m.tipoFarmacia = :tipoFarmacia
              and lower(m.nombre) = lower(:nombre)
              and lower(coalesce(m.presentacion, '')) = lower(coalesce(:presentacion, ''))
            """)
    Optional<Medicamento> findForImport(@Param("clinicaId") Long clinicaId,
                                        @Param("tipoFarmacia") TipoFarmacia tipoFarmacia,
                                        @Param("nombre") String nombre,
                                        @Param("presentacion") String presentacion);

    // Compatibilidad con llamadas anteriores (si en algun lado aun se usa)
    default List<Medicamento> buscarEnInventario(Long clinicaId, String q) {
        return buscarEnInventario(clinicaId, TipoFarmacia.INTERNA, q);
    }

    // Alias (por si algun service/controller usa "buscarPorTipoFarmacia")
    default List<Medicamento> buscarPorTipoFarmacia(Long clinicaId, TipoFarmacia tipoFarmacia, String q) {
        return buscarEnInventario(clinicaId, tipoFarmacia, q);
    }

    default List<Medicamento> buscarPorTipoFarmacia(TipoFarmacia tipoFarmacia, String q) {
        return buscarEnInventario(null, tipoFarmacia, q);
    }
}
