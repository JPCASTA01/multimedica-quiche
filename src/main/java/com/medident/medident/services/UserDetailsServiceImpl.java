package com.medident.medident.services;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UserDetailsServiceImpl(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        if (!usuario.isActivo()) {
            throw new DisabledException("Usuario desactivado");
        }

        // Restricción de horario (si ambos campos están definidos)
        if (usuario.getAccesoDesde() != null && usuario.getAccesoHasta() != null) {
            LocalTime ahora = LocalTime.now();
            if (!estaDentroDelHorario(ahora, usuario.getAccesoDesde(), usuario.getAccesoHasta())) {
                throw new DisabledException("Fuera del horario permitido. Contacta a tu administrador.");
            }
        }

        List<GrantedAuthority> authorities = new ArrayList<>();

        // ✅ ROLE_* a partir del texto del rol normalizado (en Usuario.setRol)
        String rol = normalizarRol(usuario.getRol());
        if (!rol.isBlank()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + rol));
        }

        // ✅ MOD_*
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

    private String normalizarRol(String rol) {
        String r = (rol == null) ? "" : rol.trim();
        if (r.toUpperCase().startsWith("ROLE_")) {
            r = r.substring("ROLE_".length());
        }
        return r.trim().toUpperCase();
    }

    private boolean estaDentroDelHorario(LocalTime ahora, LocalTime desde, LocalTime hasta) {
        if (desde.equals(hasta)) return true;
        if (desde.isBefore(hasta) || desde.equals(hasta)) {
            return !ahora.isBefore(desde) && !ahora.isAfter(hasta);
        }
        return !ahora.isBefore(desde) || !ahora.isAfter(hasta);
    }
}
