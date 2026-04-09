package com.medident.medident.config;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class DoctorRoleColorSyncRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DoctorRoleColorSyncRunner.class);

    private final DoctorRepository doctorRepository;

    @Value("${app.doctores.sync-rol-color.enabled:true}")
    private boolean syncEnabled;

    public DoctorRoleColorSyncRunner(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Override
    public void run(String... args) {
        if (!syncEnabled) {
            log.info("DoctorRoleColorSyncRunner: sincronizacion deshabilitada por propiedad.");
            return;
        }

        try {
            int procesados = 0;
            for (Doctor doctor : doctorRepository.findAll()) {
                if (doctor == null) {
                    continue;
                }

                Doctor.RolMedico rolDetectado = doctor.getRolMedico();
                if (rolDetectado == null) {
                    continue;
                }

                doctor.setRolMedico(rolDetectado);
                doctorRepository.save(doctor);
                procesados++;
            }
            log.info("DoctorRoleColorSyncRunner: sincronizacion completada. Doctores procesados={}", procesados);
        } catch (Exception ex) {
            // Esta sincronizacion es de conveniencia y no debe bloquear el arranque completo.
            log.warn("DoctorRoleColorSyncRunner: fallo de BD durante sincronizacion, se omite para continuar el inicio.", ex);
        }
    }
}
