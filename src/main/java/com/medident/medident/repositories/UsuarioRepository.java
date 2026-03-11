package com.medident.medident.repositories;

import com.medident.medident.model.RolUsuario;
import com.medident.medident.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    List<Usuario> findByClinica_IdAndRolOrderByNombreCompletoAsc(Long clinicaId, RolUsuario rol);

    Optional<Usuario> findByIdAndClinica_Id(Long id, Long clinicaId);
}
