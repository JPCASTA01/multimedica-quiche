package com.medident.medident.controllers;

import com.medident.medident.model.EmHabitacion;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.GmHabitacionService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EmergenciaDetalleCargaTest {
    @Test
    void abrirHabitacionNoLeeElInventarioCompleto() {
        var habitaciones = mock(EmergenciaHabitacionService.class);
        var medicamentos = mock(MedicamentoRepository.class);
        var gm = mock(GmHabitacionService.class);
        var habitacion = new EmHabitacion();
        when(habitaciones.getOrThrow(1L)).thenReturn(habitacion);
        var controller = new EmergenciaHabitacionesController(habitaciones, null, medicamentos,
                null, null, null, null, null, null, gm, null, null, null, null, null, null);
        var model = new ExtendedModelMap();
        String view = controller.detalle(1L, new MockHttpSession(), model, new RedirectAttributesModelMap());
        assertThat(view).isEqualTo("emergencia/habitacion");
        assertThat(model).containsKey("habitacion");
        assertThat(model).doesNotContainKey("inventarioFarmaciaExterna");
        verifyNoInteractions(medicamentos);
    }
}
