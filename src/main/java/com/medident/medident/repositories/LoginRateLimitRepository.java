package com.medident.medident.repositories;

import com.medident.medident.model.LoginRateLimit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LoginRateLimitRepository extends JpaRepository<LoginRateLimit, Long> {

    Optional<LoginRateLimit> findByTipoAndClave(LoginRateLimit.TipoRegistro tipo, String clave);

    List<LoginRateLimit> findByBloqueadoHastaBefore(LocalDateTime fechaHora);

    long deleteByUpdatedAtBefore(LocalDateTime fechaHora);

    long deleteByTipoAndUpdatedAtBefore(LoginRateLimit.TipoRegistro tipo, LocalDateTime fechaHora);
}
