package com.medident.medident.services;

import com.medident.medident.model.LoginRateLimit;
import com.medident.medident.repositories.LoginRateLimitRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class ApiRateLimitService {

    private static final int MAX_CLAVE = 160;
    private static final String PREFIJO_API = "API|";

    private final LoginRateLimitRepository loginRateLimitRepository;
    private final int limiteDefault;
    private final int ventanaSegundos;
    private final int limitePacientes;
    private final int limiteDoctores;
    private final int limiteHonorariosDoctor;
    private final int limiteFarmaciaExterna;
    private final int limiteCuentasCerradas;

    public ApiRateLimitService(
            LoginRateLimitRepository loginRateLimitRepository,
            @Value("${security.api-rate-limit.default.requests:120}") int limiteDefault,
            @Value("${security.api-rate-limit.window-seconds:60}") int ventanaSegundos,
            @Value("${security.api-rate-limit.endpoints.pacientes.requests:90}") int limitePacientes,
            @Value("${security.api-rate-limit.endpoints.doctores.requests:120}") int limiteDoctores,
            @Value("${security.api-rate-limit.endpoints.honorarios-doctor.requests:80}") int limiteHonorariosDoctor,
            @Value("${security.api-rate-limit.endpoints.farmacia-externa.requests:120}") int limiteFarmaciaExterna,
            @Value("${security.api-rate-limit.endpoints.cuentas-cerradas.requests:10}") int limiteCuentasCerradas
    ) {
        this.loginRateLimitRepository = loginRateLimitRepository;
        this.limiteDefault = Math.max(1, limiteDefault);
        this.ventanaSegundos = Math.max(1, ventanaSegundos);
        this.limitePacientes = Math.max(1, limitePacientes);
        this.limiteDoctores = Math.max(1, limiteDoctores);
        this.limiteHonorariosDoctor = Math.max(1, limiteHonorariosDoctor);
        this.limiteFarmaciaExterna = Math.max(1, limiteFarmaciaExterna);
        this.limiteCuentasCerradas = Math.max(1, limiteCuentasCerradas);
    }

    @Transactional
    public boolean permitido(String ip, String path) {
        String key = normalizarClave(ip, path);
        if (!StringUtils.hasText(key)) {
            return true;
        }

        int limite = resolverLimitePorPath(path);
        LocalDateTime ahora = LocalDateTime.now();
        LoginRateLimit registro = loginRateLimitRepository
                .findByTipoAndClave(LoginRateLimit.TipoRegistro.API, key)
                .orElseGet(() -> nuevoRegistroApi(key, ahora));

        normalizarVentanaYBloqueo(registro, ahora);

        if (estaBloqueado(registro, ahora)) {
            loginRateLimitRepository.save(registro);
            return false;
        }

        int intentos = valorSeguro(registro.getIntentosFallidos()) + 1;
        registro.setIntentosFallidos(intentos);

        if (intentos > limite) {
            registro.setBloqueadoHasta(ahora.plusSeconds(ventanaSegundos));
            loginRateLimitRepository.save(registro);
            return false;
        }

        loginRateLimitRepository.save(registro);
        return true;
    }

    private LoginRateLimit nuevoRegistroApi(String key, LocalDateTime ahora) {
        LoginRateLimit registro = new LoginRateLimit();
        registro.setTipo(LoginRateLimit.TipoRegistro.API);
        registro.setClave(key);
        registro.setIntentosFallidos(0);
        registro.setUltimoIntentoFallido(ahora);
        return registro;
    }

    private void normalizarVentanaYBloqueo(LoginRateLimit registro, LocalDateTime ahora) {
        if (registro.getIntentosFallidos() == null || registro.getIntentosFallidos() < 0) {
            registro.setIntentosFallidos(0);
        }

        if (registro.getBloqueadoHasta() != null && !registro.getBloqueadoHasta().isAfter(ahora)) {
            registro.setBloqueadoHasta(null);
            registro.setIntentosFallidos(0);
            registro.setUltimoIntentoFallido(ahora);
        }

        LocalDateTime inicioVentana = registro.getUltimoIntentoFallido();
        if (inicioVentana == null || !inicioVentana.isAfter(ahora.minusSeconds(ventanaSegundos))) {
            registro.setIntentosFallidos(0);
            registro.setUltimoIntentoFallido(ahora);
        }
    }

    private boolean estaBloqueado(LoginRateLimit registro, LocalDateTime ahora) {
        return registro.getBloqueadoHasta() != null && registro.getBloqueadoHasta().isAfter(ahora);
    }

    private int valorSeguro(Integer value) {
        return value == null ? 0 : value;
    }

    private String normalizarClave(String ip, String path) {
        if (!StringUtils.hasText(ip) || !StringUtils.hasText(path)) {
            return null;
        }

        String normalizedPath = path.trim().startsWith("/api/cuentas-cerradas/")
                ? "/api/cuentas-cerradas"
                : path.trim();
        String baseRaw = ip.trim() + "|" + normalizedPath;
        String base = PREFIJO_API + baseRaw;
        if (base.length() <= MAX_CLAVE) {
            return base;
        }
        return PREFIJO_API + sha256Hex(baseRaw);
    }

    private int resolverLimitePorPath(String path) {
        if (!StringUtils.hasText(path)) {
            return limiteDefault;
        }
        String p = path.trim();
        if ("/api/pacientes".equals(p)) {
            return limitePacientes;
        }
        if ("/api/doctores".equals(p) || "/api/doctores/roles".equals(p)) {
            return limiteDoctores;
        }
        if ("/api/honorarios/coincidencia-doctor".equals(p)) {
            return limiteHonorariosDoctor;
        }
        if ("/api/farmacia-externa/medicamentos".equals(p)) {
            return limiteFarmaciaExterna;
        }
        if (p.startsWith("/api/cuentas-cerradas/")) {
            return limiteCuentasCerradas;
        }
        return limiteDefault;
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
