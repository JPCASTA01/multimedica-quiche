package com.medident.medident.config;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Component
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final ClinicaRepository clinicaRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.force:false}")
    private boolean seedForce;

    @Value("${app.seed.admin.username:admin}")
    private String adminUsername;

    @Value("${app.seed.admin.password:admin123}")
    private String adminDefaultPassword;

    @Value("${app.seed.clinica.nombre:Sanatorio Medident Central}")
    private String clinicaNombre;

    @Value("${app.seed.clinica.direccion:Zona 1, Ciudad de Guatemala}")
    private String clinicaDireccion;

    @Value("${app.seed.clinica.telefono:5555-0000}")
    private String clinicaTelefono;

    public DataLoader(UsuarioRepository usuarioRepository,
                      ClinicaRepository clinicaRepository,
                      PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clinicaRepository = clinicaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        validarSeedSeguro();

        Clinica clinicaBase = seedEnabled
                ? getOrCreateClinicaBase()
                : clinicaRepository.findAll().stream().findFirst().orElse(null);

        if (seedEnabled) {
            getOrCreateAdmin(clinicaBase);
        }
        normalizarSuperadminsAAdmin(clinicaBase);
    }

    private Clinica getOrCreateClinicaBase() {
        Optional<Clinica> existing = clinicaRepository.findAll()
                .stream()
                .filter(c -> clinicaNombre.equalsIgnoreCase(c.getNombre()))
                .findFirst();

        if (existing.isPresent()) {
            return existing.get();
        }

        Clinica clinica = new Clinica();
        clinica.setNombre(clinicaNombre);
        clinica.setDireccion(clinicaDireccion);
        clinica.setTelefono(clinicaTelefono);
        return clinicaRepository.save(clinica);
    }

    private void getOrCreateAdmin(Clinica clinicaBase) {
        Optional<Usuario> existingOpt = usuarioRepository.findByUsername(adminUsername);

        if (existingOpt.isEmpty()) {
            Usuario admin = new Usuario();
            admin.setNombreCompleto("Administrador General");
            admin.setUsername(adminUsername);
            admin.setRol("ADMIN");
            admin.setClinica(clinicaBase);
            admin.setPassword(passwordEncoder.encode(adminDefaultPassword));
            usuarioRepository.save(admin);

            System.out.println("[DataLoader] Admin creado: " + adminUsername);
            return;
        }

        Usuario admin = existingOpt.get();

        // Asegurar valores base sin pisar credenciales
        boolean changed = false;

        if (admin.getRol() == null || admin.getRol().isBlank()) {
            admin.setRol("ADMIN");
            changed = true;
        }

        if (admin.getClinica() == null) {
            admin.setClinica(clinicaBase);
            changed = true;
        }

        // ✅ NO resetear password si ya existe, a menos que se fuerce
        if (seedForce) {
            admin.setPassword(passwordEncoder.encode(adminDefaultPassword));
            changed = true;
            System.out.println("[DataLoader] Password de admin reseteado por app.seed.force=true");
        } else if (admin.getPassword() == null || admin.getPassword().isBlank()) {
            admin.setPassword(passwordEncoder.encode(adminDefaultPassword));
            changed = true;
            System.out.println("[DataLoader] Password de admin estaba vacío; se asignó uno por defecto.");
        }

        if (changed) {
            usuarioRepository.save(admin);
        }
    }

    private void validarSeedSeguro() {
        if (!seedEnabled) {
            return;
        }

        if (!StringUtils.hasText(adminDefaultPassword)) {
            throw new IllegalStateException(
                    "app.seed.enabled=true requiere app.seed.admin.password via entorno (APP_SEED_ADMIN_PASSWORD)."
            );
        }
    }

    private void normalizarSuperadminsAAdmin(Clinica clinicaBase) {
        boolean huboCambios = false;
        for (Usuario usuario : usuarioRepository.findAll()) {
            if (usuario == null) continue;

            String rol = usuario.getRol() == null ? "" : usuario.getRol().trim();
            if (!"SUPERADMIN".equalsIgnoreCase(rol)) {
                continue;
            }

            usuario.setRol("ADMIN");
            if (usuario.getClinica() == null && clinicaBase != null) {
                usuario.setClinica(clinicaBase);
            }
            usuarioRepository.save(usuario);
            huboCambios = true;
        }

        if (huboCambios) {
            System.out.println("[DataLoader] Se normalizaron usuarios SUPERADMIN a ADMIN.");
        }
    }
}
