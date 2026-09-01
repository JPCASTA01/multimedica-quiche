package com.medident.medident.repositories;

import com.medident.medident.model.CorreccionCuentaCerrada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CorreccionCuentaCerradaRepository extends JpaRepository<CorreccionCuentaCerrada, Long> {
    Optional<CorreccionCuentaCerrada> findTopByTipoCuentaAndCuentaClaveOrderByFechaHoraDescIdDesc(
            CorreccionCuentaCerrada.TipoCuenta tipoCuenta, String cuentaClave);

    List<CorreccionCuentaCerrada> findByTipoCuentaAndCuentaClaveInOrderByFechaHoraDescIdDesc(
            CorreccionCuentaCerrada.TipoCuenta tipoCuenta, Collection<String> cuentaClaves);
}
