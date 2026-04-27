package com.medident.medident.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GmHabitacionPacienteCamposTest {

    @Test
    void conservaNombresYApellidosDelPacientePorSeparado() {
        GmHabitacion habitacion = new GmHabitacion();

        habitacion.setPacienteNombres("Ana Maria");
        habitacion.setPacienteApellidos("Lopez Perez");
        habitacion.setPacienteNombre("Ana Maria Lopez Perez");

        assertThat(habitacion.getPacienteNombres()).isEqualTo("Ana Maria");
        assertThat(habitacion.getPacienteApellidos()).isEqualTo("Lopez Perez");
        assertThat(habitacion.getPacienteNombre()).isEqualTo("Ana Maria Lopez Perez");
    }
}
