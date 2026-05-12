package com.medident.medident.services;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioTurno24HorasRepository usuarioTurno24HorasRepository;

    public UserDetailsServiceImpl(UsuarioRepository usuarioRepository,
                                  UsuarioTurno24HorasRepository usuarioTurno24HorasRepository) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioTurno24HorasRepository = usuarioTurno24HorasRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        Usuario usuario = buscarUsuarioPorUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        if (!usuario.isActivo()) {
            throw new DisabledException("Usuario desactivado");
        }

        validarRestriccionesDeAcceso(usuario);

        List<GrantedAuthority> authorities = new ArrayList<>();

        String rol = normalizarRol(usuario.getRol());
        if (!rol.isBlank()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + rol));
        }

        if (usuario.esAdmin()) {
            for (ModuloSistema m : ModuloSistema.values()) {
                authorities.add(new SimpleGrantedAuthority("MOD_" + m.name()));
            }
        } else {
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods != null) {
                for (ModuloSistema m : mods) {
                    authorities.add(new SimpleGrantedAuthority("MOD_" + m.name()));
                }
            }
        }

        return new org.springframework.security.core.userdetails.User(
                usuario.getUsername(),
                usuario.getPassword(),
                authorities
        );
    }

    private java.util.Optional<Usuario> buscarUsuarioPorUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return java.util.Optional.empty();
        }
        String limpio = username.trim();
        return usuarioRepository.findByUsernameNormalized(limpio);
    }

    private void validarRestriccionesDeAcceso(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        boolean tieneTurnoActivo = tieneTurno24HorasActivo(usuario, ahora);

        if (usuario.isUsarSoloTurnos()) {
            if (!tieneTurnoActivo) {
                throw new DisabledException("Acceso denegado - No tiene turno activo.");
            }
            return;
        }

        if (tieneTurnoActivo) {
            return;
        }

        validarHorarioBase(usuario, ahora);
    }

    private boolean tieneTurno24HorasActivo(Usuario usuario, LocalDateTime fechaHora) {
        if (usuario == null || usuario.getId() == null || fechaHora == null) {
            return false;
        }

        return usuarioTurno24HorasRepository.existsByUsuarioIdAndInicioLessThanEqualAndFinGreaterThanEqual(
                usuario.getId(),
                fechaHora,
                fechaHora
        );
    }

    private void validarHorarioBase(Usuario usuario, LocalDateTime ahora) {
        DayOfWeek diaActual = ahora.getDayOfWeek();
        LocalTime horaActual = ahora.toLocalTime();

        if (usuario.tieneDiasPermitidos() && !usuario.getDiasPermitidos().contains(diaActual)) {
            throw new DisabledException("Acceso denegado - Hoy no es un día permitido.");
        }

        if (usuario.getAccesoDesde() != null && usuario.getAccesoHasta() != null) {
            if (!estaDentroDelHorario(horaActual, usuario.getAccesoDesde(), usuario.getAccesoHasta())) {
                throw new DisabledException("Acceso denegado - Fuera del horario permitido.");
            }
        }
    }

    private String normalizarRol(String rol) {
        String r = (rol == null) ? "" : rol.trim();
        if (r.toUpperCase().startsWith("ROLE_")) {
            r = r.substring("ROLE_".length());
        }
        return r.trim().toUpperCase();
    }

    private boolean estaDentroDelHorario(LocalTime ahora, LocalTime desde, LocalTime hasta) {
        if (desde.equals(hasta)) {
            return true;
        }

        if (desde.isBefore(hasta) || desde.equals(hasta)) {
            return !ahora.isBefore(desde) && !ahora.isAfter(hasta);
        }

        return !ahora.isBefore(desde) || !ahora.isAfter(hasta);
    }
}
