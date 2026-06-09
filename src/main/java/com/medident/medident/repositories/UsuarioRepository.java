package com.medident.medident.repositories;

import com.medident.medident.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    @Query("""
        SELECT u
        FROM Usuario u
        WHERE lower(trim(u.username)) = lower(trim(:username))
    """)
    Optional<Usuario> findByUsernameNormalized(String username);

    List<Usuario> findByClinica_IdAndRolOrderByNombreCompletoAsc(Long clinicaId, String rol);

    Optional<Usuario> findByIdAndClinica_Id(Long id, Long clinicaId);

    long countByActivoTrue();

    @Query("""
        SELECT u
        FROM Usuario u
        LEFT JOIN FETCH u.clinica c
        WHERE u.activo = true
        ORDER BY
            CASE
                WHEN UPPER(u.rol) = 'ADMIN' THEN 1
                WHEN UPPER(u.rol) = 'SECRETARIA' THEN 2
                WHEN UPPER(u.rol) = 'JEFE_ENFERMERIA' THEN 3
                WHEN UPPER(u.rol) = 'ENFERMERA' THEN 4
                ELSE 5
            END,
            UPPER(u.nombreCompleto) ASC
    """)
    List<Usuario> findAllOrderedForView();
}
