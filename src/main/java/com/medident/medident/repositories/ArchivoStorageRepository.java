package com.medident.medident.repositories;

import com.medident.medident.model.ArchivoStorage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArchivoStorageRepository extends JpaRepository<ArchivoStorage, Long> {

    List<ArchivoStorage> findByModuloAndEntidadTipoAndEntidadIdAndEstadoOrderByUploadedAtDesc(
            ArchivoStorage.Modulo modulo,
            String entidadTipo,
            Long entidadId,
            ArchivoStorage.Estado estado
    );

    Optional<ArchivoStorage> findByIdAndEstado(Long id, ArchivoStorage.Estado estado);

    Optional<ArchivoStorage> findByObjectPath(String objectPath);

    boolean existsByObjectPath(String objectPath);
}