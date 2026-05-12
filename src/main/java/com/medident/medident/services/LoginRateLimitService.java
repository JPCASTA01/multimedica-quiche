package com.medident.medident.services;

import com.medident.medident.model.LoginRateLimit;
import com.medident.medident.repositories.LoginRateLimitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class LoginRateLimitService {

    private static final int MAX_INTENTOS_USUARIO = 5;
    private static final int MAX_INTENTOS_IP = 10;
    private static final int VENTANA_MINUTOS = 15;
    private static final int BLOQUEO_MINUTOS = 5;

    private final LoginRateLimitRepository loginRateLimitRepository;

    public LoginRateLimitService(LoginRateLimitRepository loginRateLimitRepository) {
        this.loginRateLimitRepository = loginRateLimitRepository;
    }

    @Transactional
    public EstadoLogin evaluarEstado(String username, String ip) {
        LocalDateTime ahora = LocalDateTime.now();

        LoginRateLimit registroUsuario = cargarYNormalizar(
                LoginRateLimit.TipoRegistro.USUARIO,
                normalizarUsername(username),
                ahora
        );

        LoginRateLimit registroIp = cargarYNormalizar(
                LoginRateLimit.TipoRegistro.IP,
                normalizarIp(ip),
                ahora
        );

        return construirEstado(registroUsuario, registroIp, ahora);
    }

    @Transactional
    public EstadoLogin registrarIntentoFallido(String username, String ip) {
        LocalDateTime ahora = LocalDateTime.now();

        LoginRateLimit registroUsuario = incrementarIntento(
                LoginRateLimit.TipoRegistro.USUARIO,
                normalizarUsername(username),
                MAX_INTENTOS_USUARIO,
                ahora
        );

        LoginRateLimit registroIp = incrementarIntento(
                LoginRateLimit.TipoRegistro.IP,
                normalizarIp(ip),
                MAX_INTENTOS_IP,
                ahora
        );

        return construirEstado(registroUsuario, registroIp, ahora);
    }

    @Transactional
    public void registrarLoginExitoso(String username, String ip) {
        LocalDateTime ahora = LocalDateTime.now();

        limpiarRegistroUsuarioPorExito(normalizarUsername(username), ahora);
        aliviarRegistroIpPorExito(normalizarIp(ip), ahora);
    }

    public String mensajeVisibleBloqueo(EstadoLogin estado) {
        long minutosRestantes = estado.minutosRestantes();
        if (minutosRestantes <= 1) {
            return "Bloqueo temporal de seguridad por intentos fallidos. Intenta nuevamente en 1 minuto o contacta al administrador.";
        }
        return "Bloqueo temporal de seguridad por intentos fallidos. Intenta nuevamente en " + minutosRestantes + " minutos o contacta al administrador.";
    }

    public int getMaxIntentosUsuario() {
        return MAX_INTENTOS_USUARIO;
    }

    public int getMaxIntentosIp() {
        return MAX_INTENTOS_IP;
    }

    public int getVentanaMinutos() {
        return VENTANA_MINUTOS;
    }

    public int getBloqueoMinutos() {
        return BLOQUEO_MINUTOS;
    }

    @Transactional
    public long limpiarRegistrosObsoletos(LocalDateTime fechaCorte) {
        return loginRateLimitRepository.deleteByUpdatedAtBefore(fechaCorte);
    }

    private LoginRateLimit cargarYNormalizar(LoginRateLimit.TipoRegistro tipo, String clave, LocalDateTime ahora) {
        if (!StringUtils.hasText(clave)) {
            return null;
        }

        Optional<LoginRateLimit> opt = loginRateLimitRepository.findByTipoAndClave(tipo, clave);
        if (opt.isEmpty()) {
            return null;
        }

        LoginRateLimit registro = opt.get();
        boolean cambio = normalizarRegistro(registro, ahora);

        if (cambio) {
            registro = loginRateLimitRepository.save(registro);
        }

        return registro;
    }

    private LoginRateLimit incrementarIntento(LoginRateLimit.TipoRegistro tipo,
                                              String clave,
                                              int maxIntentos,
                                              LocalDateTime ahora) {
        if (!StringUtils.hasText(clave)) {
            return null;
        }

        LoginRateLimit registro = loginRateLimitRepository
                .findByTipoAndClave(tipo, clave)
                .orElseGet(() -> nuevoRegistro(tipo, clave));

        normalizarRegistro(registro, ahora);

        int intentosActuales = valorSeguro(registro.getIntentosFallidos());
        int nuevosIntentos = intentosActuales + 1;

        registro.setIntentosFallidos(nuevosIntentos);
        registro.setUltimoIntentoFallido(ahora);

        if (nuevosIntentos >= maxIntentos) {
            registro.setBloqueadoHasta(ahora.plusMinutes(BLOQUEO_MINUTOS));
        }

        return loginRateLimitRepository.save(registro);
    }

    private void limpiarRegistroUsuarioPorExito(String username, LocalDateTime ahora) {
        if (!StringUtils.hasText(username)) {
            return;
        }

        LoginRateLimit registro = loginRateLimitRepository
                .findByTipoAndClave(LoginRateLimit.TipoRegistro.USUARIO, username)
                .orElseGet(() -> nuevoRegistro(LoginRateLimit.TipoRegistro.USUARIO, username));

        registro.setIntentosFallidos(0);
        registro.setBloqueadoHasta(null);
        registro.setUltimoIntentoFallido(null);
        registro.setUltimoLoginExitoso(ahora);

        loginRateLimitRepository.save(registro);
    }

    private void aliviarRegistroIpPorExito(String ip, LocalDateTime ahora) {
        if (!StringUtils.hasText(ip)) {
            return;
        }

        Optional<LoginRateLimit> opt = loginRateLimitRepository.findByTipoAndClave(LoginRateLimit.TipoRegistro.IP, ip);
        if (opt.isEmpty()) {
            return;
        }

        LoginRateLimit registro = opt.get();
        normalizarRegistro(registro, ahora);

        registro.setUltimoLoginExitoso(ahora);

        if (!estaBloqueado(registro, ahora)) {
            int intentos = valorSeguro(registro.getIntentosFallidos());
            int nuevoValor = Math.max(0, intentos - 1);
            registro.setIntentosFallidos(nuevoValor);

            if (nuevoValor == 0) {
                registro.setUltimoIntentoFallido(null);
                registro.setBloqueadoHasta(null);
            }
        }

        loginRateLimitRepository.save(registro);
    }

    private EstadoLogin construirEstado(LoginRateLimit registroUsuario,
                                        LoginRateLimit registroIp,
                                        LocalDateTime ahora) {

        boolean bloqueadoPorUsuario = estaBloqueado(registroUsuario, ahora);
        boolean bloqueadoPorIp = estaBloqueado(registroIp, ahora);

        LocalDateTime bloqueadoHastaUsuario = registroUsuario != null ? registroUsuario.getBloqueadoHasta() : null;
        LocalDateTime bloqueadoHastaIp = registroIp != null ? registroIp.getBloqueadoHasta() : null;

        int intentosUsuario = registroUsuario != null ? valorSeguro(registroUsuario.getIntentosFallidos()) : 0;
        int intentosIp = registroIp != null ? valorSeguro(registroIp.getIntentosFallidos()) : 0;

        return new EstadoLogin(
                bloqueadoPorUsuario,
                bloqueadoPorIp,
                bloqueadoHastaUsuario,
                bloqueadoHastaIp,
                intentosUsuario,
                intentosIp,
                ahora
        );
    }

    private boolean normalizarRegistro(LoginRateLimit registro, LocalDateTime ahora) {
        boolean cambio = false;

        if (registro.getIntentosFallidos() == null) {
            registro.setIntentosFallidos(0);
            cambio = true;
        }

        LocalDateTime limiteVentana = ahora.minusMinutes(VENTANA_MINUTOS);

        if (registro.getBloqueadoHasta() != null && !registro.getBloqueadoHasta().isAfter(ahora)) {
            registro.setBloqueadoHasta(null);
            cambio = true;
        }

        if (registro.getBloqueadoHasta() == null
                && registro.getUltimoIntentoFallido() != null
                && !registro.getUltimoIntentoFallido().isAfter(limiteVentana)) {

            if (valorSeguro(registro.getIntentosFallidos()) != 0) {
                registro.setIntentosFallidos(0);
                cambio = true;
            }

            registro.setUltimoIntentoFallido(null);
            cambio = true;
        }

        return cambio;
    }

    private boolean estaBloqueado(LoginRateLimit registro, LocalDateTime ahora) {
        return registro != null
                && registro.getBloqueadoHasta() != null
                && registro.getBloqueadoHasta().isAfter(ahora);
    }

    private LoginRateLimit nuevoRegistro(LoginRateLimit.TipoRegistro tipo, String clave) {
        LoginRateLimit registro = new LoginRateLimit();
        registro.setTipo(tipo);
        registro.setClave(clave);
        registro.setIntentosFallidos(0);
        return registro;
    }

    private int valorSeguro(Integer valor) {
        return valor == null ? 0 : valor;
    }

    private String normalizarUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarIp(String ip) {
        if (!StringUtils.hasText(ip)) {
            return null;
        }
        return ip.trim();
    }

    public static final class EstadoLogin {
        private final boolean bloqueadoPorUsuario;
        private final boolean bloqueadoPorIp;
        private final LocalDateTime bloqueadoHastaUsuario;
        private final LocalDateTime bloqueadoHastaIp;
        private final int intentosUsuario;
        private final int intentosIp;
        private final LocalDateTime evaluadoEn;

        public EstadoLogin(boolean bloqueadoPorUsuario,
                           boolean bloqueadoPorIp,
                           LocalDateTime bloqueadoHastaUsuario,
                           LocalDateTime bloqueadoHastaIp,
                           int intentosUsuario,
                           int intentosIp,
                           LocalDateTime evaluadoEn) {
            this.bloqueadoPorUsuario = bloqueadoPorUsuario;
            this.bloqueadoPorIp = bloqueadoPorIp;
            this.bloqueadoHastaUsuario = bloqueadoHastaUsuario;
            this.bloqueadoHastaIp = bloqueadoHastaIp;
            this.intentosUsuario = intentosUsuario;
            this.intentosIp = intentosIp;
            this.evaluadoEn = evaluadoEn;
        }

        public boolean bloqueado() {
            return bloqueadoPorUsuario || bloqueadoPorIp;
        }

        public boolean isBloqueadoPorUsuario() {
            return bloqueadoPorUsuario;
        }

        public boolean isBloqueadoPorIp() {
            return bloqueadoPorIp;
        }

        public LocalDateTime getBloqueadoHastaUsuario() {
            return bloqueadoHastaUsuario;
        }

        public LocalDateTime getBloqueadoHastaIp() {
            return bloqueadoHastaIp;
        }

        public int getIntentosUsuario() {
            return intentosUsuario;
        }

        public int getIntentosIp() {
            return intentosIp;
        }

        public LocalDateTime getEvaluadoEn() {
            return evaluadoEn;
        }

        public LocalDateTime bloqueadoHastaMayor() {
            LocalDateTime mayor = null;

            if (bloqueadoPorUsuario && bloqueadoHastaUsuario != null) {
                mayor = bloqueadoHastaUsuario;
            }

            if (bloqueadoPorIp && bloqueadoHastaIp != null) {
                if (mayor == null || bloqueadoHastaIp.isAfter(mayor)) {
                    mayor = bloqueadoHastaIp;
                }
            }

            return mayor;
        }

        public long minutosRestantes() {
            LocalDateTime hasta = bloqueadoHastaMayor();
            if (hasta == null || !hasta.isAfter(evaluadoEn)) {
                return 0;
            }

            long segundos = Duration.between(evaluadoEn, hasta).getSeconds();
            long minutos = (long) Math.ceil(segundos / 60.0);
            return Math.max(minutos, 1L);
        }

        public String motivoAuditoria() {
            if (bloqueadoPorUsuario && bloqueadoPorIp) {
                return "Bloqueo activo de login por usuario e IP hasta " + bloqueadoHastaMayor() + ".";
            }
            if (bloqueadoPorUsuario) {
                return "Bloqueo activo de login por usuario hasta " + bloqueadoHastaUsuario + ".";
            }
            if (bloqueadoPorIp) {
                return "Bloqueo activo de login por IP hasta " + bloqueadoHastaIp + ".";
            }
            return "Sin bloqueo activo.";
        }
    }
}
