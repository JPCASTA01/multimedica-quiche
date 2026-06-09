package com.medident.medident.model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class HabitacionNotaImportanteTest {

    @Test
    void gmHabitacionExponeCamposDeNotaImportante() throws Exception {
        Field nota = GmHabitacion.class.getDeclaredField("notaImportante");
        Field fecha = GmHabitacion.class.getDeclaredField("notaImportanteFecha");

        assertThat(nota.getType()).isEqualTo(String.class);
        assertThat(fecha.getType()).isEqualTo(LocalDateTime.class);
    }

    @Test
    void emHabitacionExponeCamposDeNotaImportante() throws Exception {
        Field nota = EmHabitacion.class.getDeclaredField("notaImportante");
        Field fecha = EmHabitacion.class.getDeclaredField("notaImportanteFecha");

        assertThat(nota.getType()).isEqualTo(String.class);
        assertThat(fecha.getType()).isEqualTo(LocalDateTime.class);
    }
}
