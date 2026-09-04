package com.medident.medident.repositories;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Paciente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class PacienteRepositorySearchByClinicaTest {

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void searchByClinica_matchesNormalizedFullNameIgnoringCaseAndSpaces() {
        Clinica clinica = entityManager.persistFlushFind(new Clinica("Clinica Central", "Zona 1", "5555-1111"));
        Clinica otraClinica = entityManager.persistFlushFind(new Clinica("Clinica Norte", "Zona 2", "5555-2222"));

        entityManager.persist(new Paciente(
                "Juan",
                "Cac",
                "1234567890101",
                "55550000",
                "juan@example.com",
                LocalDate.of(1990, 1, 15),
                clinica
        ));
        entityManager.persist(new Paciente(
                "Juana",
                "Lopez",
                "9999999999999",
                "55551111",
                "juana@example.com",
                LocalDate.of(1994, 6, 10),
                clinica
        ));
        entityManager.persist(new Paciente(
                "Juan",
                "Cac",
                "8888888888888",
                "55552222",
                "juancac-otra@example.com",
                LocalDate.of(1988, 4, 20),
                otraClinica
        ));
        entityManager.flush();

        List<Paciente> encontrados = pacienteRepository.searchByClinica(clinica.getId(), "juancac");
        Page<Paciente> encontradosPage = pacienteRepository.searchByClinica(
                clinica.getId(),
                "juancac",
                PageRequest.of(0, 20)
        );

        assertThat(encontrados)
                .extracting(Paciente::getDpi)
                .containsExactly("1234567890101");
        assertThat(encontradosPage.getContent())
                .extracting(Paciente::getDpi)
                .containsExactly("1234567890101");
    }

    @Test
    void searchByClinica_matchesNormalizedFullNameIgnoringAccents() {
        Clinica clinica = entityManager.persistFlushFind(new Clinica("Clinica Central", "Zona 1", "5555-1111"));

        entityManager.persist(new Paciente(
                "José Ángel",
                "Pérez Núñez",
                "7777777777777",
                "55553333",
                "jose@example.com",
                LocalDate.of(1992, 3, 8),
                clinica
        ));
        entityManager.flush();

        List<Paciente> encontrados = pacienteRepository.searchByClinica(clinica.getId(), "joseangelpereznunez");
        Page<Paciente> encontradosPage = pacienteRepository.searchByClinica(
                clinica.getId(),
                "joseangelpereznunez",
                PageRequest.of(0, 20)
        );

        assertThat(encontrados)
                .extracting(Paciente::getDpi)
                .containsExactly("7777777777777");
        assertThat(encontradosPage.getContent())
                .extracting(Paciente::getDpi)
                .containsExactly("7777777777777");
    }
}
