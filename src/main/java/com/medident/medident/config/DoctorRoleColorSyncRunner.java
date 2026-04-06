package com.medident.medident.config;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class DoctorRoleColorSyncRunner implements CommandLineRunner {

    private final DoctorRepository doctorRepository;

    @Value("${app.doctores.sync-rol-color.enabled:true}")
    private boolean syncEnabled;

    public DoctorRoleColorSyncRunner(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Override
    public void run(String... args) {
        if (!syncEnabled) {
            return;
        }

        doctorRepository.findAll().forEach(doctor -> {
            Doctor.RolMedico rolDetectado = doctor.getRolMedico();
            if (rolDetectado == null) {
                return;
            }
            doctor.setRolMedico(rolDetectado);
            doctorRepository.save(doctor);
        });
    }
}
